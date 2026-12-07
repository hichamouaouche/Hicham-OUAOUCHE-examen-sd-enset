package ma.enset.exam.chatbot.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.enset.exam.chatbot.service.ChatService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Tag(name = "Assistant conversationnel")
public class ChatController {

    public record ChatRequest(String conversationId, String message) {
    }

    private final ChatService chatService;

    @PostMapping
    @Operation(summary = "Poser une question à l'assistant (le LLM appelle les outils MCP en lecture)")
    public ResponseEntity<?> chat(@RequestBody ChatRequest request) {
        if (request.message() == null || request.message().isBlank()) {
            return error(HttpStatus.BAD_REQUEST, "Le message est vide.");
        }
        try {
            return ResponseEntity.ok(chatService.chat(request.conversationId(), request.message()));
        } catch (Exception e) {
            Throwable root = e;
            while (root.getCause() != null) root = root.getCause();
            return error(HttpStatus.BAD_GATEWAY, "Assistant indisponible : " + root.getMessage());
        }
    }

    private ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("timestamp", Instant.now().toString());
        m.put("status", status.value());
        m.put("message", message);
        return ResponseEntity.status(status).body(m);
    }
}
