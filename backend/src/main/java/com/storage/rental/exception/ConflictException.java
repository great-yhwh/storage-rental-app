package com.storage.rental.exception;

/**
 * Конфликт состояния — например, «телефон уже занят», «email уже используется», «юнит уже занят».
 * Мапится в HTTP 409.
 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
