# Pipeline de entrega — `u1-launch-hardening` e o lançamento

Conversa: português (Brasil). Estágio: Infrastructure Design. Decisão: Q6, opção A. Data: 2026-12-01.

## Sources

- `nfr-design/security-design.md`, `performance-design.md` e `reliability-design.md` desta Unit; `inception/requirements-analysis/requirements.md` (FR4); `team.md`, Deployment e Way of Working.
- Texto pronto do `deploy.yml` em `261113-trading-real-bot/operation/deployment-pipeline/cd-config.md`, seção 4.4; `apps/api/src/test/java/com/memetrade/infra/WorkflowsTest.java`.

## 1. Build e testes (sem mudança de estrutura)

O `ci` continua com `backend`, `frontend`, `admin`, `contract`, `smoke`, `txsigner` e `e2e`. A U1 acrescenta testes nesses jobs (resolução por CIDR, `DatabaseTls`, pós-processador, teste do texto `X-Forwarded-For`, igualdade do hash das três cópias do pacote de CAs). Os `docker build` das imagens da API, do TxSigner e do bootstrap conferem o SHA-256 do `global-bundle.pem`.

## 2. Portão de implantação (FR4.2)

| Condição | Quando |
|---|---|
| `ci` e `security` verdes no SHA | sempre |
| Aprovação do fundador no Environment `mainnet` | sempre |
| `load-test` (`pnl-by-mode`) verde do mesmo SHA | quando o commit toca o REAL, o TxSigner ou uma leitura pesada (a U1 toca o TxSigner: a primeira implantação exige) |

## 3. `deploy.yml` (texto pronto, aplicado pelo fundador)

Parte do texto da seção 4.4 do 261113, com estas mudanças:
- sai o input `environment` (`options: [devnet, mainnet]`): o alvo é sempre `mainnet`;
- sai a checagem de um run `deploy devnet <sha>` com smoke verde; entra a checagem do portão da seção 2 (runs `ci` e `security` verdes do SHA e, quando aplicável, um run `load-test` verde do SHA);
- o resumo e a lista de conferência trocam "rollback ensaiado na devnet" por "rollback ensaiado na janela da mainnet";
- `environment: name: mainnet` fixo no job `deploy`; `NETWORK` fixo em `MAINNET`;
- permissões: `contents: read` no topo, `actions: read` no `verify` e `id-token: write` só no job `deploy`.

O texto completo entra no `ci-config.md` do CI Pipeline deste intent.

**`WorkflowsTest`:** passa a aceitar `id-token: write` só no job `deploy` do `deploy.yml`; qualquer outro `write` continua recusado, e o topo de todo workflow continua `contents: read`. Essa mudança é de teste (não de workflow) e entra na Code Generation.

## 4. Estratégia de implantação

Rolling no ECS com circuit breaker e volta automática, TxSigner primeiro pelo passo do fundador com MFA, como no `team.md`.

Ordem da primeira implantação:
1. O fundador registra `eurekatrader.app` no Route 53 Domains da conta `mainnet` (a zona nasce delegada).
2. `apply` da raiz `org`, depois da raiz principal (lê a zona, valida o certificado do ACM, cria ALB, WAF, Cognito e o resto).
3. O fundador cria o próprio usuário no Cognito e ativa o MFA.
4. Bootstrap dos bancos, migrações e serviços.
5. Smoke contra os três hosts: `app.` e `api.` respondem 200 nas rotas públicas; `api.eurekatrader.app/api/v1/admin/...` responde 404; `admin.eurekatrader.app` sem sessão responde 302 para o Cognito; com a sessão do fundador, o admin abre.
6. Janela sem convidados (FR5.2), com `select usename, ssl from pg_stat_ssl join pg_stat_activity using (pid)`: `ssl = true` para os logins da API, do worker e do TxSigner (NFR2.6).

## 5. Rollback

Volta só a imagem; migrações não voltam (expand-contract). As variáveis novas (`DB_URL_PARAMS`, `MEMETRADE_DB_TLS_REQUIRED`, `TRUSTED_PROXIES`) mudam numa implantação própria, como manda o `team.md`. Com uma configuração de TLS errada, nenhuma tarefa nova fica saudável e o circuit breaker mantém a revisão anterior; na primeira implantação não há revisão anterior, e o smoke da janela falha sem nenhum usuário exposto.

## 6. Segredos no CI/CD

OIDC com o papel de implantação do 261113 (sem chave longa); a confiança do papel aceita só `repo:<repo>:environment:mainnet`. Nenhum segredo de produção em workflows disparados por branch ou fork. A chave do CoinGecko, o segredo do Cognito e as senhas ficam no Secrets Manager, postas à mão pelo fundador.
