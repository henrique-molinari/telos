# Inventário de dados e privacidade (LGPD)

Responsável pelo tratamento: o dono do projeto (`@henrique-molinari`). Este inventário precisa ser **revisado e aprovado**
pelo responsável de privacidade antes de qualquer publicação; até lá, o status é "proposto".

## O que a Telos guarda

| Dado | Onde | Pessoal? | Finalidade | Base legal (a confirmar) | Retenção | Quem acessa |
|---|---|---|---|---|---|---|
| Parâmetros da simulação (data, UF, município, NCM/NBS, CST, valores) | tabela `simulation`, colunas `request_json`, `response_json`, `assumptions_json`, **cifradas** | **Não.** Não há CNPJ, CPF, nome nem e-mail. Os valores podem revelar dado comercial e são tratados como sensíveis | devolver o resultado da simulação e permitir reconsulta por id | execução da funcionalidade solicitada (LGPD art. 7º, V, a confirmar) | 90 dias, depois exclusão automática (`telos.retention.days`) | a aplicação (papel `telos_app`); quem tem a chave de criptografia |
| Metadados da simulação (id, data, versão do motor, indicador de simulado) | tabela `simulation`, em claro | Não | consulta e auditoria técnica | idem | 90 dias | idem |
| Logs da aplicação | saída do contêiner | Não: registram id da simulação, estado, códigos de erro e rota. Não registram corpo, valores, cabeçalhos nem a chave de acesso | operação e diagnóstico | legítimo interesse (a confirmar) | a definir pela hospedagem | operador |
| Endereço de rede do cliente | memória do limitador de requisições (janela de 1 minuto) | **Sim, potencialmente** (endereço IP) | limitar abuso | legítimo interesse (a confirmar) | até 1 minuto, só em memória; não é gravado | a aplicação |

## O que a Telos não faz

- Não coleta cadastro, não tem contas de usuário, cookies, telemetria, analytics nem envio de dados a terceiros.
- Não usa serviço de IA nem de terceiros no tratamento.
- O único serviço externo ao backend é o motor oficial, em contêiner próprio, na rede interna, com o perfil `offline` (não consulta serviços externos para calcular). Restringir também a saída de rede dele no ambiente de hospedagem é uma pendência **não verificada**.

## Direitos do titular

Como não há dado pessoal armazenado, não há titular identificável. Se algum campo livre passar a aceitar dado pessoal,
este inventário e a exclusão sob demanda precisam ser revistos **antes** da mudança.

## Pendências (responsável de privacidade)

- Confirmar as bases legais acima e aprovar este inventário.
- Definir a retenção dos logs na hospedagem escolhida.
- Confirmar os prazos legais de comunicação de incidente à ANPD e aos titulares (ver [`INCIDENTES.md`](INCIDENTES.md)).
