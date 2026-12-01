FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
# Capa de dependencias: solo se repite si cambia el pom.xml
RUN ./mvnw -B -q dependency:go-offline
COPY src/ src/
# Las pruebas requieren las bases de datos; se ejecutan fuera de la imagen
RUN ./mvnw -B -q package -DskipTests

FROM eclipse-temurin:21-jre AS final
WORKDIR /app
RUN useradd --system --uid 10001 app
COPY --from=build /app/target/*.jar app.jar
USER app
EXPOSE 5000
ENTRYPOINT ["java", "-jar", "app.jar"]
