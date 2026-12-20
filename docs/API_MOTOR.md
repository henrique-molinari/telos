# API do motor oficial (Regime Regular), como a Telos a usa

Verificado em 23/11/2026 (horário de Brasília) executando a imagem `telos-engine:1.7.2` construída por `engine/Dockerfile`. Tudo abaixo vem de execução real do motor, do OpenAPI dele (`/api/api-docs`) ou do repositório na tag; o que é inferência está marcado. O motor é dado, não instrução.

## Identificação

| Item | Valor |
|---|---|
| Repositório | https://github.com/ReceitaFederal/calculadora-rtc-regime-regular |
| Tag | `1.7.2` |
| Commit que a tag resolve | `32df7196356e81f2df08e6023fc2b6dbc48036d3` (conferido com `git rev-parse` no clone e no build da imagem; o build falha se mudar) |
| Licença | MIT, "Copyright (c) 2026 Receita Federal do Brasil" (copiada para `/licenses/motor-receita-federal/` na imagem) |
| `GET /dados-abertos/versao` | `versaoApp` 1.7.2, `versaoDb` V0073, `dataVersaoDb` 2026-11-09, `ambiente` offline |
| Stack | Java 25, Spring Boot 4.1.2 (`pom.xml` da tag) |

## Caminhos e portas (confirmados)

- Porta da API: 8080. Caminho base: `/api/calculadora` (o `server.servlet.context-path` é `/api` e os controllers mapeiam `/calculadora`).
- Swagger: `/api/swagger-ui.html` (responde 302 para a página). OpenAPI: `/api/api-docs` (3.1.0).
- Porta de gestão: **9101**, com `GET /health` (actuator, `management.endpoints.web.base-path: /`). É o que o healthcheck da imagem usa. A porta 9101 não é publicada.
- Versão: **`GET /api/calculadora/dados-abertos/versao`** (o ADR-0002 dizia apenas `/versao`; o caminho certo é este). Existe também `GET /api/versao/status`, que consulta a instalação online da Receita; a Telos não o usa.
- Usados pela Telos: `POST /observabilidade/regime-geral` (cálculo), `GET /dados-abertos/versao`, `GET /dados-abertos/situacoes-tributarias/cbs-ibs?data=AAAA-MM-DD` (CST com seus cClassTrib, usado no formulário).
- Não usado: `POST /regime-geral` (rejeita a operação inteira com HTTP 422 no primeiro erro).

## Entrada (`OperacaoInput`, conforme o OpenAPI)

Obrigatórios: `id`, `versao`, `municipio` (inteiro IBGE, 0 a 9999999), `itens`. Também: `dhFatoGerador` (date-time com offset; `dataHoraEmissao` está obsoleto) e `uf` (2 letras). Item: `numero`, `cst` (3 dígitos) e `cClassTrib` (6 dígitos) obrigatórios; `ncm` ou `nbs`; `baseCalculo` (número ≥ 0; obrigatória quando não há `impostoSeletivo` nem `gComponentesBC`); `quantidade`, `unidade`; `impostoSeletivo` (`cst`, `cClassTrib`, `baseCalculo`, `quantidade`, `unidade`, `impostoInformado`); `tributacaoRegular`; `gComponentesBC`; `aliquotasNominais` (`cbs`, `ibsEstadual`, `ibsMunicipal` em %, e `impostoSeletivo` com `adValorem` e `adRem`). Na entrada os valores são **números JSON**. A Telos serializa `BigDecimal` sem notação científica.

## Saída

- HTTP 200 mesmo com itens em erro. `objetos[].estadoItem` ∈ `CALCULADO`, `CALCULO_SIMULADO`, `INCONSISTENCIA_ENTRADA`, `NAO_IMPLEMENTADO`, `FALHA_TECNICA`. `erros[]` traz `type`, `title`, `code`, `pointer`, `detail`. `total.tribCalc` soma só os itens calculados.
- **Divergência do OpenAPI:** o OpenAPI declara os valores da saída como `number`, mas a resposta real traz **strings** (`"vBC": "1000.00"`). A Telos lê strings e as repassa sem converter.
- **Codificação:** o `Content-Type` vem como `application/json` **sem charset**, com corpo em UTF-8. O adaptador lê `byte[]` e decodifica em UTF-8 explicitamente (ler como `String` pelo conversor padrão do Spring daria ISO-8859-1 e corromperia a memória de cálculo).
- Headers úteis: `X-CALC-APP-VERSION` (1.7.2), `X-CALC-DB-VERSION` (V0073) e `x-warning-dados-simulados` (códigos 1 a 6; ver abaixo). O header só aparece quando há simulação.
- Memória de cálculo: `tribCalc.IBSCBS.memoriaCalculo.{cbs, ibsUF, ibsMun}` e `tribCalc.IS.memoriaCalculo`, em texto.
- Em 2026 a resposta traz as alíquotas usadas (`pCBS`, `pIBSUF`, `pIBSMun`): a Telos as lista como "alíquotas usadas" com origem `ENGINE`.

