package com.storage.rental.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.storage.rental.entity.Client;

/**
 * Репозиторий клиентов ({@link Client}).
 *
 * <p>Основные сценарии: аутентификация по телефону, проверки уникальности телефона/email при
 * регистрации и обновлении профиля.
 *
 * <p><b>Методы:</b>
 *
 * <ul>
 *   <li>{@link #findByPhone(String)} — клиент по телефону. Телефон уникален и обязателен ({@code
 *       unique = true, nullable = false}), поэтому {@code Optional} корректен. Используется при
 *       входе (см. {@code LoginDto}) и в {@code ClientService}.
 *   <li>{@link #existsByPhone(String)} — быстрая проверка занятости телефона при регистрации (см.
 *       {@code ClientCreateDto}).
 *   <li>{@link #existsByEmail(String)} — проверка занятости email при регистрации. Учтите: email
 *       необязателен, поэтому {@code null} сюда передавать не нужно — проверяйте на {@code null} до
 *       вызова.
 *   <li>{@link #existsByEmailAndIdNot(String, Long)} — проверка занятости email <b>другим</b>
 *       клиентом при обновлении профиля (см. {@code ClientUpdateDto}). Исключает текущего клиента
 *       из проверки, чтобы он мог «сохранить свой же email».
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>{@code existsByEmail(null)}.</b> Поведение зависит от реализации Spring Data: обычно
 *       генерируется {@code WHERE email = null}, что в SQL не матчит {@code NULL}. Но полагаться на
 *       это не стоит — проверяйте {@code email} на {@code null} в сервисе до вызова.
 *   <li><b>Гонки при регистрации.</b> Проверка {@code existsBy...} + последующий {@code save} не
 *       атомарны. Два параллельных запроса с одним телефоном могут оба пройти проверку и упасть на
 *       {@code DataIntegrityViolationException} во втором. Ловите это исключение в сервисе и
 *       возвращайте понятную ошибку (409), либо полагайтесь на уникальный индекс БД как на источник
 *       истины.
 *   <li><b>{@code findByPhone} — {@code Optional}, но при снятии уникальности упадёт.</b> Сейчас
 *       телефон уникален — ок. Если когда-либо появится «несколько клиентов с одним телефоном»,
 *       метод сломается.
 *   <li>Методов поиска по ФИО/каналу нет — если понадобится админ-поиск клиентов, добавляйте
 *       производные методы или {@code @Query}.
 * </ul>
 */
@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {
    /**
     * Находит клиента по телефону.
     *
     * @param phone телефон (уникален, обязателен)
     * @return клиент или {@code Optional.empty()}
     */
    Optional<Client> findByPhone(String phone);

    /**
     * Проверяет, занят ли телефон. Используется при регистрации.
     *
     * @param phone телефон
     * @return {@code true}, если клиент с таким телефоном уже есть
     */
    boolean existsByPhone(String phone);

    /**
     * Проверяет, занят ли email. <b>Не передавайте {@code null}</b> — проверяйте на {@code null} в
     * сервисе.
     *
     * @param email email
     * @return {@code true}, если клиент с таким email уже есть
     */
    boolean existsByEmail(String email);

    /**
     * Проверяет, занят ли email <b>другим</b> клиентом (кроме {@code id}). Используется при
     * обновлении профиля, чтобы клиент мог сохранить свой текущий email.
     *
     * @param email email
     * @param id идентификатор текущего клиента (исключается из проверки)
     * @return {@code true}, если email занят кем-то другим
     */
    boolean existsByEmailAndIdNot(String email, Long id);
}
