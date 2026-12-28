FROM node:22-alpine AS frontend
WORKDIR /ui
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM eclipse-temurin:21-jdk AS build
WORKDIR /project
COPY gradle/ gradle/
COPY gradlew settings.gradle build.gradle ./
COPY src/main/ src/main/
COPY --from=frontend /ui/dist/ src/main/resources/static/
RUN sh gradlew --no-daemon bootJar && cp build/libs/*.jar /app.jar

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app.jar app.jar
USER 10001:10001

ARG APP_VERSION=v1
ENV APP_VERSION=${APP_VERSION}
ENV APP_COLOR=blue

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
