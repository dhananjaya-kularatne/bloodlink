# Build stage: compile the app with the Maven wrapper. Tests run in CI, not here.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src/ src/
RUN ./mvnw -B -q package -DskipTests && cp target/bloodlink-*.jar app.jar

# Run stage: only the Java runtime and the app, run by a user without admin rights.
FROM eclipse-temurin:21-jre
RUN useradd --system --no-create-home bloodlink
WORKDIR /app
COPY --from=build /app/app.jar app.jar
USER bloodlink
EXPOSE 8080
# Let Java size its memory from the container's limit.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
