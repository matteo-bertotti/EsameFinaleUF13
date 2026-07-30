# --- Stage 1: build --------------------------------------------------------
# Immagine con Maven + JDK, usata solo per compilare il progetto.
# Non finisce nell'immagine finale.
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# copio prima solo il pom.xml per sfruttare la cache dei layer Docker:
# se le dipendenze non cambiano, non vengono riscaricate ad ogni build
COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B package -DskipTests

# --- Stage 2: esecuzione -----------------------------------------------------
# Immagine minimale con la sola JRE (niente Maven, niente JDK, niente sorgenti)
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# copio dallo stage di build esclusivamente il jar risultante
COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
