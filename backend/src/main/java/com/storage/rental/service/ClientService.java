package com.storage.rental.service;

import java.time.Duration;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storage.rental.dto.ClientCreateDto;
import com.storage.rental.dto.ClientUpdateDto;
import com.storage.rental.entity.Client;
import com.storage.rental.exception.ConflictException;
import com.storage.rental.exception.NotFoundException;
import com.storage.rental.exception.UnauthorizedException;
import com.storage.rental.repository.ClientRepository;

/**
 * Бизнес-логика клиентов: регистрация, аутентификация, чтение и обновление профиля.
 *
 * <p>Используется {@code ClientController} (клиентский API) и {@code StorageService} (косвенно —
 * через {@link ClientRepository}). Кэширует профиль клиента в Redis под ключом {@code
 * client:profile:<id>} (TTL 24 часа, JSON через {@code ObjectMapper}).
 *
 * <p><b>Сценарии:</b>
 *
 * <ul>
 *   <li>{@link #createClient(ClientCreateDto)} — регистрация. Проверяет занятость телефона и email,
 *       хеширует пароль, проставляет {@code registeredAt}.
 *   <li>{@link #authenticate(String, String)} — вход: телефон + пароль. При успехе возвращает
 *       {@code Client} (контроллер затем выдаёт JWT через {@code JwtService}).
 *   <li>{@link #getById(Long)} — чтение профиля (сначала Redis, при промахе — БД + запись в Redis).
 *   <li>{@link #updateProfile(Long, ClientUpdateDto)} — обновление ФИО/email, с проверкой
 *       уникальности email и сбросом кэша.
 * </ul>
 *
 * <p><b>Осторожно (важно):</b>
 *
 * <ul>
 *   <li><b>Пароль попадает в Redis-кэш!</b> {@link #getById(Long)} сериализует {@code Client}
 *       целиком через {@code ObjectMapper} — включая поле {@code password} (BCrypt-хеш). Это утечка
 *       хешей в Redis. <b>Рекомендация:</b> либо исключить поле из JSON ({@code @JsonIgnore} на
 *       геттере / DTO для кэша), либо кэшировать отдельный «безопасный» снимок (без пароля).
 *   <li><b>Кэш не инвалидируется при внешних изменениях.</b> {@code updateProfile} сбрасывает ключ,
 *       но если {@code Client} меняется другим путём (например, напрямую через репозиторий или
 *       {@code StorageService}) — кэш останется устаревшим до истечения TTL 24 часа.
 *   <li><b>Все ошибки — {@code RuntimeException}.</b> Нет кастомных исключений ({@code
 *       ClientNotFoundException} и т.п.), значит контроллер по умолчанию вернёт <b>500</b>, а не
 *       404/409. Для API-клиента это плохо: непонятно, что чинить. Стоит ввести иерархию исключений
 *       + {@code @ExceptionHandler} / {@code @ControllerAdvice} с маппингом на HTTP-статусы.
 *   <li><b>Утечка факта существования телефона.</b> {@link #authenticate(String, String)} бросает
 *       разные сообщения для «телефон не найден» и «неверный пароль» — это позволяет перебирать
 *       телефоны (user enumeration). Лучше единое «неверные учётные данные».
 *   <li><b>Гонка при регистрации.</b> {@code existsByPhone} + {@code save} не атомарны: два
 *       параллельных запроса с одним телефоном могут оба пройти проверку, и второй упадёт на {@code
 *       DataIntegrityViolationException} из БД. Ловите это исключение и возвращайте 409.
 *   <li><b>{@code updateProfile}: {@code blank} = «не менять».</b> Если клиент пришлёт {@code
 *       email: ""} или {@code null} — email не изменится. <b>Очистить</b> email через этот метод
 *       нельзя. То же для ФИО. Зафиксируйте это в контракте API (например, в OpenAPI), чтобы фронт
 *       не удивлялся.
 *   <li><b>{@code phone} и {@code password} не обновляются здесь.</b> Смена телефона/пароля —
 *       отдельные сценарии (с подтверждением). Это соответствует {@code ClientUpdateDto} (там их
 *       нет).
 *   <li><b>{@code createClient}: {@code firstName}/{@code lastName}</b> присваиваются только если
 *       не {@code null}/{@code blank}. Пустые строки от клиента будут проигнорированы — поля
 *       останутся {@code null}. {@code middleName} в DTO вообще нет — нельзя задать при
 *       регистрации.
 *   <li><b>{@link #getById(Long)} не помечен {@code @Transactional}.</b> Обращение к {@code
 *       clientRepository.findById} — это один запрос, транзакция не нужна. Но если в будущем
 *       добавятся lazy-связи (сейчас их у {@code Client} нет), поведение может измениться — имейте
 *       в виду.
 *   <li><b>JSON-сериализация {@code Client} для кэша.</b> Если в {@code Client} появятся {@code
 *       LAZY}-связи, {@code ObjectMapper} попытается их сериализовать вне сессии → {@code
 *       LazyInitializationException}. Пока связей нет — ок, но при расширении сущности это надо
 *       будет учесть.
 * </ul>
 */
@Service
public class ClientService {

    private static final Logger log = LoggerFactory.getLogger(ClientService.class);
    private static final String PROFILE_CACHE_PREFIX = "client:profile:";
    private static final String INVALID_CREDENTIALS_MESSAGE = "Неверные учётные данные";

