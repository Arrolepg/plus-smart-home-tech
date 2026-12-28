FROM eclipse-temurin:21-jre-jammy
WORKDIR /order-service
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} order-service.jar
ENTRYPOINT ["java", "-jar", "order-service.jar"]