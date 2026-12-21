# ADR-0008: Frontend em React, TypeScript e Vite

- **Status:** proposta (stack aprovada por João; Dockerfile, pom e Dependabot aguardam revisão do code owner)
- **Data:** 21/12/2026

## Contexto

A página estática anterior era provisória. O ADR-0001 adiou React com TypeScript até haver telas além do formulário de
um item; a plataforma planejada (linha do tempo, preço e margem) é esse caso.

## Decisão

- Frontend em `frontend/`, com React, TypeScript e Vite, sem biblioteca de componentes, de estado ou de animação.
- Vite 7 sem plugin de React: o Vite 8 traz `lightningcss` (MPL-2.0) e o plugin traz `caniuse-lite` (CC-BY-4.0), fora da
  lista de licenças.
- Continua servido pelo backend, na mesma origem e sob a mesma CSP. O `backend/Dockerfile` ganha um estágio Node com
  imagem fixada por digest e `npm ci --ignore-scripts`.
- A chave de acesso continua como antes: digitada pelo usuário e mantida só em memória.
- Lista de municípios do IBGE em `frontend/public/municipios/`, carregada por UF.

## Alternativas consideradas

- **HTML, CSS e módulos JS sem build:** mais leve, descartada por decisão do autor.

## Consequências

- `npm run build` passa a ser pré-requisito de `./mvnw verify` e de rodar o backend fora do Docker com a página.
- Sem recarga rápida de componente no desenvolvimento (recarrega a página inteira).
- Dependências npm entram na revisão de licenças e no Dependabot.
