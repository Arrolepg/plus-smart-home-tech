FROM eclipse-temurin:21-jre-jammy
WORKDIR /inventory-service
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} inventory-service.jar
ENTRYPOINT ["java", "-jar", "inventory-service.jar"]