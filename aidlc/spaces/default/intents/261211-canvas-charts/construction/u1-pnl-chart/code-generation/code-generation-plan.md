# Plano de geração de código — U1 `u1-pnl-chart`

## Summary

- Builds: a fatia do gráfico do P&L PAPER, com a passada horária de retratos no `worker`, a tabela, a rota `GET /api/v1/pnl/paper/history`, a limpeza, a privacidade, o cartão SVG no painel, o seeder de teste, o spec da fatia e o cenário de carga
- Touches: `apps/api` (`pnl`, `bots`, `privacy`, `shared/scheduling`, `shared/config`, changeset 0035, OpenAPI do convidado, `route-registry.yml`, `application-worker.yml`), `apps/web` (`components/charts`, `features/dashboard`, tipos gerados, `e2e/zz-pnl-chart`), `scripts/load`, `docker-compose.yml`, `infra/docker-compose.real.yml`, `infra/terraform`
- Tests: cerca de 70 testes no backend (unidade, integração com Testcontainers e ArchUnit), cerca de 40 no Jest, 1 spec Playwright da fatia e 1 teste `node:test` do cenário de carga

Base:
- `construction/u1-pnl-chart/functional-design/` (entities, rules BR1.1 a BR6.2, functional-spec, frontend-components);
- `construction/u1-pnl-chart/nfr-requirements/`, `nfr-design/` e `infrastructure-design/`, com os achados menores das revisões;
- `inception/contract-design/contract-summary.md` (C1, C5, C7, C8);
- `inception/domain-design/decisions.md` (ADR-001, ADR-003, ADR-004, ADR-005, ADR-007);
- `inception/units-generation/unit-of-work-story-map.md` (US1.1 a US1.5, US4.1, US4.2, US4.3 e US4.4);
- `team-practices.md` (Testing Posture).

**Ordem dos testes.** Segue o Testing Contract abaixo, que é `custom`:
- **Teste antes do código:** a série horária do P&L, o agrupamento de 4 h, o `unknown` como lacuna, a anonimização, que alcança os retratos, e a limpeza por retenção. Nesses casos, o passo "testes" vem antes do passo "implementação", e os testes falham primeiro.
- **Teste logo depois:** as demais camadas, ou seja, a rota como encanamento, o agendador, o limitador, o SVG e a configuração. Nelas, cada camada é implementada e, em seguida, testada.

Achados menores das revisões, tratados neste plano:
- a limpeza para antes de a trava vencer (Passo 7);
- o `period` ausente, repetido ou com caixa diferente dá `400`, e o limitador vem antes da validação (Passo 10);
- o que fazer se a passada medir mais de 200 ms por conta (Passo 18);
- a entrada `worker_environment` do `services_secrets.tftest.hcl` sobe para 40 (Passo 17);
- a trava e os pools mudam no mesmo commit (Passo 17);
- a tabela recusa outro modo, pela coluna `mode` com `CHECK (mode = 'PAPER')`, como pede a regra das séries do `team.md` (Passo 3).

## Steps

### Estrutura e ferramenta de teste

- [x] **Step 1 — Ferramenta de teste conferida.** Rodar os comandos da Unit em `unit-test-instructions.md` (Maven com `-Dtest` e Jest com o caminho dos arquivos), ainda sem teste novo, para confirmar que rodam antes do primeiro teste escrito antes do código. Histórias: todas.
- [x] **Step 2 — Pacote `shared.scheduling`.** Criar `SeriesPass` (interface) e `PassOutcome` (record) em `apps/api/src/main/java/com/memetrade/shared/scheduling/`, sem lógica (C5). Histórias: US4.1, US4.2.

### Banco (teste antes do código: retratos e limpeza)

- [x] **Step 3 — Testes da tabela, escritos antes.** Em `apps/api/src/test/java/com/memetrade/pnl/infra/JdbcPnlSnapshotStoreIT.java` (Testcontainers):
  - chave única (conta, hora) com `ON CONFLICT DO NOTHING`;
  - retrato imutável, porque a gravação repetida não troca o valor;
  - `CHECK` do status com valor e motivo;
  - `CHECK (mode = 'PAPER')`;
  - `hour_start` em hora cheia;
  - colunas sem dado pessoal (NFR13.1).

  Os testes falham primeiro (BR1.4, BR4.1). Histórias: US4.1, US4.4.
- [x] **Step 4 — Migração.** Criar `apps/api/src/main/resources/db/changelog/changes/0035-pnl-snapshot.sql` e registrá-la no `db.changelog-master.yaml`. A tabela `pnl_snapshot` tem `tenant_id`, `user_id`, `hour_start`, `mode` (`PAPER`), `status`, `amount NUMERIC`, `unknown_reason` e `recorded_at`, com chave primária (`tenant_id`, `user_id`, `hour_start`) e os `CHECK`. Não tem chave estrangeira. Criar também o `JdbcPnlSnapshotStore` (gravar, ler a faixa, primeiro retrato e limpar em lote). Os testes do Step 3 passam. Histórias: US4.1, US4.4.

### Regras da série e da passada (teste antes do código)

- [x] **Step 5 — Testes da série, escritos antes.** Em `apps/api/src/test/java/com/memetrade/pnl/domain/PnlSeriesAssemblerTest.java` (unidade, relógio fixo):
  - 1D com 24 pontos, 7D com 168 e 30D com 180;
  - hora legível só a partir de `hh:20`: às 10:05 o 1D termina em 09:00, e às 10:20 entra a 10:00;
  - `NOT_RECORDED` e `BEFORE_HISTORY`;
  - bloco de 4 h `KNOWN` só com todas as horas fechadas `KNOWN`, valendo a última;
  - motivo da primeira hora `UNKNOWN`;
  - bloco corrente às 06:10 e às 06:20, e às 00:10, sem bloco vazio;
  - `firstSnapshotAt` ausente;
  - decimal exato.

  Os testes falham primeiro (BR2.2 a BR2.6, BR2.8; ADR-007). Histórias: US1.1, US1.2.
