---
tipo: contexto
data: 2026-12-21
tags: [telos, contexto]
---
# Motor oficial (Regime Regular)

Detalhes e exemplo real em `docs/API_MOTOR.md`. Ver [[0002-motor-oficial-rfb]].

- Tag `1.7.2`, commit `32df7196356e81f2df08e6023fc2b6dbc48036d3` (o build falha se mudar). Licença MIT, manter o copyright.
- Base `/api/calculadora`, porta 8080; saúde na 9101. A Telos usa `POST /observabilidade/regime-geral`, `GET /dados-abertos/versao` e `GET /dados-abertos/situacoes-tributarias/cbs-ibs?data=`.
- `POST /observabilidade/...` responde 200 mesmo com item em erro: olhar `estadoItem`.
- **2026:** usa as alíquotas dele; informar alíquotas dá `REG-036`.
- **2027+:** exige as três (`cbs`, `ibsEstadual`, `ibsMunicipal`), senão `REG-037`; sai `CALCULO_SIMULADO`.
- O ano de corte é `telos.assumptions.engine-resolved-until-year` (2026).

Armadilhas de formato em [[armadilhas-e-divergencias]].
