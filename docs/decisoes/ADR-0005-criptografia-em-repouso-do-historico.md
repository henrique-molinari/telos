# ADR-0005: Criptografia em repouso do histórico de simulações

- **Status:** proposta (a revisar)
- **Data:** 23/11/2026

## Contexto

A política do projeto (LGPD) manda criptografar em repouso o que for persistido e tratar preços e valores do usuário como sensíveis. O histórico de simulações guarda a requisição (valores do usuário), a resposta e as premissas. A tabela `simulation` não tem CNPJ nem dado pessoal, mas os valores informados podem revelar dados comerciais.

## Decisão

- As colunas `request_json`, `response_json` e `assumptions_json` guardam texto cifrado com **AES-256-GCM** (IV aleatório de 12 bytes por valor; formato atual `v2:<id da chave>:` + base64, com a tabela, a coluna e o id da linha como dado autenticado; o formato `v1:` continua legível; ver ADR-0007), aplicado pela aplicação (`FieldCipher`). Por isso o tipo das colunas é `text`, não `jsonb`.
- Ficam em claro apenas `id`, `created_at`, `engine_version` e `simulated`, que não revelam valores.
- A chave vem de `TELOS_DATA_ENCRYPTION_KEY` (32 bytes em base64), apenas por variável de ambiente; sem chave válida a aplicação não inicia. A chave nunca é impressa nem versionada.
- O prefixo `v1:` permite introduzir outro formato ou rotação de chave sem migração às cegas.

## Alternativas consideradas

- **Criptografia de disco ou de volume do PostgreSQL:** protege contra perda do disco, não contra leitura do banco; depende da infraestrutura de hospedagem, ainda não definida.
- **pgcrypto:** a chave passaria pelo SQL e poderia aparecer em logs de consulta.
- **Não cifrar e confiar no controle de acesso:** contraria a política de proteção de dados.

## Consequências

- Não é possível consultar ou filtrar o histórico por valor no SQL (aceito: o acesso é por `id`).
- Perder a chave torna o histórico ilegível. **PASSO MANUAL:** guardar a chave em cofre e definir a rotação antes de usar dados reais.
- A rotação de chave existe (ids de chave, chaves anteriores só para leitura e regravação na inicialização; procedimento em `docs/OPERACAO.md`). Falta ensaiá-la em homologação e guardar as chaves em cofre.
- Custo de CPU desprezível para o volume atual.
