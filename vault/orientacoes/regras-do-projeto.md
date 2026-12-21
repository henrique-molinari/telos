---
tipo: orientacao
data: 2026-12-21
tags: [telos, orientacao]
---
# Regras do projeto

Origem: `README.md` e ADRs.

- Fato tributário só entra com fonte oficial e data; sem confirmação, marcar `A VERIFICAR`.
- Nunca inventar ou fixar alíquota no código; não reimplementar fórmulas do motor.
- Dependências só MIT, BSD, Apache-2.0 ou ISC; exceção exige ADR. Registrar em `docs/LICENCAS_TERCEIROS.md`.
- Testes e exemplos só com dados sintéticos; logs sem conteúdo da operação.
- Branch a partir de `development`, Conventional Commits em português (assunto até 72), `./mvnw verify`, PR para `development`; depois outro PR para `main`.
- Alguns caminhos têm code owner (`.github/CODEOWNERS`); se a revisão é obrigatória depende do ruleset do GitHub (não conferido).

**Por quê:** o resultado pode ser lido como parecer, e o produto é proprietário e lida com dado comercial.

**Como aplicar:** conferir esta lista antes de abrir PR.
