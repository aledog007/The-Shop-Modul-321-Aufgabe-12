# One Dockerfile for all Spring Boot services. docker-compose passes the folder name as SERVICE.
FROM eclipse-temurin:21-jdk AS build
ARG SERVICE
WORKDIR /app
COPY ${SERVICE}/ .
# Cache mount: Maven dependencies are downloaded once and reused by every service build
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q -B package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
