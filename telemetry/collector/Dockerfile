FROM eclipse-temurin:21-jre-jammy
WORKDIR /collector
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} collector.jar
EXPOSE 59091
ENTRYPOINT ["java", "-jar", "collector.jar"]