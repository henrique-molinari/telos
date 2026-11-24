<div align="center">

# Telos

**Descubra quanto a Reforma Tributária vai custar ao seu negócio, em português claro.**

![Status](https://img.shields.io/badge/status-pr%C3%A9--alpha-orange)
![Licença](https://img.shields.io/badge/licen%C3%A7a-propriet%C3%A1ria-red)
![Foco](https://img.shields.io/badge/foco-CBS%20%C2%B7%20IBS%20%C2%B7%20IS-1f6feb)

*Do grego* télos*: finalidade, objetivo.*

</div>

---

## Índice

- [Sobre](#sobre)
- [O problema](#o-problema)
- [Como a Telos ajuda](#como-a-telos-ajuda)
- [Como funciona](#como-funciona)
- [Funcionalidades](#funcionalidades)
- [A Reforma Tributária em 1 minuto](#a-reforma-tribut%C3%A1ria-em-1-minuto)
- [O motor de cálculo oficial](#o-motor-de-c%C3%A1lculo-oficial)
- [Arquitetura e stack](#arquitetura-e-stack)
- [Estrutura do repositório](#estrutura-do-reposit%C3%B3rio)
- [Status e roadmap](#status-e-roadmap)
- [Como rodar](#como-rodar)
- [Aviso legal](#aviso-legal)
- [Privacidade e LGPD](#privacidade-e-lgpd)
- [Convenções de desenvolvimento](#conven%C3%A7%C3%B5es-de-desenvolvimento)
- [Licença](#licen%C3%A7a)
- [Fontes](#fontes)

## Sobre

A Telos é uma calculadora tributária inteligente que ajuda empresários a descobrirem, de forma simples e automática, quanto vão pagar nos novos impostos da Reforma Tributária: **CBS**, **IBS** e **Imposto Seletivo (IS)**.

Ela se apoia no motor de cálculo oficial, de código aberto, publicado pela Receita Federal, e traduz a complexidade das novas leis em números claros. Sem precisar dominar o jargão contábil, o empreendedor simula cenários reais do seu negócio, visualiza o impacto no fluxo de caixa durante a transição e toma decisões mais seguras sobre preços e margens de lucro.

> A Telos é um produto independente. Não tem vínculo com a Receita Federal, o Serpro, o Comitê Gestor do IBS ou qualquer órgão público. Seus resultados são estimativas, não parecer. Veja o [aviso legal](#aviso-legal).

## O problema

A Reforma Tributária do consumo troca um conjunto de tributos antigos por um novo modelo, com regras diferentes, regimes de transição de 2026 a 2033 e uma legislação extensa. Para quem toca uma empresa, as perguntas são práticas:

- Quanto vou pagar de CBS e de IBS sobre o que vendo?
- Meu preço continua dando a margem que preciso?
- Como isso muda o meu caixa enquanto a transição acontece?

Hoje, responder isso exige planilhas, consultorias e muito jargão.

## Como a Telos ajuda

- **Números claros**: o valor de cada tributo por produto ou serviço, com a explicação de como chegamos nele.
- **Cenários do seu negócio**: compare situações (operações, regimes, anos da transição) sem refazer contas.
- **Preço e margem**: descubra o preço que mantém a margem desejada com os novos tributos.
- **Fluxo de caixa**: veja o impacto ao longo da transição, não só no destino final.
- **Transparência**: cada resultado informa a versão do motor oficial e a data de referência da legislação usada.

## Como funciona

```mermaid
flowchart LR
  U[Empresário] --> F[Telos Web]
  F --> A[API Telos]
  A --> D[(Empresas e cenários)]
  A --> M[Adaptador do motor]
  M --> R[Motor oficial RFB<br/>Regime Regular]
  M --> S[Motor oficial RFB<br/>Simples Nacional]
  A --> P[Premissas de alíquotas<br/>por ano]
  A --> T[Cenários de transição<br/>2026 a 2033]
```

1. O empresário descreve a operação (o que vende, valor, local, regime).
2. A Telos define as alíquotas do ano (as de 2026 vêm do motor; de 2027 em diante, de uma tabela de premissas da Telos, porque o motor exige que sejam informadas) e envia a operação ao **motor oficial** por um adaptador, sem reimplementar as fórmulas.
3. A Telos organiza o resultado em cenários, preço, margem e fluxo de caixa, e explica cada número.

## Funcionalidades

Está pronta a primeira fatia do M1 (cálculo de um item); o restante é plano. Os marcos estão em [Status e roadmap](#status-e-roadmap).

| Funcionalidade | O que entrega | Marco |
|---|---|---|
| Cálculo de um item | CBS, IBS e IS de um produto ou serviço, com a explicação do resultado | M1 |
| Premissas de alíquotas | Alíquotas por ano, com fonte, data e status (definitiva ou premissa), editáveis em cenários | M1 |
| Cenários e transição | Linha do tempo 2026 a 2033 e comparação entre cenários | M2 |
| Carga atual × nova | Comparação com a carga tributária atual (informada pelo usuário no início) | M2 |
| Preço e margem | Preço necessário para manter a margem com os novos tributos | M3 |
| Fluxo de caixa | Impacto no caixa ao longo da transição | M4 |
| Simples Nacional e vários itens | Cálculo para o Simples e para listas de itens ou notas importadas | M5 |
| Contas e planos | Cadastro, empresas, histórico e relatórios | M6 |

## A Reforma Tributária em 1 minuto

Situação em 23/11/2026. Confira sempre as fontes oficiais, pois a legislação ainda está sendo regulamentada.

| Ano | O que acontece |
|---|---|
| 2026 | Fase de testes: as empresas destacam CBS (0,9%) e IBS (0,1%) na nota fiscal, sem recolhimento efetivo |
| 2027 | CBS passa a ser cobrada; PIS e Cofins são extintos; o Imposto Seletivo passa a valer; o IPI é reduzido a zero, com exceções (como a Zona Franca de Manaus) |
| 2029 a 2032 | O IBS entra de forma gradual (10%, 20%, 30% e 40% em cada ano) enquanto ICMS e ISS diminuem |
| 2033 | Fim da transição: IBS e CBS plenos; ICMS e ISS extintos |

- **CBS**: contribuição federal sobre bens e serviços (substitui PIS e Cofins).
- **IBS**: imposto de estados e municípios sobre bens e serviços (substitui ICMS e ISS).
- **IS**: imposto federal sobre produtos e serviços prejudiciais à saúde e ao meio ambiente.

As alíquotas do Imposto Seletivo e outros detalhes ainda dependem de regulamentação em andamento. A Telos usa o que o motor oficial traz e informa a data de referência em cada resultado.

## O motor de cálculo oficial

Em novembro de 2026, a Receita Federal publicou no GitHub, sob licença MIT, os códigos de seu motor de cálculo (Portaria Cotec nº 342/2026), em [github.com/ReceitaFederal](https://github.com/ReceitaFederal):

- **Calculadora de Tributos, Regime Regular**: API REST (Java 25 e Spring Boot) que calcula CBS, IBS e IS com base na LC 214/2025, devolve a memória de cálculo e consulta as tabelas oficiais.
- **Calculadora de Tributos, Simples Nacional**: API REST que calcula CBS e IBS no Simples Nacional.

É código para executar em ambiente próprio: a Telos o executa como serviço isolado, acessado por um adaptador. Dois pontos moldam o produto:

- De 2027 em diante, o motor não traz as alíquotas: elas precisam ser informadas em cada cálculo. Por isso a Telos mantém uma tabela de premissas de alíquotas por ano, com fonte, data e status, e rotula como simulação o que for calculado com premissas.
- O cálculo do Imposto Seletivo ainda está em evolução no motor; o roadmap dele prevê as regras completas para a próxima release.

O que a Telos acrescenta: cenários, transição, preço, margem, fluxo de caixa e explicações em linguagem simples.

O que o motor **não** faz, e a Telos também não: assinar notas, transmitir a SEFAZ ou prefeituras, decidir a classificação tributária de uma empresa ou substituir um profissional. A própria Receita informa que o código não tem efeito normativo e não oferece suporte a usuários externos.

## Arquitetura e stack

Stack inicial, **provisória** (decisões em [`docs/decisoes/`](docs/decisoes/)):

| Camada | Tecnologia |
|---|---|
| Backend | Java 25 e Spring Boot (Maven) |
| Frontend | Fase atual: uma página estática (HTML, CSS e JavaScript simples) servida pelo backend. React e TypeScript ficam adiados (ADR-0001) |
| Banco de dados | PostgreSQL |
| Motor de cálculo | Motor oficial da Receita (Java 25 e Spring Boot), serviço isolado |
| Infraestrutura | Docker Compose |

Princípios: nenhuma alíquota fixa no código; cálculo oficial só pelo adaptador; dinheiro em `BigDecimal`; dados de empresas tratados como sensíveis.

## Estrutura do repositório

Estrutura atual (a pasta `frontend/` não existe nesta fase).

```text
telos/
├── backend/      API em Java (Spring Boot)
├── engine/       Dockerfile do motor oficial da Receita (imagem construída pela Telos)
├── data/         Premissas de alíquotas versionadas (data/aliquotas/)
├── infra/        Docker Compose e .env.example
├── docs/         Contexto, avisos, licenças de terceiros, API do motor, progresso e decisões (ADRs)
├── LICENSE
└── README.md
```

## Status e roadmap

**Pré-alpha.** A fundação do backend e a simulação de um item (CBS, IBS e IS) já rodam de ponta a ponta com o motor oficial; veja [`docs/PROGRESSO.md`](docs/PROGRESSO.md) para o que foi verificado e o que falta. Os marcos abaixo não têm datas comprometidas.

- [x] Documentação inicial, aviso legal e licença
- [x] **M0, fundação**: estrutura do repositório, motor oficial rodando em contêiner, primeira chamada de cálculo pelo adaptador
- [ ] **M1, cálculo de um item**: API, página e tabela de premissas prontas; **falta cadastrar alíquotas oficiais de 2027 em diante** (sem fonte oficial confirmada, a Telos responde `PREMISSA_AUSENTE`)
- [ ] **M2, cenários e transição**: linha do tempo 2026 a 2033 e comparação com a carga atual
- [ ] **M3, preço e margem**
- [ ] **M4, fluxo de caixa**
- [ ] **M5, Simples Nacional e vários itens**
- [ ] **M6, contas e planos**

## Como rodar

Todos os comandos abaixo foram executados em Windows 11 com Git Bash, Docker Desktop (Compose v2) e JDK 25. Não dependem de `make`.

**Pré-requisitos:** Git, Docker com Compose v2 e acesso à internet na primeira construção (o motor é clonado e compilado dentro da imagem). JDK 25 (por exemplo Eclipse Temurin 25) só é necessário para rodar o Maven Wrapper fora do Docker; aponte `JAVA_HOME` para ele.

**1. Configurar o ambiente** (a partir da raiz do repositório):

```bash
cp infra/.env.example infra/.env
# edite infra/.env: defina POSTGRES_PASSWORD e TELOS_DATA_ENCRYPTION_KEY
openssl rand -base64 24   # exemplo para a senha do banco (sem / + = se preferir)
openssl rand -base64 32   # chave AES-256 do histórico; guarde-a, sem ela o histórico não é legível
```

**2. Subir tudo** (PostgreSQL, motor oficial e backend; a primeira construção leva alguns minutos):

```bash
docker compose --env-file infra/.env -f infra/docker-compose.yml up -d --build
docker compose --env-file infra/.env -f infra/docker-compose.yml ps
```

Quando os três serviços estiverem `healthy`, abra `http://127.0.0.1:8080/` (página de simulação). API: `http://127.0.0.1:8080/api/v1/health`, Swagger da Telos em `http://127.0.0.1:8080/api/v1/docs`, Swagger do motor (depuração) em `http://127.0.0.1:8081/api/swagger-ui.html`. As portas são publicadas só em `127.0.0.1`.

**3. Exemplo de chamada:**

```bash
curl -X POST http://127.0.0.1:8080/api/v1/simulations -H "Content-Type: application/json"   -d '{"taxEventDate":"2026-06-10","uf":"RS","municipalityCode":4314902,"ncm":"10063021","cst":"000","cClassTrib":"000001","amount":"1000.00","quantity":"1","unit":"UN"}'
```

De 2027 em diante informe `nominalRates` (`cbs`, `ibsState`, `ibsMunicipal`, em %); sem alíquotas informadas e sem premissa cadastrada a resposta é `PREMISSA_AUSENTE`. Valores são strings decimais.

**4. Testes** (a partir de `backend/`, com `JAVA_HOME` apontando para o JDK 25):

```bash
./mvnw test      # testes rápidos (sem Docker)
./mvnw verify    # inclui os testes de integração (tag "integration"): PostgreSQL e motor reais via Testcontainers
```

Os testes de integração usam a imagem `telos-engine:1.7.2` se ela já existir (por exemplo depois do `docker compose ... build engine`); caso contrário constroem a imagem de `engine/Dockerfile`, o que demora. No Windows fora do Git Bash o equivalente é `mvnw.cmd`, **não verificado**.

**5. Parar:** `docker compose --env-file infra/.env -f infra/docker-compose.yml down` (acrescente `-v` para apagar também o banco).

Os docs do motor e da API estão em [`docs/API_MOTOR.md`](docs/API_MOTOR.md). As premissas de alíquotas ficam em [`data/aliquotas/`](data/aliquotas/README.md).

## Aviso legal

A Telos fornece **estimativas** com finalidade informativa, calculadas com o motor de código aberto da Receita Federal. Os resultados não constituem parecer, consultoria contábil ou jurídica, e não substituem a análise de um profissional habilitado nem uma consulta formal à Receita Federal. A regra aplicável é sempre a da lei e dos atos que a regulamentam. O texto completo está em [`docs/AVISO_LEGAL.md`](docs/AVISO_LEGAL.md).

## Privacidade e LGPD

Dados de empresas (CNPJ, faturamento, notas, preços) são tratados como sensíveis: coletamos o mínimo necessário, protegemos o que for guardado, não registramos esses dados em logs e não os enviamos a terceiros sem decisão documentada. A política completa será publicada antes de qualquer uso com dados reais.

## Convenções de desenvolvimento

- Commits pequenos no padrão Conventional Commits, em português.
- Decisões de arquitetura registradas em [`docs/decisoes/`](docs/decisoes/) (ADRs).
- Dependências apenas com licença permissiva, registradas em [`docs/LICENCAS_TERCEIROS.md`](docs/LICENCAS_TERCEIROS.md).
- Fatos tributários só entram com fonte oficial e data; o que não foi confirmado fica marcado como `A VERIFICAR`.

## Licença

**Software proprietário. Todos os direitos reservados** (c) 2026 Henrique Molinari. Este repositório não é de código aberto: nenhum uso, cópia, modificação ou distribuição é permitido sem autorização prévia e por escrito. Os componentes de terceiros mantêm suas próprias licenças. Veja o arquivo [`LICENSE`](LICENSE).

## Fontes

- Senado Federal, [Novos tributos começam a ser testados em 2026 e transição vai até 2033](https://www12.senado.leg.br/noticias/materias/2024/12/16/novos-tributos-comecam-a-ser-testados-em-2026-e-transicao-vai-ate-2033)
- FiscoScan, [Portaria RFB (Cotec) nº 342/2026](https://www.fiscoscan.com.br/norma/portaria-rfb-342-2026)
- Receita Federal, motores de cálculo: [Regime Regular](https://github.com/ReceitaFederal/calculadora-rtc-regime-regular) e [Simples Nacional](https://github.com/ReceitaFederal/calculadora-rtc-simples-nacional)
- Jettax, [Cronograma da transição tributária 2026 a 2033](https://www.jettax.com.br/blog/tabela-cronograma-da-transicao-tributaria-2026-a-2033/)
