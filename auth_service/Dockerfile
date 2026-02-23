FROM eclipse-temurin:17-jdk-alpine
WORKDIR /app
COPY target/*.jar app.jar
EXPOSE 5001
ENTRYPOINT ["java","-jar","/app/app.jar"]