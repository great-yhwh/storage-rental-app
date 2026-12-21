package com.storage.rental.exception;

/**
 * Ошибка аутентификации — например, «неверные учётные данные». Мапится в HTTP 401.
 *
 * <p>Сообщение должно быть <b>единым</b> для «не найден» и «неверный пароль» — анти-enumeration
 * (см. {@code docs/review.md} #16).
 */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
