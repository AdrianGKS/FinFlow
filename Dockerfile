# Stage 1: Build com JDK 27 + Maven Wrapper
FROM eclipse-temurin:27-jdk AS builder
WORKDIR /app

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline

COPY src ./src
RUN ./mvnw -B package -DskipTests

# Stage 2: Runtime leve com JRE 27 Alpine
FROM eclipse-temurin:27-jre-alpine AS runtime
WORKDIR /app

RUN addgroup -S finflow && adduser -S finflow -G finflow
COPY --from=builder /app/target/*.jar app.jar
RUN chown finflow:finflow app.jar

USER finflow
EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-XX:+ExitOnOutOfMemoryError", "-jar", "app.jar"]