# Étape 1 — construction du jar exécutable.
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Les dépendances sont mises en cache tant que le pom ne change pas.
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q -DskipTests package

# Étape 2 — image d'exécution minimale.
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S delibera && adduser -S delibera -G delibera

COPY --from=build /workspace/target/delibera-api-*.jar /app/delibera-api.jar

USER delibera
EXPOSE 4000

ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -Duser.timezone=UTC"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/delibera-api.jar"]
