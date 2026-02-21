FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /app

COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests clean package

FROM eclipse-temurin:21-jre-jammy AS runtime-base
WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends ffmpeg curl \
    && rm -rf /var/lib/apt/lists/*

COPY --from=build /app/target/*.jar /app/app.jar
RUN mkdir -p /app/uploads /app/processed_media

FROM runtime-base AS api
ENV WORKER_ENABLED=false
EXPOSE 3000
ENTRYPOINT ["java","-jar","/app/app.jar"]

FROM runtime-base AS worker
ENV WORKER_ENABLED=true
EXPOSE 3000
ENTRYPOINT ["java","-jar","/app/app.jar"]
