# Especificação de infraestrutura — U5 `u5-admin-filter`

Base: `nfr-design/` desta Unit (`performance-design.md`, `security-design.md`, `scalability-design.md`, `reliability-design.md`, `observability-design.md`, `logical-components.md`), `functional-design/functional-spec.md` (seção 2), `inception/domain-design/components.md` (Discovery, Administration), `inception/contract-design/contract-summary.md` (C5) e `infrastructure-design-questions.md` (Q1, Q2).

A U5 não muda a infraestrutura: tudo roda na API e no app admin que já existem na conta `mainnet` (team.md, Deployment).

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Modelo de computação | serviços ECS existentes da API e do admin; nada no worker | `logical-components.md`: todos os componentes novos são da API e do admin |
| Rede | entrada existente: host `api` para `/api/v1/admin/**` e host do admin, atrás do balanceador e da regra de rota do admin | as rotas novas ficam sob o prefixo de admin já protegido (SD-1) |
| Armazenamento | PostgreSQL existente; sem tabela, coluna, índice nem migração | RD-1, SC-2 (o índice de `paper_order` já existe) |
| Ambientes | local (Docker Compose), CI e mainnet; sem devnet | team.md, Deployment |
| IaC | nenhuma mudança no Terraform | nenhuma flag nem variável nova (Q1) |
| Dimensionamento | tarefas atuais da API e do admin | as rotas são de uma pessoa e leves (PD-2, NFR4.8) |

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| PostgreSQL (RDS) | database | sem mudança; lê `default_filter_version`, `bot_creation_fact`, `app_user`, `paper_order` e o conjunto de pesos de risco; grava `default_filter_version` e a auditoria | INSERT atômico com a auditoria (RD-2) |
| Balanceador (ALB) | load-balancer | regras existentes de `api` e do admin | sem regra nova |
| CloudWatch | monitoring | métricas e logs existentes da API | sem alarme novo (OB-1) |

## Shared Infrastructure

| Shared Resource | Owner Unit | Consumer Units | Access Boundary |
|---|---|---|---|
| `default_filter_version` | U1 (tabela) e U5 (criação) | ciclo do `bots` (U1, U3) | a U5 só faz INSERT; o ciclo só lê pela chave primária |
| `bot_creation_fact` | U1 | U5 (leitura pelo `bots.api.DiscoveryUsage`) | só o `administration` chama a leitura (SD-7) |

## Flag e rollback

- Sem flag (Q1). Implantar a U5 não muda nada para os bots até o fundador criar uma versão.
- Rollback: a imagem anterior da API e do admin volta, as rotas novas somem e as versões criadas continuam valendo. Para voltar o filtro, o fundador cria uma versão nova com os valores antigos (RD-5).
