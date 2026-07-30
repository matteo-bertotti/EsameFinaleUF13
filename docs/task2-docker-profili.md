# Task 2 — Containerizzazione Multi-Stage e Isolamento dei Profili

Branch: `feature/task-2`

## Il problema

Prima non c'era un modo standard per creare l'immagine Docker: bisognava
compilare a mano sulla propria macchina. Inoltre l'app si comportava sempre
allo stesso modo, senza distinguere tra ambiente di sviluppo e produzione
(stesso livello di log, query SQL sempre nascoste o sempre visibili).

## Cosa ho fatto

### Dockerfile multi-stage

Il `Dockerfile` (in `biblioteca/`) è diviso in due stage:

1. **`build`**: parte da `maven:3.9-eclipse-temurin-21` (Maven + JDK), copia
   `pom.xml` e sorgenti, esegue `mvn package`. Questo stage produce il `.jar`
   ma non finisce nell'immagine finale.
2. **stage finale**: parte da `eclipse-temurin:21-jre-alpine`, un'immagine
   minimale con la sola JRE. Da qui copio solo il `.jar` generato nello stage
   precedente (`COPY --from=build`). Niente Maven, niente JDK, niente
   sorgenti nell'immagine di produzione.

Ho aggiunto anche un `.dockerignore` per non copiare `target/`, `.git/` e
simili nel contesto di build.

### Profili Spring: `dev` e `prod`

- `application.properties`: configurazione comune (connessione DB, JPA,
  Swagger) e `spring.profiles.active=${SPRING_PROFILES_ACTIVE:dev}` — se non
  specificato diversamente, in locale parte in `dev`.
- `application-dev.properties`: `spring.jpa.show-sql=true`.
- `application-prod.properties`: `spring.jpa.show-sql=false`.

### Logging con `logback-spring.xml`

Uso i blocchi `<springProfile>` per avere una configurazione di log diversa
per ogni profilo:

- **`dev`**: tutto in console, livello `TRACE`, con i logger
  `org.hibernate.SQL` e `org.hibernate.orm.jdbc.bind` impostati a `TRACE` per
  vedere le query SQL (e i parametri) eseguite da Hibernate.
- **`prod`**: livello `INFO`, scritto solo su file (`logs/biblioteca.log`),
  con `RollingFileAppender` + `SizeAndTimeBasedRollingPolicy`: un nuovo file
  ogni giorno, oppure prima se supera 10MB, con al massimo 30 giorni di
  storico (`maxHistory`) e 1GB totale (`totalSizeCap`).

### `docker-compose.yaml`

Ho aggiunto il servizio `spring-backend`, che builda l'immagine dal
`Dockerfile`, si collega al DB (`mysql-db`) e parte con
`SPRING_PROFILES_ACTIVE=prod`. Il volume `./logs:/app/logs` fa sì che il file
di log rotante sia salvato anche sull'host, non solo dentro il container
(che altrimenti lo perderebbe al riavvio).