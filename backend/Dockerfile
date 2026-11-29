FROM eclipse-temurin:25-jdk-noble AS build
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY --chmod=755 mvnw .
COPY pom.xml .
COPY src/main/ src/main/
RUN ./mvnw -B -Dmaven.test.skip=true package && \
    mv target/loja-pix-*.jar /workspace/app.jar

FROM eclipse-temurin:25-jre-noble
RUN apt-get update && apt-get install -y --no-install-recommends curl && \
    rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /workspace/app.jar app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
