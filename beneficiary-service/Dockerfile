# Image d'exécution : le jar est produit au préalable par « mvn clean package »
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY target/beneficiary-service-1.0.0.jar app.jar
USER app
EXPOSE 8081
ENV JAVA_TOOL_OPTIONS="-Xmx256m -XX:+UseSerialGC"
HEALTHCHECK --interval=10s --timeout=5s --retries=30 CMD wget -qO- http://localhost:8081/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
