
# Stage 1: Build with Maven & Java 21
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Trust InstaBox outbound proxy certificate during build
COPY instabox-proxy-ca.crt /usr/local/share/ca-certificates/instabox-proxy-ca.crt

RUN apt-get update \
    && apt-get install -y --no-install-recommends ca-certificates \
    && update-ca-certificates \
    && rm -rf /var/lib/apt/lists/*

RUN keytool -importcert -noprompt \
    -alias instabox-outbound-proxy \
    -file /usr/local/share/ca-certificates/instabox-proxy-ca.crt \
    -cacerts -storepass changeit

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

# Stage 2: Java 21 runtime
FROM eclipse-temurin:21-jre

WORKDIR /app

# Trust InstaBox outbound proxy certificate at runtime
COPY instabox-proxy-ca.crt /usr/local/share/ca-certificates/instabox-proxy-ca.crt

RUN keytool -importcert -noprompt \
    -alias instabox-outbound-proxy \
    -file /usr/local/share/ca-certificates/instabox-proxy-ca.crt \
    -cacerts -storepass changeit

RUN groupadd -r appuser && useradd -r -g appuser appuser

COPY --from=build /app/target/digital-certificate-system-1.0.0.jar app.jar

RUN mkdir -p /app/data/storage && chown -R appuser:appuser /app

USER appuser

EXPOSE 8081

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
