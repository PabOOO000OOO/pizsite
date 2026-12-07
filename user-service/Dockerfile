FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# 1. Только pom-файлы ВСЕХ модулей
COPY pom.xml .
COPY common/pom.xml common/
COPY api-gateway/pom.xml api-gateway/
COPY config-server/pom.xml config-server/
COPY eureka-server/pom.xml eureka-server/
COPY user-service/pom.xml user-service/
COPY catalog-service/pom.xml catalog-service/
COPY order-service/pom.xml order-service/

# 2. Кэшируем зависимости только для нужных модулей
RUN mvn -B -pl user-service -am dependency:go-offline

# 3. Копируем исходники
COPY common ./common
COPY user-service ./user-service

# 4. Сборка
RUN mvn -B -pl user-service -am clean package -DskipTests