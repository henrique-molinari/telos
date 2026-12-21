---
tipo: decisao
data: 2026-11-23
tags: [telos, decisao]
---
# 0006: Licenças fora da lista permissiva
Status: proposta (precisa de aprovação).

**Contexto:** algumas transitivas do Spring Boot e dos testes usam EPL-2.0, EDL ou licença dupla.

**Decisão:** aceitá-las sem modificação, escolhendo a opção permitida (tabela no ADR).

**Alternativas descartadas:** trocar o logging; proibir EPL (inviabiliza Spring Boot e JUnit).

**Consequências:** falta revisão jurídica; reavaliar em atualizações grandes.

ADR completo: `docs/decisoes/ADR-0006-licencas-nao-permissivas-em-dependencias.md`
