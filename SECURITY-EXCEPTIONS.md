# Exceções de segurança

Cada exceção tem dono, motivo, mitigação e **validade**. Vencida a data, o item volta a ser achado aberto.
Responsável por todas: `@henrique-molinari`. Registradas em 29/11/2026.

| ID | Item | Motivo | Mitigação | Validade |
|---|---|---|---|---|
| EX-01 | `tomcat-embed-core` 11.0.29, CVE-2026-133325 (crítica) no backend e no motor | O Grype indica correção na 11.0.30, mas essa versão **ainda não existe** no Maven Central (última publicada: 11.0.29). Já estão aplicadas as correções das demais falhas (11.0.27 para 11.0.29) | Backend só publicado em `127.0.0.1`, exige chave de acesso, limite de corpo e de requisições; o motor fica só na rede interna do Docker. Dependabot e o script `infra/scripts/scan-images.sh` avisam quando a 11.0.30 sair; atualizar `tomcat.version` em `backend/pom.xml` e no `engine/Dockerfile` | 14 dias (até 13/12/2026) ou a publicação da 11.0.30, o que vier antes. **Bloqueia qualquer publicação em produção** |
| EX-02 | `spring-retry` 2.0.12, GHSA-2827-2mxx-j8pv (média) no motor | Código de terceiros (motor oficial); a propriedade `spring-retry.version` não altera a versão usada pelo motor, e trocar a dependência às cegas arriscaria o cálculo | Motor sem acesso externo e sem exposição direta; revisar quando sair nova versão do motor | 30 dias (até 29/12/2026) |
| EX-03 | Constantes sintéticas de teste detectadas pelo gitleaks em dois commits antigos | Não são credenciais; já substituídas por valores gerados em execução | `.gitleaksignore` com as impressões digitais | Enquanto esses commits existirem no histórico |
| EX-04 | Contas de usuário e dono do dado (AUTHZ-01/02 completos) | Decisão de produto pendente; hoje há uma chave de acesso única (ADR-0007) | Backend só em loopback; chave obrigatória no perfil `prod` | **Antes da primeira publicação** (bloqueia) |
| EX-05 | TLS entre serviços e cifra de volume | Tudo roda numa só máquina, rede interna do Docker | Campos sensíveis já cifrados pela aplicação; ver ADR-0007 | Antes de qualquer implantação com mais de um host |
| EX-06 | Regra de `main` e `development` com 0 aprovações e sem revisão obrigatória de code owner | Projeto com um só mantenedor: exigir 1 aprovação travaria os merges, porque o autor não aprova a própria PR | PR obrigatória, 6 checks obrigatórios (gitleaks, Semgrep, OSV, zizmor, CodeQL), conversas resolvidas, sem push forçado, sem exclusão e sem lista de bypass | Até haver um segundo revisor; então exigir 1 aprovação e a revisão de code owner |

