# Runbook de rollback — intent `261201-bot-delete-discovery`

Base: `construction/ci-pipeline/ci-config.md` e `quality-gates.md`, os `infrastructure-design/infrastructure-specification.md` e `cicd-pipeline.md` das Units U1 a U5, `docs/runbooks/discovery.md`, `bot-deletion.md`, `real-discovery.md` e `real-close-request.md`, o `rollback-runbook.md` do intent `261113-trading-real-bot` e `deployment-pipeline-questions.md` (Q2).

Este runbook acrescenta ao runbook geral do intent `261113-trading-real-bot` só o que é deste intent. Em produção, nenhuma migração é revertida: só as imagens voltam.

## Ordem do rollback

1. **REAL primeiro.** Se o problema envolve o REAL, desligar `memetrade.real.close-requests.enabled` (encerramento) e, se preciso, `memetrade.real.enabled` ou o kill switch REAL. O saque continua disponível o tempo todo.
2. **Imagens.** Voltar a imagem da API, do worker, do web e do admin para o alvo permitido pela tabela abaixo, pelo caminho de rollback do runbook geral.
3. **Smoke e observação.** O rollback só termina com o smoke verde.

## Pisos do rollback (Q2)

| Momento | Alvo permitido | Por quê |
|---|---|---|
| Antes da primeira exclusão de bot e da primeira ordem de encerramento na mainnet | qualquer imagem anterior | nenhum dado novo depende do código novo |
| Depois da primeira exclusão de bot | só imagens que já contenham a U2 (`bot-delete-discovery` U2 ou posterior) | uma imagem anterior não conhece `bot_deletion` e mostraria os bots excluídos de novo, que poderiam ser ativados |
| Depois da primeira ordem `CLOSE_REQUEST` | só imagens que já contenham a U4 | uma imagem anterior não conhece a origem `CLOSE_REQUEST` (piso registrado na U4) |

Antes de voltar uma imagem, conferir no banco:

- `select count(*) from bot_deletion` (piso da U2);
- `select count(*) from real_order where origin = 'CLOSE_REQUEST'` (piso da U4).

## Voltar o filtro padrão

Uma versão do filtro nunca é apagada nem alterada. Para desfazer uma mudança do filtro, o fundador cria na tela "Filtro padrão" do admin uma versão nova com os valores antigos. Ela vale a partir do próximo ciclo de todos os bots que usam o padrão. Uma imagem anterior à U5 continua lendo a versão vigente, que é sempre a maior.

## Ensaio

Sem devnet, o ensaio deste runbook acontece na mainnet antes dos convites, com o REAL desligado e sem dado de convidado:

1. Implantar o SHA do intent.
2. Voltar para a imagem anterior.
3. Confirmar o smoke.
4. Implantar de novo o SHA do intent.

O ensaio do encerramento REAL entra no ensaio do kill switch e do saque com a carteira do fundador (team.md, Rollback).

## Escalonamento

O fundador é o único on-call. Se o rollback não estabiliza em 30 minutos, a decisão segue a ordem acima: kill switch REAL acionado, PAPER pausado pelo kill switch geral do admin, e investigação com os runbooks do intent.
