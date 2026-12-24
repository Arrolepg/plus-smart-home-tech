FROM eclipse-temurin:21-jre-jammy
WORKDIR /config-server
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} config-server.jar
EXPOSE 8888
ENTRYPOINT ["java", "-jar", "config-server.jar"]