FROM eclipse-temurin:21-jre-jammy
WORKDIR /aggregator
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} aggregator.jar
ENTRYPOINT ["java", "-jar", "aggregator.jar"]