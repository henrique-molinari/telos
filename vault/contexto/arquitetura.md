---
tipo: contexto
data: 2026-12-21
tags: [telos, contexto]
---
# Arquitetura

Monólito modular (pacote `app.telos`, Java 25, Spring Boot 4.2.0 no `pom.xml`) mais o motor oficial em contêiner separado. PostgreSQL 17 com Flyway. Frontend em React/TS/Vite em `frontend/`, servido pelo backend. Ver [[0004-monolito-modular]].

| Módulo | Faz | Depende de |
|---|---|---|
| `engine` | cliente HTTP do motor, DTOs, estados e erros; único contato com o motor | nada da Telos |
| `assumptions` | lê e valida `data/aliquotas/`, decide a origem das alíquotas | nada da Telos |
| `simulation` | caso de uso, aviso legal, histórico cifrado, retenção | `engine`, `assumptions` |
| `api` | controllers, validação, Problem Details, filtros de segurança | `simulation`, `assumptions`, `engine` (só metadados) |

Regra própria da Telos (ex.: comparação com a carga atual) vai em módulo novo, nunca em `engine`.

## Onde fica
- `backend/src/main/java/app/telos/`: código por módulo
- `frontend/src/`: `App.tsx` (formulário), `Resultado.tsx`, `form.ts` (validação e requisição), `format.ts`, `api.ts`
- `backend/src/main/resources/db/migration/`: V1 (tabela `simulation`), V2 (papel `telos_app`)
- `backend/src/test/`: testes; `it/` é integração, `resources/golden/` são os golden
- `engine/Dockerfile`: imagem do motor
- `data/aliquotas/`: premissas por ano (só o README hoje)
- `infra/`: compose, `.env.example`, `scripts/` de backup

## API (`/api/v1`)
`POST /simulations`, `GET /simulations/{id}`, `GET /assumptions?year=`, `GET /engine/version`, `GET /engine/classifications?date=`, `GET /legal-notice`, `GET /health`. Erros em Problem Details com `code`.
