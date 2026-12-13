# Desenho de infraestrutura — U2 `u2-scanner-trend` — Perguntas

Base:
- `construction/u2-scanner-trend/nfr-design/` (`performance-design.md`, `reliability-design.md`, `scalability-design.md`, `security-design.md`, `observability-design.md` e `logical-components.md`), com `nfr-design-questions.md` confirmado;
- `construction/u2-scanner-trend/nfr-requirements/` e `functional-design/` (`functional-spec.md`, BR5.2 sobre o texto do `load-test.yml`);
- `construction/u1-pnl-chart/infrastructure-design/` (o modelo de uma etapa sem pergunta aberta e o trecho do cenário `charts` em `cicd-pipeline.md`) e `u1-pnl-chart/code-generation/code-summary.md` (o trecho pronto do `load-test.yml`, com `timeout-minutes` de 150 para `charts`);
- `team.md` (Way of Working, Testing Posture e Deployment) e `project.md` (Corrections: CloudWatch Agent a cada 120 s e janelas dos alarmes; Testing Posture: GC e heap no relatório de carga);
- no código: `infra/terraform/main.tf` (`api_environment` com `DB_POOL_MAX_SIZE = "20"` e os ajustes `MEMETRADE_PNL_BYMODE_*`; `worker_environment` com 32 e 40), `docker-compose.yml`, `infra/docker-compose.real.yml`, `apps/api/src/main/resources/application.yml` (`memetrade.discovery.selection-read-timeout: 1s`, sem variável no Terraform), `scripts/load/charts.mjs` e `load-test-charts.test.mjs`, e `.github/workflows/load-test.yml` (só leitura; o cenário `charts` da U1 ainda não foi colado pelo fundador).

Já decidido: nenhuma tabela, changeset, passada agendada, limpeza, pacote ou recurso AWS novo, e nenhuma chamada nova à CoinGecko (NFR5.1 a NFR5.5, NFR6.1, NFR11.2); o pool de 20 conexões da API e os pools do `worker` (32 e 40) não mudam, e a `RuntimeSettingsGuard` não ganha agendamento novo; o tempo máximo da tendência é `memetrade.marketdata.trend-read-timeout`, padrão `2s`, aceito de `1s` a `5s` pela `RuntimeSettingsGuard`, com estouro em `503 SERVICE_UNAVAILABLE` (NFR1.12); os três contadores (`scanner_trend_reads_total`, `scanner_change24h_total`, `scanner_trend_directions_total`), o `WARN` `scanner_trend_read_failed`, o alarme candidato da razão `NO_REFERENCE` (50% em 1 hora, avaliado só 24 h depois da implantação) e o SLO candidato de 99% em 30 dias ficam só descritos para a etapa de observabilidade (NFR8.1 a NFR8.8); o cenário de carga `charts` da U1 ganha a lista com `change24h` (a cada 15 s) e a tendência com 100 tokens (a cada 5 min e na troca de página), com p95 ≤ 1 s por rota, contêineres abaixo de 900 MB, a URL de 100 tokens conferida e GC e heap no relatório (NFR1.1 a NFR1.5); o fundador cola o texto atualizado no `load-test.yml` (BR5.2, `team.md`); nada é implantado neste intent e o rollback de uma publicação futura volta só a imagem, porque a Unit não tem migração.

Não há pergunta aberta para o fundador nesta etapa. O que muda na infraestrutura é consequência direta do que já foi decidido, e cada decisão fica registrada no artefato correspondente:
- **a propriedade nova fica só no `application.yml`:** `memetrade.marketdata.trend-read-timeout: 2s` entra com o padrão no `application.yml`, como `memetrade.discovery.selection-read-timeout`, sem variável no `api_environment` do Terraform nem no `docker-compose.yml`; assim os testes do Terraform não mudam e uma imagem antiga ou nova se comporta igual. Mudar o valor na mainnet seria uma implantação própria do Terraform, que só entra se a medida pedir, depois da ordem de correção de NFR1.7 (índice parcial e, depois, cache) (`infrastructure-specification.md`);
- **nenhum arquivo de infraestrutura muda:** `infra/terraform/`, `docker-compose.yml`, `infra/docker-compose.real.yml` e `infra/observability/` ficam como estão; as regras de alerta dos contadores novos ficam para a etapa de observabilidade, como na U1, e o `promtool check rules` da CI não é afetado (`infrastructure-specification.md`, `monitoring-design.md`);
- **dados do cenário de carga semeados por SQL:** o `charts.mjs` grava, antes da medida, 24 h de amostras de preço de 5 min para os 100 tokens da página, com mints sintéticos e as duas fontes simuladas (cerca de 57 600 linhas, o volume local de NFR5.2), no mesmo padrão dos retratos semeados pela U1; sem isso, a tendência e a referência de 24 h leriam tabela quase vazia e o p95 não mediria nada (`cicd-pipeline.md`);
- **mesmas pessoas e mesma janela no cenário:** as 20 pessoas leem a série do P&L, a lista e a tendência na mesma janela de medida; o grupo `scanner` (60 por minuto) e o limite da rota da série (30 por minuto) são contados à parte, e o ritmo (4 listas por minuto, mais a tendência) fica abaixo do limite; o teste `node:test` confere a montagem da URL de 100 tokens e as asserções novas (`cicd-pipeline.md`);
- **um único trecho para o fundador colar:** como o cenário `charts` da U1 ainda não está no `load-test.yml`, a geração de código da U2 entrega um trecho que substitui o da U1 (a descrição do cenário e a mesma opção `charts`), mantendo `timeout-minutes` de 150 para `charts`, porque a janela de medida não cresce; se o run passar perto do limite, o ajuste é do fundador, com o número medido (`cicd-pipeline.md`);
- **CI e publicação sem mudança:** nenhum workflow muda; os jobs `backend`, `frontend`, `contract`, `smoke` e `e2e` cobrem a Unit como hoje, e o portão de uma publicação futura inclui o run verde do `load-test` (`charts`) do mesmo SHA, porque a lista e a tendência são leituras pesadas (`team.md`, Deployment) (`cicd-pipeline.md`).

## Consolidated Summary Confirmation

- A propriedade `memetrade.marketdata.trend-read-timeout: 2s` entra só no `application.yml`, sem variável nova no Terraform nem no Docker Compose.
- Nenhum arquivo de infraestrutura muda (`infra/terraform/`, as composições e `infra/observability/`); as regras de alerta dos contadores novos ficam para a etapa de observabilidade.
- O cenário de carga `charts` semeia por SQL 24 h de amostras de 5 min para 100 tokens sintéticos com as duas fontes simuladas, antes da medida.
- As 20 pessoas leem a série do P&L, a lista e a tendência na mesma janela de medida, abaixo dos limites de cada rota; o `node:test` confere a URL de 100 tokens.
- A geração de código entrega um único trecho do `load-test.yml` que substitui o da U1, com `timeout-minutes` de 150 para `charts`.
- Nenhum workflow muda; o portão de uma publicação futura inclui o run verde do `load-test` (`charts`) do mesmo SHA.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
