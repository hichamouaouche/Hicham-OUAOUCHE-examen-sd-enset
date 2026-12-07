package ma.enset.exam.transfer.web;

import ma.enset.exam.transfer.domain.BusinessRuleException;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.CompletionException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({CommandExecutionException.class, CompletionException.class})
    public ResponseEntity<Map<String, Object>> business(Exception ex) {
        Throwable t = ex instanceof CompletionException && ex.getCause() != null ? ex.getCause() : ex;
        if (t instanceof AggregateNotFoundException) {
            return body(HttpStatus.NOT_FOUND, "Virement introuvable.", null);
        }
        if (t instanceof CommandExecutionException cee) {
            String code = cee.getDetails().map(Object::toString).orElse(BusinessRuleException.RULE_VIOLATION);
            HttpStatus status = BusinessRuleException.INVALID_TRANSITION.equals(code) ? HttpStatus.CONFLICT : HttpStatus.UNPROCESSABLE_ENTITY;
            return body(status, t.getMessage(), code);
        }
        return body(HttpStatus.INTERNAL_SERVER_ERROR, t.getMessage(), null);
    }

    @ExceptionHandler(AggregateNotFoundException.class)
    public ResponseEntity<Map<String, Object>> notFound(AggregateNotFoundException ex) {
        return body(HttpStatus.NOT_FOUND, "Virement introuvable.", null);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> status(ResponseStatusException ex) {
        return body(HttpStatus.valueOf(ex.getStatusCode().value()), ex.getReason(), null);
    }

    private ResponseEntity<Map<String, Object>> body(HttpStatus status, String message, String code) {
        Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("timestamp", Instant.now().toString());
        m.put("status", status.value());
        m.put("error", status.getReasonPhrase());
        if (code != null) m.put("code", code);
        m.put("message", String.valueOf(message));
        return ResponseEntity.status(status).body(m);
    }
}
