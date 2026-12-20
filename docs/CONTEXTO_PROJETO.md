# Telos — contexto do projeto

Atualizado em 23/11/2026. Documento de referência para quem desenvolve a Telos. Fatos legais e técnicos trazem a fonte; o que não foi confirmado em fonte primária está marcado `A VERIFICAR`.

## 1. Resumo

A Telos é uma calculadora tributária para empresários. Estima **CBS**, **IBS** e **Imposto Seletivo (IS)** da Reforma Tributária usando o motor de cálculo oficial de código aberto da Receita Federal e transforma o resultado em informação de decisão: cenários, preço, margem e fluxo de caixa durante a transição (2026 a 2033).

Produto independente, proprietário (ver `LICENSE`), sem vínculo com órgãos públicos.

## 2. Para quem

| Perfil | O que precisa |
|---|---|
| Empresário de micro, pequena e média empresa (usuário principal) | Saber, sem jargão, quanto pagará, se o preço atual aguenta e como o caixa se comporta |
| Contador ou consultor (usuário secundário) | Simular cenários rápido e explicar números ao cliente |

Decisão pendente: qual regime de empresa atender primeiro (Regular ou Simples Nacional). Ver seção 9.

## 3. Problema e proposta de valor

- **Problema**: a legislação é extensa, a transição é longa e responder "quanto vou pagar e o que muda no meu preço e no meu caixa?" exige planilhas, consultoria e jargão.
- **Proposta**: respostas numéricas claras, com explicação, baseadas no motor oficial, com cenários e linha do tempo da transição.
- **Diferencial**: o motor e o simulador oficiais calculam tributos de uma operação. A Telos responde perguntas de negócio: preço, margem, caixa e comparação de cenários ao longo dos anos.
- **Princípios de produto**: linguagem simples; transparência (versão do motor, data de referência e premissas em todo resultado); estimativa, nunca parecer; privacidade por padrão.

## 4. Escopo

**Dentro do MVP (M1 a M3)**
- Cálculo de CBS, IBS e IS de um item pelo motor oficial.
- Tabela de premissas de alíquotas por ano (seção 6).
- Cenários e linha do tempo 2026 a 2033.
- Comparação com a carga atual **informada pelo usuário** (percentual efetivo).
- Preço necessário para manter a margem.

**Depois (M4 a M6)**: fluxo de caixa, Simples Nacional, vários itens e importação de notas, contas e planos.

**Fora de escopo, por ora**: emissão ou assinatura de documentos fiscais, transmissão a SEFAZ ou prefeituras, geração de DANFSe, obrigações acessórias, decisão de classificação tributária, aconselhamento jurídico.

## 5. Fatos verificados em 23/11/2026

### Legislação e cronograma

| Fato | Fonte |
|---|---|
| Em 2026, CBS (0,9%) e IBS (0,1%) são destacados na nota fiscal em fase de testes, sem recolhimento efetivo | Senado Federal |
| Em 2027, CBS passa a ser cobrada; PIS, Cofins e IOF/Seguros são extintos; o IS entra em vigor; o IPI é reduzido a zero, com exceção da Zona Franca de Manaus | Senado Federal; Jettax |
| Em 2033 a transição termina e ICMS e ISS são extintos | Senado Federal; Jettax |
| IBS por ano: 10% (2029), 20% (2030), 30% (2031), 40% (2032) | Jettax (fonte secundária; `A VERIFICAR` na EC 132/2023 e na LC 214/2025) |
| A Portaria Cotec nº 342/2026 (assinada em 12/11/2026) autorizou a publicação de três códigos-fonte da Receita no GitHub | site de terceiros; texto oficial **A VERIFICAR** |

`A VERIFICAR` em fonte oficial: escopo da LC 227/2026 (13/01/2026) e situação da MP 1399/2026, que, segundo noticiário, define alíquotas do IS para 2027 e precisa ser convertida em lei.

### Os repositórios oficiais (lidos por clone em 23/11/2026)

Organização `github.com/ReceitaFederal`. Licença **MIT**, "Copyright (c) 2026 Receita Federal do Brasil", nos três.

