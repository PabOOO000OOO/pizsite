# --- Этап 1: Сборка ---
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Копируем весь проект целиком
COPY pom.xml .
COPY common ./common
COPY api-gateway ./api-gateway
COPY config-server ./config-server
COPY eureka-server ./eureka-server
COPY user-service ./user-service
COPY catalog-service ./catalog-service
COPY order-service ./order-service

# Собираем user-service вместе с зависимыми модулями (common)
RUN mvn -pl user-service -am clean package -DskipTests -B

# --- Этап 2: Запуск ---
FROM eclipse-temurin:17-jre
WORKDIR /app

COPY --from=build /app/user-service/target/*.jar app.jar

EXPOSE 8080

# Render передаёт порт через переменную PORT
ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT:-8080} -jar app.jar"]