## Resumo

<!-- O que muda e por quê, em 2 a 4 linhas. Foque no motivo, não só no que foi feito. -->

## Tipo de mudança

<!-- Marque uma. -->

- [ ] `feat` nova funcionalidade
- [ ] `fix` correção de defeito
- [ ] `refactor` mudança interna sem alterar comportamento
- [ ] `test` testes
- [ ] `docs` documentação
- [ ] `chore` infraestrutura, build ou dependências

## Módulos afetados

<!-- engine, assumptions, simulation, api, web, infra, docs -->

## Como verificar

<!-- Comandos exatos e o resultado esperado. -->

```bash
cd backend && ./mvnw verify
```

## Checklist

- [ ] Commits pequenos, em Conventional Commits, em português
- [ ] `./mvnw verify` passa (testes rápidos e de integração)
- [ ] Nenhum segredo, `.env`, chave ou dado de empresa no diff
- [ ] Nenhuma alíquota ou regra tributária fixa no código; fatos tributários com fonte oficial e data
- [ ] Dinheiro em `BigDecimal`, com arredondamento explícito quando houver
- [ ] Dependência nova registrada em `docs/LICENCAS_TERCEIROS.md`, com licença conferida
- [ ] Documentação e ADR atualizados, se a mudança for de arquitetura
- [ ] Logs não expõem o conteúdo da operação do usuário

## Impacto e riscos

<!-- Migrações de banco, mudança de contrato da API, impacto em resultados numéricos, necessidade de nova imagem do motor. Escreva "nenhum" se for o caso. -->

## O que não foi verificado

<!-- Seja explícito sobre o que ficou sem teste ou sem conferência manual. -->
