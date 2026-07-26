# --- Build stage ---
FROM eclipse-temurin:21-jdk-jammy AS build
WORKDIR /workspace

# Copier d'abord le wrapper + fichiers de build pour profiter du cache Docker
COPY gradlew ./
COPY gradle ./gradle
COPY build.gradle settings.gradle ./
RUN chmod +x gradlew && ./gradlew --version

# Puis le reste des sources
COPY src ./src

RUN ./gradlew bootJar --no-daemon -x test

# --- Runtime stage ---
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

RUN addgroup --system spring && adduser --system --ingroup spring spring
USER spring:spring

COPY --from=build /workspace/build/libs/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
