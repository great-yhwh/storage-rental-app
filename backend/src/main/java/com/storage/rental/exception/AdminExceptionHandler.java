package com.storage.rental.exception;

import java.util.NoSuchElementException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.storage.rental.controller.AdminController;

/**
 * Обработчик доменных исключений для админки ({@link AdminController}, Thymeleaf).
 *
 * <p>Вместо 500 (Whitelabel) — редирект на список заявок с flash-ошибкой. Пользователь видит
 * осмысленное сообщение, а не «Internal Server Error».
 *
 * <p><b>Ограничение:</b> действует только на {@code AdminController} ({@code assignableTypes}). Для
 * REST — {@link GlobalRestExceptionHandler}.
 *
 * <p>Ловит:
 *
 * <ul>
 *   <li>{@link NotFoundException} — явные «не найдено» (если где-то будем бросать);
 *   <li>{@link NoSuchElementException} — от {@code Optional.orElseThrow()} без параметра (сейчас в
 *       {@code AdminController} — все {@code findById(...).orElseThrow()}).
 * </ul>
 */
@ControllerAdvice(assignableTypes = AdminController.class)
public class AdminExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(AdminExceptionHandler.class);

    @ExceptionHandler({NotFoundException.class, NoSuchElementException.class})
    public String handleNotFound(Exception ex, RedirectAttributes redirectAttributes) {
        log.warn("Admin: not found — {}", ex.getMessage());
        redirectAttributes.addFlashAttribute("error", "Запись не найдена: " + ex.getMessage());
        return "redirect:/admin/requests";
    }
}
