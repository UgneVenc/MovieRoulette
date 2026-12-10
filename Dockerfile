FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /workspace

COPY pom.xml ./
COPY src ./src

RUN mvn -B -DskipTests package \
    && cp "$(find target -maxdepth 1 -name '*.jar' ! -name '*.original' | head -n 1)" /workspace/application.jar

FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=builder /workspace/application.jar ./application.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/application.jar"]