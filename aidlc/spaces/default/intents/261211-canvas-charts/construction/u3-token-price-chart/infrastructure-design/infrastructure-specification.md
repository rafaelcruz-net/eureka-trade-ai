# Especificação de infraestrutura — U3 `u3-token-price-chart`

Base:
- `construction/u3-token-price-chart/nfr-design/` (`performance-design.md`, `reliability-design.md`, `scalability-design.md`, `security-design.md` e `logical-components.md`);
- `infrastructure-design-questions.md` (Já decidido, as decisões e a confirmação do resumo);
- `construction/u1-pnl-chart/infrastructure-design/` (tabela nova, passada no `worker` e pools) e `construction/u2-scanner-trend/infrastructure-design/` (rota de leitura sem variável nova);
- `team.md` (Deployment) e `project.md` (Corrections);
- o código de `infra/terraform/main.tf` (`api_environment` com `DB_POOL_MAX_SIZE = "20"`; `worker_environment` com `SCHEDULER_POOL_SIZE = "32"` e `DB_POOL_MAX_SIZE = "40"`), `infra/terraform/modules/data/main.tf` (`allocated_storage = 20`), `docker-compose.yml` (PostgreSQL 17), `infra/docker-compose.real.yml` e `apps/api/src/main/resources/application.yml` (`memetrade.marketdata.trend-read-timeout: 2s`).

Este intent não publica nada (`team.md`, Deployment). A Unit acrescenta uma tabela horária de preço por migração aditiva, uma segunda passada no `ChartSeriesScheduler` do `worker` e uma rota de leitura na API. Nenhum arquivo de infraestrutura muda: as constantes da passada ficam no código, como na U1, e a rota reaproveita o tempo máximo de 2 s da U2. A especificação registra por que e o que fica pronto para a publicação seguir depois pelo fluxo de `## Deployment`.

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Computação | Os contêineres de hoje: a `HourlyPricePass` roda só no `worker`, como segunda `SeriesPass` do `ChartSeriesScheduler` (`@Order(2)`), na thread que a U1 já criou; a rota `GET /api/v1/tokens/{chain}/{mint}/price-history` roda na API. ECS na mainnet, Docker Compose no ambiente local. Nenhum serviço, thread nem pool novo | A U1 reservou a thread e a conexão do agendador para as duas passadas (C5); a passada usa uma conexão por vez (NFR7.2, NFR5.7) |
| Rede | A de hoje: o balanceador público para a API, a regra `/api/*` e o proxy do Next.js; o `worker` sem porta pública. Nenhuma regra nova | A rota nova fica sob `/api/v1/`; a passada não chama rede externa (NFR6.1) |
| Armazenamento | O PostgreSQL de hoje (RDS na mainnet, PostgreSQL 17 no ambiente local), com uma tabela nova por um changeset aditivo do Liquibase depois do `0035`: chave única `(chain, mint, hour_start)`, índice por `hour_start`, `price` em `numeric`, checagem `KNOWN` com preço e `UNKNOWN` sem preço, chave estrangeira para `token`. Nenhuma tabela existente muda e `observation_sample` não ganha índice | No máximo 168 linhas por token e 840 000 no total; pior caso de cerca de 170 MB, muito abaixo dos 20 GB alocados no `modules/data` (NFR5.1, NFR5.2) |
| Ambientes | Local (Docker Compose, mercado simulado com duas fontes), a CI e a mainnet. Não há devnet | `team.md` (Deployment, pré-produção sem devnet) |
| IaC | Terraform em `infra/terraform/`, sem mudança. Nenhuma variável nova no `api_environment` nem no `worker_environment`; o orçamento de 4 min, o `lockAtMostFor` de 4 min 30 s, o `lockAtLeastFor` de 30 s, o lote de 10 000 e os 7 dias da limpeza são constantes da própria passada; a rota usa `memetrade.marketdata.trend-read-timeout` (padrão `2s`, de `1s` a `5s` na `RuntimeSettingsGuard`), sem propriedade nova | Uma imagem antiga ou nova sobe com as mesmas variáveis, e os testes do Terraform (`infra/terraform/tests/`) continuam iguais (NFR7.1, NFR7.4, NFR1.11) |
| Tamanho | Sem mudança: CPU e memória das tarefas da API e do `worker`; pool da API em 20; pools do `worker` em 32 e 40, como a U1 deixou; a `RuntimeSettingsGuard` não muda | Um pedido da série segura uma conexão por no máximo 2 s numa instrução só; a recuperação de 23 horas grava uma hora por transação; o cenário de carga confere cada contêiner abaixo de 900 MB com a recuperação rodando (NFR1.2, NFR5.7) |

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| PostgreSQL (RDS de hoje) | database | tabela horária nova (changeset aditivo); gravação de uma hora numa transação `REQUIRES_NEW`, `READ COMMITTED`, com `set local lock_timeout = '1s'` e `ON CONFLICT (chain, mint, hour_start) DO NOTHING`; leitura da série numa instrução única na transação só de leitura do `JdbcPriceHistoryQuery`, com `set local statement_timeout` de 2 s; limpeza de 7 dias em lotes de 10 000 pelo índice da hora, uma transação por lote | Migração expand: a versão antiga não lê a tabela, e a volta da imagem não mexe no banco. Índices existentes usados: `observation_sample_lookup_idx` e `observation_sample_observed_idx`, conferidos por `EXPLAIN` sem `Seq Scan` nos testes de integração (NFR1.5 a NFR1.7, NFR5.3, NFR7.3) |
| ShedLock (tabela de hoje) | other | trava nova `charts_price_pass`, com `lockAtMostFor` de 4 min 30 s e `lockAtLeastFor` de 30 s; uma passada do preço por vez entre as instâncias | A tabela já existe; a chave única impede duplicata mesmo sem a trava (NFR5.8, NFR7.1) |
| Balanceador (ALB de hoje) | load-balancer | sem mudança; a rota nova passa pela regra `/api/*` | — |
| Limitador do scanner (memória da API) | other | o `ScannerRateLimitFilter` ganha o padrão `/api/v1/tokens/[^/]+/[^/]+/price-history` no grupo `scanner`: lista, tendência e série de preço dividem 60 leituras por minuto por pessoa e por instância | Sem recurso novo nem número novo (NFR4.3) |
| CloudWatch (agente de hoje) | other | lê as métricas `charts_*` (inclusive `pass="price"`, `charts_price_latest_hour_age_seconds` e `charts_price_reads_total`) a cada 120 s, sem configuração nova | Os alarmes só ficam descritos (`monitoring-design.md`) |
| CoinGecko (fornecedor de hoje) | other | sem chamada nova; o orçamento de 250 chamadas por minuto e 450 000 por mês não muda | A passada e a série leem só amostras guardadas e a tabela horária (NFR6.1) |

