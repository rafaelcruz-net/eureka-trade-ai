# Runbook — descoberta automática no REAL

Intent `261201-bot-delete-discovery`, Unit U3 (`u3-real-discovery`). Fontes: `nfr-design/security-design.md` (SD-1 a SD-4), `nfr-design/reliability-design.md` (RD-1 a RD-5), `nfr-design/performance-design.md` (PD-1 a PD-3), `nfr-design/observability-design.md` (OD-1 a OD-3), `infrastructure-design/infrastructure-specification.md` (Rollback) e `infrastructure-design/cicd-pipeline.md`.

Quem executa: o fundador. Nada deste runbook corrige dado direto no banco; as consultas são só de leitura.

## O que a Unit faz

- Um bot REAL pode usar a "Descoberta automática" (o filtro padrão vigente). O rascunho guarda a descoberta sem aceite, mas a **validação** do rascunho (`PUT /api/v1/bots/{botId}/draft`, etapa 3), **cada gravação** da edição da seleção para a descoberta (`PUT /api/v1/bots/{botId}/selection`) e a **ativação** (`start` e `resume`) exigem o aceite "Entendo que o bot escolhe sozinho os tokens que compra com o meu SOL". Sem ele: `422 REAL_DISCOVERY_ACCEPTANCE_REQUIRED`, nada gravado.
- Cada aceite é uma linha nova e imutável em `bot_real_discovery_acceptance` (origem `WIZARD_VALIDATE` ou `EDIT_SELECTION`, pessoa e instante do token), com o evento `REAL_DISCOVERY_ACCEPTED` na mesma transação. A recusa gera `REAL_DISCOVERY_ACCEPTANCE_MISSING` depois do rollback, no máximo um por hora por pessoa, bot e rota.
- O ciclo de um bot REAL em descoberta lê a lista de bloqueio do REAL (só os mints de `solana`) antes da transação do ciclo e tira os bloqueados dos candidatos **no banco, antes da ordenação e do corte de 11**. Sem a lista lida (falha ou prazo de 1 s), o ciclo faz **só saídas** (`BLOCKLIST_UNAVAILABLE`). A barreira do REAL continua conferindo a lista de novo em toda compra.
- Bots PAPER e REAL com filtros próprios ou tokens escolhidos não leem a lista no ciclo.
- A migração `0033-real-discovery-acceptance.sql` só acrescenta: a tabela dos aceites (só `SELECT` e `INSERT` para a aplicação; `UPDATE` e `TRUNCATE` recusados por gatilho) e as colunas `blocked_removed` e `unavailable_detail` do registro do ciclo, sem mudar a restrição de `outcome`. O estado novo é gravado como `LISTING_UNAVAILABLE` com `unavailable_detail = 'BLOCKLIST'`, para a imagem anterior continuar lendo as linhas.
- Não há configuração nova: o prazo da leitura é o de `memetrade.discovery.selection-read-timeout` (1 s).

## 1. Primeiro uso na mainnet

Pela regra do `project.md` ("ALWAYS fazer o primeiro uso do REAL na mainnet só com a carteira do fundador, com um teto autorizado baixo..."):

1. A descoberta no REAL é usada primeiro **só pela carteira do fundador**, com o **teto autorizado baixo** escolhido por ele. Nenhum convidado usa o REAL nesta fase (`project.md`, Forbidden: nada de REAL a convidado na fase só PAPER).
2. Antes de criar o bot, confira a lista de bloqueio na tela do administrador e bloqueie os tokens que não quer ver comprados.
3. Crie o bot REAL em "Descoberta automática" pelo assistente: na confirmação, o aviso e a caixa aparecem desmarcados; "Próximo" só envia com a caixa marcada.
4. Acompanhe os três primeiros ciclos com as métricas e os logs das seções 2 e 3: `discovery_selected_tokens{mode="REAL"}`, `discovery_blocked_removed{mode="REAL"}` e a linha `Discovery selection: ... mode=REAL`.
5. Só depois de 7 dias da carteira do fundador sem divergência (`team.md`, "Rollout do REAL") a descoberta no REAL entra no rollout para convidados.

