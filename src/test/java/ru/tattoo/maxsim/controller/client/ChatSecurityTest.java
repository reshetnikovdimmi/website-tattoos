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
import ru.tattoo.maxsim.controller.admin.ChatAdminController;
import ru.tattoo.maxsim.model.DTO.SiteChrome;
import ru.tattoo.maxsim.service.RateLimitService;
import ru.tattoo.maxsim.service.SiteChromeService;
import ru.tattoo.maxsim.service.interf.ChatService;
import ru.tattoo.maxsim.service.interf.ClassesSectionService;
import ru.tattoo.maxsim.service.interf.SiteVerificationService;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest({ChatController.class, ChatAdminController.class})
@EnableConfigurationProperties(StorageProperties.class)
@Import(SecurityConfig.class)
class ChatSecurityTest {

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
    void anonymousCannotOpenChat() throws Exception {
        mockMvc.perform(get("/lk/chat"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        verify(chatService, never()).messagesForUser(anyString(), anyLong());
        verify(chatService, never()).unreadForUser(anyString());
    }

    @Test
    void anonymousCannotOpenChatEndpoints() throws Exception {
        mockMvc.perform(get("/lk/chat/messages"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mockMvc.perform(get("/lk/chat/unread"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void userCannotOpenAdminChat() throws Exception {
        mockMvc.perform(get("/admin/chat")
                        .with(user("client").authorities(new SimpleGrantedAuthority("USER"))))
                .andExpect(status().isForbidden());

        verify(chatService, never()).listConversations();
    }

    @Test
    void userCanOpenChat() throws Exception {
        mockMvc.perform(get("/lk/chat")
                        .with(user("client").authorities(new SimpleGrantedAuthority("USER"))))
                .andExpect(status().isOk())
                .andExpect(view().name("fragment-lk::chat-fragment"));

        verify(chatService).unreadForUser("client");
        verify(chatService).messagesForUser("client", 0L);
    }

    @Test
    void adminCanOpenAdminChat() throws Exception {
        mockMvc.perform(get("/admin/chat")
                        .with(user("admin").authorities(new SimpleGrantedAuthority("ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-chat"));

        verify(chatService).listConversations();
    }
}