## Shared Infrastructure

| Shared Resource | Owner Unit | Consumer Units | Access Boundary |
|---|---|---|---|
| `ChartSeriesScheduler` (uma thread do pool do `worker`) e `ChartSeriesHealthIndicator` | U1 | U3 | A U3 só registra a `HourlyPricePass` como `SeriesPass` com `@Order(2)`; a thread, os pools (32 e 40) e o indicador não mudam de código (C5, NFR7.9) |
| `PriceHistoryQuery`, `TrendDirections` e `memetrade.marketdata.trend-read-timeout` | U2 | U3 | Interface pública do `marketdata` (C6): a U3 acrescenta o método `series` e reaproveita a direção e o tempo máximo, sem segunda cópia |
| Predicado de pertença à lista do scanner (`ListingMembership`) | já existe (`JdbcMarketListingQuery`) | U3 | Sai para uma constante SQL do `marketdata.infra`, usada pela lista e pela passada, conferida por teste |
| Cenário de carga `charts` (`scripts/load/charts.mjs`) | U1 | U2, U3 | A U3 acrescenta a semeadura de 5 000 tokens, a série de preço por janela e a recuperação de 23 horas; o trecho do `load-test.yml` é do fundador |
| `chart-geometry.ts` do `ChartKit` (`apps/web`) | U1 | U2, U3 | Props aditivas e opcionais (C7) |
| Pool de 20 conexões da API e limitador do grupo `scanner` | já existem | U2, U3 | Sem mudança de tamanho nem de número; uma conexão por vez por pedido |

## Arquivos de infraestrutura nesta Unit

| Arquivo | Mudança |
|---|---|
| `infra/terraform/` (inclusive `tests/`) | nenhuma |
| `docker-compose.yml` e `infra/docker-compose.real.yml` | nenhuma |
| `infra/observability/` | nenhuma; as três regras com `pass="price"` entram com as da U1 nos estágios de operação (`monitoring-design.md`) |
| `apps/api/src/main/resources/application.yml` | nenhuma; a rota usa o `trend-read-timeout` que já existe |
| `apps/api/src/main/resources/db/changelog/` | changeset aditivo novo da tabela horária (migração da aplicação, não recurso de infraestrutura) |

## Assumptions & Open Questions

- [assumption] A estimativa de cerca de 170 MB é do pior caso (5 000 tokens na lista durante 7 dias). Somada aos retratos da U1, pode passar dos 200 MB de NFR5, mas fica muito abaixo dos 20 GB do banco e não pede recurso AWS novo. O valor real vem do `pg_total_relation_size` no relatório do cenário `charts`, e o gatilho de rever a forma das colunas antes de subir o limite de tokens vale a partir dele (`scalability-design.md`).
- [assumption] O RDS de hoje aguenta a recuperação de 23 horas disputando o banco com as leituras da API (até 120 000 amostras lidas por hora gravada no ambiente local); o cenário de carga mede esse caso no mesmo run, e uma hora ou um lote acima de 20 s leva ao índice parcial por migração aditiva, com nova medida (`performance-design.md`).
- [assumption] A estimativa de cerca de 170 MB cobre só a tabela horária; somada aos retratos da U1, o total pode passar dos 200 MB que a NFR5 prevê. A conferência do `pg_total_relation_size` das duas tabelas no relatório de carga e um alarme de armazenamento livre do RDS entram nos estágios de operação deste intent, com dono no runbook.
