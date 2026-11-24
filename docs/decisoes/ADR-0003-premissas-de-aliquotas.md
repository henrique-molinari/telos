# ADR-0003: Tabela de premissas de alíquotas

- **Status:** proposta
- **Data:** 23/11/2026

## Contexto

O motor oficial só tem alíquotas de referência cadastradas para 2026. De 2027 em diante, a consulta retorna 404 e a operação enviada ao motor deve trazer `aliquotasNominais` (CBS, IBS estadual, IBS municipal e, para o IS, `adValorem` ou `adRem`). A regulamentação das alíquotas ainda está em andamento (por exemplo, a MP 1399/2026 do IS, `A VERIFICAR`). Alíquotas fixas no código ficariam erradas sem aviso.

## Decisão

1. A Telos mantém uma **tabela de premissas de alíquotas por ano**, como dados versionados (arquivos em `data/aliquotas/`), nunca como constantes no código.
2. Cada linha traz: ano, tributo, valor, **fonte oficial**, **data da fonte** e **status**: `definitiva` (publicada em norma vigente) ou `premissa` (estimativa ou proposta).
3. Para 2026, a Telos usa as alíquotas de referência do próprio motor.
4. O usuário pode **sobrescrever** premissas num cenário ("e se o IBS for X?"); o resultado mostra quais alíquotas foram usadas.
5. Resultado calculado com premissa é exibido como **simulação**, com o aviso correspondente. Se um ano não tem alíquota na tabela, o cálculo é bloqueado com mensagem clara; a Telos não chuta valores.
6. Os valores dos exemplos do repositório do motor são exemplos de payload, não alíquotas oficiais: não entram na tabela sem confirmação em fonte oficial.
7. A tarefa semanal de monitoramento sinaliza mudanças de norma que exijam atualizar a tabela.

## Motivos

- Transparência: o usuário vê de onde vem cada alíquota e se ela é definitiva.
- Segurança de manutenção: mudar uma alíquota é mudar dado, com histórico, e não código.
- Coerência com o princípio de estimativa: simulação rotulada.

## Alternativas consideradas

- **Constantes no código**: simples, mas esconde premissas e exige novo deploy a cada mudança.
- **Calcular só 2026 por enquanto**: reduziria a utilidade, pois a decisão do empresário depende de 2027 em diante.

## Consequências

- Governança dos dados: é preciso um responsável por revisar a tabela a cada mudança de norma.
- O formato exato dos arquivos e o esquema de validação serão definidos no marco M1.
