package com.storage.rental.exception;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.storage.rental.controller.ClientController;
import com.storage.rental.controller.StorageController;

/**
 * Глобальный обработчик доменных исключений для REST-контроллеров ({@link ClientController}, {@link
 * StorageController}).
 *
 * <p>Возвращает JSON {@code {"error": "<сообщение>"}} с правильным HTTP-статусом. Убирает
 * необходимость в {@code try/catch} в каждом контроллере.
 *
 * <p><b>Ограничение:</b> действует только на REST-контроллеры ({@code assignableTypes}). Для
 * админки — отдельный {@link AdminExceptionHandler} (Thymeleaf, редирект).
 *
 * <p><b>Что не обрабатывается:</b> {@code ResponseStatusException} — Spring сам мапит его в статус
 * (используется в {@code StorageService.getUnitById} / {@code createRentalRequest}). Прочие {@code
 * RuntimeException} — не ловятся, Spring вернёт 500 (это баг, а не бизнес-ошибка).
 */
@RestControllerAdvice(assignableTypes = {ClientController.class, StorageController.class})
public class GlobalRestExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(NotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, String>> handleConflict(ConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<Map<String, String>> handleUnauthorized(UnauthorizedException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", ex.getMessage()));
    }
}
