# Backend da Telos. Contexto de build: raiz do repositório (precisa de backend/, frontend/, docs/AVISO_LEGAL.md e data/aliquotas/).
# Imagens base fixadas por digest (atualizadas pelo Dependabot); a imagem final não leva curl nem ferramentas de build.

FROM node:24-slim@sha256:57701ab7c5e907b8a28c043c4ae5dad66156fc2016bc05602f07d688cf2c0202 AS web
WORKDIR /web
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --ignore-scripts --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

FROM eclipse-temurin:25-jdk-noble@sha256:4ddc1a8bdaf283421df5487411aff10b797ccf1e06a339041005114c8f489b5c AS build
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl ca-certificates \
 && rm -rf /var/lib/apt/lists/*
WORKDIR /build/backend
COPY backend/.mvn .mvn
# No Linux o mvnw baixa o .tar.gz (no Windows, o .zip, cujo hash está no maven-wrapper.properties).
# Hash do .tar.gz do Maven 3.9.16, conferido contra o SHA-512 publicado no Maven Central.
RUN sed -i 's/^distributionSha256Sum=.*/distributionSha256Sum=80ffca22aed9e8b9713a232f3394fd81d7f20322df75efdb2b047dbd3e3a23bb/' .mvn/wrapper/maven-wrapper.properties
COPY backend/mvnw backend/pom.xml ./
COPY docs/AVISO_LEGAL.md ../docs/AVISO_LEGAL.md
RUN ./mvnw -B -q dependency:go-offline
COPY backend/src src
COPY --from=web /web/dist ../frontend/dist
RUN ./mvnw -B -q -DskipTests package

FROM eclipse-temurin:25-jre-noble@sha256:f3dd0838e69b881cc382237d5901e74ae3705b1056ad964b2e0e523b174fef99
RUN useradd --system --uid 10002 --no-create-home --shell /usr/sbin/nologin telos
WORKDIR /app
COPY --from=build /build/backend/target/telos-backend.jar /app/telos-backend.jar
COPY data/aliquotas /app/data/aliquotas
ENV TELOS_ASSUMPTIONS_DIR=/app/data/aliquotas
USER telos
EXPOSE 8080
# Sem curl: o healthcheck abre a conexão TCP pelo próprio bash.
HEALTHCHECK --interval=10s --timeout=5s --start-period=40s --retries=10 \
  CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/8080 && printf "GET /api/v1/health HTTP/1.0\r\nHost: localhost\r\n\r\n" >&3 && head -n1 <&3 | grep -q " 200 "'
ENTRYPOINT ["java", "-jar", "/app/telos-backend.jar"]
