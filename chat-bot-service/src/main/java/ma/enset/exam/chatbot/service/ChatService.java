package ma.enset.exam.chatbot.service;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ChatService {

    public record ChatResult(String conversationId, String reply, List<ToolTrace.Call> toolCalls) {
    }

    private final ChatClient chatClient;

    public ChatResult chat(String conversationId, String message) {
        String cid = conversationId == null || conversationId.isBlank() ? UUID.randomUUID().toString() : conversationId;
        ToolTrace.drain();
        String reply = chatClient.prompt()
                .user(message)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, cid))
                .call()
                .content();
        return new ChatResult(cid, reply, ToolTrace.drain());
    }
}
