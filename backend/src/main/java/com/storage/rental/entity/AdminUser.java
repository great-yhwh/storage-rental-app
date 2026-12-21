package com.storage.rental.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;

/**
 * Учётная запись администратора (таблица {@code admin_users}).
 *
 * <p>Используется для входа в админ-панель через Spring Security. Аутентификация — по {@link
 * #username} + BCrypt-хешу в {@link #password}. Авторизация — по строковой роли {@link #role}
 * (ожидается формат {@code "ROLE_ADMIN"}, см. {@code SecurityConfig}).
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Аутентификация идёт через {@code AdminUserDetailsService} — он загружает пользователя по
 *       {@code username} и сопоставляет {@link #role} со Spring-ролью.
 *   <li>{@link #password} — <b>только BCrypt-хеш</b>, никогда открытый пароль. Хеширование
 *       выполняйте через {@code PasswordEncoder} (см. {@code PasswordConfig}) до вызова {@link
 *       #setPassword(String)}.
 *   <li>Начальный админ создаётся в {@code AdminDataInitializer} при старте приложения (если в БД
 *       ещё нет пользователей).
 *   <li>{@link #active} — «мягкое» отключение: неактивный админ не сможет войти, но запись остаётся
 *       в БД (важно для аудита).
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li>{@link #createdAt} выставляется автоматически в {@code @PrePersist} и не обновляется
 *       ({@code updatable = false}). Не пытайтесь задать его вручную — значение будет перезаписано
 *       при первом сохранении.
 *   <li>Нет поля {@code updatedAt} — изменения учётки не отслеживаются. Если нужен аудит изменений,
 *       добавьте {@code @PreUpdate}.
 *   <li>Класс <b>не переопределяет</b> {@code equals}/{@code hashCode}. Это сделано намеренно: для
 *       пользователей сравнение по {@code id} опасно в контексте Spring Security (кэширование
 *       контекста). Но учтите, что в коллекциях два разных объекта с одним {@code id} будут
 *       считаться разными.
 *   <li>Роль — свободная строка без валидации. Опечатка в {@code role} приведёт к тому, что
 *       пользователь «не админ» без явной ошибки.
 * </ul>
 */
@Entity
@Table(name = "admin_users")
public class AdminUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(nullable = false)
    private String password; // Хранится в виде BCrypt-хеша

    @Column(nullable = false, length = 50)
    private String role; // Например: "ROLE_ADMIN"

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Выставляет {@link #createdAt} и дефолтную роль при первом сохранении. Не вызывайте вручную.
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.role == null) {
            this.role = "ROLE_ADMIN";
        }
    }

    public AdminUser() {}

    /**
     * @param username логин
     * @param password <b>BCrypt-хеш</b> пароля, не открытый пароль
     * @param role роль Spring Security, например {@code "ROLE_ADMIN"}
     */
    public AdminUser(String username, String password, String role) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.active = true;
    }

    // Геттеры и сеттеры
    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
