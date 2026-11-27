package br.com.entregaja.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);
    public record ErrorView(String message) {}

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorView> status(ResponseStatusException e) {
        String message = e.getReason() != null ? e.getReason() : "Não foi possível concluir a solicitação.";
        return ResponseEntity.status(e.getStatusCode()).body(new ErrorView(message));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorView> validation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
            .findFirst()
            .map(error -> error.getDefaultMessage())
            .orElse("Dados inválidos.");
        return ResponseEntity.badRequest().body(new ErrorView(message));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorView> conflict(DataIntegrityViolationException e) {
        Throwable root = e.getMostSpecificCause();
        log.error("Conflito de integridade ao processar requisição: {}", root.getMessage(), root);
        String detail = root.getMessage() == null ? "" : root.getMessage().toLowerCase();
        String message = detail.contains("email")
                ? "Este e-mail já está cadastrado."
                : detail.contains("idempotency")
                    ? "Esta solicitação de pagamento já foi registrada."
                    : detail.contains("stock") || detail.contains("available")
                        ? "Produto sem estoque suficiente."
                        : "Não foi possível concluir a solicitação. Verifique os dados enviados.";
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorView(message));
    }
}
