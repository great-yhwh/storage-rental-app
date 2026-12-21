package com.storage.rental.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Конфигурация хеширования паролей.
 *
 * <p>Предоставляет бин {@link PasswordEncoder} — {@link BCryptPasswordEncoder}. Используется:
 *
 * <ul>
 *   <li>{@code ClientService} — при регистрации ({@code encode}), при аутентификации ({@code
 *       matches});
 *   <li>{@code SecurityConfig} — в {@code DaoAuthenticationProvider} для админской аутентификации;
 *   <li>{@code AdminDataInitializer} — при создании начального админа.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>Сила BCrypt по умолчанию — 10.</b> Это компромисс между скоростью и стойкостью. Для
 *       высоконагруженных систем может быть недостаточно, для админки — ок. Если будете менять —
 *       делайте это осознанно и проверяйте производительность логина.
 *   <li><b>Нет {@code DelegatingPasswordEncoder}.</b> Используется «голый» {@code
 *       BCryptPasswordEncoder}. Это значит, что хеши не имеют префикса {@code {bcrypt}} (как было
 *       бы с {@code PasswordEncoderFactories.createDelegatingPasswordEncoder()}). Если когда-либо
 *       захотите перейти на другой алгоритм (Argon2, PBKDF2) — придётся поддерживать и старые
 *       BCrypt-хеши, и новые. {@code DelegatingPasswordEncoder} решает это «из коробки», но требует
 *       миграции существующих хешей (добавления префикса).
 *   <li><b>Пароли в БД — BCrypt-хеши.</b> Убедитесь, что в {@code AdminUser} и {@code Client} в
 *       поле {@code password} никогда не попадает открытый пароль. Сейчас код это соблюдает ({@code
 *       ClientService} хеширует перед сохранением), но при ручном наполнении БД/миграциях это легко
 *       нарушить.
 * </ul>
 */
@Configuration
public class PasswordConfig {

    /**
     * BCrypt-энкодер с силой по умолчанию (10). Используется для хеширования и проверки паролей
     * клиентов и админов.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
