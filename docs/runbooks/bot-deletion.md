# Runbook — exclusão de bot com desfazer

Intent `261201-bot-delete-discovery`, Unit U2 (`u2-bot-deletion`). Fontes: `nfr-design/observability-design.md` (OD-1, OD-2), `nfr-design/reliability-design.md` (RD-1 a RD-5), `nfr-design/security-design.md` (SD-1 a SD-5), `infrastructure-design/infrastructure-specification.md` e `infrastructure-design/cicd-pipeline.md`.

Quem executa: o fundador. Nada deste runbook toca no ledger, no REAL nem em dado pessoal; a exclusão só grava e apaga a marca em `bot_deletion`.

## O que a Unit faz

- `DELETE /api/v1/bots/{botId}` marca o bot como excluído (linha em `bot_deletion`) ou apaga de verdade só o rascunho que nunca operou. Um bot `ACTIVE`, `PAUSED` ou `CLOSING_PENDING`, com posição PAPER aberta, ou REAL, é recusado com 409.
- `POST /api/v1/bots/{botId}/deletion/undo` tira a marca até 15 s depois da exclusão (`memetrade.bots.deletion.undo-window`, padrão `PT15S`, de 10 s a 30 s).
- A lista, as contagens, a leitura do bot pelo id e o despacho dos ciclos ignoram os bots marcados. O P&L do modo continua com a linha do bot excluído que teve ordem, com "Excluído" e a data.
- A migração `0032-bot-deletion.sql` só acrescenta a tabela `bot_deletion`, o índice por `tenant_id` e as permissões (`SELECT`, `INSERT`, `DELETE`; nunca `UPDATE`).

## 1. Métricas

Todas aparecem com zero desde a subida, em `/actuator/prometheus` e no CloudWatch Agent como as demais. Nenhum rótulo leva id de bot, pessoa ou tenant. Não há alerta nem painel novo (OD-3).

| Métrica (Prometheus acrescenta `_total`) | Rótulos | Processo | O que indica |
|---|---|---|---|
| `bot_deletions` | `outcome` (`MARKED`, `HARD_DELETED`), `market` | api | exclusões gravadas, contadas depois do commit |
| `bot_deletion_undos` | `outcome` (`UNDONE`, `EXPIRED`) | api | desfazer feitos e recusados pela janela |
| `bot_deletion_refusals` | `reason` (`STATE_ACTIVE`, `STATE_PAUSED`, `STATE_CLOSING_PENDING`, `OPEN_POSITION`, `REAL_NOT_AVAILABLE`, `CONFLICT`, `TENANT_MISMATCH`), `operation` (`DELETE`, `UNDO`) | api | recusas; `TENANT_MISMATCH` conta toda tentativa contra bot de outra conta, gravada ou não na auditoria |
| `bot_deletion_audit_failures` | `cause` (`QUEUE_FULL`, `DEADLINE`, `CONNECTION_TIMEOUT`, `ERROR`), `operation` (`DELETE`, `UNDO`, `REAL_DISCOVERY_ACCEPTANCE`, desde a U3) | api | eventos de recusa perdidos pela auditoria limitada; a resposta ao pedido nunca muda |
| `bot_cycles_skipped_deleted` | — | worker | ciclos já despachados que encontraram a marca e foram pulados |

Leitura rápida:

- `bot_deletion_audit_failures{cause="QUEUE_FULL"}` subindo junto com `bot_deletion_refusals{reason="TENANT_MISMATCH"}` é uma rajada contra bots de outras contas. A fila tem 64 lugares e a raia `REFUSAL` usa no máximo 1 das 2 conexões do pool `pnl-mismatch-audit`; a divergência do P&L REAL continua com a outra.
- `bot_deletion_refusals{reason="CONFLICT"}` alto indica exclusões disputando com ciclos ou comandos; a tela pede "Atualize e tente de novo".
- `bot_cycles_skipped_deleted` deve ficar perto de zero, porque o despacho já não escolhe bots marcados; um valor alto indica despachos feitos antes da exclusão.

## 2. Logs

Linhas `key=value`, com o `correlationId` no MDC, nunca com nome do bot, carteira, chave de idempotência ou cabeçalhos:

- `event=BOT_DELETED botId=… market=… outcome=MARKED|HARD_DELETED` (INFO)
- `event=BOT_DELETION_UNDONE botId=…` (INFO)
- `event=BOT_DELETE_REFUSED botId=… reason=…` (INFO; `reason=CONFLICT` em WARN)
- `event=BOT_DELETE_NOT_FOUND path=BOT_DELETE|BOT_UNDO reason=NOT_FOUND|TENANT_MISMATCH` (INFO)
- `event=BOT_REFUSAL_AUDIT_FAILED cause=… operation=… exceptionClass=…` (ERROR; até a U3 era `BOT_DELETION_AUDIT_FAILED`, sem `operation`: o executor passou a se chamar `BotRefusalAuditExecutor` e a thread `bot-refusal-audit-1`)
- `event=BOT_DELETION_POSITIONS_UNAVAILABLE botId=… exceptionClass=…` (WARN; a exclusão respondeu 503 e não gravou nada)
- `event=CYCLE_SKIPPED_DELETED botId=…` (INFO, no worker)

