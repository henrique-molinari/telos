# ADR-0006: Dependências transitivas com licenças fora da lista permissiva

- **Status:** proposta (aprovação necessária pela política de dependências)
- **Data:** 23/11/2026

## Contexto

A política da Telos aceita MIT, BSD, Apache-2.0 e ISC, e exige ADR aprovada para qualquer outra licença. Ao conferir os poms das dependências do backend (Maven local, resolvidas em 23/11/2026), quase tudo é Apache-2.0, MIT ou BSD, mas algumas dependências transitivas do Spring Boot e das ferramentas de teste usam licenças de copyleft fraco ou duplas:

| Dependência | Escopo | Licença declarada no pom | Escolha proposta |
|---|---|---|---|
| `ch.qos.logback:logback-classic` e `logback-core` 1.5.38 | execução (padrão de logging do Spring Boot) | EPL-2.0; LGPL-2.1-only (dupla) | usar sob **EPL-2.0** |
| `jakarta.annotation:jakarta.annotation-api` 3.0.0 | execução | EPL-2.0; GPL-2.0 com Classpath Exception (dupla) | usar sob **EPL-2.0** |
| `jakarta.activation:jakarta.activation-api` 2.1.4 e `jakarta.xml.bind:jakarta.xml.bind-api` 4.0.5 | execução | EDL 1.0 (Eclipse Distribution License, equivalente à BSD-3-Clause) | aceitar como BSD-3 |
| `org.junit.jupiter:*` e `org.junit.platform:*` 6.0.3 | só teste | EPL-2.0 | aceitar (não vai para o artefato) |
| `net.java.dev.jna:jna` 5.18.1 | só teste (via Testcontainers) | LGPL-2.1-or-later; Apache-2.0 (dupla) | usar sob **Apache-2.0** |

A EPL-2.0 é uma licença de copyleft fraco no nível de arquivo: exige que alterações no próprio arquivo licenciado sejam disponibilizadas, não afeta o código da Telos que apenas usa a biblioteca sem modificá-la.

## Decisão proposta

Aceitar essas dependências nas escolhas da tabela, sem modificá-las. Registrar cada uma em `docs/LICENCAS_TERCEIROS.md`. Não adicionar nenhuma dependência GPL, LGPL ou AGPL sem dupla licença que permita a escolha de uma licença aceita.

## Alternativas consideradas

- **Trocar o logging** (por exemplo Log4j 2, Apache-2.0) para eliminar o Logback: possível, mas foge do padrão do Spring Boot e aumenta a manutenção.
- **Proibir EPL:** inviabilizaria o Spring Boot padrão e o JUnit.

## Consequências

- Depende de um revisor jurídico confirmar que o uso sob EPL-2.0 sem modificação é compatível com o modelo proprietário da Telos (a LICENSE do projeto recomenda revisão por advogado antes de distribuir). **NÃO VERIFICADO** juridicamente.
- A lista deve ser reavaliada a cada atualização grande de dependências (rodar de novo a conferência dos poms).
