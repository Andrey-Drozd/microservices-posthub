FROM maven:3.9.15-eclipse-temurin-26 AS build

WORKDIR /workspace

COPY pom.xml ./pom.xml
COPY shared/posthub-contract/pom.xml ./shared/posthub-contract/pom.xml
COPY apps/gateway-service/pom.xml ./apps/gateway-service/pom.xml
COPY apps/iam-service/pom.xml ./apps/iam-service/pom.xml
COPY apps/audit-service/pom.xml ./apps/audit-service/pom.xml
COPY apps/post-service/pom.xml ./apps/post-service/pom.xml
COPY apps/comment-service/pom.xml ./apps/comment-service/pom.xml

RUN --mount=type=cache,target=/root/.m2 \
    mvn -q -B -pl apps/post-service -am -DskipTests dependency:go-offline

COPY shared/posthub-contract/src ./shared/posthub-contract/src
COPY apps/post-service/src ./apps/post-service/src

RUN --mount=type=cache,target=/root/.m2 \
    mvn -q -pl apps/post-service -am -DskipTests package

FROM eclipse-temurin:17-jre

WORKDIR /srv

COPY --from=build /workspace/apps/post-service/target/*.jar app.jar
COPY apps/post-service/docker/post-service.sh .

RUN chmod +x post-service.sh

EXPOSE 8182

ENTRYPOINT ["./post-service.sh"]
