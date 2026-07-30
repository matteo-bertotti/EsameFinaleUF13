package it.marconi.biblioteca.exceptions;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import it.marconi.biblioteca.domain.APIResponse;

// Centralizza la gestione delle eccezioni: nessun controller deve usare try-catch
// per formattare gli errori HTTP, ed evita la fuga di stack trace verso i client.
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // errori di validazione sui campi in ingresso (@Valid) -> 400 con mappa campo -> messaggio
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<APIResponse<Map<String, String>>> handleValidation(MethodArgumentNotValidException ex) {

        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }

        return ResponseEntity.badRequest().body(APIResponse.fail(errors));
    }

    // eccezioni di stato lanciate volontariamente dal codice (es. risorsa non trovata) -> status coerente
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<APIResponse<String>> handleResponseStatus(ResponseStatusException ex) {

        return ResponseEntity.status(ex.getStatusCode())
            .body(APIResponse.fail(ex.getReason()));
    }

    // qualsiasi altra eccezione non prevista -> 500, senza esporre dettagli interni
    @ExceptionHandler(Exception.class)
    public ResponseEntity<APIResponse<Void>> handleGeneric(Exception ex) {

        log.error("Errore interno non gestito", ex);

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(APIResponse.error("Si è verificato un errore interno del server"));
    }
}
