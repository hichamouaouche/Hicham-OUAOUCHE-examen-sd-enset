package ma.enset.exam.chatbot.service;

import java.util.ArrayList;
import java.util.List;

/** Mémorise, pour la requête en cours, les outils MCP appelés par le LLM (affichés dans l'interface). */
public final class ToolTrace {
    public record Call(String tool, String arguments) {
    }

    private static final ThreadLocal<List<Call>> CURRENT = ThreadLocal.withInitial(ArrayList::new);

    private ToolTrace() {
    }

    public static void record(String tool, String arguments) {
        CURRENT.get().add(new Call(tool, arguments));
    }

    public static List<Call> drain() {
        List<Call> copy = new ArrayList<>(CURRENT.get());
        CURRENT.remove();
        return copy;
    }
}
