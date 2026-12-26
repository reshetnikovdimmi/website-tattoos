package ru.tattoo.maxsim.controller.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.tattoo.maxsim.config.SecurityConfig;
import ru.tattoo.maxsim.config.StorageProperties;
import ru.tattoo.maxsim.model.ChatSenderRole;
import ru.tattoo.maxsim.model.DTO.ChatMessageDto;
import ru.tattoo.maxsim.model.DTO.SiteChrome;
import ru.tattoo.maxsim.service.RateLimitService;
import ru.tattoo.maxsim.service.SiteChromeService;
import ru.tattoo.maxsim.service.interf.ChatService;
import ru.tattoo.maxsim.service.interf.ClassesSectionService;
import ru.tattoo.maxsim.service.interf.SiteVerificationService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(ChatController.class)
@EnableConfigurationProperties(StorageProperties.class)
@Import(SecurityConfig.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChatService chatService;

    @MockitoBean
    private SiteChromeService siteChromeService;

    @MockitoBean
    private SiteVerificationService siteVerificationService;

    @MockitoBean
    private ClassesSectionService classesSectionService;

    @MockitoBean
    private RateLimitService rateLimitService;

    @BeforeEach
    void setUp() {
        when(siteChromeService.load()).thenReturn(new SiteChrome(null, List.of()));
        when(siteVerificationService.getActiveMetaTag(any())).thenReturn(Optional.empty());
        when(classesSectionService.findAll()).thenReturn(List.of());
    }

    @Test
    void unauthenticatedUserIsRedirectedToLogin() throws Exception {
        mockMvc.perform(get("/lk/chat"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void authenticatedUserSeesOwnMessages() throws Exception {
        ChatMessageDto message = new ChatMessageDto(
                1L, "Привет", ChatSenderRole.USER, LocalDateTime.of(2026, 12, 24, 12, 0));
        when(chatService.unreadForUser("client")).thenReturn(1L);
        when(chatService.messagesForUser("client", 0)).thenReturn(List.of(message));

        mockMvc.perform(get("/lk/chat")
                        .with(user("client").authorities(new SimpleGrantedAuthority("USER"))))
                .andExpect(status().isOk())
                .andExpect(view().name("fragment-lk::chat-fragment"))
                .andExpect(model().attribute("unread", 1L))
                .andExpect(model().attribute("chatMessages", List.of(message)));

        verify(chatService).messagesForUser("client", 0);
        verify(chatService).unreadForUser("client");
    }

    @Test
    void postTrimsMessageAndRedirects() throws Exception {
        mockMvc.perform(post("/lk/chat/messages")
                        .with(user("client").authorities(new SimpleGrantedAuthority("USER")))
                        .with(csrf())
                        .param("body", "  Привет  "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/lk?tab=chat"));

        verify(chatService).sendUserMessage(eq("client"), eq("Привет"));
    }

    @Test
    void legacyChatPageRedirectsToCabinetChatTab() throws Exception {
        mockMvc.perform(get("/chat")
                        .with(user("client").authorities(new SimpleGrantedAuthority("USER"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/lk?tab=chat"));
    }

    @Test
    void messagesEndpointReturnsJson() throws Exception {
        ChatMessageDto answer = new ChatMessageDto(
                4L, "Ответ", ChatSenderRole.ADMIN, LocalDateTime.of(2026, 12, 24, 12, 5));
        when(chatService.messagesForUser("client", 3)).thenReturn(List.of(answer));

        mockMvc.perform(get("/lk/chat/messages")
                        .param("afterId", "3")
                        .with(user("client").authorities(new SimpleGrantedAuthority("USER"))))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$[0].id").value(4))
                .andExpect(jsonPath("$[0].body").value("Ответ"))
                .andExpect(jsonPath("$[0].senderRole").value("ADMIN"));

        verify(chatService).messagesForUser("client", 3);
    }

    @Test
    void unreadEndpointReturnsJson() throws Exception {
        when(chatService.unreadForUser("client")).thenReturn(2L);

        mockMvc.perform(get("/lk/chat/unread")
                        .with(user("client").authorities(new SimpleGrantedAuthority("USER"))))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.unread").value(2));

        verify(chatService).unreadForUser("client");
    }
}
