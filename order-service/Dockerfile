# Збірка з КОРЕНЯ репозиторію:
#   docker build -f order-service/Dockerfile -t autoservice/order-service .
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
# реактор Maven бачить усі модулі, тому потрібні їхні pom.xml
COPY pom.xml .
COPY common/pom.xml common/
COPY contracts/pom.xml contracts/
COPY order-service/pom.xml order-service/
COPY notification-service/pom.xml notification-service/
# сирці лише потрібних модулів: сам сервіс і спільний common
COPY common/src common/src
# gRPC-контракт: з нього під час збірки генеруються Java-класи
COPY contracts/src contracts/src
COPY order-service/src order-service/src
RUN mvn -B -q -pl order-service -am -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /build/order-service/target/order-service-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
