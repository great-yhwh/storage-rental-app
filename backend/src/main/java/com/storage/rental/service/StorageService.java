package com.storage.rental.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import com.storage.rental.dto.MyRequestDto;
import com.storage.rental.dto.RentalRequestDto;
import com.storage.rental.entity.Client;
import com.storage.rental.entity.Request;
import com.storage.rental.entity.RequestProperty;
import com.storage.rental.entity.RequestStatus;
import com.storage.rental.entity.RequestType;
import com.storage.rental.entity.StorageUnit;
import com.storage.rental.entity.Tariff;
import com.storage.rental.exception.NotFoundException;
import com.storage.rental.repository.ClientRepository;
import com.storage.rental.repository.RequestRepository;
import com.storage.rental.repository.RequestStatusRepository;
import com.storage.rental.repository.RequestTypeRepository;
import com.storage.rental.repository.StorageUnitRepository;
import com.storage.rental.repository.TariffRepository;

/**
 * Основная бизнес-логика по юнитам и заявкам: витрина, подача заявки на аренду, список «мои
 * заявки».
 *
 * <p><b>Кэширование:</b> отключено. Ранее кэш ({@code units:available}, {@code
 * client:requests:<id>}) использовал {@code RedisTemplate} со {@code StringRedisSerializer},
 * который не умеет сериализовать {@code List<StorageUnit>} / {@code List<MyRequestDto>} —
 * исключение молча проглатывалось, и кэш фактически не работал. Убран совсем (см. {@code
 * docs/review.md} #5). При возврате кэша — делать через DTO + {@code
 * GenericJackson2JsonRedisSerializer} или явный {@code ObjectMapper}.
 *
 * <p>Побочный эффект: {@code AdminController} продолжает вызывать {@code
 * redisTemplate.delete("units:available" / "client:requests:<id>")} — это no-op (ключей нет), но
 * безопасно и пригодится, когда кэш вернётся.
 */
@Service
public class StorageService {

    private final StorageUnitRepository unitRepository;
    private final RequestRepository requestRepository;
    private final ClientRepository clientRepository;
    private final RequestStatusRepository requestStatusRepository;
    private final RequestTypeRepository requestTypeRepository;
    private final RedisWsPublisher wsPublisher;

    private final TariffRepository tariffRepository;

    public StorageService(
            StorageUnitRepository unitRepository,
            RequestRepository requestRepository,
            ClientRepository clientRepository,
            RequestStatusRepository requestStatusRepository,
            RequestTypeRepository requestTypeRepository,
            RedisWsPublisher wsPublisher,
            TariffRepository tariffRepository) {
        this.unitRepository = unitRepository;
        this.requestRepository = requestRepository;
        this.clientRepository = clientRepository;
        this.requestStatusRepository = requestStatusRepository;
        this.requestTypeRepository = requestTypeRepository;
        this.wsPublisher = wsPublisher;
        this.tariffRepository = tariffRepository;
    }

    /**
     * Возвращает список опубликованных юнитов для витрины.
     *
     * <p>Читает из БД напрямую ({@code findAllByIsPublishedTrue()}). Кэширование отключено — см.
     * Javadoc класса.
     *
     * @return список опубликованных юнитов (пустой, если таких нет)
     */
    @Transactional(readOnly = true)
    public List<StorageUnit> getAvailableUnits() {
        return unitRepository.findAllByIsPublishedTrue();
    }

