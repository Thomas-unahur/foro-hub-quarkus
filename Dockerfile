# =====================================================================
# Stage 1: Build con Maven y JDK 17
# =====================================================================
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace

# Cachear dependencias Maven antes de copiar el codigo fuente
COPY pom.xml ./
RUN mvn -B dependency:go-offline

# Compilar y generar la estructura fast-jar de Quarkus
COPY src ./src
RUN mvn -B package -DskipTests

# =====================================================================
# Stage 2: Runtime ligero con JRE 17 y usuario sin privilegios
# =====================================================================
FROM eclipse-temurin:17-jre-jammy
WORKDIR /deployments

RUN groupadd -r quarkus && useradd -r -g quarkus quarkus \
    && chown quarkus:quarkus /deployments

# Copiar las 4 capas del formato fast-jar de menor a mayor frecuencia de cambio
COPY --from=build --chown=quarkus:quarkus /workspace/target/quarkus-app/lib/ /deployments/lib/
COPY --from=build --chown=quarkus:quarkus /workspace/target/quarkus-app/*.jar /deployments/
COPY --from=build --chown=quarkus:quarkus /workspace/target/quarkus-app/app/ /deployments/app/
COPY --from=build --chown=quarkus:quarkus /workspace/target/quarkus-app/quarkus/ /deployments/quarkus/

EXPOSE 8080
USER quarkus

ENV LANG="en_US.UTF-8" \
    JAVA_OPTS_APPEND="-Dquarkus.http.host=0.0.0.0 -Djava.util.logging.manager=org.jboss.logmanager.LogManager"

ENTRYPOINT ["java", "-Dquarkus.http.host=0.0.0.0", "-Djava.util.logging.manager=org.jboss.logmanager.LogManager", "-jar", "/deployments/quarkus-run.jar"]
