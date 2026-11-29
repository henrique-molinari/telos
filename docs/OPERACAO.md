# Operação

Procedimentos para quem mantém a Telos no ar. Todos partem da raiz do repositório, com `infra/.env` preenchido
(modelo em [`infra/.env.example`](../infra/.env.example)). **Nenhum valor secreto aparece neste documento.**

## Perfis

| Perfil | Quando | Efeito |
|---|---|---|
| `prod` (padrão no compose) | qualquer ambiente que não seja a sua máquina | chave de acesso obrigatória (`TELOS_API_TOKEN`), OpenAPI e Swagger desligados |
| `dev` | só desenvolvimento local, com `infra/docker-compose.dev.yml` | Swagger ligado; a chave continua exigida se for definida |

## Chave de acesso à API

- Gere com `openssl rand -hex 32` (mínimo de 32 caracteres; a aplicação não inicia em `prod` sem ela).
- Os clientes enviam `Authorization: Bearer <chave>`. `GET /api/v1/health` e `GET /api/v1/legal-notice` são públicos.
- Para trocar a chave: altere `TELOS_API_TOKEN` em `infra/.env` e recrie o backend (`docker compose ... up -d backend`).
- Esta chave protege a API como um todo. **Ela não distingue usuários**: contas com dono do dado são uma decisão de
  produto pendente (ADR-0007).

## Rotação da chave de criptografia do histórico

O histórico (`request_json`, `response_json`, `assumptions_json`) é cifrado com AES-256-GCM. Cada valor guarda o id da
chave que o cifrou (`v2:<id>:...`), então a rotação não exige parar o serviço.

1. **Faça um backup** (seção abaixo) e confira com `restore-test.sh`.
2. Gere a chave nova: `openssl rand -base64 32`.
3. Configure, mantendo a chave antiga só para leitura (exemplo em `application.yml` ou `SPRING_APPLICATION_JSON`):

   ```yaml
   telos:
     security:
       data-encryption-key: <chave nova>            # via TELOS_DATA_ENCRYPTION_KEY
       data-encryption-key-id: k2                   # novo id (1 a 16 caracteres [A-Za-z0-9_-])
       previous-data-encryption-keys:
         k1: <chave antiga>                         # a que estava ativa até agora
       reencrypt-on-start: true
   ```

4. Reinicie o backend. Na inicialização, tudo o que não está em `v2:k2:` é decifrado e regravado com a chave nova
   (o log informa só a contagem). Dados no formato antigo `v1:` também são migrados.
5. Confira: consultas por id continuam respondendo 200. Depois remova `previous-data-encryption-keys` e
   `reencrypt-on-start`, reinicie e **destrua a chave antiga**.

Se uma chave anterior for removida antes da regravação, os dados cifrados com ela ficam ilegíveis. Em caso de dúvida,
restaure o backup.

## Retenção

`telos.retention.days` (padrão 90) apaga diariamente, às 03:30, as simulações mais antigas que o prazo. Use `0` para
desligar. O log registra apenas quantas linhas foram removidas.

## Backup e restauração

```bash
TELOS_BACKUP_PASSPHRASE='<frase-senha de ao menos 20 caracteres>' bash infra/scripts/backup.sh backups
TELOS_BACKUP_PASSPHRASE='<a mesma frase>' bash infra/scripts/restore-test.sh backups/telos-<data>.dump.enc
```

- O backup é um `pg_dump` cifrado com AES-256 (PBKDF2, 600 mil iterações); o dump em claro nunca vai para o disco.
- `restore-test.sh` restaura num banco temporário (`telos_restore_test`), confere as linhas e as migrações e o remove. Rode-o
  **após cada backup importante** e registre a data: backup sem restauração testada não conta.
- Guarde a frase-senha e a chave de criptografia do histórico em locais **diferentes**, ambos em cofre.
- A pasta `backups/` está no `.gitignore`.

## Papéis do banco

- `POSTGRES_USER` é o dono do banco e só é usado pelo Flyway (migrações).
- `telos_app` (senha `TELOS_APP_DB_PASSWORD`) é o único papel da aplicação: lê, grava, atualiza e apaga linhas de
  `simulation`; não cria nem apaga objetos; `statement_timeout` de 15 s. A migração `V2` o cria.
- Para trocar a senha de `telos_app`: altere `TELOS_APP_DB_PASSWORD` e reinicie o backend (a migração só a aplica na
  primeira vez; depois, rode `ALTER ROLE telos_app PASSWORD '...'` como dono do banco e atualize o `.env`).

## Atrás de um proxy reverso

O limite de requisições usa o endereço da conexão. Atrás de um proxy, configure `server.forward-headers-strategy` para que
o endereço do cliente chegue à aplicação; sem isso, todos os clientes dividem o mesmo limite. TLS deve terminar no proxy
(ver Volume 2 da norma de segurança do projeto e o ADR-0007).
