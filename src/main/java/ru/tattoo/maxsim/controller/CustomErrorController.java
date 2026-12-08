package ru.tattoo.maxsim.controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.Map;

/**
 * Custom fallback for errors raised outside @ControllerAdvice:
 * Spring Security/FilterChain errors and container-level 404/500 dispatches.
 */
@Controller
public class CustomErrorController implements ErrorController {

    @RequestMapping("/error")
    public String handleError(HttpServletRequest request, HttpServletResponse response, Model model) {
        int statusCode = resolveStatus(request);
        HttpStatus status = HttpStatus.resolve(statusCode);
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        response.setStatus(status.value());

        model.addAttribute("statusCode", status.value());
        model.addAttribute("errorTitle", titleFor(status));
        model.addAttribute("errorMessage", messageFor(status));
        model.addAttribute("errorCode", codeFor(status));
        model.addAttribute("fieldErrors", Map.of());

        if ("XMLHttpRequest".equalsIgnoreCase(request.getHeader("X-Requested-With"))) {
            return "fragments/modals/error :: error-body";
        }
        return pageFor(status);
    }

    private int resolveStatus(HttpServletRequest request) {
        Object code = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        if (code instanceof Integer value) {
            return value;
        }
        if (code != null) {
            try {
                return Integer.parseInt(code.toString());
            } catch (NumberFormatException ignored) {
                // fall through to 500
            }
        }
        return HttpStatus.INTERNAL_SERVER_ERROR.value();
    }

    private String pageFor(HttpStatus status) {
        return switch (status.value()) {
            case 403 -> "error-403";
            case 404 -> "error-404";
            case 405 -> "error-405";
            case 409 -> "error-409";
            default -> status.is4xxClientError() ? "error-400" : "error";
        };
    }

    private String titleFor(HttpStatus status) {
        return switch (status.value()) {
            case 403 -> "Доступ запрещён";
            case 404 -> "Страница не найдена";
            case 405 -> "Метод не поддерживается";
            case 409 -> "Конфликт данных";
            case 500 -> "Ошибка сервера";
            default -> status.is4xxClientError() ? "Неверный запрос" : "Ошибка сервера";
        };
    }

    private String messageFor(HttpStatus status) {
        return switch (status.value()) {
            case 403 -> "У вас нет прав для просмотра этой страницы.";
            case 404 -> "Запрашиваемая страница не найдена.";
            case 405 -> "Этот адрес не поддерживает такой способ запроса.";
            case 409 -> "Данные уже изменились. Обновите страницу и повторите действие.";
            case 500 -> "Произошла непредвиденная ошибка. Попробуйте позже.";
            default -> status.is4xxClientError()
                    ? "Сервер не смог обработать запрос."
                    : "Произошла непредвиденная ошибка. Попробуйте позже.";
        };
    }

    private String codeFor(HttpStatus status) {
        return switch (status.value()) {
            case 403 -> "ACCESS_DENIED";
            case 404 -> "NOT_FOUND";
            case 405 -> "METHOD_NOT_ALLOWED";
            case 409 -> "CONFLICT";
            case 500 -> "INTERNAL_ERROR";
            default -> status.is4xxClientError() ? "BAD_REQUEST" : "INTERNAL_ERROR";
        };
    }
}
