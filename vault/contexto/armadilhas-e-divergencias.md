---
tipo: contexto
data: 2026-12-21
tags: [telos, contexto]
---
# Armadilhas e divergências

## Armadilhas do motor
- A saída traz valores como **string**, embora o OpenAPI diga `number`.
- `Content-Type` sem charset: decodificar os bytes em UTF-8.
- O `/tmp` do contêiner do motor precisa de `exec` (biblioteca nativa do SQLite).

## Divergências entre docs e código (verificadas em 2026-12-21)
- **Spring Boot:** `pom.xml` usa 4.2.0. O ADR-0001 diz que a 4.2.0 foi preterida; o README ainda cita 4.1 nas tabelas, com o fim de suporte da 4.1.
- **Execução do motor:** `docs/CONTEXTO_PROJETO.md` (seção 5) diz que não foi executado; `docs/API_MOTOR.md` e o ADR-0002 mostram que foi.
- **Publicação:** o README aponta para `telos.guaxim.com`, mas o ADR-0007 diz que a falta de contas de usuário bloqueia a publicação, e `docs/PRIVACIDADE.md` pede aprovação antes. O que está no ar não foi conferido.
- **Rede do motor:** `docs/PRIVACIDADE.md` fala em perfil `offline`; `docs/API_MOTOR.md` infere uma consulta de versão online na inicialização. **A VERIFICAR.**

## Segurança em aberto (ADR-0007)
Sem contas de usuário (quem tem a chave lê qualquer simulação), sem TLS entre serviços, sem cofre de segredos.

## Tag do motor movida (2026-12-21)
`1.7.2` aponta para `39363aa`; o pin é `32df719`. Build do zero falha. Não trocar o pin sem comparar. Detalhe na seção 9 de `CONTRATO_FRONT_BACK.md`.
Docker aqui é o Docker Desktop: `systemctl --user start docker-desktop` e `DOCKER_CONTEXT=desktop-linux`.
