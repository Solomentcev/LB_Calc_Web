FROM eclipse-temurin:17-jre
WORKDIR /app
ARG APP_VERSION
RUN groupadd --system --gid 10001 app \
    && useradd --system --uid 10001 --gid app --no-create-home --shell /usr/sbin/nologin app
COPY lb-calc-web/target/lb-calc-web-${APP_VERSION}.jar app.jar
EXPOSE 8081
USER app
ENTRYPOINT ["java", "-jar", "app.jar"]
