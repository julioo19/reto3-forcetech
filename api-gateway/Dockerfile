# Compilar
FROM maven:3.10.3-eclipse-temurin-21 AS build
WORKDIR /app

# Primero solo el pom: si no cambia, Docker reutiliza la capa con las dependencias descargadas
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Después el código
COPY src ./src
RUN mvn -B package -DskipTests

# Ejecutar
FROM eclipse-temurin:21.0.13.1_2-jre-alpine
WORKDIR /app

# No correr como root
RUN addgroup -S app && adduser -S app -G app
USER app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENV JAVA_OPTS="-Xmx256m"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]