| Repositório | Versão (tag) | Stack e execução | Função |
|---|---|---|---|
| `calculadora-rtc-regime-regular` | 1.7.2 (CHANGELOG de 18/11/2026) | Java 25, Spring Boot 4.1.2, SQLite embarcado somente leitura, Flyway, Springdoc. Porta 8080, caminho base `/api/calculadora`, Swagger em `/api/swagger-ui.html` | API REST de CBS, IBS e IS (regime geral), dados abertos, XML de DF-e |
| `calculadora-rtc-simples-nacional` | 1.0.2 | Java 25, Spring Boot 4.1.2, SQLite. Porta 8082, caminho base `/api` | API REST de CBS e IBS no Simples Nacional |
| `calculadora-rtc-gerador-danfse` | 1.0.0 | Go 1.27, tem Dockerfile, porta 8080 por padrão (`SERVER_PORT`) | PDF do DANFSe a partir do XML da NFS-e (a Telos não usa) |

Pontos técnicos do motor Regime Regular, conforme o README, o CHANGELOG, o ROADMAP e `docs/exemplos.md` do repositório:
- Para rodar: gerar o banco SQLite com `./mvnw flyway:migrate -Dflyway.configFiles=./flyway/flyway-pro.conf` e iniciar com o perfil `offline`. O Maven Wrapper baixa dependências (precisa de internet na primeira execução). O Simples Nacional reaproveita os scripts `flyway/` do Regime Regular. Não há Dockerfile nos dois motores de cálculo.
- Endpoints principais: `POST /regime-geral` (rejeita a operação inteira com HTTP 422 no primeiro erro), `POST /observabilidade/regime-geral` (HTTP 200 com o estado de cada item: `CALCULADO`, `CALCULO_SIMULADO`, `INCONSISTENCIA_ENTRADA`, `NAO_IMPLEMENTADO` ou `FALHA_TECNICA`), consultas de dados abertos (CST, cClassTrib, NCM, NBS, fundamentações legais, alíquotas de referência), geração e validação de XML.
- A resposta inclui a **memória de cálculo** em texto (a Telos pode usá-la para explicar números).
- **Alíquotas**: as de referência estão cadastradas **apenas para 2026**. De 2027 em diante a consulta retorna 404 e o chamador **deve informar `aliquotasNominais`** na operação (antes de 2027 é proibido informar). Cálculos com alíquotas informadas saem como `CALCULO_SIMULADO`, com o header `x-warning-dados-simulados`. Os valores do exemplo do repositório (CBS 8,8%, IBS 0,05% estadual e 0,05% municipal) são exemplo de payload, não alíquota oficial (`A VERIFICAR`).
- **Imposto Seletivo**: aceita alíquotas `adValorem` e `adRem` informadas, com precedência sobre as cadastradas, e o roadmap prevê "regras de cálculo do Imposto Seletivo" na próxima release (R16). Tratar a cobertura do IS como parcial até confirmar no marco M0.
- O motor aplica a vigência de cada componente ao ano da operação (por exemplo, PIS e COFINS deixam de compor a base em 2027).
- Há também um **simulador de cálculo online** oficial (citado no ROADMAP do motor) e, em avaliação para 2027, um recurso de apoio à explicação dos resultados. Isso é concorrência potencial no "explicar o número"; o diferencial da Telos está em preço, margem, caixa e cenários.

### Regras de uso fixadas pela Receita

- Pull requests externos **não são aceitos**; relatos vão para Issues e propostas para Discussions (`CONTRIBUTING.md`).
- Sem garantia de suporte nem de manutenção a usuários externos; o código não tem efeito normativo ou vinculante (Portaria 342/2026, texto oficial A VERIFICAR; Spedy).
- O motor não assina nota nem transmite a SEFAZ ou prefeitura (Spedy).
- As vulnerabilidades devem ser reportadas de forma privada (`SECURITY.md` de cada repositório).

**Não verificado**: não executei o motor (exige Java 25). Confirmar no marco M0 que ele sobe e que os exemplos do repositório reproduzem.

## 6. O que o motor faz, o que não faz e o que a Telos acrescenta

**Faz**: calcula CBS, IBS e IS (LC 214/2025); consulta tabelas oficiais; devolve memória de cálculo e rastreabilidade; valida entradas; gera e valida XML de DF-e; tem versão para o Simples Nacional.

**Não faz**: calcular os tributos atuais (ICMS, ISS, PIS, Cofins, IPI) para comparação; fornecer alíquotas de 2027 em diante; fluxo de caixa; preço e margem; cenários e linha do tempo.

