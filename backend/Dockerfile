# ============================================================================
# Dockerfile optimizado para Google Cloud Run (Free Tier / Scale-to-Zero)
# ============================================================================

# ---------- FASE 1: compilar el proyecto con Maven y JDK 17 ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

# ---------- FASE 2: imagen ligera de ejecución ----------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

COPY --from=build /app/target/EpopeyaApp-0.0.1-SNAPSHOT.jar app.jar

# Google Cloud Run inyecta automáticamente la variable PORT (8080 por defecto)
ENV PORT=8080
EXPOSE 8080

# Flags JVM optimizados para contenedores de 512 MiB en Cloud Run y arranque rápido (cold-start)
ENTRYPOINT ["sh", "-c", "java -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:TieredStopAtLevel=1 -Djava.security.egd=file:/dev/./urandom -jar app.jar --server.port=${PORT:-8080}"]