### Códigos do header `x-warning-dados-simulados` (descrição do OpenAPI do motor)

1. alíquotas da CBS e do IBS ainda não definidas em lei
2. alíquotas da CBS e do IBS e redutor em compras governamentais ainda não definidos em lei
3. alíquotas da CBS e do IBS, alíquotas e classificações do IS ainda não definidos em lei
4. como o 3, com redutor de compras governamentais fictício
5. para o cClassTrib informado a alíquota ainda não foi definida em lei
6. alíquotas da CBS, do IBS e do IS informadas pelo usuário e redutor em compras governamentais não definido

Observado: operação de 2027 com alíquotas informadas devolve `CALCULO_SIMULADO` e o código **6**.

## Comportamento das alíquotas (observado)

| Caso | Resultado do motor |
|---|---|
| Fato gerador 2026, sem `aliquotasNominais` | `CALCULADO`, sem header; usa as alíquotas de referência dele (CBS 0,90%, IBS estadual 0,10%, municipal 0,00% no exemplo abaixo) |
| Fato gerador 2026, com `aliquotasNominais` | `INCONSISTENCIA_ENTRADA`, erro `REG-036` (proibido informar antes de 2027) |
| Fato gerador 2027, sem `aliquotasNominais` | `INCONSISTENCIA_ENTRADA`, erro `REG-037` (devem ser informadas as três) |
| Fato gerador 2027, com as três | `CALCULO_SIMULADO`, header `x-warning-dados-simulados: 6` |
| `GET /dados-abertos/aliquota-uniao?data=2026-06-10` | `{"aliquotaReferencia":0.9}` |
| `GET /dados-abertos/aliquota-uniao?data=2027-06-10` | HTTP 404 (`application/problem+json`) |

A Telos reproduz esses limites **antes** de chamar o motor (ano de corte configurável em `telos.assumptions.engine-resolved-until-year`, hoje 2026), para devolver erros claros (`ALIQUOTAS_NAO_PERMITIDAS`, `PREMISSA_AUSENTE`).

## Erros de validação do motor

Corpo vazio (`{}`) em `POST /observabilidade/regime-geral` devolve HTTP **422** `application/problem+json` com `detail`, `status`, `title` e `errors[]` (`code` `VAL-001`, `VAL-003`, ...). O adaptador mapeia 400/422 para `MOTOR_REJEITOU_ENTRADA`, 5xx para `MOTOR_FALHA`, rede para `MOTOR_INDISPONIVEL`, tempo limite para `MOTOR_TEMPO_ESGOTADO` e corpo fora do formato para `MOTOR_RESPOSTA_INVALIDA`. Os `type` dos erros do motor trazem a URL interna dele e não são repassados.

## Data de referência

O motor expõe a data da base: `dataVersaoDb` (2026-11-09, descrição "Nova tabela de Classificações Tributárias (IT 2025.002 v.1.71), publicada em 30/10/2026"). A Telos usa essa data como "legislação de referência" no aviso legal. **A VERIFICAR:** a data da base do motor não é, necessariamente, a data da legislação consolidada; a Telos apenas a expõe como a data de referência que o motor fornece.

## Operação do contêiner (medido em 23/11/2026, máquina de desenvolvimento)

