
# --- Этап 1: Сборка ---
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# 1. Копируем корневой pom и pom-файлы нужных модулей
COPY pom.xml .
COPY common/pom.xml common/
COPY user-service/pom.xml user-service/

# 2. Скачиваем зависимости (это ускорит сборку при повторных деплоях)
RUN mvn dependency:go-offline -B -Dreactor.failIfMissing=false

# 3. Сначала собираем и устанавливаем common в локальный репозиторий контейнера
RUN mvn -pl common clean install -DskipTests -B

# 4. Теперь копируем исходный код (src) всех модулей
# (pom.xml перезапишутся, но они уже скачаны, это нормально)
COPY pom.xml .
COPY common ./common
COPY api-gateway ./api-gateway
COPY config-server ./config-server
COPY eureka-server ./eureka-server
COPY user-service ./user-service
COPY catalog-service ./catalog-service
COPY order-service ./order-service

# 5. Собираем сам user-service (без -am, так как common уже установлен)
RUN mvn -pl user-service clean package -DskipTests -B

# --- Этап 2: Запуск ---
FROM eclipse-temurin:17-jre
WORKDIR /app

# 6. Копируем готовый jar
COPY --from=build /app/user-service/target/*.jar app.jar

# Указываем порт (для Render лучше использовать переменную PORT)
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]