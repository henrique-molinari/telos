# Backend da Telos. Contexto de build: raiz do repositório (precisa de backend/, docs/AVISO_LEGAL.md e data/aliquotas/).
ARG JDK_IMAGE=eclipse-temurin:25-jdk-noble
ARG JRE_IMAGE=eclipse-temurin:25-jre-noble

FROM ${JDK_IMAGE} AS build
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl ca-certificates \
 && rm -rf /var/lib/apt/lists/*
WORKDIR /build/backend
COPY backend/.mvn .mvn
COPY backend/mvnw backend/pom.xml ./
COPY docs/AVISO_LEGAL.md ../docs/AVISO_LEGAL.md
RUN ./mvnw -B -q dependency:go-offline
COPY backend/src src
RUN ./mvnw -B -q -DskipTests package

FROM ${JRE_IMAGE}
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/* \
 && useradd --system --uid 10002 --no-create-home --shell /usr/sbin/nologin telos
WORKDIR /app
COPY --from=build /build/backend/target/telos-backend.jar /app/telos-backend.jar
COPY data/aliquotas /app/data/aliquotas
ENV TELOS_ASSUMPTIONS_DIR=/app/data/aliquotas
USER telos
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=5s --start-period=40s --retries=10 \
  CMD curl -fsS http://127.0.0.1:8080/api/v1/health || exit 1
ENTRYPOINT ["java", "-jar", "/app/telos-backend.jar"]
