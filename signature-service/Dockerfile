FROM eclipse-temurin:21-jre-alpine

RUN addgroup -S dpi && adduser -S dpi -G dpi
USER dpi

WORKDIR /app

COPY target/signature-service-*.jar app.jar

EXPOSE 4002

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
