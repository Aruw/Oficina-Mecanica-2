# syntax=docker/dockerfile:1.7
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests -Djacoco.skip=true \
 && java -Djarmode=tools -jar target/oficina-*.jar extract --layers --launcher --destination target/extraido

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN apk upgrade --no-cache && addgroup -S -g 10001 oficina && adduser -S -u 10001 -G oficina oficina

COPY --from=build /build/target/extraido/dependencies/ ./
COPY --from=build /build/target/extraido/spring-boot-loader/ ./
COPY --from=build /build/target/extraido/snapshot-dependencies/ ./
COPY --from=build /build/target/extraido/application/ ./

USER 10001:10001
EXPOSE 8080

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError -Djava.security.egd=file:/dev/./urandom"

HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
  CMD wget -qO- http://localhost:8080/actuator/health/readiness || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher"]
