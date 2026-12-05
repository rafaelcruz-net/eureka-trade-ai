# Componentes lógicos — U5 `u5-admin-filter`

Base: `nfr-requirements/` desta Unit (`performance-requirements.md`, `security-requirements.md`, `scalability-requirements.md`, `reliability-requirements.md`, `observability-requirements.md`, `tech-stack-decisions.md`), `functional-design/functional-spec.md` (seções 2 e 7), `inception/contract-design/contract-summary.md` (C5, C6, C8, C10) e os desenhos desta pasta.

## Inventário

| Componente | Módulo e camada | Papel | Padrões NFR |
|---|---|---|---|
| `AdminDiscoveryController` | `administration.web` | rotas do filtro e dos afetados | SD-1, SD-3, RD-3 |
| `AdminBetaGoalsController` | `administration.web` | rota das metas | SD-1, SD-5 |
| `DefaultFilterAdministration` | `administration.application` | orquestra a política, a recontagem e a criação | SD-3, RD-2, SC-3 |
| `BetaGoalsCalculator` | `administration.domain` | cálculo puro das metas | PD-2, RD-6 |
| `FilterRefusalAudit` | `administration.infra` | auditoria da recusa em transação própria | SD-4 |
| `DefaultFilterPolicy` | `discovery.domain` | validação pura de versão nova | SD-2 |
| `DefaultFilterCommands` (impl. no `JdbcDefaultFilterRepository`) | `discovery.infra` | INSERT da versão e auditoria, histórico | SD-2, SD-4, SC-3 |
| `RiskBandLimits` (impl.) | `riskassessment.infra` | pesos ativos e `mediumMax` | RD-2 |
| `DiscoveryUsage` (impl.) | `bots.infra` | contagem de afetados e fatos de criação | PD-2, SD-7 |
| `FirstLogin` (impl.) | `identity.infra` | primeiros logins dos convidados | SD-5, SD-7 |
| `PaperFirstOrder` (impl.) | `ledger.infra` | primeira ordem executada por bot | PD-2, RD-4, SD-7 |
| Telas M9 e metas | `apps/admin` | formulário, confirmação, histórico, indicadores | SD-3, RD-3, NFR6.1 |
| Amostra e teste | `scripts/`, testes do `marketdata` | amostra da CoinGecko pelo filtro v1 | SD-6, RD-6 |

## Domínios de falha

- **Tudo dentro da API.** Nenhum componente novo roda no worker. Uma falha da U5 afeta só as rotas do admin; o ciclo dos bots e as rotas dos usuários não dependem delas (raio: administrador).
- **Escrita compartilhada:** só `default_filter_version`, que o ciclo lê. A escrita é um INSERT atômico (RD-2), então o ciclo nunca vê meia versão.

## Arestas novas entre módulos (para o ArchUnit)

- `administration` → `discovery.api`, `bots.api` (DiscoveryUsage), `identity.api` (FirstLogin), `ledger.api` (PaperFirstOrder), `audit.api`
- `discovery` → `riskassessment.api` (RiskBandLimits), `audit.api`
- Restrição: só `administration` usa `DiscoveryUsage`, `FirstLogin` e `PaperFirstOrder` (SD-7).

## Testes por padrão

| Padrão | Teste |
|---|---|
| Testes obrigatórios por risco (NFR8.1) | só ADMIN muda o filtro e a mudança é auditada; PAPER e REAL nunca somados |
| Ferramentas e spec de ponta a ponta (NFR8.2) | JUnit, Testcontainers, ArchUnit, Jest e Playwright; spec `zz-` do admin que termina recriando os valores da versão 1 |
| Contrato (NFR9.1) | `openapi-admin.yaml` com as quatro rotas e os códigos; `check:api` do admin |
| Acessibilidade (NFR6.1) | spec de 360 px das duas telas e testes Jest de rótulos, foco e status em texto |
| Separação dos modos (NFR2.1) | a resposta de afetados não tem total; a tela mostra duas linhas |
| Metas (NFR11.1, NFR11.2) | `BetaGoalsCalculator` com fatos de criação (sem rascunho nunca validado) e um caso por status de `paper_order` |
