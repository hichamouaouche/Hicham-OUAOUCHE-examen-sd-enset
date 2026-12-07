package ma.enset.exam.chatbot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Assistant conversationnel : LLM + outils MCP des micro-services métier (lecture seule). */
@SpringBootApplication
public class ChatBotServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChatBotServiceApplication.class, args);
    }
}
