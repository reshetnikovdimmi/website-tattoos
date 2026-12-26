package ru.tattoo.maxsim.controller.client;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.tattoo.maxsim.model.DTO.ChatMessageDto;
import ru.tattoo.maxsim.service.interf.ChatService;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@Controller
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/lk/chat")
    public String fragment(Model model, Principal principal) {
        String login = principal.getName();
        // Считаем непрочитанные до messagesForUser: чтение ленты помечает ответы админа прочитанными.
        long unread = chatService.unreadForUser(login);
        List<ChatMessageDto> messages = chatService.messagesForUser(login, 0);
        model.addAttribute("chatMessages", messages);
        model.addAttribute("unread", unread);
        return "fragment-lk::chat-fragment";
    }

    @PostMapping("/lk/chat/messages")
    public String send(@RequestParam String body, Principal principal, RedirectAttributes redirect) {
        String text = body == null ? "" : body.trim();
        chatService.sendUserMessage(principal.getName(), text);
        return "redirect:/lk?tab=chat";
    }

    @GetMapping("/lk/chat/messages")
    @ResponseBody
    public List<ChatMessageDto> messages(@RequestParam(defaultValue = "0") long afterId, Principal principal) {
        return chatService.messagesForUser(principal.getName(), afterId);
    }

    @GetMapping("/lk/chat/unread")
    @ResponseBody
    public Map<String, Long> unread(Principal principal) {
        return Map.of("unread", chatService.unreadForUser(principal.getName()));
    }

    /** Старая ссылка /chat ведёт в личный кабинет, где чат открыт как фрагмент. */
    @GetMapping("/chat")
    public String legacyRedirect() {
        return "redirect:/lk?tab=chat";
    }
}
