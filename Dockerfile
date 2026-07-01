# Stage 1: Build
FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /build

COPY mvnw pom.xml ./
COPY .mvn .mvn/
RUN ./mvnw dependency:go-offline -q --no-transfer-progress

COPY src src/
RUN ./mvnw package -DskipTests -q --no-transfer-progress

# Stage 2: Runtime (minimal attack surface)
FROM eclipse-temurin:17-jre-alpine

# Security: non-root user
RUN addgroup -S busgo && adduser -S busgo -G busgo

WORKDIR /app
COPY --from=builder /build/target/*.jar app.jar
RUN chown busgo:busgo app.jar

USER busgo

EXPOSE 8080

ENV JAVA_OPTS="-XX:+UseContainerSupport \
               -XX:MaxRAMPercentage=75 \
               -XX:+UseG1GC \
               -Duser.timezone=Africa/Lagos \
               -Djava.security.egd=file:/dev/./urandom"

HEALTHCHECK --interval=30s --timeout=5s --retries=3 --start-period=60s \
  CMD wget -qO- http://localhost:8080/actuator/health/liveness || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
