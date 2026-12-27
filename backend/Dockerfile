FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src src
# The tests need a database, so they run before the code is pushed
RUN mvn -B -ntp package -DskipTests && mv target/*.jar app.jar

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/app.jar .
RUN useradd --no-create-home service
USER service
ENV SPRING_PROFILES_ACTIVE=online
# Fits in 512 MB, with room for what Java needs besides its heap
CMD ["java", "-XX:MaxRAMPercentage=45", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-Xss512k", "-jar", "app.jar"]
