---
tipo: indice
data: 2026-12-21
atualizado: 2026-12-21
tags: [telos, indice]
---
# Índice — Telos

> Leia só este arquivo no início da sessão. Abra uma nota apenas quando a linha dela importar para a tarefa.
> A fonte canônica é `docs/`; o vault resume e aponta.

## Estado atual
- **Fase:** pré-alfa; front React do simulador em PR para `development`.
- **Próximo passo:** usuário revisar; Henrique ver `CONTRATO_FRONT_BACK.md` (tag do motor movida).
- **Pendências / bloqueios:** nenhum ano 2027+ em `data/aliquotas/`; contas de usuário (bloqueiam publicação); ADRs quase todos ainda "proposta"; divergências em aberto.

## Orientações (como trabalhar neste projeto)
- [[orientacoes/regras-do-projeto]] — fontes, licenças, dados, fluxo de PR
- [[orientacoes/frontend]] — foco atual; ferramenta, sem excesso; aprovar antes de codar

## Decisões
- [[decisoes/0001-stack-inicial]] — Java 25, Spring Boot, PostgreSQL (2026-11-23)
- [[decisoes/0002-motor-oficial-rfb]] — motor isolado, tag fixada (2026-11-23)
- [[decisoes/0003-premissas-de-aliquotas]] — alíquotas como dado com fonte (2026-11-23)
- [[decisoes/0004-monolito-modular]] — um backend, quatro módulos (2026-11-23)
- [[decisoes/0005-criptografia-do-historico]] — AES-256-GCM na aplicação (2026-11-23)
- [[decisoes/0006-licencas-de-dependencias]] — EPL e duplas, a aprovar (2026-11-23)
- [[decisoes/0007-seguranca-api-e-banco]] — chave, limites, menor privilégio (2026-11-29)
- [[decisoes/0008-front-do-zero-e-acesso-publico]] — substituída pela 0009
- [[decisoes/0009-react-com-chave]] — React, chave mantida (2026-12-21)

## Contexto (arquitetura, stack, como rodar, onde fica cada coisa)
- [[contexto/visao-geral]] — produto, escopo, roadmap
- [[contexto/arquitetura]] — módulos, pastas, rotas
- [[contexto/motor-oficial]] — endpoints e comportamento 2026 x 2027+
- [[contexto/rodar-testar-operar]] — comandos, perfis, CI
- [[contexto/armadilhas-e-divergencias]] — o que engana no motor e nos docs

## Sessões recentes (só as 5 últimas; as antigas ficam na pasta)
- [[sessoes/2026-12-21]] — vault criado
