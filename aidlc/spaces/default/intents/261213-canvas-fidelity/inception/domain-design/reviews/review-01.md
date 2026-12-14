## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-13
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261213-canvas-fidelity/inception/domain-design/decisions.md > ADR-001 Consequências (Positivas) e components.md > ScannerListing (comportamento) | O texto afirma que "o `LoadtestTokens` não muda" e que nenhum código fora de `scanner` e `marketdata` muda. No código, `ledger/loadtest/LoadtestTokens.java` monta um `ListingRequest` com o construtor canônico, e `ScannerService` e três testes de integração (`ScannerIT`, `ScannerListQueryIT`, `MarketSelectionQueryIT`) também o fazem. Acrescentar `Optional<TokenSearch> search` ao record quebra a compilação do módulo `ledger`. | Escolher no desenho o caminho que mantém a promessa: um construtor secundário de seis argumentos no `ListingRequest` com `search` vazio, ou então assumir a mudança no `LoadtestTokens` e ajustar o texto de ADR-001 e do componente. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/inception/domain-design/components.md > MarketListing e decisions.md > ADR-002 | A exclusão do "símbolo unknown" não está definida: a coluna `token.symbol` é `varchar(32) NOT NULL` (changeset 0003), então não existe símbolo nulo e "unknown" só poderia ser um literal. A forma exata fica para o desenho funcional sem dizer qual é o valor. | Registrar no desenho funcional qual valor de `symbol` significa dado ausente, ou escrever que a consulta compara com o literal que o adaptador grava. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/inception/domain-design/decisions.md > ADR-003 Decisão ("Um teste Jest por moldura confere um único h1 em cada estado") | O teste por moldura renderiza filhos de exemplo e não prova que cada tela deixou de escrever o próprio h1. Hoje há h1 em `ScannerScreen`, `DashboardHeader`, `BotsShell`, `AccountScreen`, `RealArea` e `ActivationScreen`; uma que sobrar dá dois h1 sem que o teste da moldura falhe. | Acrescentar uma guarda que falha se um arquivo de tela com sessão ainda contém `<h1`, com lista fechada das exceções (entrada, convite, novo aceite, termos, privacidade, Acesso restrito), ou um teste de render por tela contando h1. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/inception/domain-design/components.md > ScannerListing (`filtersDigest`) | O termo entra no digest como está; a normalização de caixa não é dita. Buscas "Bonk" e "bonk" geram cursores distintos, e o mint diferencia caixa, então não pode ser normalizado. | Dizer que o digest usa o termo aparado sem mudar a caixa (aceitável) ou normalizar só a parte do símbolo; cobrir no teste do cursor. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/inception/domain-design/decisions.md > ADR-007 | O ADR-007 descreve o agrupamento por parte do backlog, que é decisão de planejamento e não de arquitetura; a única parte arquitetural (divisão scanner e marketdata) já está nos ADR-001 e ADR-002. Coerente com Q1 a Q6 e com os alternativos citados, e a origem sem pergunta está declarada com a aprovação no gate. | Nenhuma ação obrigatória; manter a declaração de que vai à aprovação do fundador. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Conferência dos pontos de extensão no código | `ScannerQueryParser.ACCEPTED`, `ScannerQuery.filtersDigest()`, `MarketListingQuery.Filters/anyActive/ListingRequest`, a CTE `cand` do `JdbcMarketListingQuery`, `AppShell` (recebe `titleId`, `main aria-labelledby`), os sete `messages.ts` fora da varredura e o admin sem `prohibited-terms.test.ts` existem como descritos | Os componentes batem com o código de hoje, salvo o achado Major sobre o `ListingRequest`. |
| Parâmetro ligado, `starts_with` sem `LIKE`, `search` fora do `Filters` | A consulta atual já usa `JdbcClient` com parâmetros nomeados; a CTE `cand` aceita a condição antes de ordem, cursor e limite; o cursor sem busca não muda | Seguro contra injeção e sem curinga; cursor antigo continua válido. |
| Fronteira scanner e marketdata | `TokenSearch` na interface pública `MarketListingQuery`; o `scanner` não lê a tabela `token` | Respeita o ArchUnit e a regra de módulos do team.md. |
| `traceability.json` | JSON bem formado; `upstream_ids` e `coverage` com os mesmos IDs, FR1 a FR23, NFR1 a NFR15 e US1.1 a US5.4 presentes, N/A com justificativa | Válido. A comparação mecânica com `requirements.md` não pôde ser rodada (a ferramenta do shell foi bloqueada por um hook); conferido por leitura. |
| Ciclos | O grafo de `depends_on` não tem ciclo (ThemeTokens, TextCatalog e MarketListing são folhas) | Sem achado. |

### Summary

O desenho é implementável e coerente com Q1 a Q6: ADRs completos, com alternativas, segurança da consulta e compatibilidade de cursor bem resolvidas. A ressalva principal é que mudar o record `ListingRequest` alcança o `LoadtestTokens` do módulo `ledger` e outros chamadores, contrariando o texto do ADR-001; é um ajuste pequeno, não bloqueia.
