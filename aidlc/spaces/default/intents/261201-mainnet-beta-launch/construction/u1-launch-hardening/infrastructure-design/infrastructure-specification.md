# Especificação de infraestrutura — `u1-launch-hardening` e o lançamento na mainnet

Conversa: português (Brasil). Estágio: Infrastructure Design. Decisões: `infrastructure-design-questions.md`, Q1 a Q7, com o resumo confirmado. Data: 2026-12-01.

## Sources

- `nfr-design/` desta Unit: `security-design.md`, `performance-design.md`, `scalability-design.md`, `reliability-design.md`, `observability-design.md` e `logical-components.md`.
- `inception/domain-design/components.md` (quatro componentes que já existem) e `inception/requirements-analysis/requirements.md` (FR1 a FR7, NFR1 a NFR8).
- Levantamento do `infra/terraform/` de 2026-12-01 e o custo do `261113-trading-real-bot/operation/environment-provisioning/environment-inventory.md` (US$ 312 a 321 por mês para a mainnet).

O Terraform já descreve quase tudo (VPC, ALB, ECS Fargate, RDS, KMS, TxSigner, observabilidade, detecção). Esta especificação lista só o que muda para o lançamento; a implementação da IaC acontece no Environment Provisioning, e o código da U1 na Code Generation.

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Contas | AWS Organizations com a conta de gerenciamento e uma conta membro `mainnet`; a raiz `org` troca `devnet_account_id` e o `for_each = {devnet, mainnet}` por `mainnet_account_id` | decisão do fundador: sem devnet, por custo (FR1.1) |
| Região | `us-east-1`, restrita pela SCP | FR1.2; testes offline passam a simular `us-east-1` |
| Compute | ECS Fargate como hoje: `api-worker` (API e worker na mesma tarefa, 1 vCPU e 3 GB), `web`, `admin`, `txsigner` e as tarefas avulsas | sem mudança de tamanho (NFR4.3 da U1) |
| Rede | VPC com subredes públicas `10.40.0.0/24` e `10.40.4.0/24` (ALB) e privadas; NAT; 7 endpoints de interface; **novo:** Route 53 Resolver DNS Firewall na VPC com lista de permissão (RPC, Jupiter, CoinGecko, `api.github.com`, serviços AWS) e bloqueio do resto (SP-10) | saída restrita antes dos convites |
| Entrada | ALB com 443 (`ELBSecurityPolicy-TLS13-1-2-2021-06`) e regras por host; **novo:** WAF (`aws_wafv2_web_acl`) com `AWSManagedRulesCommonRuleSet`, `AWSManagedRulesKnownBadInputsRuleSet`, `AWSManagedRulesAmazonIpReputationList` e limite de taxa por IP associado ao ALB | Q1 |
| Admin atrás do Cognito (SP-09) | **novo:** no host `admin.`, toda requisição passa primeiro por `authenticate-cognito`; depois, `/api/*` vai para o grupo de destino da API e o resto para o app `admin`. O `API_ORIGIN` do app `admin` passa a ser `https://admin.eurekatrader.app` (o navegador chama a API pela mesma origem, com o cookie do Cognito). No host `api.`, uma regra de prioridade mais alta responde 404 fixo para `/api/v1/admin/*`, então a API administrativa só é alcançável pelo host `admin.` depois do Cognito com MFA; o login por carteira de administrador (`ADMIN_WALLET_ADDRESSES`) continua por dentro | sem isso, as 48 rotas `/api/v1/admin` ficariam abertas pelo host `api.` |
| IaC | Terraform das raízes `org` e principal; estado remoto já desenhado no 261113; testes offline em `infra/terraform/tests/` e `org/tests/` | sem devnet: saem `environments/devnet.tfvars.example` e os `run` com `devnet` |
| Tamanho | igual ao 261113 | capacidade medida de 20 pessoas |

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| Route 53 (novo) | dns | o fundador registra `eurekatrader.app` no Route 53 Domains **da conta `mainnet`, antes do primeiro `apply`**; o registro cria a zona hospedada e já delega os servidores de nome. O Terraform só **lê** essa zona (`data "aws_route53_zone"`), nunca cria outra, e cria os registros `A`/`AAAA` alias de `app.`, `api.` e `admin.` para o ALB e os registros de validação do ACM | assim a validação do certificado conclui dentro do `apply` e não nasce zona duplicada (Q5) |
| ACM (novo) | tls | um certificado para `app.`, `api.` e `admin.eurekatrader.app`, validado por DNS na zona; substitui `var.certificate_arn` | FR2.2 |
| Cognito (novo) | auth do admin | user pool com MFA obrigatório (TOTP), um usuário (o fundador), cadastro aberto desligado; cliente do app para o ALB; domínio do Cognito | SP-09; o login da aplicação continua por carteira atrás dele |
| WAF (novo) | proteção de borda | regras gerenciadas acima e limite de 1.000 requisições em 5 minutos por IP | ~US$ 10 por mês |
| RDS PostgreSQL | database | como hoje, `rds.force_ssl = 1`; **novo:** todas as tarefas conectam com `verify-full` | SP-17 |
| Secrets Manager | segredos | como hoje; **novo:** `aws_secretsmanager_secret_policy` em cada segredo (só o papel dono e a administração com MFA) e alarme da idade do token do TxSigner aos 80 dias (SP-16) | — |
| KMS | chaves | como hoje; **novo:** `kms:KeyOrigin = AWS_KMS` e `kms:MultiRegion = false` no `CreateKey` do papel do TxSigner (SP-13); SCP nega `ScheduleKeyDeletion` com `kms:ScheduleKeyDeletionPendingWindowInDays < 30` e sempre para `app = eureka-botwallet` (SP-14) | — |
| AWS Backup | backup | **novo:** `aws_backup_vault_lock_configuration` com `min_retention_days = 7`, `max_retention_days = 35` (o máximo cobre a retenção diária configurada em `daily_backup_retention_days`) e `changeable_for_days = 3` (carência antes de virar compliance) (SP-15) | depois da carência, o lock é irreversível: o fundador confere os números na janela antes dos 3 dias |
| GuardDuty | detecção | **novo:** Runtime Monitoring do Fargate com configuração automática do agente (`ECS_FARGATE_AGENT_MANAGEMENT` ligado), que cria o endpoint de interface `com.amazonaws.us-east-1.guardduty-data` gerenciado pelo GuardDuty; grupos de segurança das tarefas (`api-worker`, `txsigner`, `web`, `admin`) com saída 443 para esse endpoint; a política do endpoint segue a regra do SP-05 (só principais e recursos da conta); permissão de pull do agente nos papéis de execução e exceção no endpoint do ECR (SP-11) | resolve o motivo registrado em `detection.tf` (subredes sem internet); custo de ~US$ 8 do endpoint |
| CloudTrail + CloudWatch | detecção | **novo:** filtros e alarmes de uso do usuário raiz e de login no console sem MFA (SP-11) | — |
| AWS Budgets | custo | `limit_amount = 400`, alertas a 80% da previsão e 100% do real, e-mail do fundador (Q2) | — |
| CoinGecko | fonte de mercado | segredo `${name}/coingecko-api-key` com a chave do plano Demo, só no worker; `MARKET_COLLECTION_INTERVAL` ajustado à cota (10 mil chamadas por mês e 30 por minuto) e medido na janela (Q3) | falha da fonte vira `unknown` (regra do `project.md`) |

