package com.storage.rental.exception;

/**
 * Ресурс не найден. Мапится в HTTP 404.
 *
 * <p>Используется в сервисах, когда сущность не найдена по id/ключу. В {@code
 * GlobalRestExceptionHandler} → 404 JSON; в {@code AdminExceptionHandler} → редирект с
 * flash-ошибкой.
 */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
