<div align="center">

<img src="docs/design/logo-telos.png" alt="Logo da Telos" width="280">

<br>

<img src="docs/design/nome-telos.png" alt="Telos" width="320">

<br>

### Descubra quanto a Reforma Tributária vai custar ao seu negócio, em português claro.

Simulação de **CBS**, **IBS** e **Imposto Seletivo** calculada pelo motor oficial de código aberto da Receita Federal.

<br>

![Status](https://img.shields.io/badge/status-pr%C3%A9--alpha-ff5b37?style=for-the-badge)
![Java](https://img.shields.io/badge/Java-25-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker%20Compose-ready-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![Licença](https://img.shields.io/badge/licen%C3%A7a-propriet%C3%A1ria-1d2733?style=for-the-badge)

*Do grego* télos*: finalidade, objetivo.*

<a href="https://telos.guaxim.com"><img src="https://img.shields.io/badge/ACESSAR%20O%20SITE-telos.guaxim.com-2563EB?style=for-the-badge&logo=googlechrome&logoColor=white" alt="Acessar o site da Telos"></a>

[Início rápido](#-início-rápido) · [API](#-api) · [Arquitetura](#-arquitetura) · [Premissas de alíquotas](#-premissas-de-alíquotas) · [Fluxo de contribuição](#-fluxo-de-contribuição)

</div>

---

> [!IMPORTANT]
> A Telos é um produto independente, sem vínculo com a Receita Federal, o Serpro, o Comitê Gestor do IBS ou qualquer órgão público. Os resultados são **estimativas**, não parecer contábil ou jurídico. Veja o [aviso legal](#-aviso-legal).

## Índice

- [Por que a Telos](#-por-que-a-telos)
- [O que já funciona](#-o-que-já-funciona)
- [Início rápido](#-início-rápido)
- [API](#-api)
- [Arquitetura](#-arquitetura)
- [Premissas de alíquotas](#-premissas-de-alíquotas)
- [Configuração](#-configuração)
- [Testes](#-testes)
- [Estrutura do repositório](#-estrutura-do-repositório)
- [Segurança e privacidade](#-segurança-e-privacidade)
- [Fluxo de contribuição](#-fluxo-de-contribuição)
- [Roadmap](#-roadmap)
- [Aviso legal](#-aviso-legal)
- [Licença](#-licença)
- [Fontes](#-fontes)

## 🎯 Por que a Telos

A Reforma Tributária do consumo troca um conjunto de tributos antigos por um novo modelo, com regras diferentes e uma transição de 2026 a 2033. Para quem toca uma empresa, as perguntas são práticas:

- Quanto vou pagar de CBS e de IBS sobre o que vendo?
- Meu preço continua dando a margem que preciso?
- Como isso muda o meu caixa durante a transição?

Hoje, responder isso exige planilhas, consultorias e muito jargão. A Telos apoia-se no **motor de cálculo oficial** publicado pela Receita Federal e traduz o resultado em números claros, sempre informando a versão do motor, a data de referência e as alíquotas usadas.

| Princípio | O que significa na prática |
|---|---|
| **Estimativa, nunca parecer** | Todo resultado traz o aviso legal, a versão do motor e a data de referência. |
| **Sem número inventado** | Se o motor não calcula ou falta alíquota, a Telos mostra o erro e **não preenche** valor. |
| **Alíquota só com fonte** | Nenhuma alíquota fixa no código; cada premissa tem fonte oficial, data e status. |
| **Dinheiro exato** | `BigDecimal` e valores trafegando como string decimal, nunca ponto flutuante. |
| **Privacidade por padrão** | Histórico cifrado em repouso, logs sem o conteúdo da operação. |

## ✅ O que já funciona

- Simulação de **CBS, IBS e IS de um item** pelo motor oficial, com memória de cálculo em texto.
- Motor oficial rodando **em contêiner próprio**, isolado e acessado só por um adaptador.
- **Tabela de premissas** de alíquotas versionada, validada na inicialização.
- Bloqueio claro (`PREMISSA_AUSENTE`) quando não há alíquotas para o ano.
- Rótulo **SIMULAÇÃO** em tudo que usa alíquotas informadas ou de 2027 em diante.
- Histórico de simulações no PostgreSQL, **cifrado em repouso** (AES-256-GCM).
- Página única em português (React), com o formulário e o resultado lado a lado.
- API REST com erros em *Problem Details* (RFC 9457) e OpenAPI/Swagger (este último só no perfil de desenvolvimento).

## 🚀 Início rápido

**Pré-requisitos:** Git, Docker com Compose v2 e internet na primeira construção (o motor é clonado e compilado dentro da imagem). JDK 25 só é necessário para rodar o Maven Wrapper fora do Docker.

**1. Configure o ambiente** (a partir da raiz do repositório):

```bash
cp infra/.env.example infra/.env
```

Edite `infra/.env` e preencha as quatro variáveis secretas:

```bash
openssl rand -hex 24      # POSTGRES_PASSWORD (senha do dono do banco, usada só pela migração)
openssl rand -hex 24      # TELOS_APP_DB_PASSWORD (senha do papel de menor privilégio da aplicação)
openssl rand -base64 32   # TELOS_DATA_ENCRYPTION_KEY (chave AES-256 do histórico; guarde-a em local seguro)
openssl rand -hex 32      # TELOS_API_TOKEN (chave de acesso à API, obrigatória no perfil prod)
```

**2. Suba tudo** (PostgreSQL, motor oficial e backend):

```bash
docker compose --env-file infra/.env -f infra/docker-compose.yml up -d --build
docker compose --env-file infra/.env -f infra/docker-compose.yml ps
```

Quando os três serviços estiverem `healthy`:

| Serviço | Endereço |
|---|---|
| Página de simulação | http://127.0.0.1:8080/ |
| API da Telos (saúde) | http://127.0.0.1:8080/api/v1/health |

Só o backend é publicado, e apenas em `127.0.0.1`. O PostgreSQL e o motor ficam na rede interna do Docker. O perfil padrão é `prod`: a API exige a chave de acesso (`Authorization: Bearer`) e o Swagger fica desligado. Na página, informe a chave no campo "Chave de acesso".

**Desenvolvimento** (Swagger da Telos em `/api/v1/docs` e Swagger do motor em `http://127.0.0.1:8081/api/swagger-ui.html`):

```bash
docker compose --env-file infra/.env -f infra/docker-compose.yml -f infra/docker-compose.dev.yml up -d --build
```

**3. Faça uma simulação:**

```bash
curl -X POST http://127.0.0.1:8080/api/v1/simulations \
  -H "Authorization: Bearer $TELOS_API_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "taxEventDate": "2026-06-10",
    "uf": "RS",
    "municipalityCode": 4314902,
    "ncm": "10063021",
    "cst": "000",
    "cClassTrib": "000001",
    "amount": "1000.00",
    "quantity": "1",
    "unit": "UN"
  }'
```

**4. Parar:**

```bash
docker compose --env-file infra/.env -f infra/docker-compose.yml down       # mantém o banco
docker compose --env-file infra/.env -f infra/docker-compose.yml down -v    # apaga o banco
```

## 🔌 API

Base: `/api/v1`. Valores monetários e alíquotas trafegam como **string decimal**. Erros seguem o padrão *Problem Details* com a propriedade `code`.

| Método | Caminho | Descrição |
|---|---|---|
| `POST` | `/simulations` | Simula CBS, IBS e IS de um item |
| `GET` | `/simulations/{id}` | Consulta uma simulação do histórico |
| `GET` | `/assumptions?year=` | Premissas de alíquotas de um ano (ou resumo dos anos cadastrados) |
| `GET` | `/engine/version` | Versão do motor e da base de dados dele |
| `GET` | `/engine/classifications?date=` | CST e cClassTrib vigentes na data (lista do motor) |
| `GET` | `/legal-notice` | Aviso legal curto, preenchido |
| `GET` | `/health` | Saúde do backend e do motor |

### Exemplo de resposta (2026, calculado pelo motor)

```json
{
  "year": 2026,
  "itemState": "CALCULADO",
  "simulated": false,
  "taxes": {
    "cbs": { "base": "1000.00", "rate": "0.90", "effectiveRate": "0.90", "amount": "9.00" },
    "ibs": {
      "state":     { "base": "1000.00", "rate": "0.10", "effectiveRate": "0.10", "amount": "1.00" },
      "municipal": { "base": "1000.00", "rate": "0.00", "effectiveRate": "0.00", "amount": "0.00" },
      "amount": "1.00"
    },
    "is": null
  },
  "totals": { "baseCbsIbs": "1000.00", "cbs": "9.00", "ibs": "1.00", "is": null },
  "engine": { "version": "1.7.2", "databaseVersion": "V0073" },
  "referenceDate": { "date": "2026-11-09", "origin": "ENGINE_DATABASE" },
  "legalNotice": "Estimativa calculada com o motor de código aberto da Receita Federal, na versão 1.7.2, ..."
}
```

A resposta completa inclui também `assumptions` (alíquotas usadas, com fonte e status), `simulationReasons`, `calculationMemory` e `errors`.

### Estados do item e erros

| Situação | Resposta |
|---|---|
| `CALCULADO` | HTTP 201 com os valores |
| `CALCULO_SIMULADO` | HTTP 201, `simulated: true` e os motivos em `simulationReasons` |
| `NAO_IMPLEMENTADO` | HTTP 201 sem valores: o motor ainda não cobre o item e a Telos não cria regra própria |
| Entrada recusada pelo motor | HTTP 422 `MOTOR_REJEITOU_ENTRADA`, com os erros do motor em `engineErrors` |
| Ano sem alíquotas e sem alíquotas informadas | HTTP 422 `PREMISSA_AUSENTE`, **sem chamar o motor** |
| Alíquotas informadas em 2026 | HTTP 422 `ALIQUOTAS_NAO_PERMITIDAS` (o motor usa as dele) |
| Corpo vazio ou inválido | HTTP 400 `ENTRADA_INVALIDA` |
| Motor fora do ar ou lento | HTTP 503 `MOTOR_INDISPONIVEL` ou 504 `MOTOR_TEMPO_ESGOTADO` |

Para fatos geradores de **2027 em diante**, informe `nominalRates` (`cbs`, `ibsState`, `ibsMunicipal`, em %) quando não houver premissa cadastrada. O resultado é sempre exibido como simulação. O contrato completo está no Swagger e os detalhes do motor em [`docs/API_MOTOR.md`](docs/API_MOTOR.md).

## 🏗 Arquitetura

```mermaid
flowchart LR
  U[Usuário] --> W[Página web]
  W --> A[API Telos]
  A --> S[Simulação]
  S --> P[Premissas de alíquotas]
  S --> M[Adaptador do motor]
  M --> R[Motor oficial RFB<br/>contêiner isolado]
  S --> D[(PostgreSQL<br/>histórico cifrado)]
```

Monólito modular em Java 25 e Spring Boot, com dependências em uma só direção ([ADR-0004](docs/decisoes/ADR-0004-monolito-modular.md)):

| Módulo | Responsabilidade |
|---|---|
| `engine` | Adaptador do motor oficial: cliente HTTP com timeouts, DTOs, estados e erros. Único ponto de contato com o motor. |
| `assumptions` | Tabela de premissas de alíquotas e decisão de onde vêm as alíquotas de cada simulação. |
| `simulation` | Caso de uso de simulação, resultado, aviso legal e histórico cifrado. |
| `api` | Controllers REST, validação de entrada, *Problem Details* e filtros de segurança. |

O motor oficial roda como serviço separado em contêiner. A Telos **não reimplementa as fórmulas** dele ([ADR-0002](docs/decisoes/ADR-0002-motor-oficial-rfb.md)); a imagem é construída a partir da tag fixada `1.7.2`, com conferência do commit no build.

| Camada | Tecnologia |
|---|---|
| Backend | Java 25, Spring Boot 4.1, Maven Wrapper |
| Banco | PostgreSQL 17, migrações com Flyway |
| Motor de cálculo | Motor oficial da Receita (Regime Regular), em contêiner |
| Frontend | React, TypeScript e Vite, servido pelo backend ([ADR-0008](docs/decisoes/ADR-0008-frontend-react.md)) |
| Infraestrutura | Docker Compose |

## 📊 Premissas de alíquotas

O motor oficial só tem alíquotas de referência para **2026**. De 2027 em diante elas precisam ser informadas em cada cálculo. A Telos resolve isso antes de chamar o motor ([ADR-0003](docs/decisoes/ADR-0003-premissas-de-aliquotas.md)):

| Fato gerador | Alíquotas vêm de | Resultado |
|---|---|---|
| Até 2026 | Do próprio motor | Calculado; informar alíquotas é recusado |
| 2027 em diante, com alíquotas na requisição | Da requisição (premissa) | **Simulação** |
| 2027 em diante, sem alíquotas, ano na tabela | De [`data/aliquotas/{ano}.json`](data/aliquotas/README.md) | **Simulação** |
| 2027 em diante, sem alíquotas e ano fora da tabela | Nenhuma | `PREMISSA_AUSENTE`: a Telos não chuta valor |

Cada premissa traz **fonte oficial, data e status** (`definitiva` ou `premissa`) e é validada na inicialização: arquivo inválido impede a aplicação de subir. Hoje nenhum ano de 2027 em diante está cadastrado, porque os valores ainda dependem de norma publicada.

## ⚙️ Configuração

Todas as variáveis ficam em `infra/.env`, que **nunca é versionado**. O modelo sem valores está em [`infra/.env.example`](infra/.env.example).

| Variável | Obrigatória | Para que serve |
|---|---|---|
| `POSTGRES_DB`, `POSTGRES_USER` | sim | Banco de dados |
| `POSTGRES_PASSWORD` | sim | Senha do dono do banco (usada só pela migração) |
| `TELOS_APP_DB_PASSWORD` | sim | Senha do papel `telos_app` (mínimo de 16 caracteres, só `[A-Za-z0-9+/=_.-]`) |
| `TELOS_DATA_ENCRYPTION_KEY` | sim | Chave AES-256 (32 bytes em base64) do histórico |
| `TELOS_API_TOKEN` | sim | Chave de acesso à API (mínimo de 32 caracteres) |
| `TELOS_PROFILE` | não | `prod` (padrão) ou `dev` |
| `TELOS_PORT` | não | Porta local do backend (padrão 8080) |
| `ENGINE_TAG`, `ENGINE_COMMIT` | não | Tag e commit do motor, conferidos no build |
| `ENGINE_DEBUG_PORT` | não | Porta de depuração do motor (só com `docker-compose.dev.yml`; padrão 8081) |

Propriedades da aplicação, sem variável dedicada: `telos.retention.days` (padrão 90, `0` desliga), `telos.security.read-per-minute` (240) e `telos.security.write-per-minute` (30). Rotação da chave de criptografia, backup e restauração: [`docs/OPERACAO.md`](docs/OPERACAO.md).

## 🧪 Testes

No `frontend/` (Node 24): `npm ci`, `npm test` e `npm run build`. Com o backend no ar, `npm run dev` serve a página com
recarga e encaminha `/api` para `127.0.0.1:8080`. O build é pré-requisito do `./mvnw verify`.

A partir de `backend/`, com `JAVA_HOME` apontando para o JDK 25:

```bash
./mvnw test      # testes rápidos, sem Docker
./mvnw verify    # inclui os testes de integração (tag "integration")
```

Os testes de integração usam **PostgreSQL e o motor oficial reais**, em contêiner, via Testcontainers, e incluem testes *golden* que reproduzem os exemplos publicados pelo próprio motor. Se a imagem `telos-engine:1.7.2` já existir localmente, ela é reaproveitada; caso contrário é construída de `engine/Dockerfile`, o que demora na primeira vez.

## 📁 Estrutura do repositório

```text
telos/
├── backend/     API em Java (Spring Boot)
├── frontend/    Página em React (npm run dev | test | build)
├── engine/      Dockerfile do motor oficial da Receita
├── data/        Premissas de alíquotas versionadas (data/aliquotas/)
├── infra/       Docker Compose e .env.example
├── docs/        Contexto, aviso legal, licenças de terceiros, API do motor e ADRs
├── LICENSE
└── README.md
```

As decisões de arquitetura estão em [`docs/decisoes/`](docs/decisoes/) e as licenças de terceiros em [`docs/LICENCAS_TERCEIROS.md`](docs/LICENCAS_TERCEIROS.md).

## 🔒 Segurança e privacidade

- Dados de empresas (CNPJ, faturamento, notas, preços) são tratados como **sensíveis**; use sempre dados sintéticos em testes e exemplos.
- Histórico cifrado em repouso com AES-256-GCM, com identificador de chave, contexto autenticado por linha e coluna e rotação ([ADR-0005](docs/decisoes/ADR-0005-criptografia-em-repouso-do-historico.md), [ADR-0007](docs/decisoes/ADR-0007-controles-de-seguranca-da-api-e-do-banco.md)); logs não registram o conteúdo da operação.
- API com chave de acesso obrigatória em produção, limite de requisições por endereço, limite real de corpo (16 KB, inclusive em transferência em pedaços), CORS fechado e cabeçalhos de segurança (CSP restritiva, `no-store` na API).
- SQL sempre parametrizado; a aplicação usa um papel de banco sem DROP, ALTER nem criação de objetos, com `statement_timeout`.
- Contêineres não-root, sistema de arquivos somente leitura, sem capacidades, imagens fixadas por digest.
- Retenção de 90 dias do histórico, backup cifrado com restauração testada ([`docs/OPERACAO.md`](docs/OPERACAO.md)); inventário de dados em [`docs/PRIVACIDADE.md`](docs/PRIVACIDADE.md) e plano de incidente em [`docs/INCIDENTES.md`](docs/INCIDENTES.md).
- Segredos e variáveis de ambiente **nunca** vão para o repositório; todo PR passa por varredura de segredos, SAST, dependências e workflows.
- Sem telemetria nem envio de dados a terceiros.
- Para reportar uma vulnerabilidade da Telos, veja [`SECURITY.md`](SECURITY.md). As do motor oficial devem ser reportadas ao repositório dele.

**Fim de suporte dos componentes** (consultado no [endoflife.date](https://endoflife.date) em 29/11/2026):

| Componente | Versão | Fim de suporte |
|---|---|---|
| Spring Boot | 4.1 | **31/07/2027** (planejar a atualização para a linha seguinte) |
| Eclipse Temurin (Java) | 25 | 30/09/2033 |
| PostgreSQL | 17 | 08/11/2029 |
| Ubuntu (base das imagens) | 24.04 | 31/05/2029 |

O que ainda é manual e precisa de decisão humana: cofre de segredos para as chaves, TLS entre os serviços em implantação com mais de um host e contas de usuário com dono do dado (ver ADR-0007).

## 🤝 Fluxo de contribuição

| Branch | Papel |
|---|---|
| `main` | Código revisado e estável |
| `development` | Integração: recebe as mudanças para análise antes de ir à `main` |

1. Crie sua branch a partir de `development` e faça **commits pequenos** em [Conventional Commits](https://www.conventionalcommits.org/pt-br/) em português (`feat`, `fix`, `docs`, `test`, `chore`, `refactor`; assunto no imperativo, até 72 caracteres, corpo explicando o porquê).
2. Rode `./mvnw verify` em `backend/`.
3. Abra um **Pull Request para `development`**. O modelo em [`.github/pull_request_template.md`](.github/pull_request_template.md) é preenchido automaticamente: resumo, tipo, módulos afetados, como verificar, checklist, riscos e o que não foi verificado.
4. Depois da análise, `development` é incorporada à `main` por outro Pull Request.

Regras do projeto: fatos tributários só entram com **fonte oficial e data**; o que não foi confirmado fica marcado como `A VERIFICAR`; dependências só com licença permissiva (MIT, BSD, Apache-2.0, ISC), registradas em `docs/LICENCAS_TERCEIROS.md`.

## 🗺 Roadmap

- [x] Documentação inicial, aviso legal e licença
- [x] **M0, fundação:** estrutura, motor oficial em contêiner e adaptador
- [ ] **M1, cálculo de um item:** API, página e premissas prontas; falta cadastrar alíquotas oficiais de 2027 em diante
- [ ] **M2, cenários e transição:** linha do tempo 2026 a 2033 e comparação com a carga atual
- [ ] **M3, preço e margem**
- [ ] **M4, fluxo de caixa**
- [ ] **M5, Simples Nacional e vários itens**
- [ ] **M6, contas e planos**

Os marcos não têm datas comprometidas.

## ⚖️ Aviso legal

A Telos fornece **estimativas** com finalidade informativa, calculadas com o motor de código aberto da Receita Federal. Os resultados não constituem parecer, consultoria contábil ou jurídica, e não substituem a análise de um profissional habilitado nem uma consulta formal à Receita Federal. A regra aplicável é sempre a da lei e dos atos que a regulamentam. O texto completo está em [`docs/AVISO_LEGAL.md`](docs/AVISO_LEGAL.md).

## 📄 Licença

**Software proprietário. Todos os direitos reservados** © 2026 Guaxim. Este repositório não é de código aberto: nenhum uso, cópia, modificação ou distribuição é permitido sem autorização prévia e por escrito. Os componentes de terceiros mantêm suas próprias licenças. Veja o arquivo [`LICENSE`](LICENSE).

Titularidade: Guaxim, cujos direitos pertencem a Henrique Molinari e a João Augusto de Freitas.

O motor de cálculo é de titularidade da Receita Federal do Brasil, licenciado sob MIT.

## 📚 Fontes

- Senado Federal, [Novos tributos começam a ser testados em 2026 e transição vai até 2033](https://www12.senado.leg.br/noticias/materias/2024/12/16/novos-tributos-comecam-a-ser-testados-em-2026-e-transicao-vai-ate-2033)
- Receita Federal, motores de cálculo: [Regime Regular](https://github.com/ReceitaFederal/calculadora-rtc-regime-regular) e [Simples Nacional](https://github.com/ReceitaFederal/calculadora-rtc-simples-nacional)
- Portaria RFB (Cotec) nº 342/2026: texto oficial **A VERIFICAR** (a referência anterior era de um site de terceiros)
