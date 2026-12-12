# Especificação de infraestrutura — U1 `u1-pnl-chart`

Base:
- `construction/u1-pnl-chart/nfr-design/` (`reliability-design.md`, `scalability-design.md` e `logical-components.md`);
- `team.md` (Deployment);
- `infrastructure-design-questions.md`;
- o código de `infra/terraform/`, `docker-compose.yml` e `infra/docker-compose.real.yml`.

Este intent não publica nada (practices Q4). A especificação descreve o que muda no código da infraestrutura para a publicação seguir depois pelo fluxo de `## Deployment`.

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Computação | Contêineres que já existem: a API e o `worker` são a mesma imagem, no ECS na mainnet e no Docker Compose no ambiente local. Nenhum serviço novo | A passada roda no `worker` (ADR-003), e a rota roda na API |
| Rede | A de hoje: o balanceador público para a API e o `worker` sem porta pública. Nenhuma regra nova | A rota nova usa o caminho `/api/v1/` que já existe |
| Armazenamento | O PostgreSQL de hoje (RDS na mainnet), com uma tabela nova pela migração do Liquibase | Até 744 linhas por conta, abaixo de 100 MB com 1 000 contas (NFR5.3) |
| Ambientes | Local (Docker Compose, mercado simulado), a CI e a mainnet. Não há devnet | `team.md` (Deployment, pré-produção sem devnet) |
| IaC | Terraform em `infra/terraform/`: só as variáveis do `worker` mudam, sem recurso novo | Os pools precisam subir junto com a trava da `RuntimeSettingsGuard` (NFR7.8) |
| Tamanho | Variáveis do `worker`: `SCHEDULER_POOL_SIZE` de 31 para 32 e `DB_POOL_MAX_SIZE` de 39 para 40 no Terraform e no `docker-compose.yml`; de 32 para 33 e de 40 para 41 no `infra/docker-compose.real.yml`. A CPU e a memória das tarefas não mudam | Uma thread e uma conexão para o `ChartSeriesScheduler`; o contêiner continua abaixo de 900 MB (NFR1.2) |

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| PostgreSQL (RDS de hoje) | database | tabela de retratos com chave primária (`tenant_id`, `user_id`, `hour_start`), sem chave estrangeira; changeset novo e só aditivo | Migração expand; a volta da imagem não mexe no banco |
| ShedLock (tabela de hoje) | other | trava `charts_pnl_pass`, com `lockAtMostFor` de 4 min 30 s e `lockAtLeastFor` de 30 s | A tabela já existe |
| Balanceador (ALB de hoje) | load-balancer | sem mudança; a rota nova passa pela regra `/api/*` | — |
| CloudWatch (agente de hoje) | other | lê as métricas `charts_*` a cada 120 s, sem configuração nova | Os alarmes só ficam descritos (`monitoring-design.md`) |

## Shared Infrastructure

| Shared Resource | Owner Unit | Consumer Units | Access Boundary |
|---|---|---|---|
| `ChartSeriesScheduler` (uma thread do pool do `worker`) | U1 | U3 (segunda passada) | A U3 só registra uma `SeriesPass`; a thread e os pools não mudam de novo (C5) |
| Cenário de carga `scripts/load/` (cenário novo) | U1 | U2, U3 | Cada Unit acrescenta as próprias rotas; o trecho do `load-test.yml` é do fundador |
| `ChartKit` (`apps/web`) | U1 | U2, U3 | Props aditivas e opcionais (C7) |

## Arquivos de infraestrutura que mudam na U1

| Arquivo | Mudança |
|---|---|
| `infra/terraform/main.tf` | ambiente do `worker`: `SCHEDULER_POOL_SIZE = "32"` e `DB_POOL_MAX_SIZE = "40"` |
| `infra/terraform/tests/close_requests_flag.tftest.hcl` e `services_secrets.tftest.hcl` | as asserções passam para 32 e 40 |
| `docker-compose.yml` | serviço `worker`: 32 e 40 |
| `infra/docker-compose.real.yml` | serviço `worker`: 33 e 41, com o comentário do motivo |

Os testes do Terraform rodam à mão, e levá-los para a CI é pendência do fundador (`team.md`). O fundador os roda antes do próximo `apply`.

## Assumptions & Open Questions

- [assumption] O RDS de hoje aceita a conexão a mais do `worker` (40 no `worker`, mais as da API e do TxSigner), dentro do `max_connections` da instância.
