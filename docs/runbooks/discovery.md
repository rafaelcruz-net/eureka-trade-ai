# Runbook — descoberta automática: alertas e rollback pela imagem

Intent `261201-bot-delete-discovery`, Unit U1 (`u1-discovery-paper`). Fontes: `functional-design/rules.md` (BR1 a BR5), `nfr-design/observability-design.md` (OD-1 a OD-4), `nfr-design/reliability-design.md`, `infrastructure-design/infrastructure-specification.md` e `infrastructure-design/cicd-pipeline.md`.

A descoberta automática é do PAPER. Um bot em descoberta não tem tokens nem regras próprias: a cada ciclo, o worker lê a versão vigente do filtro padrão, pede ao banco até 10 tokens que passam em todas as regras (sem campo `unknown`, velho ou sem avaliação de risco), acrescenta as posições abertas só para saída (`EXIT_ONLY`) e segue o caminho de sempre: decisão, barreira e execução PAPER. Cada ciclo grava um registro em `cycle_selection_record` (expurgado em 30 dias pelo `cycleSelectionPurge`). No REAL, a descoberta é recusada até a U3; os bots REAL com regras usam a mesma seleção no banco.

A descoberta **não tem flag**: as flags da `team.md` são do REAL. Voltar atrás é sempre pela imagem (seção 5).

## 1. Bot sem token há 24 horas (alerta `DiscoveryBotStarved`)

O gauge `discovery_bots_without_selection_24h{mode}` conta os bots `ACTIVE` em descoberta, ativos há 24 horas ou mais, sem nenhum ciclo com token selecionado nesse período. O `DiscoveryStarvationJob` recalcula a cada 5 minutos.

1. Confira se o scanner está recebendo dados: tela do scanner e alertas da fonte de mercado (`docs/runbooks/coingecko-api-key.md`, seção 3).
2. Confira o filtro vigente em `GET /api/v1/discovery/default-filter`. Um filtro muito apertado deixa todos os bots sem token; a mudança de versão é da administração (U5) e é auditada.
3. Na tela do bot, "Tokens do último ciclo" mostra "Nenhum token passou no filtro no último ciclo." quando o ciclo rodou e nada passou, ou o motivo quando o ciclo só avaliou saídas.
4. Nada é pago nem perdido: um bot sem token não compra. Não pause bots só por este alerta.

## 2. Seleção indisponível (alerta `DiscoveryUnavailable`)

`discovery_cycle_unavailable_total{reason}` sobe quando a leitura antes do ciclo (1 s de `statement_timeout`) falha: `FILTER_UNAVAILABLE` (o filtro padrão) ou `LISTING_UNAVAILABLE` (a seleção do scanner). Nesses ciclos o bot só avalia saídas; nenhuma compra acontece. A linha `WARN` `Discovery selection not used: botId=.., mode=.., reason=..` está no grupo de logs do worker.

1. Veja a saúde do banco (conexões, CPU, consultas longas) e o `MarketTokenResolvedRefresher` (linhas `Market resolved refresh failed`).
2. Se o banco estiver lento, o alerta some sozinho quando ele volta; a seleção nunca usa dado velho em vez da leitura.
3. A seleção trocada durante o ciclo (`discovery_selection_changed_total`, reason `SELECTION_CHANGED`) não alerta: acontece quando a pessoa edita a seleção no meio de um ciclo.

## 3. Divergência e compra descartada (alerta `DiscoveryFilterMismatch`)

Dois casos acendem o alerta:

- mais de 20% dos candidatos do banco recusados de novo pelo domínio numa hora, com pelo menos 50 candidatos (`discovery_filter_mismatch_total` sobre `discovery_candidates_total`). Uma recusa isolada perto do limite de frescor é esperada, porque a linha resolvida pode ficar até cerca de 60 s atrás das observações. Muitas recusas indicam diferença entre a consulta no banco e a regra do domínio: é defeito, abra um registro com as linhas `WARN` `Discovery filter mismatch`.
- qualquer compra para um mint `EXIT_ONLY` descartada (`discovery_exit_only_buy_discarded_total`, linha `ERROR` `Discovery buy of an exit-only mint discarded`). A compra nunca chega à barreira; o alerta existe porque o motor de decisão não deveria propor essa compra. É defeito.

Nenhum dos dois casos movimenta dinheiro. Se as recusas forem muitas e o fundador preferir parar a descoberta, faça o rollback pela imagem (seção 5).

