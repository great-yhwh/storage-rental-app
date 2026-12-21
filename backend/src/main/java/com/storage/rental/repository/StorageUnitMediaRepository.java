package com.storage.rental.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.storage.rental.entity.StorageUnit;
import com.storage.rental.entity.StorageUnitMedia;

/**
 * Репозиторий медиафайлов юнитов хранения ({@link StorageUnitMedia}).
 *
 * <p>Стандартный CRUD через {@link JpaRepository}. Кастомных запросов нет.
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Обычно <b>не используется напрямую</b> для добавления/удаления медиа — этим управляет
 *       {@link StorageUnit} через {@code addMedia}/{@code removeMedia} с {@code cascade = ALL} и
 *       {@code orphanRemoval = true}. Достаточно сохранить {@code StorageUnit}.
 *   <li>Прямые вызовы {@code save}/{@code delete} имеют смысл для массовых операций или служебных
 *       задач (например, очистка «осиротевших» медиа).
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li>Удаление через репозиторий <b>не удаляет сам файл</b> из файлового хранилища — только
 *       запись в БД. Очистку файла делайте отдельно (см. {@code FileStorageService}).
 *   <li>Каскад {@code ALL} на {@code StorageUnit.media} означает, что {@code delete(unit)} удалит и
 *       все его медиа-записи. Учитывайте при удалении юнита.
 * </ul>
 */
@Repository
public interface StorageUnitMediaRepository extends JpaRepository<StorageUnitMedia, Long> {}
