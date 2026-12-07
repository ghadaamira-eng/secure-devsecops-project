# ---------- Étape 1 : construction du .jar ----------
FROM maven:3.10.0-eclipse-temurin-27-alpine AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
# Les tests sont exécutés par le pipeline avant la construction de l'image
RUN mvn -B -DskipTests package

# ---------- Étape 2 : image finale ----------
FROM eclipse-temurin:21-jre-alpine
RUN apk upgrade --no-cache \
    && addgroup -S app \
    && adduser -S app -G app
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]