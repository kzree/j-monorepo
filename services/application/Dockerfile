FROM harbor.sise.envir.ee/dockerhub/bellsoft/liberica-openjdk-alpine:25 AS builder
WORKDIR /builder
COPY build/libs/app.jar /builder/build/libs/app.jar

RUN java -Djarmode=tools -jar /builder/build/libs/app.jar extract --layers --destination extracted


FROM harbor.sise.envir.ee/dockerhub/bellsoft/liberica-openjdk-alpine:25
WORKDIR /app

COPY --from=builder /builder/extracted/dependencies/ ./
COPY --from=builder /builder/extracted/spring-boot-loader/ ./
COPY --from=builder /builder/extracted/snapshot-dependencies/ ./
COPY --from=builder /builder/extracted/application/ ./

ENTRYPOINT ["java", "-jar", "app.jar"]
