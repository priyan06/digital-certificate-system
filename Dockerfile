# Stage 2: Java 21 runtime
FROM eclipse-temurin:21-jre

WORKDIR /app

# Trust InstaBox outbound proxy certificate at runtime
COPY instabox-proxy-ca.crt /usr/local/share/ca-certificates/instabox-proxy-ca.crt

USER root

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