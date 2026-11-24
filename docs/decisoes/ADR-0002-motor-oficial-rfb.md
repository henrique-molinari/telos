# ADR-0002: Integração com o motor de cálculo oficial da Receita

- **Status:** proposta (confirmar no marco M0, depois de executar o motor)
- **Data:** 23/11/2026

## Contexto

A Receita Federal publicou, sob licença MIT, os motores de cálculo da Reforma Tributária (Portaria Cotec nº 342/2026). Lidos por clone em 23/11/2026:

- **Regime Regular** (tag 1.7.2): API REST em Java 25 e Spring Boot 4.1.2, com SQLite embarcado somente leitura gerado por Flyway. Porta 8080, caminho base `/api/calculadora`. Calcula CBS, IBS e IS.
- **Simples Nacional** (tag 1.0.2): mesma stack, porta 8082, caminho base `/api`. Reaproveita os scripts `flyway/` do Regime Regular.
- Não há Dockerfile nem imagem oficial dos dois motores de cálculo. A Receita não aceita pull requests externos nem garante suporte; o código não tem efeito normativo.
- A partir de 2027 o motor não traz alíquotas: elas devem ser informadas em `aliquotasNominais` (ver ADR-0003).

## Decisão

1. Executar o motor como **serviço isolado** (contêiner próprio da Telos), acessado só por um **adaptador** em `engine/`. A Telos não reimplementa as fórmulas.
2. Construir a imagem a partir de **tag fixada** (1.7.2 para o Regime Regular), registrando também o hash do commit da tag. Atualizar a versão por pull request interno, nunca automaticamente.
3. Rodar com o perfil `offline` e o banco SQLite gerado na construção da imagem (`flyway:migrate` com `flyway/flyway-pro.conf`). Documentar o build, que exige internet para o Maven Wrapper.
4. Usar o endpoint de **observabilidade** (`POST /observabilidade/regime-geral`) na simulação, pois ele devolve o estado de cada item sem derrubar a operação, e tratar cada `estadoItem`: `CALCULADO`, `CALCULO_SIMULADO`, `INCONSISTENCIA_ENTRADA`, `NAO_IMPLEMENTADO`, `FALHA_TECNICA`. Quando o header `x-warning-dados-simulados` vier, rotular o resultado como simulação.
5. Exibir a **memória de cálculo** do motor para explicar o resultado.
6. Testes **golden**: operações conhecidas (inclusive os exemplos de `docs/exemplos.md` do motor) com saída esperada. Toda troca de versão do motor roda esses testes e registra diferenças.
7. Toda resposta ao usuário informa a versão do motor e a data de referência da legislação.
8. Erros do motor são mostrados ao usuário; a Telos não preenche números por conta própria.
9. Monitorar releases, CHANGELOG e ROADMAP dos repositórios oficiais (tarefa programada semanal). Bugs e propostas vão para Issues e Discussions deles; vulnerabilidades, pelo canal privado do `SECURITY.md`.
10. O gerador de DANFSe (Go) não é usado pela Telos.

## Motivos

- Fonte oficial reduz o risco de divergência das regras da LC 214/2025.
- Isolar o motor evita acoplamento de linguagem (Java 25) e permite trocar de versão com segurança.
- A versão 1.7.2 mudou arredondamentos em centavos em relação à 1.7.0: fixar tag e ter testes golden protege contra mudanças silenciosas.

## Consequências

- Dependência de um projeto sem suporte garantido: mitigada por versão fixada, testes golden e acompanhamento de releases.
- A Telos mantém a imagem do motor e precisa de JDK 25 no build.
- Como o backend da Telos também é Java (ADR-0001), embutir o motor no mesmo processo seria tecnicamente possível, mas o README do motor não documenta artefato publicado e o isolamento evita acoplar versões. Mudar isso exige um novo ADR.
- Se o motor não cobrir um caso (`NAO_IMPLEMENTADO`), a Telos documenta a limitação e não cria regra própria sem novo ADR.
- Licença MIT: manter o aviso "Copyright (c) 2026 Receita Federal do Brasil" e o texto da licença junto ao motor.
- No marco M0, executar o motor e atualizar este ADR com o que foi confirmado (portas, tempo de inicialização, consumo de memória, versão do endpoint `/versao`).
