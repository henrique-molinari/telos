# Contrato entre frontend e backend

Data: 21/12/2026. Status: **proposta**, a aprovar por quem cuida do backend.

O frontend foi refeito do zero em `frontend/` (React, ADR-0008) e substitui a página de testes. A plataforma é uma página única, com **acesso por chave**. A simulação de um item usa a API atual; linha do tempo 2026 a 2033, comparação com a carga atual, preço e margem dependem das rotas abaixo.

Neste documento, **EXISTE** significa que foi lido no código e **PROPOSTO** significa que precisa ser criado. Nenhuma rota foi executada para escrever este texto.

## 1. O que fazer, por prioridade

| # | Tarefa | Bloqueia o quê | Seção |
|---|---|---|---|
| B2 | Configurar IP real atrás de proxy | limite de requisições por usuário | 4 |
| B3 | Devolver o total de tributos em `totals.total` | o destaque do resultado | 5.1 |
| B4 | `POST /api/v1/timelines` | a linha do tempo | 5.2 |
| B5 | `POST /api/v1/analyses` | comparação, preço e margem | 5.3 |
| B6 | Busca de NCM e NBS por descrição | preenchimento sem código | 5.4 |
| B7 | Cadastrar alíquotas oficiais de 2027+ quando publicadas | números de 2027+ sem digitação | 6 |
| B8 | Corrigir divergências dos documentos | nada | 7 |

## 2. Convenções (valem para todas as rotas)

- Base `/api/v1`. O frontend é servido na mesma origem; CORS continua fechado.
- Campos em inglês, camelCase. Códigos de erro e textos para o usuário em português.
- Dinheiro, quantidade e percentual: **string decimal com ponto** (`"1000.00"`, `"8.8"`). O frontend aceita `1.000,00` na tela e converte antes de enviar. O frontend **não soma nem calcula** valores.
- Datas em `AAAA-MM-DD`.
- Campo desconhecido no corpo é rejeitado (`fail-on-unknown-properties`). Não mudar nome de campo sem avisar.
- Campo opcional vazio é **omitido** pelo frontend.
- Erros em Problem Details: `type`, `title`, `status`, `detail`, `code`, e conforme o caso `errors[]`, `engineErrors[]`, `year`.
  - `errors[]` de validação: `{field, message}`. O `field` é o caminho JSON (ex.: `nominalRates.cbs`), para a mensagem aparecer no campo certo.
  - `engineErrors[]`: `{code, title, pointer, detail}`.
- Mensagens (`message`, `detail`, `simulationReasons`) são exibidas como chegam. Escrever para o empresário, sem jargão interno.
- A API não devolve 'total' hoje; a tela mostra CBS, IBS e IS separados até existir `totals.total`. A CSP atual (`default-src 'self'`) permanece: sem CDN, fonte externa, script ou estilo inline.

## 3. Nomenclatura: tela, campo e regra

| Na tela | Campo | Regra (EXISTE) |
|---|---|---|
| Data da operação | `taxEventDate` | obrigatório |
| Estado | `uf` | 2 letras maiúsculas |
| Município (busca por nome) | `municipalityCode` | inteiro IBGE, 1 a 9999999 |
| Produto (busca) | `ncm` | 8 dígitos; exatamente um entre `ncm` e `nbs` |
| Serviço (busca) | `nbs` | 9 dígitos |
| Situação tributária | `cst` | 3 dígitos |
| Classificação tributária | `cClassTrib` | 6 dígitos |
| Valor da operação | `amount` | ≥ 0; obrigatório sem `selectiveTax` |
| Quantidade | `quantity` | ≥ 0, opcional |
| Unidade | `unit` | até 10 letras ou números |
| Alíquota CBS | `nominalRates.cbs` | 0 a 100, até 4 casas |
| Alíquota IBS estadual | `nominalRates.ibsState` | idem |
| Alíquota IBS municipal | `nominalRates.ibsMunicipal` | idem |
| Imposto Seletivo, alíquotas | `nominalRates.is.adValorem`, `nominalRates.is.adRem` | idem |
| Imposto Seletivo, item | `selectiveTax.{cst, cClassTrib, amount, quantity, unit}` | todos obrigatórios se o bloco for enviado |

A lista de municípios é responsabilidade do frontend (arquivo estático gerado a partir de dados do IBGE, com fonte e data).

Termos usados na interface: **Simulação** (resultado com alíquota informada ou de 2027+), **Tributos estimados nesta operação** (nunca "você vai pagar"), **Carga atual** (tributos de hoje, informados pelo usuário), **Preço necessário**, **Margem**.

## 4. Acesso e limite de requisições (B2)

