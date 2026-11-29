# Política de segurança

## Como reportar uma vulnerabilidade

Não abra issue pública. Use o relato privado de vulnerabilidade do GitHub
(aba *Security* → *Report a vulnerability*) ou escreva ao responsável indicado em
`.github/CODEOWNERS`. Informe: o que foi encontrado, como reproduzir (sem dados reais)
e o impacto que você enxerga.

## Prazos de resposta

| Etapa | Prazo |
|---|---|
| Confirmação de recebimento | até 3 dias úteis |
| Avaliação de severidade | até 7 dias |
| Correção de falha crítica (alcançável ou já explorada) | até 24 h após confirmada |
| Correção de falha alta | até 7 dias |
| Correção de falha média | até 30 dias |

## Escopo

Backend, página estática, imagens e infraestrutura deste repositório. O motor oficial da
Receita Federal é código de terceiros: falhas nele devem ser reportadas ao projeto dele.

## O que o projeto já faz

- Segredos só por variável de ambiente; `.env` nunca é versionado.
- Histórico de simulações criptografado em repouso (AES-256-GCM).
- Varredura de segredos, SAST, dependências e workflows em todo PR (`.github/workflows/security.yml`).
