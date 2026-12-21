package com.storage.rental.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.storage.rental.entity.AdminUser;

/**
 * Репозиторий администраторов ({@link AdminUser}).
 *
 * <p>Используется {@code AdminUserDetailsService} при аутентификации через Spring Security и {@code
 * AdminDataInitializer} при создании начального админа.
 *
 * <p><b>Методы:</b>
 *
 * <ul>
 *   <li>{@link #findByUsername(String)} — загрузка админа по логину. Возвращает {@code Optional} —
 *       пусто, если логина нет. Именно этот метод вызывает {@code AdminUserDetailsService} для
 *       построения {@code UserDetails}.
 *   <li>{@link #existsByUsername(String)} — проверка существования логина. Используется в {@code
 *       AdminDataInitializer}, чтобы не создавать дубль при старте.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li>{@code username} в {@link AdminUser} — {@code unique = true}, поэтому {@code
 *       findByUsername} всегда вернёт 0 или 1 запись. Если уникальность когда-либо снимут — метод
 *       упадёт с {@code NonUniqueResultException}. Для надёжности можно использовать {@code
 *       findFirstByUsername}.
 *   <li>{@code existsByUsername} выполняет отдельный запрос к БД. В цикле/массово — это N запросов;
 *       для инициализации одного админа — ок.
 *   <li>Не используйте {@code findByUsername} для проверки пароля вручную — этим занимается Spring
 *       Security через {@code PasswordEncoder}.
 * </ul>
 */
@Repository
public interface AdminUserRepository extends JpaRepository<AdminUser, Long> {
    /**
     * Находит администратора по логину.
     *
     * @param username логин (уникален в БД)
     * @return админ или {@code Optional.empty()}, если не найден
     */
    Optional<AdminUser> findByUsername(String username);

    /**
     * Проверяет, существует ли админ с данным логином. Используется при инициализации, чтобы не
     * создавать дубль.
     *
     * @param username логин
     * @return {@code true}, если админ с таким логином уже есть
     */
    boolean existsByUsername(String username);
}
