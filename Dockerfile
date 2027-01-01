# ============================================================================
# Dockerfile en raíz del monorepo para Google Cloud Build / Cloud Run
# Compila únicamente el módulo Java Spring Boot ubicado en ./backend
# ============================================================================

# ---------- FASE 1: compilar el backend con Maven y JDK 17 ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY backend/pom.xml .
RUN mvn dependency:go-offline -B

COPY backend/src ./src
RUN mvn clean package -DskipTests -B

# ---------- FASE 2: imagen ligera de ejecución ----------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

COPY --from=build /app/target/EpopeyaApp-0.0.1-SNAPSHOT.jar app.jar

ENV PORT=8080
EXPOSE 8080

# Optimizado para contenedores de 512 MiB en Cloud Run y arranque rápido (cold-start)
ENTRYPOINT ["sh", "-c", "java -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:TieredStopAtLevel=1 -Djava.security.egd=file:/dev/./urandom -jar app.jar --server.port=${PORT:-8080}"]
