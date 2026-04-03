FROM maven:3.9.13-eclipse-temurin-25 AS build

WORKDIR /workspace

COPY pom.xml ./pom.xml
COPY shared/posthub-contract/pom.xml ./shared/posthub-contract/pom.xml
COPY apps/gateway-service/pom.xml ./apps/gateway-service/pom.xml
COPY apps/iam-service/pom.xml ./apps/iam-service/pom.xml
COPY apps/audit-service/pom.xml ./apps/audit-service/pom.xml
COPY apps/post-service/pom.xml ./apps/post-service/pom.xml
COPY apps/comment-service/pom.xml ./apps/comment-service/pom.xml

RUN --mount=type=cache,target=/root/.m2 \
    mvn -q -B -pl apps/gateway-service -am -DskipTests dependency:go-offline

COPY apps/gateway-service/src ./apps/gateway-service/src

RUN --mount=type=cache,target=/root/.m2 \
    mvn -q -pl apps/gateway-service -am -DskipTests package

FROM eclipse-temurin:17-jre

WORKDIR /srv

COPY --from=build /workspace/apps/gateway-service/target/*.jar app.jar
COPY apps/gateway-service/docker/gateway-service.sh .

RUN chmod +x gateway-service.sh

EXPOSE 8100

ENTRYPOINT ["./gateway-service.sh"]
