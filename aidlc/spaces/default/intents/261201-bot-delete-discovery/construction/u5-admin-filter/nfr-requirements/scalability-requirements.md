# Requisitos de escalabilidade — U5 `u5-admin-filter`

Base: `construction/u5-admin-filter/functional-design/functional-spec.md` (F6) e `rules.md` (BR4.1 a BR4.4), `inception/requirements-analysis/requirements.md` (NFR4, NFR11), `inception/contract-design/contract-summary.md` (C10), `codekb/eureka-trader-ai/technology-stack.md`.

## Volume esperado

| Dado | Beta (primeira leva) | Limite de desenho |
|---|---|---|
| Convidados | até 20 | 200 |
| Bots criados | cerca de 200 | 2.000 |
| Ordens PAPER | alguns milhares | 100.000 |
| Versões do filtro | poucas dezenas | 1.000 |

- **NFR4.9** A consulta das metas cumpre a NFR4.5 até o limite de desenho da tabela acima. Acima disso, a consulta passa a ser paginada, num intent próprio; a resposta de hoje não tem paginação. A primeira leva tem até 20 pessoas, e mais de 20 exige nova medida de capacidade (team.md, Deployment).
- **NFR4.10** A primeira ordem PAPER de cada bot é lida por um índice que já começa por `bot_id` em `paper_order`; se o índice não existe, a U5 acrescenta um índice novo (só acréscimo, sem remover nada). Teste: o plano da consulta (`EXPLAIN`) no teste de integração usa um índice, sem varrer a tabela inteira.
- **NFR4.11** O histórico de versões devolve todas as versões sem paginação até 1.000 versões. É uma tabela pequena que só cresce por ação manual do administrador.

## Concorrência

- **NFR4.12** Duas criações de versão ao mesmo tempo a partir da mesma versão base nunca geram duas versões com o mesmo número: uma grava e a outra recebe 409 `FILTER_VERSION_CONFLICT` (BR1.5). Teste de integração com duas criações em paralelo.
- **NFR4.13** O intervalo entre a recontagem dos afetados e a gravação da versão não é atômico, e é um risco aceito: um bot pode ser criado ou excluído nesse intervalo. A contagem é informação para a confirmação, não uma trava. A versão vale para todos os bots em descoberta no próximo ciclo, qualquer que seja a contagem (BR2.5).
