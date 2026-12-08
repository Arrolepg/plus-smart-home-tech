FROM eclipse-temurin:21-jre-jammy
WORKDIR /analyzer
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} analyzer.jar
ENTRYPOINT ["java", "-jar", "analyzer.jar"]