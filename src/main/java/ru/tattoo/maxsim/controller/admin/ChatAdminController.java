package ru.tattoo.maxsim.controller.admin;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import ru.tattoo.maxsim.model.DTO.ChatConversationSummary;
import ru.tattoo.maxsim.model.DTO.ChatMessageDto;
import ru.tattoo.maxsim.service.interf.ChatService;

import java.security.Principal;
import java.util.List;

@Controller
@RequestMapping("/admin/chat")
public class ChatAdminController {

    private final ChatService chatService;

    public ChatAdminController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping({"", "/"})
    public String list(Model model) {
        model.addAttribute("conversations", chatService.listConversations());
        return "admin-chat";
    }

    @GetMapping("/{conversationId}")
    public String thread(@PathVariable long conversationId, Model model) {
        ChatConversationSummary activeConversation = chatService.conversationForAdmin(conversationId)
                .orElseThrow(() -> new EntityNotFoundException("Диалог не найден: " + conversationId));
        model.addAttribute("adminMessages", chatService.messagesForAdmin(conversationId, 0));
        model.addAttribute("conversations", chatService.listConversations());
        model.addAttribute("activeConversation", activeConversation);
        return "admin-chat";
    }

    @PostMapping("/{conversationId}/messages")
    public String reply(@PathVariable long conversationId,
                        @RequestParam String body,
                        Principal principal) {
        chatService.sendAdminMessage(conversationId, principal.getName(), body);
        return "redirect:/admin/chat/" + conversationId;
    }

    @GetMapping("/{conversationId}/messages")
    @ResponseBody
    public List<ChatMessageDto> messages(@PathVariable long conversationId,
                                         @RequestParam(defaultValue = "0") long afterId) {
        return chatService.messagesForAdmin(conversationId, afterId);
    }

    @PostMapping("/{conversationId}/close")
    public String close(@PathVariable long conversationId) {
        chatService.closeConversation(conversationId);
        return "redirect:/admin/chat/" + conversationId;
    }

    @PostMapping("/{conversationId}/reopen")
    public String reopen(@PathVariable long conversationId) {
        chatService.reopenConversation(conversationId);
        return "redirect:/admin/chat/" + conversationId;
    }
}
