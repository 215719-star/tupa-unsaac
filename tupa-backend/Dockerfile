# ---- Etapa 1: compilar con Maven ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# ---- Etapa 2: imagen liviana para ejecutar ----
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/tupa-backend-1.0.0.jar app.jar
RUN mkdir -p /data/uploads
ENV UPLOADS_DIR=/data/uploads
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
