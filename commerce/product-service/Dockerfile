FROM eclipse-temurin:21-jre-jammy
WORKDIR /product-service
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} product-service.jar
ENTRYPOINT ["java", "-jar", "product-service.jar"]