# Premissas de alíquotas (ADR-0003)

Cada arquivo `{ano}.json` desta pasta traz as alíquotas de CBS, IBS estadual e IBS municipal (e, opcionalmente, do IS) usadas nas simulações daquele ano. A pasta é lida e validada quando o backend inicia; qualquer erro impede a inicialização.

## Regras

- **Só entra valor com fonte oficial** (planalto.gov.br, senado.leg.br, camara.leg.br, gov.br/receitafederal, github.com/ReceitaFederal), com a data da fonte. Sem confirmação, **não crie o arquivo do ano**: a Telos responde `PREMISSA_AUSENTE` e não chuta valor.
- Até 2026 o motor oficial resolve as alíquotas; arquivos de 2026 ou anterior são rejeitados.
- Os valores do exemplo do repositório do motor (CBS 8,8%, IBS 0,05%+0,05%) são exemplo de payload, **não** alíquota oficial.
- Todo resultado calculado com valores desta tabela é exibido como simulação.

## Formato

```json
{
  "year": 2028,
  "assumptions": [
    {
      "tax": "CBS",
      "value": "0.0",
      "source": "Nome da norma ou documento oficial",
      "sourceUrl": "https://...",
      "sourceDate": "AAAA-MM-DD",
      "status": "definitiva"
    }
  ]
}
```

- `tax`: `CBS`, `IBS_STATE`, `IBS_MUNICIPAL` (obrigatórios, os três juntos, pois o motor exige), `IS_AD_VALOREM`, `IS_AD_REM` (opcionais).
- `value`: percentual como **string** decimal (`"8.8"` = 8,8%), de 0 a 100.
- `status`: `definitiva` (publicada em norma vigente) ou `premissa` (estimativa ou proposta).
- `sourceDate`: data da fonte, `AAAA-MM-DD`, não pode estar no futuro.

## Situação em 23/11/2026

Nenhum ano a partir de 2027 está cadastrado: não foi possível confirmar em norma publicada os valores de CBS e IBS. Segundo o Senado Notícias (resultados de busca de 23/11/2026, página não lida na íntegra), a alíquota de referência da CBS para 2027 ainda depende de resolução do Senado (prazo até 15/12/2026) e a do IBS ainda não estava definida. `A VERIFICAR` nas fontes oficiais antes de cadastrar.
