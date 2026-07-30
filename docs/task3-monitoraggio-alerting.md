# Task 3 — Monitoraggio Proattivo e Sistemi di Alerting

Branch: `feature/task-3`

## Il problema

Una volta in produzione, senza un modo per vedere lo stato interno dell'app
(memoria, thread, quanti errori sta generando) ci si accorge di un problema
solo quando lo segnala un utente. Serve un modo per vedere queste metriche in
tempo reale e un allarme automatico quando gli errori superano un livello
critico.

## Cosa ho fatto

### Spring Boot Actuator + Micrometer

Aggiunte al `pom.xml` le dipendenze `spring-boot-starter-actuator` e
`micrometer-registry-prometheus`. In `application.properties` ho esposto gli
endpoint necessari:

```properties
management.endpoints.web.exposure.include=health,info,prometheus,metrics
```

L'endpoint `/actuator/prometheus` espone tutte le metriche (memoria JVM,
thread, e — grazie a Micrometer — anche il numero di richieste HTTP per ogni
status code) in un formato che Prometheus sa leggere.

### Prometheus

In `docker-compose.yaml` ho aggiunto il servizio `prometheus`, configurato
con `monitoring/prometheus/prometheus.yml` per fare scraping ogni 5 secondi
di `/actuator/prometheus`. Il target punta a `host.docker.internal:8080`
perché nei test ho fatto girare la app sulla macchina host (non ancora
containerizzata su questo branch); se unita alla Task 2, basta cambiare il
target con il nome del servizio Docker (`spring-backend:8080`).

### Grafana

Anche Grafana è un servizio in `docker-compose.yaml`. Ho configurato tutto
tramite **provisioning** (file YAML/JSON letti automaticamente all'avvio, non
serve impostare nulla a mano dall'interfaccia):

- `monitoring/grafana/provisioning/datasources/datasource.yml`: collega
  Grafana a Prometheus.
- `monitoring/grafana/provisioning/dashboards/dashboard.yml` +
  `monitoring/grafana/dashboards/jvm-micrometer.json`: dashboard con memoria
  Heap della JVM, thread attivi, uso CPU, richieste HTTP per status, e un
  pannello dedicato agli errori 500 (con lo stesso colore rosso/soglia
  dell'alert, per coerenza visiva). L'ho scritta a mano con pochi pannelli
  essenziali invece di importare il template standard della community (che è
  molto più grande) per tenerla semplice e facile da spiegare.
- `monitoring/grafana/provisioning/alerting/rules.yml`: la **Alert Rule**
  vera e propria.

### La Alert Rule

Query PromQL usata:

```
sum(increase(http_server_requests_seconds_count{status="500"}[5m])) > 10
```

`increase(...)` calcola quante richieste con status `500` sono arrivate
negli ultimi 5 minuti; se il totale supera **10**, la regola passa allo stato
`Firing`. Grafana la valuta ogni minuto (`interval: 1m`).