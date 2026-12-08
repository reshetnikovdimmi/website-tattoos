package ru.tattoo.maxsim.exceptions;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void ajaxNotFoundReturnsModalFragment() throws Exception {
        mockMvc.perform(get("/test/not-found")
                        .header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("fragments/modals/error :: error-body"))
                .andExpect(model().attribute("errorCode", "RESOURCE_NOT_FOUND"))
                .andExpect(model().attribute("errorMessage", "Изображение не найдено"));
    }

    @Test
    void regularNotFoundReturnsFullPage() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error-404"));
    }

    @Test
    void validationAjaxReturnsFieldErrors() throws Exception {
        mockMvc.perform(get("/test/validation")
                        .header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("fragments/modals/error :: error-body"))
                .andExpect(model().attribute("errorCode", "VALIDATION_FAILED"))
                .andExpect(model().attribute("fieldErrors", Map.of("name", "Имя обязательно")));
    }

    @Test
    void ajaxGenericErrorDoesNotReturnFullPage() throws Exception {
        mockMvc.perform(get("/test/generic")
                        .header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isInternalServerError())
                .andExpect(view().name("fragments/modals/error :: error-body"))
                .andExpect(model().attribute("errorCode", "INTERNAL_ERROR"));
    }

    @Test
    void normalAccessDeniedReturnsForbiddenPage() throws Exception {
        mockMvc.perform(get("/test/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error-403"))
                .andExpect(model().attribute("errorCode", "ACCESS_DENIED"));
    }

    @Test
    void integrityViolationReturnsConflict() throws Exception {
        mockMvc.perform(get("/test/conflict")
                        .header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isConflict())
                .andExpect(model().attribute("errorCode", "DATA_INTEGRITY_VIOLATION"));
    }

    @Controller
    static class TestController {

        @GetMapping("/test/not-found")
        String notFound() {
            throw new ResourceNotFoundException("Изображение не найдено");
        }

        @GetMapping("/test/validation")
        String validation() {
            throw new ValidationException("Проверьте поля", Map.of("name", "Имя обязательно"));
        }

        @GetMapping("/test/generic")
        String generic() {
            throw new IllegalStateException("boom");
        }

        @GetMapping("/test/forbidden")
        String forbidden() {
            throw new AccessDeniedException("forbidden");
        }

        @GetMapping("/test/conflict")
        String conflict() {
            throw new DataIntegrityViolationException("duplicate");
        }
    }
}
