# Especificação de infraestrutura — U2 `u2-scanner-painel`

Base: `construction/u2-scanner-painel/nfr-requirements/` e `nfr-design/` (`performance-design.md`, `scalability-design.md`, `reliability-design.md`, `security-design.md`, `observability-design.md`, `logical-components.md`), `functional-design/functional-spec.md` (F1 a F5), `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md` (C1, C2, C6), `team.md` (Deployment: "Fidelidade ao canvas e publicação"; Testing Posture: "Portão de carga da busca de token") e os arquivos de hoje (`docker-compose.yml`, `infra/terraform/modules/services/alb.tf`, `scripts/load-test.sh`) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Resumo

A U2 não cria nem muda infraestrutura [scope]. A busca de token é um parâmetro opcional (`search`) na rota de hoje `GET /api/v1/scanner/tokens` (C1), resolvido dentro da consulta única de hoje (C2); o painel e o detalhe do token são telas do `apps/web`. Este intent `mvp` não implanta nada; a publicação na AWS espera o fim do intent e segue o fluxo do `team.md` (Deployment), com o portão de carga da busca (NFR7.1).

## Implantação

| Faceta | Escolha | Justificativa |
|---|---|---|
| Computação | as mesmas tarefas `api`, `worker`, `web` e `admin` (contêineres); nenhum processo, job agendado, fila nem executor novo | a busca estreita a CTE de candidatos da consulta de hoje; o painel faz uma leitura em voo único (NFR5.9, NFR6.3, NFR13.1) |
| Rede | sem mudança: mesmos hosts, mesmo balanceador, mesma rota; nenhuma porta, regra de segurança nem rota nova | `search` é só um parâmetro de query de uma rota que já existe (C1; `route-registry.yml` com `scope: GLOBAL` sem mudança, NFR8.7) |
| Armazenamento | nenhuma tabela, coluna, índice nem migração; nenhuma contagem de changesets dos `Migration00xxIT` muda | NFR5.2; se o p95 do `charts` passar de 1 s, índice ou cache só entram com decisão do fundador e números medidos (BR1.10) |
| Ambientes | local (Docker Compose do `verify.sh`) e CI; a mainnet não recebe a U2 neste intent | `team.md` (Deployment); escopo `mvp` sem fase de operação |
| IaC | nenhuma linha em `infra/terraform/` | nenhum recurso novo |
| Tamanho das tarefas | CPU e memória das tarefas sem mudança; o portão de memória de hoje do `charts` (`api` e `worker` abaixo de 900 MB) continua | NFR5.4; o universo do run (mais de 5 100 tokens) já passa 12 vezes o do beta (cerca de 400), então a medida fica acima do uso esperado (NFR5.8) |
| Imagens | os mesmos Dockerfiles; nenhuma dependência nova nos dois `package.json` nem no `pom.xml` | NFR13.2 |
| CSP | os middlewares dos dois apps não mudam | NFR12.1 |

## Serviços de infraestrutura

| Serviço | Papel | Configuração | Observações |
|---|---|---|---|
| PostgreSQL (RDS na mainnet; contêiner no local e na CI) | banco | sem mudança: mesmo pool Hikari (`application.yml` sem mudança), sem `statement_timeout` novo | a busca é `starts_with(lower(t.symbol), lower(:searchPrefix))` e `t.mint = :searchMint`, com parâmetros ligados pelo `JdbcClient`, dentro da CTE `cand`; pool cheio vira 503 pelo `ProblemDetailsHandler` de hoje (NFR5.7, NFR8.3, NFR8.15) |
| Balanceador (ALB) | balanceador | sem mudança: o mesmo alvo da `api`, o mesmo log de acesso no S3 com expiração de 90 dias (`alb.tf`) | o log de acesso grava a query do pedido, então um termo colado no campo chega ao log; risco aceito pelo fundador (Q3 da nfr-requirements), registrado no modelo de ameaças do `security-design.md`; mascarar a query no log é mudança de infraestrutura fora deste intent |
| Limitador do scanner (`ScannerRateLimitFilter`, na `api`) | proteção da rota | sem mudança: 60 leituras por pessoa em 60 s no grupo `scanner`, `429` com `Retry-After` | a leitura `limit=4` do cartão "Do scanner" cai no mesmo balde (NFR6.1); no `load-test` o limite sobe só pelo `SCANNER_RATE_LIMIT_PER_MINUTE` do `load-test.sh`, como hoje |
| Cache, fila, busca, CDN, DNS | nenhum | — | nada novo (NFR5.9) |

Não há recurso compartilhado novo entre Units: a rota e a consulta são do módulo `scanner` e do `marketdata` (dono U2, C1 e C2); a moldura e o kit da U1 são usados sem mudança de infraestrutura.

## Ambiente do cenário de carga

O portão de carga da busca roda no workflow manual `load-test`, num runner do GitHub, com a composição de teste (`docker-compose.yml` mais `infra/docker-compose.test.yml`) e os perfis `test,loadtest`. Nada muda no `scripts/load-test.sh`: o ramo `charts` já existe (20 pessoas, `DURATION_S` de 600 s, aquecimento de 60 s, `SCANNER_RATE_LIMIT_PER_MINUTE` de 10 000). A U2 só muda o código do cenário em `scripts/load/` (`charts.mjs`, `load-test.mjs` e o teste `load-test-charts.test.mjs`): a semente de 100 linhas de `market_observation` dos `CHRT`, a sonda do universo e as leituras com busca e do painel. A duração mínima nova de 270 s (`chartsDurationProblem`) fica abaixo dos 600 s padrão. O tempo do run não muda de forma relevante, e o limite de 150 minutos do texto pronto (o mesmo do intent `261211-canvas-charts`) continua valendo.

## Rollback

Não há implantação neste intent. No ambiente local e na CI, voltar a U2 é reverter o commit, sem migração nem dado a desfazer; o parâmetro `search` é opcional, então um app antigo continua funcionando contra uma API nova e vice-versa (C1, regras de dono: parâmetro opcional é mudança livre). Na publicação futura, o rollback segue o `rollback-runbook.md` de hoje (só as imagens voltam).

## Assumptions & Open Questions

None.