- [x] **Step 6 — Montagem da série.** Implementar `PnlSeriesAssembler`, puro, em `pnl/domain`, e os tipos `PnlSeries`, `SeriesPoint` e `SeriesValue` (selado `Known` / `Unknown(reason)`), também em `pnl/domain`. Os testes do Step 5 passam. Histórias: US1.1, US1.2.
- [x] **Step 7 — Testes da passada, escritos antes.** Em `apps/api/src/test/java/com/memetrade/pnl/application/PaperPnlHistoryPassTest.java` (unidade, com dublês) e `PaperPnlHistoryPassIT.java` (integração):
  - janela: em `hh:14:59` só `KNOWN`, em `hh:15:00` e `hh:17:30` a tentativa final grava `UNKNOWN(PRICE_UNKNOWN)`, e em `hh:20:00` não grava (NFR7.2);
  - três bots (ativo com preço, excluído sem posição, ativo sem preço): `UNKNOWN`; com o preço voltando antes de `hh:15`, o valor é igual ao total do bloco PAPER no mesmo instante (BR1.1, BR1.6);
  - parado com posição aberta sem preço: `UNKNOWN`;
  - todos os bots excluídos: a série continua com o total final;
  - conta sem bot PAPER e conta anonimizada: sem retrato (BR1.5, BR4.2);
  - duas passadas na mesma hora gravam um retrato só (BR1.4);
  - a falha numa conta não impede as outras (BR3.2);
  - o tenant de cada conta é fixado, e uma conta nunca recebe o total de outra;
  - limpeza: 31 dias e 1 hora apaga, 30 dias e 23 horas fica, em lotes, e a limpeza para quando a passada chega a 4 min (prazo da trava, achado da revisão) (BR3.1);
  - nada do REAL é lido (BR1.7).

  Os testes falham primeiro. Histórias: US1.2, US4.1, US4.4.
- [x] **Step 8 — Passada e entrada do total.** Implementar:
  - `PaperTotalAt` no `pnl.application`, a entrada nova do `PnlTotals`, que recebe o `AccountRef` e o instante e roda o mesmo cálculo do `PaperModeBlockReader` numa transação só de leitura (REPEATABLE READ), sem `Principal` web (NFR7.3);
  - `PaperPnlHistoryPass` no `pnl.infra`, que implementa `SeriesPass` com o ShedLock `charts_pnl_pass` (`lockAtMostFor` 4 min 30 s), as páginas de 200 contas, a gravação em `REQUIRES_NEW` com `lock_timeout` de 1 s e a limpeza em lotes de 10 000 com o corte de 4 min.

  Os testes do Step 7 passam. Histórias: US1.2, US4.1.
- [x] **Step 9 — Consulta das contas no `bots` (teste logo depois).** Acrescentar `accountsWithPaperBots(int limit, Optional<AccountRef> after)` ao `pnl.api.BotDirectory` e implementá-la no `bots/application/BotDirectoryImpl.java`. Ela inclui os bots PAPER excluídos, exclui as contas anonimizadas e pagina por cursor. Testes: `BotDirectoryAccountsWithPaperBotsIT.java`, com 6 casos (C8). Histórias: US4.1.

### Rota, limitador e contrato (teste logo depois)

- [x] **Step 10 — Rota.** Implementar:
  - `PaperPnlHistoryQuery` em `pnl.application`, que lê a faixa, o primeiro retrato e o `hasPaperBot` da própria conta e chama o `PnlSeriesAssembler`;
  - `PnlHistoryController` e `PnlHistoryDtos` em `pnl/web`, para `GET /api/v1/pnl/paper/history?period=`;
  - `PnlHistoryRateLimiter`, com 30 por minuto por pessoa e `Retry-After`;
  - a limpeza do limitador no `ReconciliationRunLimiterEvictionJob`.

  A ordem é limitador, depois validação, depois banco. Um `period` ausente, repetido ou fora da caixa exata `1D`, `7D` ou `30D` dá `400 VALIDATION_FAILED`, sem eco do valor. A rota entra em `tenancy/route-registry.yml` com `negativeTest`.

  Testes:
  - `PnlHistoryControllerIT.java`: 200 nos três períodos, 400, 403 de termos, 429, isolamento entre duas contas, query `userId` ignorada e valor exato;
  - `PnlHistoryRateLimiterTest.java`: janela, `Retry-After` e limpeza.

  Histórias: US1.1, US1.4.
- [x] **Step 11 — Contrato.** Acrescentar ao `apps/api/openapi/openapi-guest.yaml` a rota C1 e os esquemas `PaperPnlHistory`, `PnlSeriesPoint`, `PnlSeriesValue` e `PnlSeriesUnknown`, reaproveitando `PnlKnown`, com `400`, `403`, `429` e `503`. Rodar o teste de contrato da API. Histórias: US1.1.

### Agendador, configuração e arquitetura (teste logo depois)

- [x] **Step 12 — Agendador.** Criar `ChartSeriesScheduler` em `shared/scheduling`:
  - um `@Scheduled(cron = "0 */5 * * * *", zone = "UTC")`, só no papel `worker` (`ProcessRoleCondition`);
  - chama a lista de `SeriesPass` em ordem, com um `try` por passada;
  - publica as métricas `charts_pass_*` do `PassOutcome` e os logs `charts_pass_completed`, `charts_pass_account_failed` e `charts_pass_failed`, com o `correlationId` no MDC.

  Ajustar a `LedgerJobsHealth` para a passada. Testes: `ChartSeriesSchedulerTest.java`, com a ordem, a falha isolada, as métricas e o log sem dado pessoal. Histórias: US4.1, US4.2.
- [x] **Step 13 — Pools do `worker`.** No mesmo commit da trava (achado da revisão):
  - `RuntimeSettingsGuard`: `MIN_WORKER_SCHEDULER_POOL` de 31 para 32 e `MIN_WORKER_POOL` de 39 para 40;
  - `application-worker.yml`: o pool de agendamento de 31 para 32;
  - `RuntimeSettingsGuardWorkerCountTest`: passa a contar o método novo.

  Os arquivos de infraestrutura ficam no Step 17, no mesmo commit. Histórias: US4.1.
