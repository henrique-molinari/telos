# Motor oficial da Receita Federal (Calculadora de Tributos, Regime Regular), empacotado pela Telos.
# O repositório oficial não traz Dockerfile (ADR-0002). Este arquivo é da Telos; o código do motor é
# clonado em tempo de build, na TAG fixada, e o commit é conferido (falha se a tag apontar para outro commit).
# Licença do motor: MIT, "Copyright (c) 2026 Receita Federal do Brasil" (copiada para /licenses/ na imagem final).
# Imagens base fixadas por digest (atualizadas pelo Dependabot); a imagem final não leva curl nem git.

FROM eclipse-temurin:25-jdk-noble@sha256:4ddc1a8bdaf283421df5487411aff10b797ccf1e06a339041005114c8f489b5c AS build
ARG ENGINE_REPO=https://github.com/ReceitaFederal/calculadora-rtc-regime-regular.git
ARG ENGINE_TAG=1.7.2
ARG ENGINE_COMMIT=32df7196356e81f2df08e6023fc2b6dbc48036d3
RUN apt-get update \
 && apt-get install -y --no-install-recommends git curl ca-certificates \
 && rm -rf /var/lib/apt/lists/*
WORKDIR /build
RUN git clone --branch "${ENGINE_TAG}" --depth 1 "${ENGINE_REPO}" . \
 && test "$(git rev-parse HEAD)" = "${ENGINE_COMMIT}" \
 && git rev-parse HEAD > /build/ENGINE_COMMIT.txt
# (curl é necessário para o mvnw do motor baixar o maven-wrapper.jar e o Maven.)
# Banco SQLite do motor, gerado pelos scripts Flyway do próprio repositório (README do motor, passo 3).
RUN mkdir -p ./calculadora/db \
 && ./mvnw flyway:migrate -Dflyway.configFiles=./flyway/flyway-pro.conf --batch-mode --errors
# Os testes do motor (de terceiros) não rodam no build da imagem; a Telos valida o motor com testes golden próprios.
# Tomcat 11.0.27 e spring-retry 2.0.12 do motor têm falhas corrigidas (11.0.29 e 2.0.13): as propriedades do BOM do Spring Boot são sobrescritas no build.
RUN ./mvnw clean package -DskipTests --batch-mode -Dtomcat.version=11.0.29 -Dspring-retry.version=2.0.13 \
 && ls -l target/api-regime-geral.jar calculadora/db/calculadora-pro.db

FROM eclipse-temurin:25-jre-noble@sha256:f3dd0838e69b881cc382237d5901e74ae3705b1056ad964b2e0e523b174fef99
ARG ENGINE_TAG=1.7.2
LABEL org.opencontainers.image.title="telos-engine" \
      org.opencontainers.image.description="Motor oficial da Receita Federal (Regime Regular) empacotado pela Telos" \
      org.opencontainers.image.licenses="MIT" \
      br.telos.engine.tag="${ENGINE_TAG}"
# Atualiza só o pacote do sistema com correção publicada (a imagem base ainda traz a versão antiga).
RUN apt-get update \
 && apt-get install -y --no-install-recommends --only-upgrade libexpat1 \
 && rm -rf /var/lib/apt/lists/* \
 && useradd --system --uid 10001 --no-create-home --shell /usr/sbin/nologin engine
WORKDIR /app
COPY --from=build /build/target/api-regime-geral.jar /app/api-regime-geral.jar
COPY --from=build /build/calculadora/db/calculadora-pro.db /app/calculadora/db/calculadora-pro.db
COPY --from=build /build/LICENSE /licenses/motor-receita-federal/LICENSE
COPY --from=build /build/ENGINE_COMMIT.txt /licenses/motor-receita-federal/ENGINE_COMMIT.txt
USER engine
EXPOSE 8080 9101
# A porta de gestão (9101) expõe /health (actuator), conforme application-offline.yml do motor. Sem curl: bash.
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=10 \
  CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/9101 && printf "GET /health HTTP/1.0\r\nHost: localhost\r\n\r\n" >&3 && head -n1 <&3 | grep -q " 200 "'
ENTRYPOINT ["java", "-Dspring.profiles.active=offline", "-jar", "/app/api-regime-geral.jar"]
