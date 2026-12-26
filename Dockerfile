FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build
COPY pom.xml .
COPY src src
RUN mvn -B -ntp clean package

FROM eclipse-temurin:25-jre AS runtime
WORKDIR /app
COPY --from=build /build/target/links.jar .
USER 10001:10001
ENTRYPOINT ["java", "-jar", "links.jar"]
