# ADR-0007: Controles de segurança da API, do banco e dos contêineres

- **Status:** proposta (a revisar)
- **Data:** 29/11/2026

## Contexto

Uma auditoria completa (varredura de segredos no histórico, dependências, SAST, revisão manual de cada rota e testes contra
a stack local) apontou que a API era anônima e sem limites, que a aplicação usava o usuário dono do banco, que o corpo
podia exceder o limite por transferência em pedaços e que faltavam processo e operação (CI, backup, retenção, rotação).
Esta decisão registra o que foi adotado, o que ficou de fora e por quê.

## Decisão

1. **Chave de acesso única à API** (`Authorization: Bearer`, mínimo de 32 caracteres, comparação em tempo constante).
   Obrigatória no perfil `prod`: sem ela a aplicação não inicia. Saúde e aviso legal ficam públicos.
2. **Limite de requisições** por endereço e por minuto (240 leituras, 30 escritas), em memória, e **limite real de corpo**
   de 16 KB, inclusive sem `Content-Length`.
3. **Perfil `prod` por padrão no compose**: OpenAPI e Swagger desligados; a porta de depuração do motor só existe em
   `docker-compose.dev.yml`. `/health` devolve só o estado geral.
4. **Papel de banco de menor privilégio** (`telos_app`) criado pela migração V2, sem DROP, ALTER nem criação de objetos, com
   `statement_timeout` de 15 s; o dono do banco só migra.
5. **Criptografia v2**: id da chave no valor, AAD com tabela, coluna e id da linha, chaves anteriores só para leitura e
   regravação na inicialização (rotação sem parada). O formato v1 continua legível.
6. **Retenção** de 90 dias com exclusão diária; **backup cifrado** com restauração testada.
7. **Contêineres**: não-root, sistema de arquivos somente leitura, sem capacidades, `no-new-privileges`, limites de recursos,
   imagens por digest, sem `curl` nas imagens finais. Exceção documentada: o `/tmp` do motor permite `exec`, porque o driver
   SQLite extrai e carrega uma biblioteca nativa dali.

## Alternativas consideradas

- **Contas de usuário (OAuth/OIDC) agora:** é o modelo certo para um produto multiusuário, mas depende de decisão de
  produto (quem são os usuários, onde ficam as contas). Adiar não é negar: ver "Fora do escopo".
- **Bucket4j para o limite de requisições:** exigiria dependência nova e ADR de licença; a janela fixa em memória atende uma
  instância única. Reavaliar com mais de uma instância (o limite não é compartilhado entre elas).
- **Cofre de segredos (KMS) já:** depende da hospedagem, ainda não escolhida.

## Consequências

- Quem opera precisa de mais três segredos no `.env` (`TELOS_APP_DB_PASSWORD`, `TELOS_API_TOKEN`) e o Flyway usa o dono do banco.
- A chave de acesso protege a API inteira, mas **não identifica usuários**: continua não havendo dono do dado. Qualquer
  portador da chave lê qualquer simulação, e o UUID continua sendo o único vínculo (122 bits aleatórios).

## Fora do escopo desta decisão (continuam abertos)

- **Contas de usuário e dono do dado** (AUTHZ-01/02 no sentido completo, AUTHN, matriz de autorização por perfil). Bloqueia a publicação.
- **TLS entre backend e PostgreSQL e entre backend e motor.** Hoje trafegam em HTTP/TCP puro na rede interna de uma só
  máquina. Em implantação com mais de um host, use `sslmode=verify-full` na URL do banco e TLS entre os serviços.
- **Cofre/KMS para a chave de criptografia, a chave de acesso e as senhas**, e **cifra de volume** do disco do banco.
- **Imagem do motor**: varredura de imagem e do código de terceiros (o `mvnw` do motor baixa o Maven sem checksum).
- **Assinatura de commits, proteção da branch principal, MFA e demais controles do GitHub**: dependem do repositório remoto e do dono.
