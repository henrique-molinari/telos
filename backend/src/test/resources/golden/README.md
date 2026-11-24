# Fixtures golden

Respostas reais do motor oficial da Receita Federal (Regime Regular, tag 1.7.2, commit 32df7196356e81f2df08e6023fc2b6dbc48036d3, banco V0073 de 2026-11-09), capturadas em 23/11/2026 (horário de Brasília) executando a imagem `telos-engine:1.7.2` construída por `engine/Dockerfile`.

| Arquivo | Origem |
|---|---|
| `exemplo-docs-operacao.json` | Entrada copiada do exemplo "Cálculo com observabilidade" de `docs/exemplos.md` do repositório do motor (tag 1.7.2). Os valores de alíquota dela são **exemplo de payload, não alíquota oficial**. |
| `exemplo-docs-observabilidade-resposta.json` | Resposta real do motor a essa entrada (`POST /api/calculadora/observabilidade/regime-geral`, HTTP 200, header `x-warning-dados-simulados: 6`). Confere com os valores publicados em `docs/exemplos.md`. |
| `operacao-2026-um-item.json` | Entrada sintética criada pela Telos (dados fictícios): 1 item, fato gerador 2026-06-10, sem alíquotas informadas. |
| `operacao-2026-um-item-resposta.json` | Resposta real do motor a essa entrada (`CALCULADO`, sem header de simulação). |

Quando o motor for atualizado, os testes `EngineGoldenIT` devem rodar e qualquer diferença deve ser registrada em `docs/API_MOTOR.md` antes de atualizar estes arquivos.
