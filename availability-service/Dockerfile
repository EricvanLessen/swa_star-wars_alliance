FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY matchday-common/pom.xml matchday-common/
COPY matchday-common/src matchday-common/src
RUN mvn -q -DskipTests -f matchday-common/pom.xml install

COPY availability-service/pom.xml .
RUN mvn -q -DskipTests dependency:go-offline
COPY availability-service/src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/availability-service-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]