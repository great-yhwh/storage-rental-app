package com.storage.rental.service;

import java.util.Collections;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.storage.rental.entity.AdminUser;
import com.storage.rental.repository.AdminUserRepository;

/**
 * Адаптер {@link AdminUser} → Spring Security {@link UserDetails}.
 *
 * <p>Используется Spring Security при аутентификации администратора (см. {@code SecurityConfig} /
 * {@code JwtAuthenticationFilter}). Загружает {@code AdminUser} по логину и «переливает» в {@code
 * UserDetails}: {@code username}, {@code password}, флаг {@code disabled}, роль как {@code
 * SimpleGrantedAuthority}.
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Вызывается <b>только Spring Security</b> (автоматически из {@code
 *       DaoAuthenticationProvider} / {@code AuthenticationManager}). Вручную из бизнес-кода не
 *       дёргайте.
 *   <li>Регистрация как bean {@code UserDetailsService} означает, что Spring Security найдёт его
 *       автоматически (если явно не переопределено в {@code SecurityConfig}).
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>Роль должна быть в формате {@code "ROLE_..."}.</b> Spring Security по умолчанию ждёт
 *       префикс {@code ROLE_} для {@code hasRole(...)}/{@code hasAuthority(...)}. Если в БД
 *       окажется роль {@code "ADMIN"} без префикса — авторизация через {@code hasRole("ADMIN")} не
 *       сработает, хотя аутентификация пройдёт. Проверьте, что {@code AdminDataInitializer} и
 *       ручные записи соблюдают формат {@code "ROLE_ADMIN"}.
 *   <li><b>{@code password} должен быть непустым.</b> {@code User.builder()} бросает {@code
 *       IllegalArgumentException}, если {@code admin.getPassword()} == {@code null}. В {@code
 *       AdminUser} поле {@code nullable = false}, так что теоретически не должно случиться — но
 *       если в БД попадёт битая запись, сервис упадёт с неочевидной ошибкой вместо {@code
 *       UsernameNotFoundException}. Стоит явно проверять и бросать осмысленное исключение.
 *   <li><b>{@code disabled(!admin.isActive())}.</b> Неактивный админ получит {@code
 *       DisabledException} при попытке входа. Остальные флаги ({@code accountNonExpired}, {@code
 *       accountNonLocked}, {@code credentialsNonExpired}) не выставляются — по умолчанию {@code
 *       true}. Если введёте срок действия пароля/блокировку — добавьте поля в {@code AdminUser} и
 *       маппинг здесь.
 *   <li><b>Нет {@code equals}/{@code hashCode} у {@code User}</b> — он сам реализует их по {@code
 *       username}, так что кэширование/сравнение в контексте Spring Security работает.
 *   <li><b>Информация о существовании логина.</b> {@code UsernameNotFoundException} бросается
 *       только при отсутствии логина. По умолчанию Spring Security <b>скрывает</b> это от клиента
 *       (возвращает одинаковый ответ на «неизвестный логин» и «неверный пароль»), так что утечки
 *       нет — но не отключайте это поведение в {@code SecurityConfig}.
 *   <li><b>Нет кэширования.</b> Каждый вход = запрос в БД. Для админки с редкими входами — ок. Для
 *       частых — кэшируйте (например, {@code @Cacheable}).
 * </ul>
 */
@Service
public class AdminUserDetailsService implements UserDetailsService {

    private final AdminUserRepository adminUserRepository;

    public AdminUserDetailsService(AdminUserRepository adminUserRepository) {
        this.adminUserRepository = adminUserRepository;
    }

    /**
     * Загружает администратора по логину для Spring Security.
     *
     * @param username логин администратора
     * @return {@link UserDetails} с ролью из {@code AdminUser.role}
     * @throws UsernameNotFoundException если админ с таким логином не найден
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AdminUser admin =
                adminUserRepository
                        .findByUsername(username)
                        .orElseThrow(
                                () ->
                                        new UsernameNotFoundException(
                                                "Администратор не найден: " + username));

        return User.builder()
                .username(admin.getUsername())
                .password(admin.getPassword())
                .disabled(!admin.isActive())
                .authorities(Collections.singletonList(new SimpleGrantedAuthority(admin.getRole())))
                .build();
    }
}
