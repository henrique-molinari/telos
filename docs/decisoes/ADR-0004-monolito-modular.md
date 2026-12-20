# ADR-0004: Monólito modular no backend

- **Status:** proposta (a revisar)
- **Data:** 23/11/2026

## Contexto

O backend precisa de quatro responsabilidades bem separadas: falar com o motor oficial, guardar as premissas de alíquotas, executar o caso de uso de simulação (com histórico) e expor a API. O produto está no começo, é mantido por uma pessoa e o motor já é um serviço separado (ADR-0002). Microsserviços adicionais trariam custo de operação sem ganho agora.

## Decisão

Um único backend Spring Boot (pacote raiz `app.telos`), organizado em módulos internos com dependências em uma só direção:

| Módulo | Pacote | Responsabilidade | Depende de |
|---|---|---|---|
| `engine` | `app.telos.engine` | Adaptador do motor oficial: cliente HTTP com timeouts, DTOs do motor, mapeamento de estados e erros. Único ponto de contato com o motor. | nada da Telos |
| `assumptions` | `app.telos.assumptions` | Tabela de premissas (`data/aliquotas/`), validação na inicialização e decisão de origem das alíquotas (ADR-0003). | nada da Telos |
| `simulation` | `app.telos.simulation` | Caso de uso de simulação, resultado, aviso legal e histórico (PostgreSQL, criptografado em repouso). | `engine`, `assumptions` |
| `api` | `app.telos.api` | Controllers REST, validação de entrada, Problem Details, filtros de segurança. | `simulation`, `assumptions`, `engine` (só leitura de metadados) |

Regras: `engine` e `assumptions` não conhecem `simulation` nem `api`; nada fora de `engine` chama o motor; regra própria da Telos (por exemplo, comparação com a carga atual, nos próximos prompts) entra em módulo próprio, nomeado e documentado, e nunca dentro de `engine`.

## Alternativas consideradas

- **Microsserviços por módulo:** isolamento maior, mas operação e testes muito mais caros para o tamanho atual.
- **Pacote único sem fronteiras:** mais simples hoje, mas o adaptador do motor tende a vazar pelo código, o que contraria o ADR-0002.

## Consequências

- Um só artefato para implantar e um só banco.
- As fronteiras não são impostas pelo compilador. **A VERIFICAR:** adicionar teste de arquitetura (por exemplo ArchUnit, licença Apache-2.0) quando houver mais módulos.
- Se um módulo precisar escalar de forma independente, a separação por pacote facilita extraí-lo depois.
