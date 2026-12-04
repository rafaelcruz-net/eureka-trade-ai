# NFR Design U3 (u3-real-discovery) — Perguntas

Contexto conferido no código:

- **Duas formas de auditar recusas já existem no módulo `bots`:**
  - A recusa da criação REAL (`auditRefusal`) é gravada de forma síncrona, numa transação própria. Uma falha responde 503.
  - As recusas da exclusão da U2 vão pelo `DeletionAuditExecutor`: uma thread própria e uma fila de 64, que nunca espera, usando `publishOncePerHour` na faixa `REFUSAL` do pool `pnl-mismatch-audit`. Uma falha só conta na métrica, e a resposta não muda.
- **O cronômetro do ciclo já escreve o tipo da seleção.** O `CycleStopwatch` grava `selection=<kind>` na linha do ciclo, inclusive para bot REAL. O `real-stats.mjs` só precisa ler os grupos.
- **Os aceites gravados são auditados na transação do comando,** como os eventos de efeito da U2.

## Q1. [Segurança e confiabilidade] Por qual caminho vai a auditoria da recusa por falta do aceite?

A. Pelo `DeletionAuditExecutor` da U2, que passa a se chamar `BotRefusalAuditExecutor` e ganha a operação recusada `REAL_DISCOVERY_ACCEPTANCE`. A recusa sai da thread da requisição, nunca espera e nunca muda a resposta (sempre 422). Uma auditoria perdida só conta na métrica. Isso corrige a BR1.8 do Functional Design, que pedia 503 na falha da auditoria.
B. Síncrona, como a recusa da criação REAL: uma transação própria depois do rollback, com `publishOncePerHour`. Uma falha da auditoria responde 503, como diz a BR1.8.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
