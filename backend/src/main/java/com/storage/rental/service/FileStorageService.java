package com.storage.rental.service;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Файловое хранилище для медиа (фото юнитов и адресов).
 *
 * <p>Сохраняет загруженные файлы на <b>локальную файловую систему</b> в каталог {@code uploads/}
 * (относительно рабочей директории процесса) с подкаталогами {@code units/} и {@code addresses/}.
 * Возвращает URL-путь вида {@code /uploads/units/<uuid>.jpg}, который затем сохраняется в {@code
 * StorageUnitMedia.fileUrl} / {@code AddressMedia.fileUrl} и отдаётся клиенту.
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>{@link #saveFile(MultipartFile, String)} — сохранить файл в указанный подкаталог ({@code
 *       "units"} или {@code "addresses"}). Возвращает URL для записи в сущность.
 *   <li>{@link #saveFile(MultipartFile)} — шорткат для {@code "units"} (обратная совместимость).
 *   <li>{@link #deleteFile(String)} — удалить файл по URL. Используйте при удалении медиа-записи из
 *       БД, чтобы не копить «мусор».
 * </ul>
 *
 * <p><b>Осторожно (важно):</b>
 *
 * <ul>
 *   <li><b>Path traversal в {@link #deleteFile(String)}.</b> Метод проверяет только {@code
 *       startsWith("/uploads/")}, но не нормализует путь. Значение {@code
 *       "/uploads/../../etc/passwd"} пройдёт проверку, и {@code
 *       rootDir.resolve("../../etc/passwd")} выйдет за пределы {@code uploads/}. Если {@code
 *       fileUrl} приходит из внешнего источника — возможна порча/удаление чужих файлов.
 *       <b>Рекомендация:</b> нормализовать путь и проверять, что результат остаётся внутри {@code
 *       rootDir}: {@code Path target = rootDir.resolve(relativePath).normalize(); if
 *       (!target.startsWith(rootDir.toAbsolutePath())) return;}
 *   <li><b>Нет валидации типа/размера файла.</b> Расширение берётся как есть из {@code
 *       originalFilename}, MIME не проверяется, лимит размера — только общий Spring-лимит ({@code
 *       spring.servlet.multipart.max-file-size}). Злоумышленник может загрузить {@code
 *       .html}/{@code .svg} (XSS при отдаче) или огромный файл. <b>Рекомендация:</b> whitelist
 *       расширений ({@code jpg, jpeg, png, webp}), проверка MIME, явный лимит.
 *   <li><b>Нет проверки на пустое расширение.</b> Если у файла нет точки в имени, расширение будет
 *       пустым — файл сохранится без него. Это может быть неожиданно при отдаче.
 *   <li><b>Каталог {@code uploads/} — относительный путь.</b> Он зависит от рабочей директории
 *       процесса (при запуске из IDE и из jar она может отличаться). В контейнере (см. {@code
 *       Dockerfile}) убедитесь, что каталог смонтирован как volume, иначе файлы пропадут при
 *       пересоздании контейнера. В проде лучше вынести в конфиг
 *       ({@code @Value("${storage.upload-dir}")}).
 *   <li><b>Не потокобезопасно для больших файлов.</b> Используется {@code file.getInputStream()} и
 *       {@code Files.copy} — читает поток целиком. Для больших файлов это OK (буферизуется), но
 *       {@code MultipartFile} может быть уже в памяти/на диске в зависимости от конфигурации
 *       Spring.
 *   <li><b>{@code REPLACE_EXISTING} при UUID-имени</b> — коллизия практически невозможна, но
 *       формально возможна. Не проблема на практике.
 *   <li><b>Конструктор бросает {@code RuntimeException}</b> при невозможности создать каталоги —
 *       приложение не стартует. Это <b>правильное</b> поведение (fail-fast): без хранилища сервис
 *       неработоспособен.
 *   <li><b>Нет очистки «осиротевших» файлов.</b> При удалении медиа из БД (через {@code
 *       orphanRemoval}) файл в хранилище остаётся. Нужна либо явная связка (вызов {@code
 *       deleteFile} в сервисе при удалении), либо периодический джоб.
 * </ul>
 */
@Service
public class FileStorageService {

    /** Корневой каталог хранилища (относительно рабочей директории). */
    private final Path rootDir = Paths.get("uploads");

    /**
     * Инициализирует подкаталоги {@code units/} и {@code addresses/}. Падает при старте, если
     * каталоги создать не удалось.
     */
    public FileStorageService() {
        try {
            Files.createDirectories(rootDir.resolve("units"));
            Files.createDirectories(rootDir.resolve("addresses"));
        } catch (IOException e) {
            throw new RuntimeException("Не удалось инициализировать папки загрузки", e);
        }
    }

    /**
     * Сохраняет файл в подкаталог {@code subDir} с UUID-именем.
     *
     * <p>Расширение берётся из оригинального имени файла и не валидируется. См. «Осторожно» в
     * Javadoc класса.
     *
     * @param file загруженный файл; не должен быть пустым
     * @param subDir подкаталог относительно {@code uploads/} (например, {@code "units"} или {@code
     *     "addresses"})
     * @return URL вида {@code /uploads/<subDir>/<uuid><ext>}
     * @throws IllegalArgumentException если файл пуст
     * @throws IOException при ошибке записи на диск
     */
    public String saveFile(MultipartFile file, String subDir) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Файл пуст");
        }

        String originalName = file.getOriginalFilename();
        String extension = "";
        if (originalName != null && originalName.contains(".")) {
            extension = originalName.substring(originalName.lastIndexOf("."));
        }

        String uniqueFileName = UUID.randomUUID() + extension;
        Path targetDir = rootDir.resolve(subDir);
        Files.createDirectories(targetDir);

        Path targetPath = targetDir.resolve(uniqueFileName);
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

        return "/uploads/" + subDir + "/" + uniqueFileName;
    }

    /**
     * Шорткат для {@link #saveFile(MultipartFile, String)} с {@code subDir = "units"}. Оставлен для
     * обратной совместимости.
     *
     * @param file загруженный файл
     * @return URL вида {@code /uploads/units/<uuid><ext>}
     */
    public String saveFile(MultipartFile file) throws IOException {
        return saveFile(file, "units");
    }

    /**
     * Удаляет файл по URL-пути.
     *
     * <p>Если {@code fileUrl} не начинается с {@code /uploads/} — no-op. Путь нормализуется и
     * проверяется, что результат остаётся внутри {@code uploads/} — защита от path traversal
     * ({@code /uploads/../etc/passwd}). Удаляются только обычные файлы (не директории). Отсутствие
     * файла не считается ошибкой ({@code deleteIfExists}).
     *
     * @param fileUrl URL вида {@code /uploads/...}
     */
    public void deleteFile(String fileUrl) {
        if (fileUrl == null || !fileUrl.startsWith("/uploads/")) {
            return;
        }
        String relativePath = fileUrl.substring("/uploads/".length());
        if (relativePath.isEmpty()) {
            return;
        }
        try {
            Path root = rootDir.toAbsolutePath().normalize();
            Path target = root.resolve(relativePath).normalize();
            if (!target.startsWith(root)) {
                return; // попытка выйти за пределы uploads/
            }
            if (!Files.isRegularFile(target)) {
                return; // только файлы, не директории
            }
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
        }
    }
}