- [x] **Step 14 — Regras ArchUnit.**
  - `shared.scheduling` não importa módulo de negócio;
  - `accountsWithPaperBots` e `PaperTotalAt` só são chamados pelo `PaperPnlHistoryPass`;
  - os tipos novos entram nas listas fechadas do `NeverSumModesArchitectureTest` como só PAPER e respeitam o `ModeBoundaryArchitectureTest`;
  - o `pnl` lê o ledger só pelo `LedgerReadModel`.

  Rodar as regras de arquitetura. Histórias: US1.1, US4.1.

### Privacidade (teste antes do código)

- [x] **Step 15 — Testes de privacidade, escritos antes:**
  - em `PrivacyRetentionConformanceTest`, um caso novo para a limpeza de 31 dias declarada sob `PAPER_HISTORY` (`GUARD`, com prazo menor que "Enquanto a conta existir");
  - em `AnonymizationIT`, um caso novo com retratos gravados: depois da anonimização, nenhum retrato novo para a conta, os gravados sem dado pessoal, e o restante do teste de hoje verde.

  Os testes falham primeiro. Em seguida, declarar a limpeza no `RetentionCatalog` e ajustar a `RetentionConformance` até passarem (BR4.2, BR4.3; ADR-004). Histórias: US4.4.

### Seeder de teste (teste logo depois)

- [x] **Step 16 — `PnlSnapshotTestSeeder`.** Com `@Profile("test")`, em `pnl/infra`, roda no `ApplicationReadyEvent` depois do `SmokeAccountSeeder` (`@Order`). Grava, com `ON CONFLICT DO NOTHING`, as 24 horas fechadas da conta do smoke, com valores `KNOWN` crescentes e a 12ª hora `UNKNOWN(PRICE_UNKNOWN)`. Testes: `PnlSnapshotTestSeederIT.java` (grava, não duplica e não existe no perfil padrão) e o teste de perfis de hoje (BR6.1). Histórias: US1.5.

### Infraestrutura (mesmo commit do Step 13)

- [x] **Step 17 — Arquivos de infraestrutura:**
  - `infra/terraform/main.tf`: ambiente do `worker` com `SCHEDULER_POOL_SIZE = "32"` e `DB_POOL_MAX_SIZE = "40"`;
  - `infra/terraform/tests/close_requests_flag.tftest.hcl`: asserção 32 e 40;
  - `infra/terraform/tests/services_secrets.tftest.hcl`: entrada `worker_environment` com 40;
  - `docker-compose.yml`: `worker` com 32 e 40;
  - `infra/docker-compose.real.yml`: `worker` com 33 e 41, mais o comentário do motivo.

  Os testes do Terraform rodam à mão pelo fundador antes do próximo `apply`. Histórias: US4.1.

### Carga (teste logo depois)

- [x] **Step 18 — Cenário novo.** Criar `scripts/load/charts.mjs` e `scripts/load/load-test-charts.test.mjs`:
  - a rota da série com 20 pessoas, nos três períodos, com p95 até 1 s e contêiner abaixo de 900 MB;
  - a passada com 1 000 contas semeadas pelo perfil de carga de hoje, medindo a duração e registrando GC e heap;
  - o registro no `load-test.mjs`.

  O relatório diz o que fazer se a passada medir mais de 200 ms por conta ou mais de 4 min: rever o lote e paralelizar as contas dentro da passada antes da publicação (achado da revisão). Escrever o trecho pronto do `load-test.yml` para o fundador no `code-summary.md`. Histórias: US4.3.

### Tela (teste logo depois)

- [x] **Step 19 — Tipos gerados.** Regenerar `apps/web/src/lib/api/schema.d.ts` a partir do contrato e acrescentar `getPaperPnlHistory` ao `guest-api.ts`, com teste em `pnl-routes.test.ts`. Rodar o `check:api`. Histórias: US1.1.
- [x] **Step 20 — `ChartKit`.** Criar `apps/web/src/components/charts/LineChart.tsx`, `PeriodToggle.tsx` e `chart-geometry.ts`. O `chart-geometry.ts` é uma função pura com a escala, os trechos `KNOWN`, os pontos isolados, as lacunas, a linha do zero e a coordenada como número só para o desenho.

  Testes:
  - `chart-geometry.test.ts`: cerca de 10 casos, incluindo o tempo com 180 pontos abaixo de 16 ms;
  - `LineChart.test.tsx`: estados, nome acessível, ausência de `style` e classes do tema;
  - `PeriodToggle.test.tsx`: grupo, `aria-pressed` e teclado.

  Histórias: US1.1, US1.5.
- [x] **Step 21 — `PnlChartCard`.** Criar `apps/web/src/features/dashboard/PnlChartCard.tsx` e `pnl-chart-view.ts`. O `pnl-chart-view.ts` é uma função pura com o estado, a direção, a legenda e o nome acessível. Acrescentar os textos ao `features/dashboard/messages.ts` e o cartão ao `DashboardScreen.tsx`, abaixo do `DashboardModeCards`.

  O cartão:
  - descarta respostas antigas;
  - relê depois de `hh:20` com um atraso aleatório de 0 a 60 s injetável, limpando o temporizador na desmontagem;
  - mostra o `CardError` dentro do cartão.

  Testes:
  - `pnl-chart-view.test.ts`: cerca de 10 casos;
  - `PnlChartCard.test.tsx`: abre no 1D, troca de período, descarte, releitura em `hh:20` com relógio falso, erro isolado e os dois vazios.

  Ajustar o `DashboardScreen.test.tsx` só se a marcação nova mudar o que ele lê, e listar no resumo. Rodar os testes de contraste com a linha e a linha do zero nos dois temas, o guard de estilos e o `prohibited-terms.test.ts`. Histórias: US1.1, US1.2, US1.3, US1.5.

