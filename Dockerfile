# syntax=docker/dockerfile:1.7
# ---------------------------------------------------------------------------
# Stage 1 - Build & verify (JDK, Maven, tests). Nothing from here ships.
# ---------------------------------------------------------------------------
FROM maven:3.9.9-eclipse-temurin-21 AS builder
WORKDIR /workspace

# Dependency layer: re-downloaded only when pom.xml changes
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline

COPY src ./src
# Run the full suite (domain unit + MockMvc + ArchUnit) unless explicitly skipped (CI already ran it)
ARG SKIP_TESTS=false
RUN --mount=type=cache,target=/root/.m2 mvn -B clean package -DskipTests=${SKIP_TESTS}

# Split the fat jar into layers (dependencies change rarely, application code often)
RUN java -Djarmode=tools -jar target/smart-logistics-parcel-freight-*.jar extract --layers --launcher --destination extracted

# ---------------------------------------------------------------------------
# Stage 2 - Minimal runtime: JRE only, non-root user, no build tools, no sources
# ---------------------------------------------------------------------------
FROM eclipse-temurin:21-jre-jammy AS runtime
LABEL org.opencontainers.image.title="smart-logistics-shipment-service" \
      org.opencontainers.image.description="ICSI304 capstone - Shipment Management bounded context"

RUN groupadd --system --gid 1001 app && useradd --system --uid 1001 --gid app --no-create-home app
WORKDIR /app

COPY --from=builder --chown=app:app /workspace/extracted/dependencies/ ./
COPY --from=builder --chown=app:app /workspace/extracted/spring-boot-loader/ ./
COPY --from=builder --chown=app:app /workspace/extracted/snapshot-dependencies/ ./
COPY --from=builder --chown=app:app /workspace/extracted/application/ ./

USER 1001
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError"
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
