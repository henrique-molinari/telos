---
tipo: decisao
data: 2026-11-29
tags: [telos, decisao]
---
# 0007: Segurança da API, banco e contêineres
Status: proposta (a revisar).

**Contexto:** auditoria achou API anônima, sem limites, e app usando o dono do banco.

**Decisão:** chave de acesso única, limite de requisições e de corpo (16 KB), `prod` por padrão, papel `telos_app`, cifra v2 com rotação, retenção de 90 dias, backup cifrado, contêineres endurecidos.

**Alternativas descartadas (adiadas):** OAuth/OIDC, Bucket4j, KMS.

**Consequências:** a chave não identifica usuários; contas seguem abertas e bloqueiam a publicação.

ADR completo: `docs/decisoes/ADR-0007-controles-de-seguranca-da-api-e-do-banco.md`