### Spec da fatia

- [x] **Step 22 — `apps/web/e2e/zz-pnl-chart/pnl-chart.spec.ts`.** O spec:
  - entra com a conta do smoke;
  - abre o painel;
  - confere o cartão "P&L PAPER" no 1D, com a linha, a lacuna e a legenda "horas sem dado no período" vindas do seeder;
  - troca para 7D e 30D, com `aria-pressed`;
  - confere que a página não rola para o lado em 360 px;
  - falha em qualquer violação de CSP.

  Escrever no `code-summary.md` o texto pronto da linha do `verify.sh` para o fundador: `e2e/zz-pnl-chart` depois do `e2e/zz-paper-real-unico`. Histórias: US1.5.

### Fechamento

- [ ] **Step 23 — Cobertura e verificação.** Rodar os comandos da Unit e conferir o piso de 80% no backend (JaCoCo) e no `apps/web` (Jest). Atualizar o `code-summary.md` com:
  - os arquivos;
  - os testes ajustados;
  - as ações do fundador: a linha do `verify.sh` e o trecho do `load-test.yml`;
  - o `traceability.json` da Unit, com um alvo por AC, BR e NFR, no formato do verificador.

  Histórias: todas.

## Rastreio dos passos para as histórias

| História | Passos |
|---|---|
| US1.1 | 5, 6, 10, 11, 14, 19, 20, 21 |
| US1.2 | 5, 6, 7, 8, 21 |
| US1.3 | 21 |
| US1.4 | 10 |
| US1.5 | 16, 20, 21, 22 |
| US4.1 | 2, 3, 4, 7, 8, 9, 12, 13, 14, 17 |
| US4.2 | 2, 12 |
| US4.3 | 18 |
| US4.4 | 3, 4, 7, 15 |

## Testing Contract

