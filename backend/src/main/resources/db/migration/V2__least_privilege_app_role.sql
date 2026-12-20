-- Papel de menor privilégio da aplicação (telos_app). A migração roda com o usuário dono do banco (SPRING_FLYWAY_USER);
-- a aplicação usa só telos_app: sem superusuário, sem criar objetos, sem apagar a tabela.
-- A senha vem do placeholder app_password (variável TELOS_APP_DB_PASSWORD): mínimo de 16 caracteres e somente
-- [A-Za-z0-9+/=_.-] (o que o openssl rand -base64 gera); aspas, barras invertidas e espaços são recusados.
DO $migracao$
BEGIN
    IF length('${app_password}') < 16 OR '${app_password}' !~ '^[A-Za-z0-9+/=_.-]+$' THEN
        RAISE EXCEPTION 'TELOS_APP_DB_PASSWORD deve ter ao menos 16 caracteres, so com [A-Za-z0-9+/=_.-]';
    END IF;
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'telos_app') THEN
        CREATE ROLE telos_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOBYPASSRLS;
    END IF;
    EXECUTE format('ALTER ROLE telos_app PASSWORD %L', '${app_password}');
END
$migracao$;

-- Tempo máximo por consulta e por transação ociosa (DB-05).
ALTER ROLE telos_app SET statement_timeout = '15s';
ALTER ROLE telos_app SET idle_in_transaction_session_timeout = '30s';

REVOKE CREATE ON SCHEMA ${flyway:defaultSchema} FROM PUBLIC;
GRANT USAGE ON SCHEMA ${flyway:defaultSchema} TO telos_app;
-- Sem DROP, ALTER nem TRUNCATE. UPDATE só para a regravação com a chave ativa (rotação); DELETE para a retenção.
GRANT SELECT, INSERT, UPDATE, DELETE ON simulation TO telos_app;