O acesso **continua com a chave** (`Authorization: Bearer`), como está no código. A página pede a chave, guarda só em
memória e trata 401 `NAO_AUTENTICADO`. Nada a mudar no backend.

**PROPOSTO (B2):** atrás de proxy, configurar `server.forward-headers-strategy` com proxy confiável. Sem isso, todos os
usuários dividem o mesmo limite. A resposta 429 (`LIMITE_EXCEDIDO`) já traz `Retry-After`, que a tela mostra como contagem.

As rotas novas da seção 5 também exigem a chave.

## 5. Rotas

### 5.0 EXISTE

| Método e rota | Resposta |
|---|---|
| `POST /simulations` | 201 `{id, createdAt, year, itemState, simulated, simulationReasons[], taxes, totals, errors[], assumptions[], engine, referenceDate, calculationMemory, legalNotice}` |
| `GET /simulations/{id}` | simulação ou 404 `SIMULACAO_NAO_ENCONTRADA` |
| `GET /assumptions[?year=]` | sem `year`: `{engineResolvedUntilYear, tableYears}`; com `year`: `{year, origin: ENGINE\|TABLE\|NONE, assumptions[], message?}` |
| `GET /engine/version` | `{version, databaseVersion, databaseDate, databaseDescription, environment}` |
| `GET /engine/classifications?date=` | CST com `codigo`, `descricao`, `classificacoesTributarias[{codigo, descricao}]` |
| `GET /legal-notice` | `{text}` |
| `GET /health` | `{status}` |

Detalhe do resultado: `taxes.cbs` e `taxes.ibs.{state, municipal}` têm `{base, rate, reductionPercent, effectiveRate, amount}`; `taxes.ibs.amount`; `taxes.is` tem `{base, rate, adRem, amount}`; `totals` tem `{baseCbsIbs, cbs, ibs, is}`; `itemState` é `CALCULADO`, `CALCULO_SIMULADO` ou `NAO_IMPLEMENTADO`.

Erros tratados pelo frontend: `ENTRADA_INVALIDA` (400), `PREMISSA_AUSENTE`, `ALIQUOTAS_NAO_PERMITIDAS`, `ALIQUOTAS_INCOMPLETAS`, `MOTOR_REJEITOU_ENTRADA` (422), `LIMITE_EXCEDIDO` (429), `MOTOR_FALHA`, `MOTOR_RESPOSTA_INVALIDA` (502), `MOTOR_INDISPONIVEL` (503), `MOTOR_TEMPO_ESGOTADO` (504), `ERRO_INTERNO` (500).

O frontend usa `assumptions?year=` para decidir se pede alíquotas: `ENGINE` esconde os campos, `TABLE` mostra os valores e a fonte, `NONE` torna os três obrigatórios.

### 5.1 PROPOSTO: `totals.total` (B3)

String com a soma dos tributos da operação (CBS + IBS + IS), calculada no backend com `BigDecimal`. `null` quando não houver valor calculado. Confirmar a regra de composição quando houver IS.

### 5.2 PROPOSTO: `POST /timelines` (B4)

Uma chamada para vários anos. Oito `POST /simulations` estourariam o limite de 30 escritas por minuto.

```json
{
  "operation": { "uf": "RS", "municipalityCode": 4314902, "ncm": "10063021", "cst": "000", "cClassTrib": "000001", "amount": "1000.00" },
  "years": [2026, 2027, 2028, 2029, 2030, 2031, 2032, 2033],
  "ratesByYear": { "2027": { "cbs": "1.0", "ibsState": "1.0", "ibsMunicipal": "1.0" } }
}
```

Os números do exemplo são fictícios. `operation` usa os mesmos campos da seção 3, sem `taxEventDate` e sem `nominalRates`. O backend define e documenta a data usada em cada ano.

```json
{
  "years": [
    { "year": 2026, "status": "OK", "simulated": false, "taxes": {}, "totals": {}, "assumptions": [], "simulationReasons": [] },
    { "year": 2028, "status": "SEM_ALIQUOTA", "problem": { "code": "PREMISSA_AUSENTE", "detail": "..." } }
  ],
  "engine": {}, "referenceDate": {}, "legalNotice": "..."
}
```

- `status`: `OK`, `SEM_ALIQUOTA`, `NAO_IMPLEMENTADO`, `ERRO`.
- Um ano com problema não derruba os outros (HTTP 200). Entrada inválida para todos os anos responde 400.
- `taxes`, `totals`, `assumptions`: mesmo formato de `/simulations`.
- **A VERIFICAR:** se o motor aceita datas até 2033 com a classificação escolhida.

**Aceite:** anos sem alíquota aparecem como `SEM_ALIQUOTA`, nunca com zero.

