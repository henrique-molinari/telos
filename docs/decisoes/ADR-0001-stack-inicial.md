# ADR-0001: Stack inicial

- **Status:** backend aceito (Java); frontend e banco de dados seguem como proposta
- **Data:** 23/11/2026

## Contexto

A Telos precisa de uma API que fale com o motor oficial da Receita (API REST em Java 25 e Spring Boot), de um frontend web e de persistência para empresas, cenários e premissas de alíquotas. O produto lida com dinheiro e arredondamento, e a precisão numérica é requisito central. O autor decidiu usar uma linguagem diferente de Python no backend.

## Decisão

- Backend: **Java 25 com Spring Boot**, build com Maven.
- Frontend: React com TypeScript (Vite). *(proposta)*
- Banco de dados: PostgreSQL, migrações com Flyway. *(proposta)*
- Ambiente: Docker Compose.
- Testes do backend: JUnit contra PostgreSQL real (Testcontainers) e contra o motor oficial em contêiner.

A versão do Spring Boot segue a mesma linha do motor oficial e é confirmada no marco M0.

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
