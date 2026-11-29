FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY frontend frontend
COPY backend backend
COPY e2e/pom.xml e2e/pom.xml
RUN mvn -q -B -pl backend -am package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/backend/target/aigeny-backend-*-exec.jar app.jar
# No API key here: users enter theirs in the browser. Outbound HTTPS to api.anthropic.com is required.
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
