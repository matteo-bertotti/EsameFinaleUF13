package it.marconi.biblioteca.domain;

// Contratto unico di risposta per tutte le API, in stile JSend (success / fail / error)
public class APIResponse<T> {

    private final String status;
    private final T data;
    private final String message;

    private APIResponse(String status, T data, String message) {
        this.status = status;
        this.data = data;
        this.message = message;
    }

    // esito positivo dell'operazione, il payload è nel campo "data"
    public static <T> APIResponse<T> success(T data) {
        return new APIResponse<>("success", data, null);
    }

    // richiesta rifiutata per un problema lato client (validazione, risorsa non trovata, ...)
    public static <T> APIResponse<T> fail(T data) {
        return new APIResponse<>("fail", data, null);
    }

    // errore imprevisto lato server, nessun dato sensibile esposto al client
    public static APIResponse<Void> error(String message) {
        return new APIResponse<>("error", null, message);
    }

    public String getStatus() {
        return status;
    }

    public T getData() {
        return data;
    }

    public String getMessage() {
        return message;
    }
}
