# NFR Requirements U5 (u5-admin-filter) — Perguntas

O desenho da U5 (`functional-design/functional-spec.md` e `rules.md`) só acrescenta rotas do admin, leituras em módulos existentes e um comando de gravação da amostra da CoinGecko. Não muda o ciclo do worker, o REAL, o TxSigner nem uma leitura pesada do usuário (P&L, posições). A pilha continua a de `codekb/eureka-trader-ai/technology-stack.md` (Spring Boot 3.5, PostgreSQL 17, Next.js 15). Ficam abertas só três metas.

## Q1. [Desempenho] Quais metas de tempo valem para as rotas novas do admin, e a U5 precisa de cenário de carga?

A. Metas medidas no teste de integração com PostgreSQL real e um volume de beta (20 convidados, 200 bots, 2.000 ordens PAPER, 50 versões do filtro): histórico de versões e contagem de afetados com p95 até 300 ms; criação de versão com p95 até 500 ms; metas do beta com p95 até 1 s. Sem cenário novo no `load-test`: as rotas são só do administrador (uma pessoa), e a U5 não muda o ciclo, o REAL nem uma leitura pesada do usuário, então a implantação não exige `load-test` por causa dela.
B. As mesmas metas, mais um cenário novo `admin` no `load-test` com as rotas da U5 em paralelo com o cenário PAPER de 20 usuários.
X. Other (please specify)

[Answer]: A

## Q2. [Observabilidade] O que a U5 publica e alerta?

A. Nenhuma métrica nem alerta novo: a criação de versão e as recusas ficam na auditoria (BR3.1, BR3.2), e o alerta de 24 horas sem token e as contagens de exclusão já existem (U1 e U2). As rotas novas ganham as métricas HTTP que o Spring já publica para toda rota, e um log INFO por versão criada, com a versão, a versão base e o id do administrador, sem valores de filtro de outra pessoa nem endereço de carteira.
B. Um contador novo `discovery_default_filter_versions_total` e um alerta de severidade média a cada versão criada, para o fundador saber que o filtro mudou.
X. Other (please specify)

[Answer]: A

## Q3. [Segurança] Mudar o filtro padrão pede alguma proteção além do papel ADMIN?

A. Não: as rotas usam a mesma proteção das outras rotas do admin (sessão do app admin, `AdminAccess.requireAdministrator` na regra da rota e de novo no controlador, `Idempotency-Key`), com a confirmação ao afrouxar (BR2.3) e os mínimos fixos no servidor (BR1.3) como travas. O papel ADMIN é só do fundador nesta fase.
B. Pedir uma nova assinatura da carteira do administrador a cada versão nova, como uma confirmação reforçada.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
