
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml .
COPY common ./common
COPY catalog-service ./catalog-service

RUN mvn -pl catalog-service -am clean package -DskipTests -Dreactor.failIfMissing=false

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/catalog-service/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]