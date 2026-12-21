---
tipo: decisao
data: 2026-11-23
tags: [telos, decisao]
---
# 0005: Criptografia do histórico
Status: proposta (a revisar).

**Contexto:** valores informados são dado comercial sensível.

**Decisão:** AES-256-GCM pela aplicação nas colunas de requisição, resposta e premissas; chave só por variável de ambiente.

**Alternativas descartadas:** cifra de disco (não protege leitura do banco); pgcrypto (chave passaria pelo SQL); não cifrar.

**Consequências:** sem consulta por valor; perder a chave perde o histórico.

ADR completo: `docs/decisoes/ADR-0005-criptografia-em-repouso-do-historico.md`
