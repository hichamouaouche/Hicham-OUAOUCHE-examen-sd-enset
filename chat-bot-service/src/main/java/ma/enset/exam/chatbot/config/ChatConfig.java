package ma.enset.exam.chatbot.config;

import ma.enset.exam.chatbot.service.ToolTrace;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;

@Configuration
public class ChatConfig {

    private static final String SYSTEM_PROMPT = """
            Tu es l'assistant virtuel d'une banque. Tu aides un client à consulter ses bénéficiaires et ses virements.
            Règles :
            - Réponds toujours en français, de façon courte et claire.
            - Pour toute information sur les bénéficiaires ou les virements, appelle les outils MCP fournis : n'invente jamais de données.
            - Les montants sont en dirhams (DH). Les états d'un virement sont PENDING (en attente), EXECUTED (exécuté), REJECTED (rejeté), CANCELED (annulé).
            - Tu es en lecture seule : tu ne peux ni créer, ni modifier, ni annuler un virement ; dans ce cas, invite le client à utiliser l'application.
            - Quand un virement mentionne un beneficiaryId, utilise les outils bénéficiaires pour donner le nom du bénéficiaire.
            """;

    /** Enveloppe chaque outil MCP pour tracer les appels réalisés par le LLM. */
    @Bean
    public ToolCallbackProvider tracedMcpTools(List<ToolCallbackProvider> providers) {
        return () -> providers.stream()
                .flatMap(p -> Arrays.stream(p.getToolCallbacks()))
                .<ToolCallback>map(TracedToolCallback::new)
                .toArray(ToolCallback[]::new);
    }

    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder().maxMessages(12).build();
    }

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder, ChatMemory chatMemory, ToolCallbackProvider tracedMcpTools) {
        return builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultToolCallbacks(tracedMcpTools)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build(), new SimpleLoggerAdvisor())
                .build();
    }

    static class TracedToolCallback implements ToolCallback {
        private final ToolCallback delegate;

        TracedToolCallback(ToolCallback delegate) {
            this.delegate = delegate;
        }

        @Override
        public ToolDefinition getToolDefinition() {
            return delegate.getToolDefinition();
        }

        @Override
        public String call(String toolInput) {
            ToolTrace.record(delegate.getToolDefinition().name(), toolInput);
            return delegate.call(toolInput);
        }

        @Override
        public String call(String toolInput, ToolContext toolContext) {
            ToolTrace.record(delegate.getToolDefinition().name(), toolInput);
            return delegate.call(toolInput, toolContext);
        }
    }
}
