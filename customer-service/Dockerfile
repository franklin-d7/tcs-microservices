# Build from the repository root so Maven can resolve the reactor modules.
FROM eclipse-temurin:25-jdk AS build

WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY customer-events-contract/ customer-events-contract/
COPY customer-service/ customer-service/
COPY account-service/ account-service/

RUN chmod +x mvnw \
    && ./mvnw --batch-mode --no-transfer-progress -pl customer-service -am package -DskipTests \
    && cp customer-service/target/customer-service-*.jar /workspace/customer-service.jar

FROM eclipse-temurin:25-jre

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system bank \
    && useradd --system --gid bank --no-create-home bank

WORKDIR /app

COPY --from=build --chown=bank:bank /workspace/customer-service.jar /app/app.jar

USER bank:bank

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
