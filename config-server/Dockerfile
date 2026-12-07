FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# 1. Копируем все папки (чтобы Maven не ругался на отсутствие исходников, если они вдруг понадобятся)
COPY pom.xml .
COPY common ./common
COPY api-gateway ./api-gateway
COPY config-server ./config-server
COPY eureka-server ./eureka-server
COPY user-service ./user-service
COPY catalog-service ./catalog-service
COPY order-service ./order-service

# 2. МАГИЯ: Оставляем в корневом pom.xml только модуль config-server
# Эта команда удаляет блок <modules>...</modules> и вставляет новый только с одним модулем
RUN sed -i '/<modules>/,/<\/modules>/d' pom.xml && \
    sed -i 's|</project>|<modules><module>config-server</module></modules></project>|' pom.xml

# 3. Теперь собираем. Maven видит только один модуль и не ищет остальные.
RUN mvn -pl config-server clean package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/config-server/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]