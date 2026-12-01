# Perguntas do NFR Requirements — `u1-launch-hardening`

Conversa: português (Brasil). Fontes: `inception/requirements-analysis/requirements.md` (FR3.1, FR3.2, NFR1 a NFR8), `inception/units-generation/unit-of-work.md`, `inception/domain-design/decisions.md` (ADR-001 a ADR-003) e as revisões do Domain Design e do Units Generation; CodeKB `technology-stack.md`. Sem Functional Design (o plano `infra` não o tem): o contexto vem dos requisitos e do código.

## Q1. [Arquiteto] Desempenho

A. Nenhuma meta nova: resolver o IP por CIDR custa uma comparação de bits por faixa (duas faixas), e o TLS com o banco só pesa no aperto de mão de cada conexão nova do pool. Valem os SLOs do P&L (p95 de até 1 s) e as metas de login que já existem; o `load-test` do mesmo SHA confere que nada piorou (recomendado)
B. Medir o custo do TLS numa carga própria antes da implantação
X. Other (please specify)

[Answer]: A

## Q2. [Segurança] Confiança no `X-Forwarded-For` e no banco

A. Só as duas subredes públicas do balanceador entram em `TRUSTED_PROXIES`; um par direto ou um salto fora delas nunca é seguido; entrada inválida impede a partida. Em produção, `sslmode=verify-full` é obrigatório para a API, o worker, o TxSigner e as duas migrações, o pacote de CAs do RDS é conferido por SHA-256 no build da imagem, e nenhuma URL do banco aparece em log com senha (recomendado)
B. Aceitar também `sslmode=require` como alternativa em produção
X. Other (please specify)

[Answer]: A

## Q3. [Operações] Observabilidade e falha

A. Sem métrica nova. A recusa de partida escreve um erro em inglês que nomeia a configuração (`TRUSTED_PROXIES` ou a URL do banco), sem a URL completa nem a senha; o circuit breaker do ECS volta a revisão anterior quando a tarefa nova não sobe. Uma troca de CA da AWS pede imagem nova, antes da data de expiração anunciada (recomendado)
B. Uma métrica de recusa de partida no CloudWatch
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **Desempenho:** nenhuma meta nova; valem os SLOs que existem, e o `load-test` do mesmo SHA confere que nada piorou [Q1].
- **Segurança:** só as duas subredes do balanceador em `TRUSTED_PROXIES`, valendo no par direto e em cada salto; `verify-full` obrigatório em produção na API, no worker, no TxSigner e nas migrações; pacote de CAs conferido por SHA-256 no build; nenhuma senha de banco em log [Q2].
- **Operação:** sem métrica nova; a recusa de partida nomeia a configuração sem expor segredo, e o circuit breaker volta a revisão anterior; troca de CA da AWS pede imagem nova [Q3].

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
