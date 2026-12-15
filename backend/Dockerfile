FROM gradle:8.13-jdk17 AS build
WORKDIR /workspace
COPY gradlew gradlew.bat settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle ./gradle
COPY backend ./backend
RUN chmod +x gradlew && ./gradlew :backend:installDist --no-daemon

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /workspace/backend/build/install/backend ./
ENV HOST=0.0.0.0
ENV PORT=8080
EXPOSE 8080
CMD ["./bin/backend"]
