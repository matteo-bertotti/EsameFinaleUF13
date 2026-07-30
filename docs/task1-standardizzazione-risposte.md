# Task 1 — Standardizzazione delle Risposte e Centralizzazione degli Errori

Branch: `feature/task-1`

## Il problema

Prima di questa modifica ogni endpoint rispondeva in modo diverso: alcuni
restituivano un DTO, altri una lista, altri ancora una semplice stringa
(es. `"Autore eliminato correttamente!"`). Anche gli errori (es. risorsa non
trovata) erano gestiti a mano in ogni singolo metodo del controller.

## Cosa ho fatto

### `APIResponse<T>`

Ho creato una classe generica (`it.marconi.biblioteca.domain.APIResponse`)
che avvolge ogni risposta in un formato unico, in stile **JSend**:

```json
{ "status": "success", "data": { ... }, "message": null }
{ "status": "fail",    "data": { ... }, "message": null }
{ "status": "error",   "data": null,    "message": "..." }
```

- `success(data)` → l'operazione è andata a buon fine, `data` contiene il
  risultato (un DTO, una lista, o un messaggio di conferma per le delete).
- `fail(data)` → errore "colpa del client" (dati non validi, risorsa non
  trovata). `data` spiega il motivo.
- `error(message)` → errore imprevisto lato server: non si espone mai lo
  stack trace, solo un messaggio generico.

Il costruttore è privato: si usa sempre uno dei tre metodi statici, così non
si può creare per sbaglio una risposta con stato incoerente.

### `GlobalExceptionHandler`

Classe con `@RestControllerAdvice` (`it.marconi.biblioteca.exceptions`) che
intercetta le eccezioni al posto dei controller. Così nei controller non
serve più nessun `try-catch`. Gestisce tre casi:

1. `MethodArgumentNotValidException` (fallisce la `@Valid` su un DTO) →
   `400 Bad Request` con una mappa campo → messaggio d'errore.
2. `ResponseStatusException` → risponde con lo status che l'eccezione porta
   con sé (nel progetto viene usato per i `404 Not Found`).
3. `Exception` generica → `500`, messaggio generico al client, ma
   l'eccezione vera viene loggata sul server con `log.error`.

### Controller

`AutoreController` e `LibroController` ora restituiscono sempre
`ResponseEntity<APIResponse<T>>`, con `T` specifico per ogni endpoint (mai
`Void`). Dove prima si faceva `ResponseEntity.notFound().build()`, ora si
lancia `new ResponseStatusException(HttpStatus.NOT_FOUND, "...")`, che viene
gestita dal `GlobalExceptionHandler`. I controller continuano a lavorare solo
con i DTO, mai con le entity JPA.