**Consequências para a Telos**
1. **Tabela de premissas de alíquotas** (proposta no ADR-0003): como o motor exige alíquotas informadas a partir de 2027 e a regulamentação ainda se move, a Telos mantém dados versionados por ano, com fonte oficial, data e status (`definitiva` ou `premissa`), e o usuário pode simular outros valores. Resultado de 2027 em diante é sempre apresentado como simulação.
2. **Comparação com a carga atual** precisa de regra própria. No MVP, a carga atual entra como percentual efetivo informado pelo usuário. Calcular os tributos atuais por conta própria é um projeto grande e só entra por decisão em ADR.

## 7. Riscos e lacunas

- **Dependência do motor**: sem suporte garantido, sem aceite de contribuições e com mudanças frequentes (a versão 1.7.2 corrigiu arredondamentos que alteram centavos em relação à 1.7.0). Mitigação: versão fixada por tag, testes "golden" e monitoramento de releases (ADR-0002).
- **Legislação em movimento**: alíquotas e regras ainda estão sendo definidas. Mitigação: premissas versionadas, data de referência e rótulo "simulação" em todo resultado de 2027 em diante.
- **Responsabilidade percebida**: o usuário pode tratar a estimativa como parecer. Mitigação: aviso em toda tela de resultado e linguagem cuidadosa.
- **Dados sensíveis**: informações financeiras de empresas (LGPD).
- **Operação do motor**: exige Java 25, geração do banco SQLite e build sem imagem oficial; a Telos precisará manter a própria imagem e atualizá-la a cada release.
- **Marca**: verificar a disponibilidade de "Telos" no INPI nas classes relevantes antes de investir em identidade visual; há empresas de tecnologia com nome parecido.
- **Termos do motor**: manter o aviso de copyright e a licença MIT junto ao motor.

## 8. Glossário

- **CBS**: Contribuição sobre Bens e Serviços; tributo federal que substitui PIS e Cofins.
- **IBS**: Imposto sobre Bens e Serviços; tributo de estados e municípios que substitui ICMS e ISS.
- **IS (Imposto Seletivo)**: tributo federal sobre bens e serviços prejudiciais à saúde e ao meio ambiente.
- **IVA dual**: o modelo com dois tributos sobre o consumo (CBS e IBS).
- **Não cumulatividade e crédito**: o imposto pago nas etapas anteriores gera crédito a abater.
- **Split payment**: recolhimento do tributo no momento da liquidação do pagamento (o motor trata uma versão simplificada; detalhes `A VERIFICAR`).
- **Alíquota de referência**: alíquota usada como base para fixação das alíquotas de cada ente (regra vigente `A VERIFICAR`).
- **Alíquota nominal** (`aliquotasNominais`): alíquota informada na operação enviada ao motor.
- **EC 132/2023**: emenda constitucional da Reforma Tributária do consumo.
- **LC 214/2025**: lei complementar que regulamenta IBS, CBS e IS.
- **LC 227/2026**: lei complementar de 13/01/2026 (escopo `A VERIFICAR`).
- **NCM**: Nomenclatura Comum do Mercosul (produtos). **NBS**: Nomenclatura Brasileira de Serviços.
- **CST**: Código de Situação Tributária. **cClassTrib**: código de classificação tributária usado nos documentos fiscais.
- **DF-e, NF-e, NFS-e**: documentos fiscais eletrônicos (genérico, de produtos e de serviços).
- **Regime Regular** e **Simples Nacional**: os dois grandes modos de apuração; o motor tem uma API para cada.

## 9. Decisões pendentes

1. Confirmar a stack (ADR-0001, proposta).
2. Confirmar a integração com o motor oficial (ADR-0002, proposta).
3. Tabela de premissas de alíquotas: formato, fontes e governança (ADR-0003, proposta).
4. Regime de empresa do primeiro público (Regular ou Simples).
5. Modelo de negócio e de hospedagem (SaaS próprio, planos, onde guardar dados).
6. Registro da marca e do programa de computador no INPI.
7. Política de privacidade e base legal para tratar dados de empresas.

## 10. Como ler um resultado da Telos

Todo resultado informa: valores por tributo, premissas usadas (inclusive as alíquotas e se são definitivas ou premissas), versão do motor, data de referência da legislação e o aviso de que é uma estimativa. Se o motor devolver erro para um item, a Telos mostra o erro e não preenche o número por conta própria.
