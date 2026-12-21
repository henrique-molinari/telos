---
tipo: decisao
data: 2026-11-23
tags: [telos, decisao]
---
# 0001: Stack inicial
Status: backend aceito; PostgreSQL confirmado na prática; frontend alterado.

**Contexto:** API que fala com o motor (Java 25), frontend web e persistência, com precisão numérica central.

**Decisão:** Java 25 e Spring Boot com Maven, PostgreSQL com Flyway, Docker Compose. Frontend desta fase em página estática.

**Alternativas descartadas:** Python (decisão do autor), Kotlin (ficar próximo do motor), C# (segunda plataforma), Go e TypeScript (sem decimal nativo). React com TypeScript adiado até haver mais telas.

**Consequências:** `BigDecimal`/`NUMERIC`; mais código e memória.

ADR completo: `docs/decisoes/ADR-0001-stack-inicial.md`