### 5.3 PROPOSTO: `POST /analyses` (B5)

Comparação com a carga atual, preço e margem. Vai em módulo próprio (ex.: `analysis`), nunca em `engine` (ADR-0004).

```json
{
  "operation": {},
  "ratesByYear": {},
  "currentBurden": { "pisCofinsPercent": "0.0", "ipiPercent": "0.0", "icmsIssPercent": "0.0" },
  "cost": "600.00",
  "desiredMarginPercent": "20.0"
}
```

A carga atual vem separada por grupo porque os tributos antigos saem em momentos diferentes (ver `docs/CONTEXTO_PROJETO.md`).

```json
{
  "years": [
    { "year": 2027, "status": "OK", "currentTaxes": "0.00", "newTaxes": "0.00", "remainingOldTaxes": "0.00",
      "difference": "0.00", "requiredPrice": "0.00", "marginAtCurrentPrice": "0.0", "explanation": "..." }
  ],
  "method": { "version": "1", "notes": ["premissas usadas"], "sources": [] },
  "legalNotice": "..."
}
```

`amount` da operação é o preço atual. `status` segue 5.2.

**Regras a definir antes de implementar, todas A VERIFICAR em fonte oficial** (o frontend não as assume):

1. Percentual de redução de cada tributo antigo em cada ano da transição.
2. Se cada tributo entra por dentro ou por fora do preço.
3. Tratamento de créditos (não cumulatividade). Se ficar de fora, declarar em `method.notes`.
4. Definição de margem (sobre o preço, líquida de quais tributos).
5. O que o campo `amount` contém hoje: preço com ou sem tributos.

**Aceite:** sem regra confirmada, o campo vem `null` com explicação; nunca um número estimado sem premissa declarada.

### 5.4 PROPOSTO: busca de NCM e NBS (B6)

`GET /catalog/ncm?q=arroz&limit=20` e `GET /catalog/nbs?q=...`, respondendo `[{ "code": "10063021", "description": "..." }]`. `q` com 3 ou mais caracteres, `limit` até 20. Informar fonte e data da tabela. **A VERIFICAR:** se os dados abertos do motor permitem busca por descrição.

Sugestão complementar: indicar quais `cClassTrib` se aplicam ao NCM ou NBS escolhido, se houver fonte oficial para isso.

## 6. Alíquotas de 2027 (B7)

`data/aliquotas/` não tem nenhum ano (só o `README.md`, que descreve o formato). O prazo citado lá para a resolução do Senado sobre a CBS (15/12/2026) já passou. Verificar a publicação em fonte oficial e cadastrar `2027.json`. Sem isso, o usuário precisa digitar as alíquotas.

## 7. Divergências encontradas (B8)

| Onde | Diz | Situação | Correção |
|---|---|---|---|
| `docs/decisoes/ADR-0001-stack-inicial.md` e tabelas do `README.md` | Spring Boot 4.1; 4.2.0 preterida; fim de suporte 31/07/2027 | `backend/pom.xml` usa 4.2.0 | Registrar a adoção da 4.2.0 no ADR, atualizar as tabelas e consultar o fim de suporte da 4.2 |
| `docs/CONTEXTO_PROJETO.md`, seção 5 | "não executei o motor" | `docs/API_MOTOR.md` e ADR-0002 registram a execução | Trocar o parágrafo por um ponteiro para `docs/API_MOTOR.md` |
| `README.md` e ADR-0007 | README aponta para `telos.guaxim.com`; ADR diz que a falta de contas bloqueia a publicação | O que está no ar **não foi conferido** | Conferir e alinhar |
| `docs/PRIVACIDADE.md` e `docs/API_MOTOR.md` | motor `offline` sem consultas externas para calcular; inferência de consulta de versão na inicialização | **A VERIFICAR** | Medir a saída de rede do motor, bloquear na hospedagem e ajustar o texto |

## 8. O que o frontend faz enquanto a rota não existe

A seção correspondente fica oculta em produção. Dados de exemplo só em desenvolvimento, identificados como fictícios.

## 9. Urgente: a tag do motor mudou (21/12/2026)

`git ls-remote` mostra a tag `1.7.2` do motor em `39363aa84103c6d58f7e8e76acb2f592691ec382`. O projeto fixa
`32df7196356e81f2df08e6023fc2b6dbc48036d3`, então **`docker compose ... --build` falha numa máquina sem a imagem**. A trava
funcionou como previsto. Antes de qualquer troca do pin, comparar os dois commits e rodar os testes golden.

Para os testes locais, a imagem foi construída com o commit fixado (`git fetch` pelo hash), sem alterar o repositório.
Essa forma de clonar também serve de correção em `engine/Dockerfile`, a critério do code owner.
