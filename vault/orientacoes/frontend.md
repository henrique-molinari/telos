---
tipo: orientacao
data: 2026-12-21
tags: [telos, orientacao, frontend]
---
# Frontend

Regra dada pelo usuário: por enquanto o foco é o frontend. A plataforma deve ser útil, intuitiva e bonita, sem excesso que a deixe carregada; motion leve e harmônico; seguir a identidade visual do app; usar o Modern Web Guidance (https://github.com/googlechrome/modern-web-guidance). Ver, planejar e perguntar **antes** de implementar.

**Por quê:** é acima de tudo uma ferramenta; excesso faz a pessoa sair do site.

**Como aplicar:** nada de código sem plano aprovado; consultar o Modern Web Guidance antes de cada padrão de UI.

Restrições do código: CSP `default-src 'self'` (sem CDN, fonte externa, estilo ou script inline); página servida pelo backend, sem etapa de build.