```json
{
  "version": 1,
  "methodology": "custom",
  "source": "team",
  "ordering": "No núcleo financeiro (limites de risco, ledger, P&L, inclusive a série horária do P&L PAPER, o agrupamento do 30D em 4 h e o ponto `unknown` como lacuna, e deduplicação), na lógica de dados pessoais (anonimização, exclusão, novo aceite dos termos e expurgos, inclusive o alcance da tabela de retratos), na lógica da carteira do bot, do saque e da política de assinatura do TxSigner (inclusive os estados e a idempotência das ordens REAL), na seleção de tokens da descoberta automática, nas regras de exclusão do bot (REAL só parado e sem posição aberta, recusa com fechamento pendente e apagamento de verdade só do rascunho que nunca operou) e na derivação do preço horário, da variação de 24 h e da tendência e nas purgas por retenção das séries novas escrevemos os testes antes do código a partir da regra de negócio, e em todas as demais camadas implementamos cada camada testável e, em seguida, escrevemos e executamos os testes dessa camada [Q1, 261211-canvas-charts].",
  "scope": "feature",
  "test_strategy": "standard",
  "project_type": "brownfield",
  "applicable_notes": [
    {
      "layer": "org",
      "text": "We treat tests as a first-class deliverable in every Bolt. The specific\nmethodology (TDD, BDD, ATDD, or classic test-after) is affirmed at\npractices-discovery and recorded in `team.md` under this heading with explicit\n`Methodology` and `Ordering` fields; Code Generation resolves those fields\nindependently from coverage, tooling, and scope notes.\n\nWhen no posture has been affirmed, our default per scope is:\n- **Methodology**: test-after\n- **Ordering**: implement each applicable testable layer, then write and run\n  that layer's tests.\n- `mvp`, `enterprise`, `feature`, `infra`, `classic` add an 80% line-coverage\n  floor and CI execution before merge.\n- `bugfix`, `security-patch` add a targeted regression for the specific\n  bug/vulnerability and require the existing suite to remain green.\n- `express` uses the Minimal strategy: requirement-driven unit tests (one per\n  requirement, with a happy-path floor per component); existing tests remain\n  green.\n- `poc`, `refactor`, `workshop` add no extra new-test floor and require the\n  existing suite to remain green.\n\nThe active `Test Strategy` still applies in every scope and determines test\nvolume/types. Scope floors are additive; they never reduce or replace the\nselected strategy.\n\nBuild and Test verifies defined coverage floors and affirmed quality targets;\nthey may not be weakened to make a step pass.\n\nAffirm a stricter posture in `team.md` if the team commits to one."
    },
    {
      "layer": "team",
      "text": "- **Methodology**: custom\n- **Ordering**: No núcleo financeiro (limites de risco, ledger, P&L, inclusive a série horária do P&L PAPER, o agrupamento do 30D em 4 h e o ponto `unknown` como lacuna, e deduplicação), na lógica de dados pessoais (anonimização, exclusão, novo aceite dos termos e expurgos, inclusive o alcance da tabela de retratos), na lógica da carteira do bot, do saque e da política de assinatura do TxSigner (inclusive os estados e a idempotência das ordens REAL), na seleção de tokens da descoberta automática, nas regras de exclusão do bot (REAL só parado e sem posição aberta, recusa com fechamento pendente e apagamento de verdade só do rascunho que nunca operou) e na derivação do preço horário, da variação de 24 h e da tendência e nas purgas por retenção das séries novas escrevemos os testes antes do código a partir da regra de negócio, e em todas as demais camadas implementamos cada camada testável e, em seguida, escrevemos e executamos os testes dessa camada [Q1, 261211-canvas-charts].\n- **Methodology evidence**: decisão do responsável do projeto na entrevista\n  (Q10, opção A). TDD no núcleo financeiro porque código gerado com IA tende a\n  passar em testes escritos depois sobre o próprio código; com o teste escrito\n  antes, ele valida o requisito e não a implementação. Test-after no restante\n  (UI, adaptadores, configuração) mantém o ritmo de um desenvolvedor solo. No\n  intent `261109-termos-lgpd` (Q5, opção A), a ordem de testes antes do código\n  foi estendida à lógica de dados pessoais. No intent `261113-trading-real-bot`,\n  o NFR8 estendeu a ordem à lógica de carteira e saque, e o plano de Bolts pediu\n  os testes de ataque da política do TxSigner (B1) e os de estados e\n  idempotência da execução REAL (B4) antes do código. No intent\n  `261121-paper-real-unico`, o P&L REAL por bot (custo médio por bot e rateio\n  das vendas sem bot) já está dentro de \"P&L\" no núcleo financeiro, e os\n  cenários são escritos antes do código (CT-15 do registro de restrições). O\n  intent `261201-mainnet-beta-launch` (escopo `infra`) não muda a metodologia: a\n  decisão de não ter devnet muda onde a implantação é provada, não como os\n  testes são escritos. No intent `261201-bot-delete-discovery` (Q2, opção A), a\n  ordem de testes antes do código foi estendida à seleção de tokens da descoberta\n  automática, porque ela decide sozinha o que um bot REAL compra (risco R1,\n  aceito pelo fundador), e às regras de exclusão do bot, que protegem o\n  histórico financeiro. O intent\n  `261206-frontend-redesign` (escopo `mvp`) não muda a metodologia: é uma\n  mudança só de visual, sem regra de negócio nem contrato novo, e fica inteira\n  nas \"demais camadas\" (implementar a camada e, em seguida, escrever e executar\n  os testes dela). O intent `261210-restyle-v2` (escopo `mvp`) também não muda\n  a metodologia: é outra troca de visual, sem regra de negócio, rota nem\n  contrato novo (C-15); o script do tema e o botão \"Tema escuro\" são camada de\n  interface e seguem a mesma ordem (implementar e, em seguida, testar). No\n  intent `261211-canvas-charts` (escopo `feature`), a série horária do P&L\n  PAPER e o agrupamento do 30D já estão dentro de \"P&L\" no núcleo financeiro;\n  na entrevista (Q1, opção A), o responsável estendeu a ordem de testes antes\n  do código à derivação do preço\n  horário, à variação de 24 h, à tendência e às purgas por retenção, porque um\n  ponto sem preço que vire zero ou uma purga que apague dado dentro do prazo\n  mostram ao convidado um resultado falso (R-04); as rotas, o gráfico em SVG e\n  o job como encanamento seguem a ordem das demais camadas\n  [Q1, 261211-canvas-charts].\n- **Volume de testes**: o volume do projeto continua `Comprehensive`; cada intent\n  segue a Test Strategy que o próprio estado registra (o intent\n  `261121-paper-real-unico` registra `Standard`; o `261201-mainnet-beta-launch`\n  e o `261201-bot-delete-discovery` também registram `Standard`) [Q8]. O piso\n  de cobertura abaixo é somado à estratégia e nunca a substitui. O intent\n  `261206-frontend-redesign` também registra `Standard`, e o\n  `261210-restyle-v2` também, e o `261211-canvas-charts` também.\n- **Piso de cobertura**: 80% de cobertura de linhas, medido separadamente no\n  backend (JaCoCo, unitários e integração mesclados), no TxSigner (JaCoCo) e em\n  cada app web (Jest, `coverageThreshold.global.lines = 80`). As exclusões ficam\n  listadas na configuração da ferramenta, nunca decididas na hora. A ferramenta\n  falha o build abaixo do piso. O piso não pode ser reduzido para fazer uma etapa\n  passar.\n- **Testes obrigatórios por risco**: toda mudança que toque essas áreas inclui ou\n  mantém verdes os testes de:\n  - isolamento entre contas (tenants), inclusive acesso a recurso de outra conta\n    por ID (devolve 403 ou 404 e nunca o dado) e tarefas em segundo plano que\n    também validam o tenant;\n  - separação entre REAL e PAPER (saldo, ordens, ledger, posições e P&L),\n    inclusive na visão única: cada bloco e cada total por modo mostram só o\n    próprio modo, e os modos nunca são somados [Q8];\n  - deduplicação por chave de idempotência;\n  - violação de limites autorizados e controles de risco;\n  - dado de mercado ausente vira `unknown`, nunca zero;\n  - pausa do bot impede novas operações;\n  - ledger sem edição: UPDATE ou DELETE em lançamento falha e a correção só\n    acontece por lançamento compensatório;\n  - P&L com cenários determinísticos de resultado conhecido, em aritmética\n    decimal e unidades de token;\n  - REAL desligado por padrão: com a configuração padrão (API, worker e\n    TxSigner), nenhuma carteira do bot é criada, nenhum caminho assina ou envia\n    transação e nenhuma assinatura é pedida ao KMS;\n  - login sem reutilização de assinatura: nonce reutilizado ou assinatura\n    expirada são rejeitados, e a assinatura de login não serve para autorizar\n    trading;\n  - a anonimização não deixa o endereço da carteira em nenhuma tabela nem log\n    consultável;\n  - a versão nova dos termos exige novo aceite antes de qualquer outra rota,\n    **exceto** a leitura da carteira do bot (`GET /api/v1/real/bot-wallet`) e as\n    rotas de saque (`/api/v1/real/bot-wallet/withdrawals` e\n    `/api/v1/real/bot-wallet/withdrawals/{withdrawalId}`), que continuam\n    disponíveis sem o novo aceite para o usuário sempre poder tirar o próprio\n    dinheiro; o teste cobre as duas metades: as rotas da exceção respondem sem o\n    novo aceite e todas as demais respondem `403 TERMS_REACCEPTANCE_REQUIRED`;\n  - saque só para a carteira principal registrada: qualquer outro destino é\n    recusado pela API e pelo TxSigner, e o saque continua disponível com o kill\n    switch acionado, com o REAL desligado e sem a liberação vigente;\n  - a política de conteúdo do TxSigner (ADR-004) recusa toda transação fora da\n    lista: programa fora da lista, assinante ou pagador diferente da carteira do\n    bot, destino fora da carteira do bot ou da carteira principal, saída mínima\n    abaixo da cotação menos a derrapagem, troca de autoridade, fechamento de\n    conta para terceiros e valor acima do teto autorizado; cada recusa registra o\n    motivo;\n  - uma única transação por ordem REAL: repetir a ordem com a mesma\n    `Idempotency-Key`, reprocessar a decisão da fila ou repetir depois de uma\n    ordem ambígua nunca gera segunda transação;\n  - excluir um bot nunca altera nem apaga lançamento do ledger PAPER ou REAL, e o\n    bot excluído continua nas linhas de P&L do próprio modo\n    [Q3, 261201-bot-delete-discovery];\n  - só o rascunho que nunca operou é apagado de verdade; qualquer outro bot é só\n    marcado como excluído;\n  - bot REAL só é excluído parado e sem posição aberta; nos demais estados a\n    exclusão é recusada com erro de domínio auditado;\n  - bot excluído não roda ciclo nem gera ordem;\n  - excluir, desfazer ou listar um bot de outra conta responde 404 e nunca o\n    dado;\n  - a descoberta automática nunca escolhe token com campo do filtro `unknown` e\n    nunca passa de 10 tokens por ciclo, no PAPER e no REAL;\n  - a mudança do filtro padrão é auditada e só o papel ADMIN consegue fazê-la.\n- **Defeitos**: todo defeito corrigido ganha um teste de regressão que o\n  reproduz.\n- **Acessibilidade**: sem portão automático de acessibilidade na CI por enquanto.\n  Os critérios básicos de acessibilidade do beta definidos em `project.md`\n  continuam valendo.\n- **Determinismo**: relógio injetável (sem `now()` direto no domínio), seeds\n  fixas e nenhum acesso de rede real nos testes; adaptadores de mercado usam\n  fixtures gravadas. Testes de integração usam as mesmas migrações da aplicação\n  sobre PostgreSQL real em contêiner (Testcontainers) e não dependem de estado\n  compartilhado nem da ordem de execução. Fixtures nunca usam carteira, mint ou\n  dados pessoais reais. No REAL, a rede é o validador Solana local (com contas\n  clonadas para os swaps), o KMS é simulado no ambiente local e as respostas da\n  Jupiter e do RPC usadas em testes de unidade são gravadas; nenhum teste da CI\n  usa devnet, mainnet, KMS real ou chave real.\n- **Ambientes de teste**: a CI roda em Linux; o desenvolvimento local é no\n  Windows. O fim de linha é padronizado em LF por `.gitattributes` e\n  `.editorconfig` para que os testes deem o mesmo resultado nos dois ambientes.\n  **Sem devnet** [Q3, 261201]: a pré-produção é o ambiente local (Docker Compose\n  com o validador Solana local e o KMS simulado), a CI e o workflow `load-test`;\n  não existe ambiente de teste na nuvem além da própria mainnet, usada antes dos\n  convites como descrito em `## Deployment`.\n- **Frequência**: em toda mudança e no push para `main` rodam os testes de\n  unidade e de integração de todas as partes (backend, TxSigner, `apps/web` e\n  `apps/admin`), com o piso de cobertura, e mais o `scripts/verify.sh`. O\n  `verify.sh` com todos os specs de ponta a ponta é a suíte completa; no push\n  para `main` o job `e2e` roda a mesma suíte uma segunda vez, depois dos demais\n  jobs verdes.\n- **Testes da IaC**: os testes do Terraform (`infra/terraform/tests/`), o\n  `terraform validate` e o Checkov existem e rodam à mão; levá-los para a CI é\n  pendência do responsável [Q5]. Antes do primeiro `apply` da mainnet, os testes\n  do Terraform rodam com as raízes já sem a conta devnet e passam\n  [Q1, 261201].\n- **Testes instáveis**: teste instável é tratado como defeito e nunca é ignorado\n  em silêncio.\n- **Ferramentas**: JUnit 5, Testcontainers, ArchUnit e JaCoCo no backend e no\n  TxSigner; Jest com Testing Library nos dois apps; Playwright para ponta a ponta;\n  `node:test` nos cenários de carga.\n- **Desempenho**: nenhum portão de desempenho ou carga até que os requisitos não\n  funcionais definam metas numéricas; o workflow `load-test` é manual. Sem a\n  devnet, uma implantação na mainnet que mude código do REAL, do TxSigner ou de\n  uma leitura pesada (P&L, posições) só sai com um run verde do `load-test`\n  (cenário `real` ou o cenário da área) do mesmo SHA [Q4, 261201]. O portão\n  vale para código do servidor (API, worker, TxSigner e as leituras pesadas);\n  uma mudança só de visual nos apps web, mesmo nas telas do REAL, não o aciona\n  [Q6, 261210-restyle-v2].\n- **Troca de visual nos apps web: o que não muda** [C-05, C-06, C-08, C-15;\n  Q6, 261206-frontend-redesign; Q4, 261210-restyle-v2]: uma troca de visual\n  nos apps web mantém todos os specs que o `verify.sh` roda, sem mudança. A prática não fixa um\n  número, porque ele muda a cada intent; cada intent registra o número medido\n  no commit de partida como a sua referência [Q4, 261210-restyle-v2]. A\n  referência do intent `261210-restyle-v2` é de 125 casos em 29 arquivos (27\n  pastas) no `verify.sh`, no commit `6dab7e7`; ela substitui o \"79 specs\" do\n  texto anterior e os \"105 casos\" da declaração do intent. O\n  `zz-admin-default-filter` continua com o responsável, fora do `verify.sh`, e\n  não conta nessa referência.\n  Os `data-testid`, os\n  atributos `data-status` e `data-deleted`, os `id` que os specs procuram, os\n  papéis, os rótulos, os textos e a estrutura que os specs leem (tabelas com\n  `tbody`, `tr` e `td`, título h1 por tela, diálogos com nome acessível,\n  `columnheader`, `listitem`) continuam iguais. O piso de 80% do Jest continua\n  em cada app, os componentes copiados para `src/components/ui` contam na\n  cobertura (sem exclusão nova no `collectCoverageFrom`) e cada componente\n  copiado que uma tela usa ganha testes. Os testes de contraste continuam e\n  passam a ler o tema novo. Os specs que medem a rolagem lateral em 320 px e\n  360 px continuam valendo. Os testes de segurança que leem o código\n  (`real-lint.test.ts`, `lint-rules.test.ts`, `prohibited-terms.test.ts`,\n  `guest-bundle-test.mjs`) continuam verdes, e qualquer mudança neles exige\n  decisão registrada do responsável.\n- **Testes Jest numa troca de visual** [Q6, 261206-frontend-redesign]: os specs\n  de ponta a ponta não mudam. Um teste Jest só é ajustado quando o componente\n  novo muda a marcação que ele lê; o ajuste confere o mesmo comportamento, não\n  baixa a cobertura e é listado no resumo da Unit.\n- **Lista fechada de dependências** [Q1, 261206-frontend-redesign]: o teste\n  `features/real/real-lint.test.ts` dos dois apps (U6-NFR1.3) continua sendo\n  uma lista fechada das `dependencies`. Ela passa a aceitar, pelo nome exato,\n  os pacotes de interface que os apps usam (os pacotes do Radix usados,\n  `lucide-react`, `clsx`, `tailwind-merge` e `class-variance-authority`); o SDK\n  Solana e qualquer biblioteca de transação continuam proibidos. Um pacote novo\n  de produção entra na lista só com decisão registrada do responsável.\n- **Controles que os testes dirigem** [Q2, Q3, Q4, Q5, 261206-frontend-redesign]:\n  - `<select>`, rádio e caixa de seleção que um spec (`selectOption`, `check()`)\n    ou um teste Jest (`selectOptions`) dirige continuam elementos nativos, com o\n    visual do Tailwind; o `Select`, o `RadioGroup`, o `Checkbox` e o `Switch` do\n    Radix só entram onde nenhum teste dirige o campo;\n  - a dica própria de `MarketValueCell` e de `RiskCell` (`role=\"tooltip\"` filho\n    da célula, escondida por `hidden`) continua, só com o visual novo; o\n    `Tooltip` do Radix só entra em dicas que nenhum spec lê, como o ícone de\n    cobertura do scanner;\n  - o elemento do `SystemStatusPage` do admin que leva\n    `data-state=\"known|unknown\"` nunca vira componente do Radix (que escreve o\n    próprio `data-state`), e um teste Jest confere esse atributo.\n- **Contraste nos dois temas** [C-08, C-16, R-01; Q3, 261210-restyle-v2]:\n  com duas paletas, o teste de contraste de cada app lê as duas\n  (o helper `lib/theme/contrast.ts` lê hoje só o primeiro bloco `:root`, então\n  a paleta escura ficaria fora de todos os testes se ele não mudar). Os mesmos\n  pares e os mesmos limites valem nas duas paletas (texto 4,5:1; borda de campo\n  e anel de foco 3:1), mais os pares de texto e fundo das seis variantes do\n  selo e a cor de marca grafite do admin, nas duas paletas. As duas paletas\n  declaram o mesmo conjunto de variáveis, e um teste confere essa igualdade. O ajuste de uma cor\n  reprovada é feito no arquivo de tema e vai ao fundador.\n- **Paridade do tema e do kit entre os apps** [C-02; 261210-restyle-v2]: o\n  `theme.test.ts` do web continua comparando o arquivo de tema dos dois apps; a\n  única diferença aceita é a cor de marca grafite do admin, listada no teste.\n  O script do tema e a lógica do botão \"Tema escuro\", iguais nos dois apps,\n  ganham a mesma comparação.\n- **Script do tema** [C-03, C-10, C-11, R-02; 261210-restyle-v2]: testes Jest\n  conferem que o tema claro vale na primeira visita e com valor guardado\n  ausente, inválido ou ilegível (armazenamento bloqueado), que o botão troca e\n  guarda a escolha e que o script leva o nonce da requisição. Um teste Jest de\n  guarda, em cada app, confere que só o arquivo do script do tema usa\n  `dangerouslySetInnerHTML` e que o texto do script não mudou\n  [Q2, 261210-restyle-v2]. O spec novo da\n  fatia confere no navegador o tema escuro aplicado na primeira pintura e\n  nenhuma violação de CSP.\n- **Fontes nos testes** [C-06; 261210-restyle-v2]: o mock de `next/font/google`\n  do `jest.setup.ts` dos dois apps passa a conhecer `Plus_Jakarta_Sans` e\n  `JetBrains_Mono`, e o `theme.test.ts` passa a esperar a variável da Plus\n  Jakarta Sans em `--font-sans` no lugar da Inter. É uma mudança de\n  comportamento decidida no canvas, não um ajuste para fazer um teste passar.\n- **Capturas nos dois temas** [C-18, C-20; Q5, 261210-restyle-v2]: a suíte\n  `apps/web/e2e-captures/` tira cada tela nos dois temas num só run, em 1280 px\n  e 360 px, nos três motores, dentro do limite de 180 minutos do job; em 360 px a página não rola para o lado em nenhum\n  dos temas. A suíte continua fora do `verify.sh` e é a prova da revisão visual\n  do fundador no fim de cada parte.\n- **Séries do intent `261211-canvas-charts`: testes obrigatórios por risco**\n  [C-01, C-03, C-04, C-05, C-07, C-10, C-12, C-19; R-03, R-04;\n  Q1, 261211-canvas-charts]: toda mudança nas séries novas inclui ou mantém\n  verdes os testes de:\n  - a série do P&L é só PAPER: a tabela recusa outro modo e nenhuma rota, tela\n    ou relatório soma PAPER e REAL; as listas fechadas do\n    `NeverSumModesArchitectureTest` e do `ModeBoundaryArchitectureTest` não\n    ganham entrada sem decisão registrada do responsável;\n  - um ponto sem preço confiável (patrimônio vazio na marcação) vira lacuna\n    `unknown` na série, na rota e no gráfico, nunca zero nem uma linha ligando\n    os pontos vizinhos;\n  - o agrupamento do 30D em pontos de 4 h, com cenários determinísticos de\n    resultado conhecido em decimal exato, inclusive um grupo com hora `unknown`;\n  - o preço horário derivado das amostras de 5 min, a variação de 24 h e a\n    tendência, com cenários de resultado conhecido e `unknown` quando faltam\n    amostras; nenhuma chamada nova à CoinGecko;\n  - as purgas por retenção (31 dias dos retratos, 7 dias do preço horário, 24 h\n    das amostras de 5 min) apagam só o que passou do limite, em lotes, com o\n    relógio injetável;\n  - isolamento entre contas nas rotas novas: a série de outra conta nunca\n    aparece, e o job de retratos valida o tenant em cada conta;\n  - a anonimização e a exclusão de conta alcançam a tabela de retratos (C-19);\n  - \"histórico desde\" e \"Ainda não há histórico\" quando a conta ainda não tem\n    ponto (C-07, D-17).\n- **Testes do scanner com as colunas novas** [D-14; 261211-canvas-charts]: as\n  colunas \"24h\" e \"Tendência\" mudam a tabela que testes e specs leem; os testes\n  Jest e os specs de `apps/web/e2e` que contam colunas ou leem a ordem do Tab\n  são ajustados, cada ajuste confere o mesmo comportamento e é listado no\n  resumo da Unit, e as linhas do `verify.sh` não mudam por isso. Os demais\n  specs continuam sem mudança, e a referência de casos do `verify.sh` é medida\n  no commit de partida `c4b3d80`.\n- **Gráficos em SVG nos testes** [C-09, D-16; 261211-canvas-charts]: o cálculo\n  dos pontos do SVG (escala, caminho e lacunas) fica numa função pura testada\n  pelo Jest; os testes conferem o nome acessível com o período e a direção, a\n  troca 1D/7D/30D e 1h/4h/1D e a ausência do atributo `style`. O spec novo da\n  fatia falha em qualquer violação de CSP.\n- **Portão de carga das rotas novas** [C-08, R-01, R-02; D-13;\n  Q3, 261211-canvas-charts]: as rotas de série do P&L e do preço e a lista do\n  scanner com as colunas novas são leituras pesadas do servidor e entram num\n  cenário de carga novo (20 pessoas, p95 ≤ 1 s, contêiner abaixo de 900 MB),\n  entregue com a parte B1 e ampliado em B2 e B3; o relatório registra as pausas\n  do GC e o heap usado, sem portão. Uma implantação com essas rotas só sai com\n  um run verde desse cenário no mesmo SHA."
    },
    {
      "layer": "project",
      "text": "- Um spec de ponta a ponta que muda a conta do smoke (por exemplo, com uma operação PAPER) roda por último no verify.sh, com o prefixo `zz-` na pasta, porque o Playwright roda os arquivos em ordem alfabética e os specs anteriores esperam a conta sem essas operações. (learned 2026-11-22) \n\n- Todo cenário de carga da API registra no relatório, sem portão, as pausas do GC e o heap usado; num contêiner de 1 GB a JVM escolhe o GC serial, e uma pausa da JVM inteira derruba todas as leituras ao mesmo tempo. (learned 2026-12-01)"
    }
  ],
  "obligations": {
    "strategy": "standard",
    "strategy_volume": [
      "Five to eight tests per component.",
      "Unit tests plus integration tests for key boundaries.",
      "Add E2E, performance, or security tests when requirements demand them."
    ],
    "scope_floor": [
      "Meet an 80% line-coverage floor.",
      "Run the selected tests in CI before merge."
    ],
    "combination_rule": "Apply every selected-strategy obligation and every scope-floor obligation; neither replaces the other, and a targeted scope regression may add the narrowest necessary test type beyond the strategy default."
  },
  "plan_profile": {
    "methodology": "custom",
    "runner_step": "Verify the existing test runner/configuration and record the exact unit-scoped command.",
    "runner_ready_before_first_test": true,
    "testable_layers": [
      "Data model / database behavior",
      "Repository / data access",
      "Business logic",
      "API / endpoint",
      "Frontend behavior"
    ],
    "steps": [
      "Project structure and production configuration skeleton.",
      "Verify the existing test runner/configuration and record the exact unit-scoped command.",
      "Custom ordering - No núcleo financeiro (limites de risco, ledger, P&L, inclusive a série horária do P&L PAPER, o agrupamento do 30D em 4 h e o ponto `unknown` como lacuna, e deduplicação), na lógica de dados pessoais (anonimização, exclusão, novo aceite dos termos e expurgos, inclusive o alcance da tabela de retratos), na lógica da carteira do bot, do saque e da política de assinatura do TxSigner (inclusive os estados e a idempotência das ordens REAL), na seleção de tokens da descoberta automática, nas regras de exclusão do bot (REAL só parado e sem posição aberta, recusa com fechamento pendente e apagamento de verdade só do rascunho que nunca operou) e na derivação do preço horário, da variação de 24 h e da tendência e nas purgas por retenção das séries novas escrevemos os testes antes do código a partir da regra de negócio, e em todas as demais camadas implementamos cada camada testável e, em seguida, escrevemos e executamos os testes dessa camada [Q1, 261211-canvas-charts].",
      "Implementation and tests - preserve that exact ordering; do not convert it to layer-local TDD.",
      "Environment/build configuration.",
      "Documentation and traceability."
    ]
  },
  "input_sha256": "sha256:04a47516db70a457af1a3fd7a0847a9fa9c405d0233803c9abb30275232f6ab7",
  "contract_sha256": "sha256:16e18d9e1b099a3dc3857505b7a9e991447673e0c178d2d1a2a215faab5cc2fd"
}
```

