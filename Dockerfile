FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN mvn -B -ntp package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN mkdir data && chown 10001:10001 data
COPY --from=build /src/target/studymate-1.0.jar app.jar
USER 10001:10001
ENV SERVER_ADDRESS=0.0.0.0 DJL_CACHE_DIR=/tmp/djl HOME=/tmp JAVA_TOOL_OPTIONS=-Duser.home=/tmp
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]

