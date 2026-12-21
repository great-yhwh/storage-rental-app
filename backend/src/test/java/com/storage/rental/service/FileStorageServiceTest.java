package com.storage.rental.service;

import static org.assertj.core.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import io.qameta.allure.*;

/**
 * Тесты {@link FileStorageService}.
 *
 * <p><b>Ограничение:</b> {@code FileStorageService} пишет в {@code ./uploads} (относительно рабочей
 * директории) — путь захардкожен в конструкторе. Поэтому тесты используют реальный каталог {@code
 * ./uploads} и убирают за собой в {@link #tearDown()}.
 *
 * <p><b>Идеально было бы</b> сделать {@code rootDir} инжектируемым (через
 * конструктор/сеттер/конфиг) — тогда можно было бы использовать {@code @TempDir} и полностью
 * изолировать тесты. См. {@code docs/review.md} — кандидат на рефакторинг.
 */
@Epic("Files")
@Feature("FileStorageService")
class FileStorageServiceTest {

    private FileStorageService service;
    private final List<Path> createdFiles = new ArrayList<>();

    @BeforeEach
    void setUp() {
        service = new FileStorageService();
    }

    @AfterEach
    void tearDown() throws IOException {
        for (Path p : createdFiles) {
            Files.deleteIfExists(p);
        }
        createdFiles.clear();
    }

    @Test
    @Story("Сохранение файла")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("saveFile: сохраняет файл и возвращает URL")
    void saveFile_happyPath() throws IOException {
        MockMultipartFile file =
                new MockMultipartFile(
                        "file", "photo.jpg", "image/jpeg", "binary content".getBytes());

        String url = service.saveFile(file, "units");
        Path saved = trackPath(url);

        assertThat(url).startsWith("/uploads/units/").endsWith(".jpg");
        assertThat(saved).exists();
        assertThat(Files.readString(saved)).isEqualTo("binary content");
    }

    @Test
    @Story("Сохранение файла")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("saveFile: пустой файл → IllegalArgumentException")
    void saveFile_emptyFile_throws() {
        MockMultipartFile file =
                new MockMultipartFile("file", "empty.jpg", "image/jpeg", new byte[0]);

        assertThatThrownBy(() -> service.saveFile(file, "units"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("пуст");
    }

    @Test
    @Story("Сохранение файла")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("saveFile: файл без расширения → URL без расширения")
    void saveFile_noExtension_urlHasNoExtension() throws IOException {
        MockMultipartFile file =
                new MockMultipartFile("file", "noext", "application/octet-stream", "x".getBytes());

        String url = service.saveFile(file, "units");
        trackPath(url);

        assertThat(url).startsWith("/uploads/units/").doesNotEndWith(".");
    }

    @Test
    @Story("Удаление файла")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("deleteFile: удаляет существующий файл")
    void deleteFile_happyPath() throws IOException {
        MockMultipartFile file =
                new MockMultipartFile("file", "photo.jpg", "image/jpeg", "content".getBytes());
        String url = service.saveFile(file, "units");
        Path saved = trackPath(url);

        service.deleteFile(url);

        assertThat(saved).doesNotExist();
    }

    @Test
    @Story("Удаление файла")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("deleteFile: null / неизвестный URL → no-op")
    void deleteFile_nullOrInvalid_noOp() {
        assertThatCode(() -> service.deleteFile(null)).doesNotThrowAnyException();
        assertThatCode(() -> service.deleteFile("/other/path")).doesNotThrowAnyException();
    }

    @Test
    @Story("Удаление файла")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("deleteFile: несуществующий файл → no-op")
    void deleteFile_nonExistent_noOp() {
        assertThatCode(() -> service.deleteFile("/uploads/units/missing.jpg"))
                .doesNotThrowAnyException();
    }

    @Test
    @Story("Удаление файла")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("deleteFile: path traversal — файл вне uploads/ не удаляется")
    void deleteFile_pathTraversal_doesNotDeleteOutsideUploads() throws IOException {
        // sentinel-файл в target/ (сосед uploads/ — выход через ../)
        Path sentinel = Paths.get("target", "traversal-sentinel.txt").toAbsolutePath().normalize();
        Files.createDirectories(sentinel.getParent());
        Files.writeString(sentinel, "sentinel");

        try {
            // uploads/../target/traversal-sentinel.txt → backend/target/traversal-sentinel.txt
            service.deleteFile("/uploads/../target/traversal-sentinel.txt");

            assertThat(sentinel).as("файл вне uploads/ не должен быть удалён").exists();
        } finally {
            Files.deleteIfExists(sentinel);
        }
    }

    @Test
    @Story("Удаление файла")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("deleteFile: /uploads/ (пустой путь) — не удаляет директорию uploads/")
    void deleteFile_emptyRelativePath_doesNotDeleteUploadsDir() {
        Path uploadsDir = Paths.get("uploads").toAbsolutePath().normalize();
        assertThat(uploadsDir).exists();

        service.deleteFile("/uploads/");

        assertThat(uploadsDir).exists();
    }

    @Test
    @Story("Удаление файла")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("deleteFile: путь к директории — не удаляет директорию")
    void deleteFile_directory_doesNotDelete() throws IOException {
        Path dir = Paths.get("uploads", "units").toAbsolutePath().normalize();
        Files.createDirectories(dir);
        assertThat(dir).exists();

        service.deleteFile("/uploads/units");

        assertThat(dir).exists();
    }

    /** Возвращает путь к созданному файлу и запоминает его для очистки в {@link #tearDown()}. */
    private Path trackPath(String url) {
        Path path = Paths.get("uploads").resolve(url.replaceFirst("^/uploads/", ""));
        createdFiles.add(path);
        return path;
    }
}
