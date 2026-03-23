FROM eclipse-temurin:21-jre-alpine

RUN addgroup -S dpi && adduser -S dpi -G dpi
USER dpi

WORKDIR /app

COPY target/notification-service-*.jar app.jar

EXPOSE 4006

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
