# Plano de resposta a incidentes

Vale para qualquer suspeita de vazamento, acesso indevido ou código comprometido. Registre cada passo (hora, quem, o que).

## 1. Segredo vazado (chave, senha, token)

1. **Revogue ou troque primeiro**, no sistema de origem. Apagar o commit não adianta.
   - Chave de acesso da API: gere outra (`openssl rand -hex 32`), atualize `TELOS_API_TOKEN` e recrie o backend.
   - Senhas do banco: `ALTER ROLE ... PASSWORD` como dono do banco e atualize o `.env`.
   - Chave de criptografia do histórico: siga a rotação em [`OPERACAO.md`](OPERACAO.md). Se a chave vazou junto com um
     backup ou com o banco, trate o histórico como exposto.
2. Investigue o uso: logs da aplicação (`401` e `429` repetidos), logs da hospedagem, painel do GitHub.
3. Só depois, se fizer sentido, limpe o histórico do Git (reescrever histórico exige aprovação e aviso a quem clonou).
4. Registre o que ocorreu e o que impedirá a repetição.

## 2. Vulnerabilidade crítica ativa

Mitigue já (desligue o recurso ou bloqueie a rota), preserve os logs, procure sinais de exploração, corrija, teste em
homologação, publique com aprovação, confirme e registre.

## 3. Dependência, ação de CI ou ferramenta comprometida

1. Não abra o projeto em IDE ou agente na máquina afetada; isole-a.
2. Preserve evidências (arquivos, `pom.xml`, logs de CI).
3. De uma máquina limpa, revogue **todas** as credenciais acessíveis: GitHub, nuvem, SSH.
4. Remova persistência (hooks, workflows, chaves de deploy) e fixe a versão íntegra.
5. Reconstrua os ambientes do zero e confira as publicações feitas com os tokens.

## 4. Dado pessoal envolvido

Hoje a Telos não guarda dado pessoal ([`PRIVACIDADE.md`](PRIVACIDADE.md)). Se houver, o responsável de privacidade deve
confirmar **na detecção** os prazos legais de comunicação à ANPD e aos titulares e conduzir a comunicação.

## Contatos

- Responsável técnico: `@henrique-molinari` (ver `.github/CODEOWNERS`).
- Reporte externo de vulnerabilidade: [`SECURITY.md`](../SECURITY.md).
