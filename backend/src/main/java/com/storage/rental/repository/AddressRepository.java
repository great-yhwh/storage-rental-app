package com.storage.rental.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.storage.rental.entity.Address;

/**
 * Репозиторий адресов ({@link Address}).
 *
 * <p>Стандартный CRUD через {@link JpaRepository}. Кастомных запросов нет.
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Поиск адреса по городу/улице — через {@code findAll()} + фильтрацию в сервисе
 *       (специализированных методов нет). Если такой поиск понадобится часто — добавьте производный
 *       метод {@code findByCityIgnoreCaseAndStreetIgnoreCase(...)}.
 *   <li>При загрузке адреса Hibernate подтянет {@code media} ({@code EAGER}) — см. Javadoc {@link
 *       Address}.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li>{@code Address.media} — {@code EAGER}. {@code findAll()} по адресам вернёт и все медиа —
 *       при большом количестве адресов это может быть накладно. Кандидат на перевод в {@code LAZY}
 *       в сущности.
 *   <li>Удаление адреса каскадно удалит его медиа ({@code cascade = ALL}, {@code orphanRemoval =
 *       true}). Файлы в хранилище при этом останутся — см. Javadoc {@link AddressMediaRepository}.
 * </ul>
 */
@Repository
public interface AddressRepository extends JpaRepository<Address, Long> {}