## Variáveis das definições de tarefa (mudanças)

| Tarefa | Variável nova ou mudada | Valor |
|---|---|---|
| `api-worker` (api e worker) | `TRUSTED_PROXIES` | `join(",", module.network.public_subnet_cidrs)` (saída nova do módulo de rede; o comentário "fica vazio" sai) |
| `api-worker`, `db-migrate` | `DB_URL_PARAMS`, `MEMETRADE_DB_TLS_REQUIRED` | `?sslmode=verify-full&sslrootcert=/app/rds/global-bundle.pem`, `true` |
| `txsigner`, `txsigner-migrate` | `TXSIGNER_DB_URL_PARAMS`, `MEMETRADE_DB_TLS_REQUIRED` | `&sslmode=verify-full&sslrootcert=/app/rds/global-bundle.pem`, `true` |
| `db-bootstrap`, `txsigner-db-bootstrap` | `PGSSLMODE`, `PGSSLROOTCERT` | `verify-full`, `/bootstrap/rds/global-bundle.pem` (a imagem recebe o pacote, autorizado pelo fundador, Q4) |
| `api-worker` (api) | `MEMETRADE_LEGAL_STORAGE_LOCATION`, `MEMETRADE_LEGAL_INTERNATIONAL_TRANSFER`, `MEMETRADE_LEGAL_DPO_EMAIL` | pelas variáveis do `mainnet.tfvars` com os textos da FR6.1 |
| `web`, `admin` | `readonlyRootFilesystem = true` e volume efêmero em `/app/.next/cache` | SP-18 |

`memetrade.real.enabled` e `txsigner.real.enabled` continuam desligados (NFR8).

## Custo estimado (por mês)

| Item | US$ |
|---|---|
| Base do 261113 (Fargate, RDS, ALB, NAT, endpoints, KMS, Secrets, CloudWatch, ECR, detecção, observabilidade) | 312 a 321 |
| WAF | ~10 |
| DNS Firewall (consultas da VPC) | ~2 |
| GuardDuty Runtime (≈ 4 vCPU de Fargate) | ~6 |
| Endpoint `guardduty-data` | ~8 |
| Route 53 (zona e consultas) | ~1 |
| Cognito (um usuário) | 0 |
| **Total** | **~339 a 348**, dentro do teto de US$ 400 |

**Restos de devnet nas validações:** `var.environment` (raiz, `modules/delivery`, `modules/services`) passa a aceitar só `mainnet`. O orçamento de US$ 350 que ainda consta em `team.md` (Deployment) e no `project.md` (correção do CloudWatch) é corrigido pelo ritual de aprendizados no portão deste estágio, com a decisão Q2.

O domínio `.app` custa cerca de US$ 20 por ano, à parte.

## Shared Infrastructure

| Shared Resource | Owner Unit | Consumer Units | Access Boundary |
|---|---|---|---|
| RDS e o pacote de CAs | infraestrutura do lançamento | U1 (API, worker, TxSigner, migrações, bootstrap) | cada processo com o próprio login; TLS `verify-full` |
| ALB, WAF e Cognito | infraestrutura do lançamento | U1 (o IP real vem das subredes do ALB) | `TRUSTED_PROXIES` só com as subredes públicas |
