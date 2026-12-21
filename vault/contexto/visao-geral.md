---
tipo: contexto
data: 2026-12-21
tags: [telos, contexto]
---
# Visão geral

Calculadora tributária para empresários: estima **CBS**, **IBS** e **Imposto Seletivo (IS)** da Reforma Tributária com o motor oficial da Receita Federal. Produto proprietário da Guaxim (Henrique Molinari e João Augusto de Freitas), sem vínculo com órgãos públicos. Fonte: `docs/CONTEXTO_PROJETO.md` e `README.md`.

- **Público:** empresário de micro, pequena e média empresa; secundário: contador ou consultor.
- **Diferencial pretendido:** preço, margem, caixa e cenários na transição 2026 a 2033.
- **Princípios:** estimativa e nunca parecer; sem número inventado; alíquota só com fonte; dinheiro em `BigDecimal` e string decimal; privacidade por padrão.
- **Fora de escopo:** emitir ou transmitir documento fiscal, DANFSe, obrigações acessórias, classificação tributária, aconselhamento jurídico.

## Roadmap
- [x] M0: estrutura, motor em contêiner e adaptador
- [ ] M1: cálculo de um item (API, página e premissas prontas; faltam alíquotas oficiais de 2027+)
- [ ] M2: cenários, linha do tempo e comparação com a carga atual (informada pelo usuário)
- [ ] M3: preço e margem
- [ ] M4: fluxo de caixa
- [ ] M5: Simples Nacional e vários itens
- [ ] M6: contas e planos

## Decisões de produto em aberto
Regime do primeiro público (Regular ou Simples), modelo de negócio e hospedagem, INPI (marca e programa), política de privacidade e base legal.

Ver [[arquitetura]] e [[motor-oficial]].
