

FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /build

COPY pom.xml .

RUN mvn dependency:go-offline -B 2>/dev/null || true

COPY src ./src

RUN mvn clean package -DskipTests


FROM eclipse-temurin:21-jre-alpine



RUN apk add --no-cache ffmpeg



RUN ffmpeg -version


WORKDIR /app

COPY --from=builder /build/target/*.jar app.jar

RUN addgroup -S appgroup && adduser -S appuser -G appgroup


RUN mkdir -p /tmp/transcoder && chown appuser:appgroup /tmp/transcoder


USER appuser

EXPOSE 8080


ENV JAVA_OPTS="-XX:+UseContainerSupport \
               -XX:MaxRAMPercentage=70.0 \
               -XX:+UseG1GC \
               -XX:+ExitOnOutOfMemoryError"


ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
