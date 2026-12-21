---
tipo: contexto
data: 2026-12-21
tags: [telos, contexto]
---
# Rodar, testar e operar

```bash
cp infra/.env.example infra/.env   # preencher os segredos; nunca versionar
docker compose --env-file infra/.env -f infra/docker-compose.yml up -d --build
# desenvolvimento (Swagger): acrescentar -f infra/docker-compose.dev.yml
cd frontend && npm ci && npm test && npm run build   # antes do mvnw verify
cd backend && ./mvnw test          # sem Docker; JAVA_HOME no JDK 25
cd backend && ./mvnw verify        # integração com PostgreSQL e motor reais
```

- Página em `http://127.0.0.1:8080/`; saúde em `/api/v1/health`.
- Perfil padrão `prod`: exige `Authorization: Bearer`, Swagger desligado.
- `dev`: Swagger em `/api/v1/docs`; motor em `http://127.0.0.1:8081/api/swagger-ui.html`.
- Primeira construção precisa de internet (clona e compila o motor).
- O CI (`.github/workflows/security.yml`) roda só varreduras de segurança: gitleaks, semgrep, osv-scanner, zizmor e CodeQL. Os testes são rodados à mão.
- Backup, restauração, rotação de chave e proxy reverso: `docs/OPERACAO.md`. Incidentes: `docs/INCIDENTES.md`.