    private final ClientRepository clientRepository;
    private final PasswordEncoder passwordEncoder;
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    public ClientService(
            ClientRepository clientRepository,
            PasswordEncoder passwordEncoder,
            RedisTemplate<String, Object> redisTemplate,
            ObjectMapper objectMapper) {
        this.clientRepository = clientRepository;
        this.passwordEncoder = passwordEncoder;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * Регистрирует нового клиента.
     *
     * <p>Проверяет уникальность телефона и (если передан) email. Пароль хешируется BCrypt. {@code
     * registeredAt} проставляется текущим временем.
     *
     * @param dto данные регистрации (см. {@code ClientCreateDto})
     * @return сохранённый клиент
     * @throws RuntimeException если телефон или email уже заняты
     */
    @Transactional
    public Client createClient(ClientCreateDto dto) {
        if (clientRepository.existsByPhone(dto.phone())) {
            throw new ConflictException("Пользователь с таким номером телефона уже существует");
        }

        Client client = new Client();
        client.setPhone(dto.phone());

        if (dto.firstName() != null && !dto.firstName().isBlank()) {
            client.setFirstName(dto.firstName());
        }
        if (dto.lastName() != null && !dto.lastName().isBlank()) {
            client.setLastName(dto.lastName());
        }

        if (dto.email() != null && !dto.email().isBlank()) {
            String email = dto.email().trim();
            if (clientRepository.existsByEmail(email)) {
                throw new ConflictException("Этот email уже используется");
            }
            client.setEmail(email);
        } else {
            client.setEmail(null);
        }

        client.setPassword(passwordEncoder.encode(dto.password()));
        client.setRegisteredAt(LocalDateTime.now());

        return clientRepository.save(client);
    }

    /**
     * Возвращает профиль клиента по id. Кэширует результат в Redis на 24 часа (JSON через {@code
     * ObjectMapper}).
     *
     * <p><b>Осторожно:</b> в кэш попадает <b>весь</b> {@code Client} вместе с BCrypt-хешем пароля —
     * см. Javadoc класса.
     *
     * @param clientId идентификатор клиента
     * @return профиль клиента
     * @throws RuntimeException если клиент не найден
     */
    public Client getById(Long clientId) {
        String cacheKey = PROFILE_CACHE_PREFIX + clientId;

        try {
            Object cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                return objectMapper.readValue(cached.toString(), Client.class);
            }
        } catch (Exception e) {
            log.warn("[Redis Cache] Ошибка чтения профиля ID={}: {}", clientId, e.getMessage());
        }

        Client client =
                clientRepository
                        .findById(clientId)
                        .orElseThrow(() -> new NotFoundException("Пользователь не найден"));

        try {
            String json = objectMapper.writeValueAsString(client);
            redisTemplate.opsForValue().set(cacheKey, json, Duration.ofHours(24));
        } catch (Exception e) {
            log.warn("[Redis Cache] Ошибка записи профиля ID={}: {}", clientId, e.getMessage());
        }

        return client;
    }

    /**
     * Аутентифицирует клиента по телефону и паролю.
     *
     * <p>Проверяет, что пароль совпадает с BCrypt-хешем. При успехе возвращает {@code Client} —
     * контроллер затем генерирует JWT через {@code JwtService}.
     *
     * <p><b>Анти-enumeration:</b> для «телефон не найден» и «неверный пароль» бросается
     * <b>одинаковое</b> сообщение «Неверные учётные данные». Это не даёт злоумышленнику перебирать
     * телефоны и узнавать, какие зарегистрированы (см. {@code docs/review.md} #16).
     *
     * @param phone телефон клиента
     * @param rawPassword пароль в открытом виде
     * @return аутентифицированный клиент
     * @throws RuntimeException с единым сообщением — если клиент не найден или пароль неверный
     */
    public Client authenticate(String phone, String rawPassword) {
        Client client =
                clientRepository
                        .findByPhone(phone)
                        .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS_MESSAGE));

        if (!passwordEncoder.matches(rawPassword, client.getPassword())) {
            throw new UnauthorizedException(INVALID_CREDENTIALS_MESSAGE);
        }

        return client;
    }

    /**
     * Обновляет профиль клиента (ФИО и email).
     *
     * <p>{@code null}/{@code blank} в полях DTO означают «не менять» (см. «Осторожно» в Javadoc
     * класса). При изменении email проверяется его уникальность среди <b>других</b> клиентов. После
     * успешного сохранения сбрасывает кэш профиля в Redis.
     *
     * @param clientId идентификатор клиента
     * @param dto новые данные профиля
     * @return обновлённый клиент
     * @throws RuntimeException если клиент не найден или email занят другим
     */
    @Transactional
    public Client updateProfile(Long clientId, ClientUpdateDto dto) {
        Client client =
                clientRepository
                        .findById(clientId)
                        .orElseThrow(() -> new NotFoundException("Пользователь не найден"));

        if (dto.email() != null && !dto.email().isBlank()) {
            String newEmail = dto.email().trim();
            String currentEmail = client.getEmail();

            if (!newEmail.equalsIgnoreCase(currentEmail == null ? "" : currentEmail)
                    && clientRepository.existsByEmailAndIdNot(newEmail, clientId)) {
                throw new ConflictException("Этот email уже используется другим пользователем");
            }
            client.setEmail(newEmail);
        }

        if (dto.firstName() != null) client.setFirstName(dto.firstName());
        if (dto.lastName() != null) client.setLastName(dto.lastName());
        if (dto.middleName() != null) client.setMiddleName(dto.middleName());

        Client saved = clientRepository.save(client);

        try {
            redisTemplate.delete(PROFILE_CACHE_PREFIX + clientId);
        } catch (Exception e) {
            log.warn("[Redis Cache] Ошибка сброса кэша профиля: {}", e.getMessage());
        }

        return saved;
    }
}
