FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build
COPY pom.xml ./
COPY server/pom.xml server/
COPY agent/pom.xml agent/
COPY agent/src agent/src
RUN mvn -B -q -pl agent -am package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system monitor
COPY --from=build /build/agent/target/agent.jar app.jar
USER monitor
ENTRYPOINT ["java", "-jar", "app.jar"]