## 2. Métricas

Todas existem com zero desde a subida, em `/actuator/prometheus` e no CloudWatch Agent. Nenhum rótulo leva bot, pessoa, tenant ou mint. Não há alerta novo (OD-3).

| Métrica (Prometheus acrescenta `_total` aos contadores) | Rótulos | Processo | O que indica |
|---|---|---|---|
| `bot_real_discovery_acceptances` | `origin` (`WIZARD_VALIDATE`, `EDIT_SELECTION`) | api e worker | aceites gravados, contados depois do commit |
| `bot_real_discovery_acceptance_refusals` | `route` (`DRAFT_VALIDATE`, `SELECTION`, `START`) | api | recusas por falta do aceite, gravadas ou não na auditoria |
| `bot_deletion_audit_failures` | `cause`, `operation` (`DELETE`, `UNDO`, `REAL_DISCOVERY_ACCEPTANCE`) | api | eventos de recusa perdidos pela auditoria limitada; a resposta nunca muda (sempre 422) |
| `discovery_cycle_unavailable` | `mode`, `reason` (`FILTER_UNAVAILABLE`, `BLOCKLIST_UNAVAILABLE`, `LISTING_UNAVAILABLE`) | worker | ciclos que só avaliaram saídas; `BLOCKLIST_UNAVAILABLE` só aparece em `mode="REAL"` |
| `discovery_blocked_removed` | `mode` | worker | sumário, por ciclo de bot em descoberta, de quantos tokens que passavam no filtro estavam bloqueados |
| `discovery_selected_tokens`, `discovery_empty_cycles` | `mode`, `kind` | worker | os mesmos da U1, agora também com `mode="REAL"` e `kind="DISCOVERY"` |

Leitura rápida:

- `discovery_cycle_unavailable{mode="REAL",reason="BLOCKLIST_UNAVAILABLE"}` subindo: a lista de bloqueio não está sendo lida a tempo. O bot não compra nada, só vende. Confira o banco e o log `Discovery selection unavailable: ... reason=BLOCKLIST_UNAVAILABLE` (seção 3).
- `discovery_blocked_removed{mode="REAL"}` alto e `discovery_empty_cycles{mode="REAL"}` subindo: os bloqueios estão tirando os melhores candidatos. Revise a lista de bloqueio ou o filtro padrão na administração.
- `bot_real_discovery_acceptance_refusals{route="START"}` acima de zero: um bot REAL em descoberta sem aceite tentou ativar. A validação e a edição já impedem esse caso; registre como defeito com o horário.
- O alerta de 24 horas sem token (U5) deve somar os dois modos (OD-3).

## 3. Logs

Sem mint bloqueado, motivo ou autor de bloqueio, nome do bot, chave de idempotência ou cabeçalhos:

- `Real discovery acceptance recorded: botId=…, origin=WIZARD_VALIDATE|EDIT_SELECTION` (INFO, depois do commit)
- `Real discovery acceptance missing: botId=…, route=DRAFT_VALIDATE|SELECTION|START` (INFO)
- `Discovery selection: botId=…, mode=REAL, status=…, selected=…, blockedRemoved=…` (INFO, um por ciclo de bot REAL em descoberta)
- `Discovery selection unavailable: botId=…, reason=BLOCKLIST_UNAVAILABLE, exceptionClass=…` (WARN, no worker)
- `event=BOT_REFUSAL_AUDIT_FAILED cause=… operation=REAL_DISCOVERY_ACCEPTANCE exceptionClass=…` (ERROR)

## 4. Rollback

A implantação segue o expand-contract (`team.md`, "Deployment"): a migração 0033 roda antes das imagens novas e **nunca é revertida em produção**; só as imagens voltam. O saque continua disponível durante todo o rollback.