Os eventos de auditoria `BOT_DELETED`, `BOT_HARD_DELETED` e `BOT_DELETION_UNDONE` entram no outbox na mesma transação da gravação. `BOT_DELETE_REFUSED`, `BOT_UNDO_REFUSED` e o `TENANT_MISMATCH` da exclusão são gravados depois do rollback, no máximo um por hora por pessoa, bot e motivo.

## 3. Rollback

A implantação segue o expand-contract de sempre (`team.md`, "Deployment"): a migração 0032 roda antes das imagens novas e **nunca é revertida em produção**; só as imagens voltam.

1. Volte as imagens da API e do worker para a revisão anterior, pelo fluxo normal do `deploy.yml` (nada de TxSigner, KMS ou flag do REAL muda aqui).
2. A versão anterior não conhece `bot_deletion`: os bots marcados **reaparecem** na lista do dono como estavam ao serem excluídos (`STOPPED`, `VALIDATED` ou `DRAFT`), parados, sem ciclo. Nenhum dado se perde: a marca continua na tabela e volta a valer quando a U2 voltar.
3. Na versão anterior, a pessoa pode ativar de novo um bot que tinha excluído. Isso é aceito durante o rollback; avise os convidados se o rollback durar mais que a janela de observação.
4. Ao voltar para a U2, rode a consulta da seção 4 no smoke, **obrigatoriamente**.

## 4. Consulta de conferência (só leitura, obrigatória no smoke depois de voltar a U2)

Resultado esperado: **zero linhas**. Uma linha é um bot marcado fora de `DRAFT`, `VALIDATED` ou `STOPPED`, ou com posição PAPER aberta, o que só acontece se o bot foi mexido pela versão anterior durante um rollback.

```sql
select d.bot_id, b.state, d.market,
       (select count(*) from position p
         where p.bot_id = d.bot_id and p.status <> 'CLOSED' and p.quantity > 0) as open_positions
from bot_deletion d
join bot b on b.bot_id = d.bot_id
where b.state not in ('DRAFT', 'VALIDATED', 'STOPPED')
   or exists (select 1 from position p
               where p.bot_id = d.bot_id and p.status <> 'CLOSED' and p.quantity > 0);
```

Se aparecer alguma linha: o bot foi ativado na versão anterior depois de excluído. Na U2 ele não aparece na lista, o despacho não o escolhe (nenhum ciclo roda) e todo comando sobre ele responde `409 BOT_CONFLICT`, então a pessoa não consegue pará-lo pela tela. Registre o caso como defeito com o `bot_id` e, se houver posição PAPER aberta, decida com o fundador entre voltar de novo as imagens para a pessoa parar o bot na versão anterior ou corrigir a U2. Nunca apague nem altere a marca à mão.

## 5. Roteiro do ensaio (antes da primeira implantação na mainnet)

Na janela da mainnet sem convidados (`team.md`, "Pré-produção sem devnet"), com a conta do fundador e só bots PAPER:

1. Crie um bot PAPER, valide e exclua pela lista: o aviso "Desfazer" aparece e o bot some.
2. Desfaça dentro de 10 s: o bot volta igual.
3. Exclua de novo pela tela do bot: a tela vai para a lista com o aviso.
4. Espere mais de 15 s e tente desfazer pela API com uma chave nova: `409 UNDO_WINDOW_EXPIRED`.
5. Crie um rascunho e exclua: "Apagar o rascunho", sem aviso.
6. Abra o link do bot excluído: "Bot não encontrado".
7. Confira as métricas da seção 1 (contagens esperadas) e rode a consulta da seção 4 (zero linhas).
8. Faça o rollback das imagens (seção 3), confira que o bot marcado reaparece parado, volte para a U2 e rode a consulta da seção 4 de novo.

## 6. Portão de implantação

A U2 muda leituras pesadas (P&L por modo, lista de bots, despacho dos ciclos). Pela regra do `project.md` ("ALWAYS exigir, para implantar um SHA na mainnet, `ci` e `security` verdes e a aprovação do fundador e, quando a mudança toca o REAL, o TxSigner ou uma leitura pesada, também um run verde do `load-test` do mesmo SHA"), implantar exige, do mesmo SHA:

- `ci` e `security` verdes;
- **dois** runs verdes do workflow manual `load-test`: o cenário `pnl-by-mode` (NFR4.1) e o cenário `u5` (NFR4.2), ambos com 30% dos bots de cada pessoa marcados pela rota `DELETE` (`scripts/load/bot-deletion-seed.mjs`), sem mudança nos limites (`PNL_LIMITS`, `U5_LIMITS`);
- a aprovação do fundador no Environment `mainnet`.
