FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY . .
RUN mvn -q -DskipTests package
FROM eclipse-temurin:21-jre
ARG SERVICE
COPY --from=build /src/${SERVICE}/target/app.jar /app.jar
ENTRYPOINT ["java","-jar","/app.jar"]