## 4. Consulta do gauge parada (alerta `DiscoveryStarvationQueryFailing`)

`discovery_starvation_last_success_timestamp_seconds` não muda há 30 minutos: o `DiscoveryStarvationJob` está falhando (linha `WARN` `Discovery starvation query failed`, contador `discovery_starvation_query_failures_total`). O gauge da seção 1 fica com o último valor. Veja a saúde do banco; o job roda de novo a cada 5 minutos sem ação manual.

## 5. Rollback pela imagem

Só as imagens da API e do worker voltam. **Nenhuma migração é revertida** (`team.md`, Deployment): as migrações 0028 a 0031 só acrescentam.

O que acontece na versão anterior:

- ela ignora as tabelas e colunas novas (`default_filter_version`, `bot_creation_fact`, `cycle_selection_record`, `market_token_resolved`, `market_resolved_refresh_state`, `bot.active_since`, `market_observation.recorded_at`);
- ela lê a seleção do bot como árvore JSON e ignora o campo `kind`;
- um bot em descoberta tem seleção vazia, e a versão anterior não compra nada com seleção vazia: é falha segura. Ele continua `ACTIVE` sem operar até a volta da versão nova, ou até a pessoa escolher tokens ou filtros próprios;
- se a versão anterior gravar a seleção de um bot durante a troca, o `kind` some; ao voltar, a versão nova o deriva (com mints vira `TOKENS`, só com regras vira `CUSTOM_RULES`, vazia vira `DISCOVERY`).

Passos:

1. No GitHub, rode o `deploy.yml` com o SHA anterior aprovado (mesmo portão de sempre: `ci` e `security` verdes e a aprovação do fundador).
2. Acompanhe a troca rolling até a tarefa antiga sair. Gatilhos para voltar durante a janela de observação (10 minutos): 5xx acima de 1% das requisições em 5 minutos; linhas `Bot cycle rolled back` acima do dobro da linha de base em 10 minutos; qualquer linha `ERROR` de compra `EXIT_ONLY` descartada.
3. Rode o smoke da implantação e confira que a tela do bot abre e que os bots `TOKENS` e `CUSTOM_RULES` seguem operando.
4. Avise os convidados que têm bot em descoberta de que ele fica sem operar até a correção.

### Ensaio

Antes da implantação que leva a U1, ensaie o rollback no ambiente local: suba a versão nova com `bash scripts/verify.sh`, crie um bot PAPER em descoberta e espere um ciclo; troque as imagens da API e do worker pela versão anterior sem tocar no banco; confira que a versão anterior sobe, que o bot em descoberta não compra e que os demais bots seguem; volte para a versão nova e confira que o bot em descoberta volta a selecionar.

## 6. Dados pessoais

`cycle_selection_record` e `bot_creation_fact` guardam só o `tenant_id` como dado ligado à pessoa. A exclusão de conta apaga as linhas do tenant pelas portas `SelectionRecordErasure` e `CreationFactErasure`, na mesma transação da anonimização. Os logs das rotas novas levam só `botId`, `kind` e `correlationId`; o evento `BOT_SELECTION_CHANGED` leva os mints abreviados (`AbCd...WxYz`), porque a trilha de auditoria recusa uma palavra inteira que pareça endereço de carteira.

## 7. Filtro padrão pelo admin (U5)

Desde a U5, o administrador cria versões novas do filtro padrão na tela "Filtro padrão" do app admin (`POST /api/v1/admin/discovery/default-filter/versions`). Cada versão é só inserida e auditada (`DEFAULT_FILTER_VERSION_CREATED`, com a anterior, a nova e o autor); as recusas ficam na trilha como `DEFAULT_FILTER_VERSION_REFUSED`. A versão nova vale a partir do próximo ciclo de todos os bots em descoberta, inclusive os REAL, sem refazer o aceite do REAL.

- **Voltar o filtro = criar versão nova com os valores antigos; nenhuma versão é apagada.** Se os valores antigos afrouxam algum campo, a tela pede a confirmação com as contagens de bots PAPER e REAL.
- Voltar a imagem da API (seção 5) só tira as rotas novas do admin: as versões criadas continuam no banco e valendo no ciclo.
- Depois de afrouxar o filtro, acompanhe `discovery_empty_cycles` e o alerta `DiscoveryBotStarved` (seção 1); depois de apertar, os ciclos vazios podem subir, e isso não é defeito.