    /**
     * Создаёт заявку на аренду юнита.
     *
     * <p>Находит клиента, юнит, статус {@code "NEW"} и тип {@code "RENT"} (по коду в справочниках),
     * создаёт {@code Request}, добавляет свойства {@code months}, {@code paymentType}, {@code
     * totalAmount}, сохраняет. Публикует событие {@code STORAGE_UPDATE} через {@link
     * RedisWsPublisher}.
     *
     * <p><b>Осторожно:</b> {@code dto.totalAmount()} сохраняется как есть — см. {@code
     * docs/review.md} #1 (P0, ещё не починено).
     *
     * @param clientId идентификатор клиента (из JWT, не из тела запроса)
     * @param dto данные заявки (см. {@code RentalRequestDto})
     * @return сохранённая заявка
     * @throws RuntimeException если клиент/юнит/статус/тип не найдены
     */
    @Transactional
    public Request createRentalRequest(Long clientId, RentalRequestDto dto) {
        Client client =
                clientRepository
                        .findById(clientId)
                        .orElseThrow(() -> new NotFoundException("Клиент не найден"));

        StorageUnit unit =
                unitRepository
                        .findById(dto.unitId())
                        .orElseThrow(
                                () ->
                                        new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Бокс не найден"));

        if (!Boolean.TRUE.equals(unit.getIsPublished())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Бокс не найден");
        }

        if (requestRepository.existsByStorageUnitIdAndStatus_CodeIn(
                unit.getId(), List.of("APPROVED", "PAID", "ACTIVE"))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Бокс уже занят");
        }

        RequestStatus status =
                requestStatusRepository
                        .findByCode("NEW")
                        .orElseThrow(() -> new RuntimeException("Статус NEW не найден в БД."));

        RequestType type =
                requestTypeRepository
                        .findByCode("RENT")
                        .orElseThrow(() -> new RuntimeException("Тип RENT не найден в БД."));

        Request request = new Request();
        request.setClient(client);
        request.setStorageUnit(unit);
        request.setStatus(status);
        request.setType(type);
        request.setCreatedAt(LocalDateTime.now());

        request.addProperty("months", String.valueOf(dto.months()));
        request.addProperty("paymentType", dto.paymentType());
        long totalAmount = calculateTotalAmount(dto.months());
        request.addProperty("totalAmount", String.valueOf(totalAmount));

        Request saved = requestRepository.save(request);

        afterCommit(
                () ->
                        wsPublisher.broadcast(
                                "STORAGE_UPDATE",
                                Map.of(
                                        "requestId", saved.getId(),
                                        "unitId", unit.getId(),
                                        "status", "NEW")));

        return saved;
    }

    /**
     * Выполняет действие после успешного коммита активной транзакции.
     *
     * <p>Если транзакция активна ({@link
     * TransactionSynchronizationManager#isSynchronizationActive()}), действие регистрируется как
     * {@code afterCommit} — выполнится <b>только</b> при успешном коммите. При откате (rollback) не
     * вызывается.
     *
     * <p>Если транзакции нет (например, в unit-тестах без Spring-контекста или в вызывающем коде
     * без {@code @Transactional}) — действие выполняется сразу.
     *
     * <p>Используется для побочных эффектов, которые нельзя выполнять до коммита: публикация
     * WS-событий через Redis, сброс кэша, отправка уведомлений. Иначе при откате транзакции клиенты
     * получат «фантомное» событие о данных, которых нет в БД. См. {@code docs/review.md} #12.
     */
    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            action.run();
                        }
                    });
        } else {
            action.run();
        }
    }

    /**
     * Возвращает список заявок клиента в виде {@link MyRequestDto}.
     *
     * <p>Читает из БД напрямую ({@code findByClientIdOrderByCreatedAtDesc}) и маппит в DTO (см.
     * {@link #toMyRequestDto(Request)}).
     *
     * @param clientId идентификатор клиента
     * @return список заявок (пустой, если заявок нет)
     */
    @Transactional(readOnly = true)
    public List<MyRequestDto> getMyRequests(Long clientId) {
        return requestRepository.findByClientIdOrderByCreatedAtDesc(clientId).stream()
                .map(this::toMyRequestDto)
                .toList();
    }

    /**
     * Возвращает <b>опубликованный</b> юнит по id — для публичного API (витрина). Скрытые юниты
     * ({@code isPublished != true}) и несуществующие неотличимы: оба дают {@code 404}.
     *
     * <p><b>Анти-enumeration:</b> для «не найден» и «не опубликован» бросается <b>одинаковое</b>
     * {@link ResponseStatusException} с {@code NOT_FOUND} — клиент не может перебором id узнавать,
     * какие юниты существуют в БД, но скрыты (см. {@code docs/review.md} #10).
     *
     * <p><b>Для админки:</b> если понадобится получать скрытые юниты — добавьте отдельный метод
     * {@code getUnitByIdForAdmin(Long)} без проверки {@code isPublished} или используйте {@code
     * StorageUnitRepository.findById} напрямую (как сейчас в {@code AdminController}).
     *
     * @param id идентификатор юнита
     * @return опубликованный юнит
     * @throws ResponseStatusException {@code 404 NOT_FOUND} — если юнит не найден или не
     *     опубликован
     */
    @Transactional(readOnly = true)
    public StorageUnit getUnitById(Long id) {
        StorageUnit unit =
                unitRepository
                        .findById(id)
                        .orElseThrow(
                                () ->
                                        new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Бокс не найден"));

        if (!Boolean.TRUE.equals(unit.getIsPublished())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Бокс не найден");
        }

        return unit;
    }

    /**
     * Маппит {@link Request} в денормализованный {@link MyRequestDto}.
     *
     * <p>Извлекает юнит, адрес и первое медиа (юнита, иначе адреса) как {@code imageUrl}. Порядок
     * медиа не зафиксирован — «главное фото» неявно.
     *
     * <p>Вызывается внутри {@code @Transactional}-метода, поэтому {@code LAZY}-связи ({@code
     * r.getStatus()}, {@code r.getStorageUnit()}) доступны без {@code LazyInitializationException}.
     */
    private MyRequestDto toMyRequestDto(Request r) {
        StorageUnit u = r.getStorageUnit();
        var a = u != null ? u.getAddress() : null;

        String imageUrl = null;
        if (u != null && u.getMedia() != null && !u.getMedia().isEmpty()) {
            imageUrl = u.getMedia().get(0).getFileUrl();
        } else if (a != null && a.getMedia() != null && !a.getMedia().isEmpty()) {
            imageUrl = a.getMedia().get(0).getFileUrl();
        }

        Integer months =
                r.getProperties() == null
                        ? null
                        : r.getProperties().stream()
                                .filter(p -> "months".equals(p.getName()))
                                .map(
                                        p -> {
                                            try {
                                                return Integer.parseInt(p.getValue());
                                            } catch (NumberFormatException e) {
                                                return null;
                                            }
                                        })
                                .filter(java.util.Objects::nonNull)
                                .findFirst()
                                .orElse(null);

        String totalAmount =
                r.getProperties() == null
                        ? null
                        : r.getProperties().stream()
                                .filter(p -> "totalAmount".equals(p.getName()))
                                .map(RequestProperty::getValue)
                                .findFirst()
                                .orElse(null);

        return new MyRequestDto(
                r.getId(),
                r.getStatus() != null ? r.getStatus().getCode() : null,
                r.getStatus() != null ? r.getStatus().getName() : null,
                r.getCreatedAt(),
                u != null ? u.getId() : null,
                u != null ? u.getNumber() : null,
                u != null ? u.getArea() : null,
                a != null ? a.getCity() : null,
                a != null ? a.getStreet() : null,
                a != null ? a.getBlock() : null,
                a != null ? a.getStroenie() : null,
                imageUrl,
                totalAmount,
                months);
    }

    /**
     * Считает итоговую сумму аренды: {@code monthlyPrice × months}.
     *
     * <p>Тариф выбирается по периоду (месяцу) — берётся первый найденный для <b>текущего</b> месяца
     * ({@code LocalDate.now()}). Если тариф не найден — {@link IllegalStateException}: без тарифа
     * не можем посчитать сумму, заявка не должна создаваться.
     *
     * <p><b>Осторожно (упрощение):</b> при {@code months > 1} сумма считается как {@code
     * monthlyPrice × months} по тарифу текущего месяца. Если тарифы разные по месяцам (сезонность)
     * — нужно суммировать по каждому месяцу аренды. Сейчас — MVP: тариф начала аренды × срок.
     *
     * @param months срок аренды в месяцах
     * @return итоговая сумма (в целых рублях, как и {@code Tariff.monthlyPrice})
     * @throws IllegalStateException если в БД нет тарифа для текущего месяца
     */
    private long calculateTotalAmount(int months) {
        String currentMonth = String.format("%02d", LocalDate.now().getMonthValue());
        Tariff tariff =
                tariffRepository
                        .findFirstByPeriodMonth(currentMonth)
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "Тариф для месяца " + currentMonth + " не найден"));
        return (long) tariff.getMonthlyPrice() * months;
    }
}
