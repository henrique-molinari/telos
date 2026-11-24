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

Dependências de backend e frontend serão adicionadas a partir do marco M0.
