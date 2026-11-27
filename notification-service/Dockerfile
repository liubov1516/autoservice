# Збірка з КОРЕНЯ репозиторію:
#   docker build -f notification-service/Dockerfile -t autoservice/notification-service .
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
# реактор Maven бачить усі модулі, тому потрібні їхні pom.xml
COPY pom.xml .
COPY common/pom.xml common/
COPY order-service/pom.xml order-service/
COPY notification-service/pom.xml notification-service/
# сирці лише потрібних модулів: сам сервіс і спільний common
COPY common/src common/src
COPY notification-service/src notification-service/src
RUN mvn -B -q -pl notification-service -am -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /build/notification-service/target/notification-service-*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
