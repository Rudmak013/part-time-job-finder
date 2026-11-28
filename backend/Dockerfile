# Back end image for Render (or any Docker host). Build context: the backend/ folder.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -B dependency:go-offline
COPY src src
RUN ./mvnw -q -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 app
COPY --from=build /src/target/part-time-job-finder-1.0.0.jar app.jar
USER app
# Real MongoDB in production; MONGODB_URI, JWT_SECRET, CORS_ORIGINS and ADMIN_EMAILS come from the host's settings
ENV SPRING_PROFILES_ACTIVE=mongo
# Free hosts give ~512 MB: keep the heap small
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
