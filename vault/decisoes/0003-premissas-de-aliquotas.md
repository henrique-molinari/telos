---
tipo: decisao
data: 2026-11-23
tags: [telos, decisao]
---
# 0003: Premissas de alíquotas
Status: proposta.

**Contexto:** o motor só tem alíquotas de 2026.

**Decisão:** dados versionados em `data/aliquotas/{ano}.json`, com fonte oficial, data e status (`definitiva` ou `premissa`). Sem dado, o cálculo é bloqueado; com premissa, sai como simulação.

**Alternativas descartadas:** constantes no código (escondem a premissa); calcular só 2026 (pouco útil).

**Consequências:** alguém precisa revisar a tabela a cada mudança de norma. Formato em `data/aliquotas/README.md`.

ADR completo: `docs/decisoes/ADR-0003-premissas-de-aliquotas.md`
