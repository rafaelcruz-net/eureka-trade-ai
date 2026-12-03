## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-03T04:47:15Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u1-discovery-paper/code-generation/code-summary.md > Resultados dos testes (linha "DiscoveryMigrationIT, DiscoveryErasureIT, ... DiscoveryCycleIT, DiscoveryRealRulesIT, DiscoveryTenantIT") | Os ITs que provam o ciclo de descoberta, a recusa no REAL, o isolamento entre contas e o apagamento só rodaram na primeira parte da geração. Depois dos Steps 16 a 25 (pools, CycleRunner, expurgo, contrato) não rodaram de novo. Estes são os testes de risco do team.md (tenant, REAL x PAPER, 10 tokens, `unknown`), e nenhuma execução de CI os cobre ainda. | Antes do ponto de controle, rodar esses ITs com escopo (`-Dit.test=...`) e registrar o resultado, ou registrar que o run `ci` do commit os cobriu. Sem isso o resumo não pode afirmar que as garantias de tenant e de modo continuam valendo. | New |
| R-02 | Major | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u1-discovery-paper/code-generation/code-summary.md > Pendências registradas 1 (BR2.5, `CYCLE_SELECTION_RECORDS`) | O expurgo de 30 dias e a declaração dele estão no código (`DecisionRetentionDeclarationConfig`, `CycleSelectionPurgeJob`), mas a linha no `RetentionCatalog` não entrou. A regra BR2.5 exige a linha, e hoje existe tabela com retenção que a tabela publicada dos termos v3 não descreve. O bloqueio é legítimo: o `RetentionConformanceTest` iguala catálogo e `terms/v3/retention.tsv`, e mudar isso exige texto publicado ou versão nova com novo aceite, que é decisão do fundador. A tabela guarda `tenant_id` e `bot_id` e é apagada na exclusão de conta, então o risco é de transparência, não de vazamento. | Aceitável como desvio temporário se o fundador decidir antes do deploy na mainnet. Deixar a decisão (texto v3 ou v4 dos termos) como bloqueio explícito de deploy e acrescentar a linha ao catálogo no mesmo commit da decisão. Não publicar a Unit para convidados sem isso. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u1-discovery-paper/code-generation/code-summary.md > Pendências registradas 2 (NFR4.1) | O portão de 500 ciclos por grupo não passa com o `DURATION_S` e o número de pessoas padrão do cenário (uns 120 ciclos na descoberta e 240 nos filtros próprios). O limite ficou como está, o que é correto, mas o `load-test` padrão falha por construção. | Ajustar o padrão do cenário (duração perto de 7.800 s ou mais pessoas) ou documentar no runbook e em `unit-test-instructions.md` o parâmetro exigido para o run que vale como prova, antes do `load-test` do mesmo SHA exigido pelo portão de deploy. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u1-discovery-paper/code-generation/code-summary.md > Desvios do plano 2 (BOT_SELECTION_CHANGED com mints abreviados) | O SD-4 pedia os mints inteiros no evento de auditoria. A abreviação (`AbCd...WxYz`) enfraquece a trilha: dois mints com o mesmo começo e fim ficam indistinguíveis. O motivo (o filtro de auditoria recusa Base58 de 32 bytes) é real. | Aceitar, mas registrar no contrato de auditoria que a identidade completa do mint fica na seleção versionada do bot. Opcionalmente, guardar um hash curto do mint no evento. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u1-discovery-paper/code-generation/code-summary.md > Testes escritos e não executados (Step 26, JaCoCo) | Não há número de cobertura do backend (o `mvnw verify` morreu por memória), e o `DiscoveryStarvationMeasurementIT` leva 21 minutos no `verify` padrão. O piso de 80% do backend não foi demonstrado nesta Unit. | Confirmar o piso de 80% e a duração do `verify` no run `ci` do commit. Se o IT de 21 minutos pesar na CI, trocar a semente por uma carga de dados menor ou movê-lo para um perfil separado, com decisão do responsável. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Validation tools | Nenhuma listada pelo estágio | Nenhuma ferramenta executada. Não rodei testes; usei os resultados do `code-summary.md` e li o código. |

### Summary

A seleção `DiscoverySelection` é pura e confere as regras de novo no domínio. Ela deixa de fora `unknown`, dado velho, divergente ou sem avaliação disponível, limita a 10 por liquidez com o mint no desempate e reduz uma posição aberta fora da seleção a `EXIT_ONLY`. O `SelectionValidator` recusa a descoberta no REAL e a leitura prévia roda como dono, fora da transação de escrita. O ponto fraco é a prova: os ITs de tenant, REAL e ciclo não foram repetidos depois das mudanças maiores, e a linha do catálogo de retenção depende da decisão do fundador. Os dois itens são Major e o limite de READY admite até dois. Os desvios 1 e 3 a 9 são aceitáveis.
