# Especificação de infraestrutura — U2 `u2-scanner-trend`

Base:
- `construction/u2-scanner-trend/nfr-design/` (`performance-design.md`, `reliability-design.md`, `scalability-design.md` e `logical-components.md`);
- `infrastructure-design-questions.md` (Já decidido e a confirmação do resumo);
- `team.md` (Deployment) e `project.md` (Corrections);
- o código de `infra/terraform/main.tf`, `docker-compose.yml`, `infra/docker-compose.real.yml` e `apps/api/src/main/resources/application.yml`.

Este intent não publica nada (practices Q4). A Unit só lê dados que já existem: a variação de 24 h entra na lista do scanner, e a tendência é uma rota nova de leitura na API. Nenhum arquivo de infraestrutura muda nesta Unit; a especificação registra por que e o que fica pronto para a publicação seguir depois pelo fluxo de `## Deployment`.

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Computação | Os contêineres de hoje: a rota da tendência e a variação de 24 h rodam na API (ECS na mainnet, Docker Compose no ambiente local). O `worker` não muda: nenhuma passada, thread ou pool novo | A Unit não tem job; as duas leituras são feitas no instante do pedido (NFR5.1) |
| Rede | A de hoje: o balanceador público para a API, a regra `/api/*` e o proxy do Next.js. Nenhuma regra nova | A rota `/api/v1/scanner/trends` fica sob o caminho que já existe; a URL de 100 tokens tem cerca de 5 KB, dentro do `maxLength` de 8 000 do C3 (NFR1.5) |
| Armazenamento | O PostgreSQL de hoje (RDS na mainnet), só leitura da tabela `observation_sample` pelo índice `observation_sample_lookup_idx`. Nenhuma tabela, changeset nem limpeza nova | O volume gravado não cresce; a tendência lê no máximo 2 400 linhas e a variação no máximo 400 por página (NFR5.1 a NFR5.3) |
| Ambientes | Local (Docker Compose, mercado simulado com duas fontes), a CI e a mainnet. Não há devnet | `team.md` (Deployment, pré-produção sem devnet) |
| IaC | Terraform em `infra/terraform/`, sem mudança. A propriedade nova `memetrade.marketdata.trend-read-timeout` fica só no `application.yml`, com o padrão `2s`, como `memetrade.discovery.selection-read-timeout`, sem variável no `api_environment` nem no `docker-compose.yml` | Os testes do Terraform não mudam, e uma imagem antiga ou nova se comporta igual. Mudar o valor na mainnet seria uma implantação própria do Terraform, que só entra se a medida pedir, depois da ordem de correção de NFR1.7 (NFR1.12) |
| Tamanho | Sem mudança: CPU e memória das tarefas da API e do `worker`; pool da API em 20 (`DB_POOL_MAX_SIZE = "20"` no `api_environment`); pools do `worker` em 32 e 40, como a U1 deixou | A tendência segura uma conexão por no máximo 2 s, e a lista usa a conexão para a lista e depois para a referência, uma de cada vez (NFR5.5); o cenário de carga confere cada contêiner abaixo de 900 MB (NFR1.3) |

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| PostgreSQL (RDS de hoje) | database | só leitura de `observation_sample`; transação própria só de leitura, `READ_COMMITTED`, com `set local statement_timeout` de 2 s só na tendência; a referência da variação usa a transação só de leitura da lista, sem tempo máximo | Sem changeset; a `RuntimeSettingsGuard` aceita de `1s` a `5s` e recusa a subida fora disso (NFR1.12). Se o p95 reprovar, o índice parcial da ordem de correção entra por migração aditiva (NFR1.7) |
| Balanceador (ALB de hoje) | load-balancer | sem mudança; a rota nova passa pela regra `/api/*` | A URL de 100 tokens é conferida nele na janela da mainnet antes dos convites, com o smoke da implantação (premissa de `performance-requirements.md`) |
| Limitador do scanner (memória da API) | other | o balde de hoje, 60 por minuto por pessoa e por instância, passa a contar a lista e a tendência no grupo `scanner` | Sem recurso novo; a limpeza das chaves ociosas é a de hoje (NFR4.3, NFR5.4) |
| CloudWatch (agente de hoje) | other | lê as métricas `scanner_*` a cada 120 s, sem configuração nova | Os alarmes só ficam descritos (`monitoring-design.md`) |
| CoinGecko (fornecedor de hoje) | other | sem chamada nova; o orçamento de 250 chamadas por minuto e 450 000 por mês não muda | A variação e a tendência leem só amostras já guardadas (NFR6.1) |

## Shared Infrastructure

| Shared Resource | Owner Unit | Consumer Units | Access Boundary |
|---|---|---|---|
| Cenário de carga `charts` (`scripts/load/charts.mjs`) | U1 | U2, U3 | A U2 acrescenta a lista com `change24h`, a tendência e a semeadura das amostras; o trecho do `load-test.yml` é do fundador |
| Função de geometria `chart-geometry.ts` do `ChartKit` (`apps/web`) | U1 | U2, U3 | A U2 estende a função para pontos com instante, por props aditivas e opcionais (C7) |
| `PriceHistoryQuery` e a função de direção do `marketdata` | U2 | U3 | Interface pública do `marketdata` (C6); a U3 reaproveita a direção sem divisão (BR2.3) |
| Pool de conexões da API (20) e limitador do scanner | já existem | U2 | Sem mudança de tamanho; uma conexão por vez por pedido |

## Arquivos de infraestrutura nesta Unit

| Arquivo | Mudança |
|---|---|
| `infra/terraform/` (inclusive `tests/`) | nenhuma |
| `docker-compose.yml` e `infra/docker-compose.real.yml` | nenhuma |
| `infra/observability/` | nenhuma; as regras de alerta dos contadores novos ficam para a etapa de observabilidade, e o `promtool check rules` da CI não é afetado |
| `apps/api/src/main/resources/application.yml` | `memetrade.marketdata.trend-read-timeout: 2s` (configuração da aplicação, não da infraestrutura) |

## Assumptions & Open Questions

- [assumption] O pool de 20 conexões da API aguenta a tendência com 20 pessoas sem espera por conexão; o cenário de carga confere, e qualquer espera registrada leva a rever o tempo máximo com nova medida (`scalability-design.md`).
- [assumption] A referência de 24 h da variação roda depois da lista, sem tempo máximo, como a lista de hoje, e por isso segura uma conexão do pool de 20 enquanto dura. O risco é aceito porque a consulta lê de 1 a 4 amostras por token no índice de hoje. O cenário de carga confere a espera por conexão, e se houver espera o tempo máximo passa a valer também para a referência.
