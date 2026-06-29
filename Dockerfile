# Build
FROM gradle:8.7-jdk17 AS build

WORKDIR /app
COPY . .

RUN gradle clean bootJar --no-daemon

# Runtime
FROM eclipse-temurin:17-jdk

WORKDIR /app

COPY --from=build /app/build/libs/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]