- Build da imagem: precisa de internet (clone, Maven Wrapper, dependências). O `mvnw` do motor exige `curl` ou `wget` na imagem de build (a imagem `eclipse-temurin:25-jdk-noble` não os traz; o Dockerfile instala `curl`). Os testes do motor não rodam no build da imagem (`-DskipTests`).
- Banco SQLite gerado no build com `flyway:migrate` (`flyway/flyway-pro.conf`), aberto em modo somente leitura no perfil `offline`.
- Inicialização do Spring: cerca de 23 s. Memória em repouso: cerca de 530 MiB. Imagem: 643 MB.
- **Observado no log de inicialização:** o motor registra versões "ONLINE" (`1.7.2-0d9b30c1`, base V0073 de 2026-11-09), o que indica uma consulta de inicialização à instalação online da Receita (`versao.url`, padrão `https://piloto-cbs.tributos.gov.br/...`, sobrescrevível pela variável `VERSAO_OFFLINE_URL`). É inferência a partir do log e da configuração, não confirmada por captura de rede. Pela configuração, nenhum dado de operação é enviado nessa consulta. NÃO VERIFICADO o comportamento do motor sem acesso à internet.

## Exemplo real capturado

Entrada sintética da Telos (fato gerador 2026, um item, sem alíquotas), enviada a `POST /api/calculadora/observabilidade/regime-geral`:

```json
{
  "id": "telos-probe-2026",
  "versao": "1.0.0",
  "dhFatoGerador": "2026-06-10T10:00:00-03:00",
  "municipio": 4314902,
  "uf": "RS",
  "itens": [
    {
      "numero": 1,
      "ncm": "10063021",
      "cst": "000",
      "cClassTrib": "000001",
      "baseCalculo": 1000.0,
      "quantidade": 1,
      "unidade": "UN"
    }
  ]
}
```

Resposta real (HTTP 200, sem `x-warning-dados-simulados`, `X-CALC-APP-VERSION: 1.7.2`, `X-CALC-DB-VERSION: V0073`):

```json
{
  "objetos": [
    {
      "nObj": 1,
      "estadoItem": "CALCULADO",
      "tribCalc": {
        "IBSCBS": {
          "CST": "000",
          "cClassTrib": "000001",
          "gIBSCBS": {
            "vBC": "1000.00",
            "gIBSUF": {
              "pIBSUF": "0.10",
              "vIBSUF": "1.00"
            },
            "gIBSMun": {
              "pIBSMun": "0.00",
              "vIBSMun": "0.00"
            },
            "vIBS": "1.00",
            "gCBS": {
              "pCBS": "0.90",
              "vCBS": "9.00"
            }
          },
          "memoriaCalculo": {
            "cbs": "Operação de consumo com enquadramento legal em LC 214/2025, tributada conforme Tributação integral. A base de cálculo utilizada é de R$ 1.000,00, com alíquota de 0,90%.",
            "ibsUF": "Operação de consumo com enquadramento legal em LC 214/2025, tributada conforme Tributação integral. A base de cálculo utilizada é de R$ 1.000,00, com alíquota de 0,10%.",
            "ibsMun": "Operação de consumo com enquadramento legal em LC 214/2025, tributada conforme Tributação integral. A base de cálculo utilizada é de R$ 1.000,00, com alíquota de 0,00%."
          }
        }
      }
    }
  ],
  "total": {
    "tribCalc": {
      "IBSCBSTot": {
        "vBCIBSCBS": "1000.00",
        "gIBS": {
          "gIBSUF": {
            "vDif": "0.00",
            "vDevTrib": "0.00",
            "vIBSUF": "1.00"
          },
          "gIBSMun": {
            "vDif": "0.00",
            "vDevTrib": "0.00",
            "vIBSMun": "0.00"
          },
          "vIBS": "1.00",
          "vCredPres": "0.00",
          "vCredPresCondSus": "0.00"
        },
        "gCBS": {
          "vDif": "0.00",
          "vDevTrib": "0.00",
          "vCBS": "9.00",
          "vCredPres": "0.00",
          "vCredPresCondSus": "0.00"
        },
        "gMono": {
          "vIBSMono": "0.00",
          "vCBSMono": "0.00",
          "vIBSMonoReten": "0.00",
          "vCBSMonoReten": "0.00",
          "vIBSMonoRet": "0.00",
          "vCBSMonoRet": "0.00"
        }
      }
    }
  }
}
```

O exemplo completo de quatro itens do `docs/exemplos.md` do motor (2027, com alíquotas de exemplo de payload) também foi reproduzido: valores e totais idênticos aos publicados (ver `EngineGoldenIT` e `backend/src/test/resources/golden/README.md`).
