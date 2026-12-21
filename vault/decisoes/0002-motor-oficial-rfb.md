---
tipo: decisao
data: 2026-11-23
tags: [telos, decisao]
---
# 0002: Motor oficial da Receita
Status: proposta; execução do motor confirmada.

**Contexto:** a Receita publicou o motor (MIT), sem imagem oficial, suporte ou efeito normativo.

**Decisão:** motor como serviço isolado, em tag fixada, acessado só por `engine/`, com testes golden; a Telos não reimplementa fórmulas nem preenche valor quando há erro.

**Alternativas descartadas:** embutir no mesmo processo (acopla versões e não há artefato publicado).

**Consequências:** a Telos mantém a imagem; atualização só por PR, rodando os golden. Ver [[motor-oficial]].

ADR completo: `docs/decisoes/ADR-0002-motor-oficial-rfb.md`
