package ru.tattoo.maxsim.exceptions;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import ru.tattoo.maxsim.exceptions.mail.MailException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Единая точка обработки ошибок.
 *
 * <p>Для AJAX-запросов возвращает HTML-фрагмент модального окна,
 * для обычных — полноценную страницу ошибки. HTTP-статус сохраняется,
 * поэтому jQuery/forms.js могут отличить успех от ошибки.
 */
@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    private static final String AJAX_ERROR_VIEW = "fragments/modals/error :: error-body";

    @ExceptionHandler(ApplicationException.class)
    public ModelAndView handleApplication(ApplicationException ex, HttpServletRequest request) {
        return render(ex.getStatus(), ex.getCode(), ex.getMessage(), ex.getDetails(), request, ex);
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ModelAndView handleEntityNotFound(EntityNotFoundException ex, HttpServletRequest request) {
        return render(HttpStatus.NOT_FOUND, "ENTITY_NOT_FOUND", ex.getMessage(), Map.of(), request, ex);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ModelAndView handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                     HttpServletRequest request) {
        return render(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
                "Проверьте заполнение полей", fieldErrors(ex.getBindingResult()), request, ex);
    }

    @ExceptionHandler(BindException.class)
    public ModelAndView handleBindException(BindException ex, HttpServletRequest request) {
        return render(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
                "Проверьте заполнение полей", fieldErrors(ex.getBindingResult()), request, ex);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ModelAndView handleConstraintViolation(ConstraintViolationException ex,
                                                   HttpServletRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(violation ->
                fields.put(violation.getPropertyPath().toString(), violation.getMessage()));
        return render(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
                "Проверьте заполнение полей", fields, request, ex);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ModelAndView handleIllegalArgument(IllegalArgumentException ex,
                                               HttpServletRequest request) {
        return render(HttpStatus.BAD_REQUEST, "INVALID_ARGUMENT",
                ex.getMessage() == null ? "Некорректные данные" : ex.getMessage(),
                Map.of(), request, ex);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ModelAndView handleMissingParameter(MissingServletRequestParameterException ex,
                                                HttpServletRequest request) {
        return render(HttpStatus.BAD_REQUEST, "MISSING_PARAMETER",
                "Не передан обязательный параметр: " + ex.getParameterName(),
                Map.of(), request, ex);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ModelAndView handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                           HttpServletRequest request) {
        return render(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER",
                "Неверный формат параметра: " + ex.getName(), Map.of(), request, ex);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ModelAndView handleUnreadableBody(HttpMessageNotReadableException ex,
                                              HttpServletRequest request) {
        return render(HttpStatus.BAD_REQUEST, "INVALID_BODY",
                "Некорректное тело запроса", Map.of(), request, ex);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ModelAndView handleMaxUploadSize(MaxUploadSizeExceededException ex,
                                             HttpServletRequest request) {
        return render(HttpStatus.BAD_REQUEST, "FILE_TOO_LARGE",
                "Файл слишком большой. Максимальный размер 5MB.", Map.of(), request, ex);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ModelAndView handleDataIntegrity(DataIntegrityViolationException ex,
                                             HttpServletRequest request) {
        return render(HttpStatus.CONFLICT, "DATA_INTEGRITY_VIOLATION",
                "Не удалось сохранить данные: запись уже существует или нарушены ограничения",
                Map.of(), request, ex);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ModelAndView handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return render(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
                "Недостаточно прав для выполнения операции", Map.of(), request, ex);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ModelAndView handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
                                                  HttpServletRequest request) {
        return render(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED",
                "Неверный метод запроса для этого ресурса", Map.of(), request, ex);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ModelAndView handleMediaType(HttpMediaTypeNotSupportedException ex,
                                         HttpServletRequest request) {
        return render(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE",
                "Неподдерживаемый формат запроса", Map.of(), request, ex);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ModelAndView handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
        return render(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND",
                "Запрашиваемый ресурс не найден", Map.of(), request, ex);
    }

    @ExceptionHandler(MailException.class)
    public ModelAndView handleMail(MailException ex, HttpServletRequest request) {
        return render(HttpStatus.BAD_REQUEST, "MAIL_ERROR",
                ex.getMessage(), Map.of(), request, ex);
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView handleAll(Exception ex, HttpServletRequest request) {
        return render(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Произошла ошибка. Пожалуйста, попробуйте позже.", Map.of(), request, ex);
    }

    private ModelAndView render(HttpStatus status, String code, String message,
                                Map<String, String> details, HttpServletRequest request,
                                Exception ex) {
        if (status.is5xxServerError()) {
            log.error("{} {} -> {} {}: {}", request.getMethod(), request.getRequestURI(),
                    status.value(), code, ex.getMessage(), ex);
        } else {
            log.warn("{} {} -> {} {}: {}", request.getMethod(), request.getRequestURI(),
                    status.value(), code, ex.getMessage());
        }

        ModelAndView mav = new ModelAndView(isAjax(request) ? AJAX_ERROR_VIEW : pageFor(status));
        mav.setStatus(status);
        mav.addObject("errorTitle", isAjax(request) ? titleFor(status) : titleFor(status));
        mav.addObject("errorMessage", message);
        mav.addObject("errorCode", code);
        mav.addObject("fieldErrors", details == null ? Map.of() : details);
        return mav;
    }

    private boolean isAjax(HttpServletRequest request) {
        String requestedWith = request.getHeader("X-Requested-With");
        return "XMLHttpRequest".equalsIgnoreCase(requestedWith);
    }

    private String pageFor(HttpStatus status) {
        if (status == HttpStatus.NOT_FOUND) {
            return "error-404";
        }
        if (status == HttpStatus.FORBIDDEN) {
            return "error-403";
        }
        if (status == HttpStatus.METHOD_NOT_ALLOWED) {
            return "error-405";
        }
        if (status == HttpStatus.CONFLICT) {
            return "error-409";
        }
        if (status.is4xxClientError()) {
            return "error-400";
        }
        return "error";
    }

    private String titleFor(HttpStatus status) {
        if (status == HttpStatus.NOT_FOUND) {
            return "Не найдено";
        }
        if (status == HttpStatus.FORBIDDEN) {
            return "Доступ запрещён";
        }
        if (status == HttpStatus.CONFLICT) {
            return "Конфликт данных";
        }
        if (status.is4xxClientError()) {
            return "Проверьте данные";
        }
        return "Ошибка сервера";
    }

    private Map<String, String> fieldErrors(org.springframework.validation.BindingResult result) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError error : result.getFieldErrors()) {
            fields.put(error.getField(), error.getDefaultMessage());
        }
        return fields;
    }
}
