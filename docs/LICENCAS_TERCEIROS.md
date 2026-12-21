# Licenças de terceiros

A Telos é software proprietário (ver `LICENSE`). Este arquivo lista os componentes de terceiros e suas licenças. Verifique os termos atuais de cada licença antes de distribuir.

## Política de dependências

- Permitidas: MIT, BSD (2 e 3 cláusulas), Apache-2.0 e ISC.
- Proibidas sem ADR aprovada: GPL, LGPL, AGPL, SSPL e licenças que restrinjam uso comercial ou exijam abrir o código da Telos.
- Cada dependência nova é registrada aqui no mesmo commit que a adiciona.
- Não copiar código de terceiros sem licença compatível e sem registro neste arquivo.

## Componentes

| Componente | Origem | Versão | Licença | Uso na Telos |
|---|---|---|---|---|
| Calculadora de Tributos, Regime Regular | github.com/ReceitaFederal/calculadora-rtc-regime-regular | tag 1.7.2 | MIT, "Copyright (c) 2026 Receita Federal do Brasil" (arquivo LICENSE do repositório lido em 23/11/2026) | Motor de cálculo executado como serviço isolado (ADR-0002) |
| Calculadora de Tributos, Simples Nacional | github.com/ReceitaFederal/calculadora-rtc-simples-nacional | tag 1.0.2 | MIT, mesmo aviso de copyright | Motor para o Simples Nacional (marco M5) |
| DANFSe Service | github.com/ReceitaFederal/calculadora-rtc-gerador-danfse | tag 1.0.0 | MIT, mesmo aviso de copyright | Não utilizado |

## Observações sobre o motor

- A titularidade do código do motor é da Receita Federal. A licença MIT exige manter o aviso de copyright e o texto da licença em todas as cópias ou partes substanciais.
- O motor usa bibliotecas de terceiros com licenças próprias (por exemplo, Spring Boot, SQLite, Flyway, Springdoc, Lombok). Ao empacotar a imagem do motor na Telos, conferir as licenças declaradas no `pom.xml` e nos repositórios e registrar o resultado aqui. `A VERIFICAR` no marco M0.

## Dependências do backend

Licenças lidas dos arquivos `.pom` no repositório Maven local (resolvido do Maven Central) em 23/11/2026, incluindo o pom pai quando o filho não declara licença; não foram tiradas de memória. Versões resolvidas por `./mvnw dependency:list`. São 77 artefatos de execução e 123 contando os de teste; a tabela traz as famílias e as dependências diretas. Itens fora da lista permissiva estão no [ADR-0006](decisoes/ADR-0006-licencas-nao-permissivas-em-dependencias.md) (proposta, aguardando aprovação).

| Componente | Versão | Licença (pom) | Escopo |
|---|---|---|---|
| Spring Boot (parent, starters webmvc, validation, jdbc, flyway, restclient, test) e Spring Framework 7.0.11 | 4.1.3 | Apache-2.0 | execução e teste |
| Tomcat embutido (`tomcat-embed-core`) | 11.0.27 | Apache-2.0 | execução |
| Jackson 3 (`tools.jackson.core`) e `jackson-annotations` | 3.1.8 e 2.21 | Apache-2.0 | execução |
| Hibernate Validator e Jakarta Validation API | 9.1.6.Final e 3.1.1 | Apache-2.0 | execução |
| Flyway (`flyway-core`, `flyway-database-postgresql`) | 12.4.0 | Apache-2.0 (edição Community) | execução |
| Driver JDBC PostgreSQL (`org.postgresql:postgresql`) | 42.7.14 | BSD-2-Clause | execução |
| springdoc-openapi (starter webmvc-ui), Swagger Core e `swagger-ui` (webjar) | 3.2.1, 3.0.0 e 5.35.1 | Apache-2.0 | execução |
| SLF4J (`slf4j-api`, `jul-to-slf4j`) | 2.0.20 | MIT | execução |
| Logback (`logback-classic`, `logback-core`) | 1.5.38 | EPL-2.0 ou LGPL-2.1 (dupla); usar sob EPL-2.0 (ADR-0006) | execução |
| Jakarta Annotations, Activation e XML Bind APIs | 3.0.0, 2.1.4 e 4.0.5 | EPL-2.0 ou GPL-2.0 com Classpath Exception; EDL 1.0 (ADR-0006) | execução |
| `checker-qual` | 3.55.1 | MIT | execução |
| Testcontainers (`testcontainers`, `-postgresql`, `-junit-jupiter`, `-jdbc`, `-database-commons`) | 2.0.5 | MIT | teste |
| JUnit Jupiter e Platform | 6.0.3 | EPL-2.0 (ADR-0006) | teste |
| Mockito | 5.23.0 | MIT | teste |
| AssertJ | 3.27.7 | Apache-2.0 | teste |
| Hamcrest e ASM | 3.0 e 9.11.1 | BSD-3-Clause | teste |
| Byte Buddy | 1.18.17 | Apache-2.0 | teste |
| JNA (via Testcontainers) | 5.18.1 | LGPL-2.1-or-later ou Apache-2.0 (dupla); usar sob Apache-2.0 (ADR-0006) | teste |

## Imagens de contêiner

| Imagem | Uso | Observação |
|---|---|---|
| `eclipse-temurin:25-jdk-noble` e `25-jre-noble` | build e execução do motor e do backend | Eclipse Temurin (OpenJDK) sob GPL-2.0 com Classpath Exception: é a plataforma de execução, não uma dependência de código da Telos. Base Ubuntu 24.04 (noble). Existência das tags confirmada com `docker pull` em 23/11/2026. |
| `postgres:17-alpine` | banco de dados | PostgreSQL License (permissiva). Imagem oficial do Docker Hub. **A VERIFICAR** a licença exata lida do site oficial antes de distribuir. |
| `maven:3.9-eclipse-temurin-25` | usada uma vez para gerar o Maven Wrapper | Não faz parte do build nem da execução. |

O Maven Wrapper (`backend/mvnw`, `backend/.mvn/`) é do projeto Apache Maven, gerado por `wrapper:wrapper` (versão do wrapper 3.3.4) e baixa o Apache Maven 3.9.16. Projetos Apache Maven são Apache-2.0, **mas a licença do wrapper não foi lida de um pom nesta conferência** (A VERIFICAR).

## Motor oficial: bibliotecas empacotadas na imagem

A imagem do motor inclui as dependências declaradas no `pom.xml` do motor (tag 1.7.2): Spring Boot 4.1.2, SQLite JDBC, Hibernate community dialects, Caffeine, springdoc 3.2.0, Micrometer e OpenTelemetry, Apache Commons JEXL, ModelMapper, Spring Retry e Lombok. **NÃO VERIFICADO:** as licenças individuais dessas bibliotecas (não foram lidas poms nem o `NOTICE` do jar do motor). Passo manual: rodar a mesma conferência de poms sobre o `pom.xml` do motor antes de distribuir a imagem.

## Frontend (npm, `frontend/package-lock.json`, conferido em 21/12/2026)

| Pacote | Uso | Licença |
|---|---|---|
| react, react-dom (e scheduler) | execução | MIT |
| vite, vitest, @types/react, @types/react-dom | só build e teste | MIT |
| typescript | só build | Apache-2.0 |

Transitivas no lockfile: MIT, Apache-2.0, ISC (`picocolors`) e BSD-3-Clause (`source-map-js`).

A lista de municípios vem da API de localidades do IBGE (ver `frontend/public/municipios/FONTE.txt`).
