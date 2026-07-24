# syntax=docker/dockerfile:1

# Estágio 1: build — pom.xml copiado antes do src/ pra cachear a resolução de dependência
# (layer só invalida quando o pom muda, não a cada mudança de código).
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src/ src/

# Testes ficam fora do build: a suíte usa Testcontainers (Postgres/RabbitMQ efêmeros via
# Docker), o que exigiria Docker-in-Docker dentro do estágio de build — já rodam via CI
# (mvn -B verify) e via /davi-core:review local, não faz sentido duplicar aqui.
RUN mvn -B package -DskipTests

# Estágio 2: runtime — só o JRE, non-root, sem toolchain do Maven. curl já vem na imagem base
# (Ubuntu); UID 1000 já existe nela (usuário "ubuntu" padrão), por isso sem --uid explícito.
FROM eclipse-temurin:21-jre AS runtime
RUN useradd --create-home app
WORKDIR /app
COPY --from=builder /app/target/*.jar app.jar
USER app
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
    CMD curl -sf http://localhost:8080/actuator/health || exit 1
CMD ["java", "-jar", "app.jar"]
