
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml .
COPY common ./common
COPY api-gateway ./api-gateway
COPY config-server ./config-server
COPY eureka-server ./eureka-server
COPY user-service ./user-service
COPY catalog-service ./catalog-service
COPY order-service ./order-service

RUN mvn -pl common clean install -DskipTests
RUN mvn -pl catalog-service clean package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/catalog-service/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]