# ADR-0001: Stack inicial

- **Status:** backend aceito (Java); banco PostgreSQL confirmado na prática; frontend desta fase alterado (ver Atualização de 23/11/2026)
- **Data:** 23/11/2026

## Contexto

A Telos precisa de uma API que fale com o motor oficial da Receita (API REST em Java 25 e Spring Boot), de um frontend web e de persistência para empresas, cenários e premissas de alíquotas. O produto lida com dinheiro e arredondamento, e a precisão numérica é requisito central. O autor decidiu usar uma linguagem diferente de Python no backend.

## Decisão

- Backend: **Java 25 com Spring Boot**, build com Maven.
- Frontend: ~~React com TypeScript (Vite)~~ **alterado, ver Atualização**.
- Banco de dados: PostgreSQL, migrações com Flyway. *(em uso)*
- Ambiente: Docker Compose.
- Testes do backend: JUnit contra PostgreSQL real (Testcontainers) e contra o motor oficial em contêiner.

A versão do Spring Boot segue a mesma linha do motor oficial.

## Atualização de 23/11/2026

- **Spring Boot 4.1.3** (última 4.1.x no Maven Central em 23/11/2026; o motor usa 4.1.2, mesma linha). Java 25 (Eclipse Temurin 25.0.5). Maven pelo Maven Wrapper. A 4.2.0 existe, mas foi preterida para manter a linha do motor.
- **Frontend desta fase:** uma única página estática (`index.html`, `app.js`, `style.css`) servida pelo próprio backend, sem framework, sem CDN e sem etapa de build. Motivo: o foco da fase é o backend e a primeira simulação de ponta a ponta; o custo de uma toolchain Node e de CORS não se justifica ainda. **React com TypeScript fica adiado**: será reavaliado quando houver telas além do formulário de um item (cenários, preço, caixa). A pasta `frontend/` não foi criada.
- Banco: PostgreSQL 17 (imagem `postgres:17-alpine`), Flyway 12.4.0, tabela `simulation` com colunas cifradas pela aplicação (ADR-0005).
- Testes: JUnit 6 e Testcontainers 2.0.5 contra PostgreSQL e o motor reais em contêiner, em `./mvnw verify`.
- Organização do backend: ADR-0004.

## Motivos

- **Precisão numérica:** `BigDecimal` nativo, a mesma base de cálculo do motor oficial, o que facilita reproduzir o arredondamento e comparar resultados.
- **Alinhamento com o motor:** o motor exige JDK 25; o backend em Java mantém uma toolchain só no ambiente e na imagem.
- **Ecossistema maduro** para API, autenticação, banco, migrações e testes.

## Alternativas consideradas

- **Kotlin sobre Spring Boot**: mesma plataforma, código mais enxuto; descartada por ora para manter o ecossistema mais próximo do motor oficial.
- **Python com FastAPI** (proposta inicial): mais rápido para começar, mas descartada por decisão do autor.
- **C# com .NET**: `decimal` nativo e boa produtividade, mas cria uma segunda plataforma ao lado do motor em Java.
- **Go**: simples e leve, mas sem tipo decimal nativo.
- **TypeScript (Node)**: mesma linguagem do frontend, mas sem tipo decimal nativo.

## Consequências

- O motor continua como serviço isolado, acessado por HTTP (ver ADR-0002).
- Valores monetários usam `BigDecimal` no Java e `NUMERIC` no PostgreSQL, com modo de arredondamento explícito.
- Mais código repetitivo e mais memória que Python ou Go; aceito em troca de precisão e alinhamento com o motor.
- Mudar a stack exige um novo ADR.
