# RAID — Excluir bot e descoberta automática pelo scanner

Base: `ideation/intent-capture/intent-statement.md`, `feasibility-assessment.md` e `constraint-register.md`.

## Riscos

| ID | Risco | Prob. | Impacto | Mitigação |
|---|---|---|---|---|
| R1 | Um bot REAL em descoberta automática compra um token ruim ou manipulado, sem lista de permitidos e sem flag própria (Q1 = A, Q2 = B). | Média | Alto | Rollout do REAL por etapas já afirmado: primeiro a carteira do fundador com teto baixo; filtro padrão com score de risco e idade mínima; lista de bloqueio do REAL; kill switch; teto autorizado por usuário. Reavaliar uma flag ou filtro mais rígido se o ensaio do fundador mostrar problemas. |
| R2 | Excluir um bot altera totais de P&L já vistos pelo usuário ou quebra a reconciliação. | Média | Alto | Exclusão como marcação, sem tocar no ledger; testes de P&L escritos antes do código com cenários determinísticos (bot excluído com e sem operações). |
| R3 | Excluir um bot REAL com posição aberta deixa dinheiro preso sem bot que o feche. | Baixa | Alto | Só permitir com `STOPPED` e sem posição aberta; recusar em `CLOSING_PENDING`; teste de regra. |
| R4 | A descoberta escolhe tokens diferentes a cada ciclo e gera muitas ordens pequenas. | Média | Médio | Os limites e controles de risco por ordem continuam valendo; acompanhar no ensaio. |
| R5 | Mudar o filtro padrão pelo administrador muda o comportamento de todos os bots em descoberta de uma vez. | Média | Médio | Mudança auditada; definir na etapa de requisitos se vale para bots existentes ou só novos. |
| R6 | Mais escopo antes dos convites atrasa o beta. | Média | Médio | Sem data fixa (Q4); acompanhar no planejamento de entrega. |

## Suposições

| ID | Suposição | Como confirmar |
|---|---|---|
| A1 | O scanner local (simulado) e o real (CoinGecko) trazem liquidez, volume, holders, idade e score de risco em quantidade suficiente para o filtro padrão escolher tokens. | Etapa de requisitos e teste com a fonte real. |
| A2 | Uma marcação de exclusão no bot basta para tirá-lo das listas sem mudar o modelo do ledger. | Desenho de domínio. |

## Problemas

None.

## Dependências

| ID | Dependência | Situação |
|---|---|---|
| D1 | Lançamento do beta (`261201-mainnet-beta-launch`): os convites esperam este trabalho. | Em andamento no outro intent |
| D2 | Rollout do REAL na mainnet com a carteira do fundador, para provar a descoberta no REAL. | Depende do primeiro `apply` da mainnet |

## Assumptions & Open Questions

- Os valores do filtro padrão e o que o P&L mostra de um bot excluído ficam para a etapa de requisitos. [assumption]
