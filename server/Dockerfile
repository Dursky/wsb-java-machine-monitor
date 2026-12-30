FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build
COPY pom.xml ./
COPY server/pom.xml server/
COPY agent/pom.xml agent/
COPY server/src server/src
RUN mvn -B -q -pl server -am package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system monitor
COPY --from=build /build/server/target/server.jar app.jar
USER monitor
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
