package ru.tattoo.maxsim.controller.admin;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import ru.tattoo.maxsim.config.SecurityConfig;
import ru.tattoo.maxsim.config.StorageProperties;
import ru.tattoo.maxsim.model.ChatConversationStatus;
import ru.tattoo.maxsim.model.ChatSenderRole;
import ru.tattoo.maxsim.model.DTO.ChatConversationSummary;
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

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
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

@WebMvcTest(ChatAdminController.class)
@EnableConfigurationProperties(StorageProperties.class)
@Import(SecurityConfig.class)
class ChatAdminControllerTest {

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
        mockMvc.perform(get("/admin/chat"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void userCannotOpenAdminChat() throws Exception {
        mockMvc.perform(get("/admin/chat").with(regularUser()))
                .andExpect(status().isForbidden());
        verify(chatService, never()).listConversations();
    }

    @Test
    void adminSeesConversationList() throws Exception {
        ChatConversationSummary summary = summary(5L, "client", "client@example.com",
                "Здравствуйте", 2L, ChatConversationStatus.OPEN);
        when(chatService.listConversations()).thenReturn(List.of(summary));

        mockMvc.perform(get("/admin/chat").with(admin()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-chat"))
                .andExpect(model().attribute("conversations", List.of(summary)))
                .andExpect(content().string(containsString("client@example.com")))
                .andExpect(content().string(containsString("Здравствуйте")));

        verify(chatService).listConversations();
        verify(chatService, never()).sendAdminMessage(anyLong(), anyString(), anyString());
    }

    @Test
    void adminOpensThreadWithMessagesAndMarksThemReadBeforeListing() throws Exception {
        ChatConversationSummary summary = summary(5L, "client", "client@example.com",
                "Здравствуйте", 1L, ChatConversationStatus.OPEN);
        ChatMessageDto message = new ChatMessageDto(
                7L, "Здравствуйте", ChatSenderRole.USER, LocalDateTime.of(2026, 12, 24, 12, 0));
        when(chatService.conversationForAdmin(5L)).thenReturn(Optional.of(summary));
        when(chatService.messagesForAdmin(5L, 0L)).thenReturn(List.of(message));
        when(chatService.listConversations()).thenReturn(List.of(summary));

        mockMvc.perform(get("/admin/chat/5").with(admin()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-chat"))
                .andExpect(model().attribute("activeConversation", summary))
                .andExpect(model().attribute("conversations", List.of(summary)))
                .andExpect(model().attribute("adminMessages", List.of(message)))
                .andExpect(content().string(containsString("data-thread=\"admin\"")))
                .andExpect(content().string(containsString("data-conversation-id=\"5\"")))
                .andExpect(content().string(containsString("action=\"/admin/chat/5/messages\"")))
                .andExpect(content().string(containsString("Здравствуйте")));

        InOrder order = inOrder(chatService);
        order.verify(chatService).conversationForAdmin(5L);
        order.verify(chatService).messagesForAdmin(5L, 0L);
        order.verify(chatService).listConversations();
        verify(chatService, never()).sendAdminMessage(anyLong(), anyString(), anyString());
    }

    @Test
    void missingConversationReturnsNotFound() throws Exception {
        when(chatService.conversationForAdmin(404L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/admin/chat/404").with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error-404"));

        verify(chatService, never()).messagesForAdmin(eq(404L), anyLong());
        verify(chatService, never()).listConversations();
    }

    @Test
    void adminReplyRedirectsToThread() throws Exception {
        mockMvc.perform(post("/admin/chat/5/messages")
                        .with(admin())
                        .with(csrf())
                        .param("body", "Здравствуйте"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/chat/5"));

        verify(chatService).sendAdminMessage(5L, "admin", "Здравствуйте");
    }

    @Test
    void replyWithoutCsrfIsForbidden() throws Exception {
        mockMvc.perform(post("/admin/chat/5/messages")
                        .with(admin())
                        .param("body", "Здравствуйте"))
                .andExpect(status().isForbidden());

        verify(chatService, never()).sendAdminMessage(anyLong(), anyString(), anyString());
    }

    @Test
    void closeRedirectsToThreadAndCallsService() throws Exception {
        mockMvc.perform(post("/admin/chat/5/close")
                        .with(admin())
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/chat/5"));

        verify(chatService).closeConversation(5L);
    }

    @Test
    void reopenRedirectsToThreadAndCallsService() throws Exception {
        mockMvc.perform(post("/admin/chat/5/reopen")
                        .with(admin())
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/chat/5"));

        verify(chatService).reopenConversation(5L);
    }

    @Test
    void messagesEndpointReturnsJson() throws Exception {
        ChatMessageDto answer = new ChatMessageDto(
                4L, "Ответ", ChatSenderRole.ADMIN, LocalDateTime.of(2026, 12, 24, 12, 5));
        when(chatService.messagesForAdmin(5L, 3L)).thenReturn(List.of(answer));

        mockMvc.perform(get("/admin/chat/5/messages")
                        .param("afterId", "3")
                        .with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].id").value(4))
                .andExpect(jsonPath("$[0].body").value("Ответ"))
                .andExpect(jsonPath("$[0].senderRole").value("ADMIN"));

        verify(chatService).messagesForAdmin(5L, 3L);
    }

    @Test
    void messagesEndpointDefaultsToZeroAfterId() throws Exception {
        when(chatService.messagesForAdmin(5L, 0L)).thenReturn(List.of());

        mockMvc.perform(get("/admin/chat/5/messages").with(admin()))
                .andExpect(status().isOk());

        verify(chatService).messagesForAdmin(5L, 0L);
    }

    private static RequestPostProcessor admin() {
        return user("admin").authorities(new SimpleGrantedAuthority("ADMIN"));
    }

    private static RequestPostProcessor regularUser() {
        return user("client").authorities(new SimpleGrantedAuthority("USER"));
    }

    private static ChatConversationSummary summary(long id, String login, String email,
                                                   String lastMessage, long unread,
                                                   ChatConversationStatus status) {
        return new ChatConversationSummary(id, login, email, lastMessage,
                LocalDateTime.of(2026, 12, 24, 12, 0), unread, status);
    }
}
