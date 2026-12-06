package ru.tattoo.maxsim.controller.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;
import ru.tattoo.maxsim.exceptions.GlobalExceptionHandler;
import ru.tattoo.maxsim.model.EmailDetails;
import ru.tattoo.maxsim.service.ContactRateLimitService;
import ru.tattoo.maxsim.service.interf.ContactInfoService;
import ru.tattoo.maxsim.service.interf.EmailService;
import ru.tattoo.maxsim.service.interf.ImagesQueryService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

class ContactControllerTest {

    private EmailService emailService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        emailService = mock(EmailService.class);
        ContactController controller = new ContactController(
                emailService, mock(ContactInfoService.class), new ContactRateLimitService(),
                mock(ImagesQueryService.class));
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setViewResolvers(new InternalResourceViewResolver("/WEB-INF/views/", ".html"))
                .build();
    }

    @Test
    void successReturnsContactFormFragment() throws Exception {
        when(emailService.sendSimpleMail(any(EmailDetails.class))).thenReturn(true);

        mockMvc.perform(post("/contact/send-mail")
                        .param("name", "Alice")
                        .param("subject", "+79990000000")
                        .param("msgBody", "Hello"))
                .andExpect(status().isOk())
                .andExpect(view().name("fragments/contact/contact-form :: contact-form-form"));
    }

    @Test
    void honeypotReturnsSuccessWithoutCallingEmailService() throws Exception {
        ContactController controller = new ContactController(
                emailService, mock(ContactInfoService.class), new ContactRateLimitService(),
                mock(ImagesQueryService.class));
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setViewResolvers(new InternalResourceViewResolver("/WEB-INF/views/", ".html"))
                .build();

        mockMvc.perform(post("/contact/send-mail")
                        .param("name", "Alice")
                        .param("subject", "+79990000000")
                        .param("msgBody", "Hello")
                        .param("website-url", "spam"))
                .andExpect(status().isOk())
                .andExpect(view().name("fragments/contact/contact-form :: contact-form-form"));

        verify(emailService, never()).sendSimpleMail(any(EmailDetails.class));
    }

    @Test
    void failureReturnsErrorFragmentWithBadRequest() throws Exception {
        when(emailService.sendSimpleMail(any(EmailDetails.class))).thenReturn(false);

        mockMvc.perform(post("/contact/send-mail")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .param("name", "Alice")
                        .param("subject", "+79990000000")
                        .param("msgBody", "Hello"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("fragments/modals/error :: error-body"));
    }
}
