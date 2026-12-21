# ЭТАП 1: Сборка JAR
FROM dockerhub.timeweb.cloud/library/maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /app

# 1. Зависимости
COPY pom.xml .
RUN mvn dependency:go-offline -B

# 2. Сборка проекта
COPY src ./src
RUN mvn clean package -DskipTests \
    -Dmaven.wagon.http.pool=false \
    -Dmaven.wagon.http.retryHandler.count=5

# ЭТАП 2: Исполнение
FROM dockerhub.timeweb.cloud/library/eclipse-temurin:17-jre

RUN groupadd -r appgroup && useradd -r -g appgroup -m -s /bin/sh appuser
WORKDIR /app

COPY --from=builder /app/target/*.jar app.jar
RUN chown -R appuser:appgroup /app

USER appuser
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]