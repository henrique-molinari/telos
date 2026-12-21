---
tipo: decisao
data: 2026-11-23
tags: [telos, decisao]
---
# 0004: Monólito modular
Status: proposta (a revisar).

**Contexto:** produto no começo, motor já separado.

**Decisão:** um backend com módulos `engine`, `assumptions`, `simulation`, `api`, dependências em uma direção.

**Alternativas descartadas:** microsserviços (caro); pacote único (o adaptador vazaria).

**Consequências:** fronteiras não impostas pelo compilador. Ver [[arquitetura]].

ADR completo: `docs/decisoes/ADR-0004-monolito-modular.md`
