package com.storage.rental.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.storage.rental.entity.AdminUser;
import com.storage.rental.repository.AdminUserRepository;

/**
 * Создаёт начального администратора при старте приложения, если его ещё нет в БД.
 *
 * <p>Реализует {@link CommandLineRunner} — запускается <b>один раз</b> после инициализации
 * Spring-контекста. Проверяет {@code existsByUsername(defaultUsername)}: если админа с таким
 * логином нет — создаёт нового с ролью {@code ROLE_ADMIN} и BCrypt-хешем пароля.
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Логин и пароль задаются в {@code application.properties}: {@code admin.default.username} и
 *       {@code admin.default.password}.
 *   <li>После первого запуска можно сменить пароль в админке (если такой функционал есть) или
 *       вручную через БД.
 *   <li>Повторный запуск приложения <b>не пересоздаёт</b> админа (проверка {@code
 *       existsByUsername}). Если нужно сбросить — удалите запись из БД.
 * </ul>
 *
 * <p><b>Осторожно (важно):</b>
 *
 * <ul>
 *   <li><b>Пароль по умолчанию в {@code application.properties}.</b> Если файл с дефолтным паролем
 *       попадёт в репозиторий — это утечка. На проде пароль должен приходить из переменных
 *       окружения ({@code ADMIN_DEFAULT_PASSWORD}) или секрет-хранилища. Проверьте {@code
 *       application.properties} и {@code .gitignore}.
 *   <li><b>Логирование логина.</b> В логе пишется «Создан начальный администратор: '<username>'».
 *       Пароль <b>не логируется</b> — это правильно. Но сам факт создания админа в логе — тоже
 *       сигнал: если на проде видите эту строку, а вы никого не создавали — кто-то получил доступ к
 *       конфигу.
 *   <li><b>Нет проверки силы пароля.</b> Если в конфиге {@code admin.default.password=123} —
 *       создастся админ с паролем «123». BCrypt захеширует, но стойкость — как у «123». Стоит либо
 *       валидировать пароль (длина/сложность) при инициализации, либо явно требовать смены при
 *       первом входе.
 *   <li><b>Нет проверки, что {@code defaultUsername} / {@code defaultPassword} не пустые.</b> Если
 *       в конфиге пустые значения — создастся админ с пустым логином/паролем (или упадёт на
 *       валидации БД, если она есть). Стоит добавить явную проверку и fail-fast.
 *   <li><b>{@code @Value} без дефолта.</b> Если в {@code application.properties} нет {@code
 *       admin.default.username} / {@code admin.default.password} — Spring не сможет инжектить
 *       значение, приложение <b>не стартует</b>. Это правильно (fail-fast), но стоит убедиться, что
 *       в примере конфига (например, {@code application.properties.example}) эти ключи описаны.
 *   <li><b>Гонка при нескольких инстансах.</b> Если приложение запускается в нескольких экземплярах
 *       одновременно (кластер), оба могут пройти {@code existsByUsername} и попытаться создать
 *       админа. Второй упадёт на {@code DataIntegrityViolationException} (уникальный индекс на
 *       {@code username} в {@code AdminUser}). Это <b>не приведёт к дублю</b>, но приложение упадёт
 *       при старте. Для одного инстанса — ок; для кластера — стоит обрабатывать исключение
 *       (например, ловить {@code DataIntegrityViolationException} и логировать).
 *   <li><b>{@code CommandLineRunner} — блокирующий.</b> Запускается синхронно при старте, до
 *       готовности приложения к приёму запросов. Создание админа — быстрая операция, ок. Если здесь
 *       появятся тяжёлые операции — стоит перейти на {@code ApplicationRunner} или
 *       {@code @EventListener(ApplicationReadyEvent.class)}.
 *   <li><b>Нет профиля ({@code @Profile}).</b> Инициализатор работает во всех профилях (dev/prod).
 *       Обычно это нужно, но если на проде админ создаётся другим способом (например, миграцией) —
 *       стоит ограничить профилем {@code dev}.
 * </ul>
 */
@Component
public class AdminDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminDataInitializer.class);

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${admin.default.username}")
    private String defaultUsername;

    @Value("${admin.default.password}")
    private String defaultPassword;

    public AdminDataInitializer(
            AdminUserRepository adminUserRepository, PasswordEncoder passwordEncoder) {
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Создаёт начального админа, если его ещё нет. Пароль хешируется BCrypt перед сохранением.
     *
     * <p><b>Осторожно:</b> пароль из конфига, гонка при кластере. См. Javadoc класса.
     */
    @Override
    public void run(String... args) {
        if (!adminUserRepository.existsByUsername(defaultUsername)) {
            AdminUser defaultAdmin =
                    new AdminUser(
                            defaultUsername, passwordEncoder.encode(defaultPassword), "ROLE_ADMIN");
            adminUserRepository.save(defaultAdmin);
            log.info(
                    ">>> Создан начальный администратор: '{}'. Пароль задан из настроек.",
                    defaultUsername);
        }
    }
}