1. **Desligue o REAL primeiro**: o flag do REAL (`memetrade.real.enabled` e `txsigner.real.enabled`, implantação de flag separada) ou o kill switch REAL na administração. Nenhum bot REAL compra a partir daí.
2. **Volte as imagens** da API e do worker para a revisão anterior, pelo fluxo normal do `deploy.yml`.
3. A versão anterior:
   - ignora a tabela dos aceites e as colunas novas e lê o registro do ciclo sem erro (o estado da lista indisponível aparece como `LISTING_UNAVAILABLE`);
   - não deixa validar um bot REAL novo em descoberta;
   - deixaria um bot REAL em descoberta **já ativo** rodar ciclos sem a lista na seleção (a barreira ainda recusa token bloqueado).
4. **Antes de religar o REAL numa versão anterior à U3**, rode a consulta da seção 5 e **pause** cada bot listado (pela tela do bot, com a conta dona, ou pela administração). Nenhuma correção direto no banco.
5. Quando a U3 voltar, os aceites e a lista na seleção valem de novo, sem ação manual; os bots pausados voltam pelo "Retomar" do dono.

## 5. Consulta de conferência (só leitura)

Lista os bots REAL em descoberta que podem rodar ciclos. Rode antes de religar o REAL numa versão anterior à U3; o resultado esperado depois das pausas é **zero linhas**.

```sql
select b.bot_id, b.state, b.updated_at,
       (select count(*) from bot_real_discovery_acceptance a where a.bot_id = b.bot_id) as acceptances
from bot b
where b.market = 'REAL'
  and coalesce(b.token_selection ->> 'kind', 'DISCOVERY') = 'DISCOVERY'
  and coalesce(jsonb_array_length(b.token_selection -> 'tokens'), 0) = 0
  and coalesce(jsonb_array_length(b.token_selection -> 'rules'), 0) = 0
  and b.state = 'ACTIVE'
  and not exists (select 1 from bot_deletion d where d.bot_id = b.bot_id);
```

## 6. Roteiro do ensaio (antes de liberar a descoberta no REAL a qualquer convidado)

Na janela da mainnet com a carteira do fundador e o teto baixo (seção 1):

1. Crie o bot REAL em descoberta pelo assistente; confira que sem a caixa "Próximo" não envia e que com ela o bot fica validado.
2. Bloqueie na administração um token que aparece em "Tokens do último ciclo" e confira, no ciclo seguinte, que ele sai da lista e que `discovery_blocked_removed{mode="REAL"}` registra a contagem.
3. Desligue o REAL (seção 4, passo 1) e volte as imagens.
4. Pause o bot (seção 4, passo 4) e rode a consulta da seção 5: zero linhas.
5. Com a imagem anterior, abra "Tokens do último ciclo" de um bot cujo último ciclo teve a lista indisponível e confira que a tela carrega (a imagem anterior lê `LISTING_UNAVAILABLE`).
6. Volte a U3, retome o bot e confira que o aceite continua gravado e que a lista volta a valer no ciclo seguinte.

## 7. Portão de implantação

A U3 toca o REAL. Pela regra do `project.md` ("ALWAYS exigir, para implantar um SHA na mainnet, `ci` e `security` verdes e a aprovação do fundador e, quando a mudança toca o REAL, o TxSigner ou uma leitura pesada, também um run verde do `load-test` do mesmo SHA"), implantar exige, do mesmo SHA:

- `ci` e `security` verdes;
- um run verde do workflow manual `load-test` com o cenário `real` (bot 2 de cada carteira em descoberta, 50 mints bloqueados, 20 entre os candidatos; razão de no máximo 1,2 entre o p95 de `selection=DISCOVERY` e o de `selection=CUSTOM_RULES`, com pelo menos 500 ciclos em cada grupo), sem mudança nos limites de `scripts/load/real-stats.mjs`;
- a aprovação do fundador no Environment `mainnet`.
