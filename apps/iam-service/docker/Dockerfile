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
    mvn -q -B -pl apps/iam-service -am -DskipTests dependency:go-offline

COPY shared/posthub-contract/src ./shared/posthub-contract/src
COPY apps/iam-service/src ./apps/iam-service/src

RUN --mount=type=cache,target=/root/.m2 \
    mvn -q -pl apps/iam-service -am -DskipTests package

FROM eclipse-temurin:17-jre

WORKDIR /srv

COPY --from=build /workspace/apps/iam-service/target/*.jar app.jar
COPY apps/iam-service/docker/iam-service.sh .

RUN chmod +x iam-service.sh

EXPOSE 8179

ENTRYPOINT ["./iam-service.sh"]
