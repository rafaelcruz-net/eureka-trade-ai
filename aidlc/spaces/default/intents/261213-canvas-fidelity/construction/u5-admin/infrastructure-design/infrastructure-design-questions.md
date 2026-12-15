# Desenho de infraestrutura — U5 `u5-admin` — Perguntas

Base: `construction/u5-admin/nfr-requirements/`, `nfr-design/` (com a revisão 1, R-01 a R-06) e `functional-design/` (Q1, Q2 e Q4 a Q7 com a recomendada; Q3 B, Q8 C, Q9 B, Q10 A, Q11 A e Q12 A decididas pelo fundador em 2026-12-15; desvios nº 41 e nº 42), `team.md` (Way of Working, Testing Posture e Deployment) e `project.md` (Walking Skeleton e Testing Posture), mais os arquivos de hoje (commit `e0d6245`) `.github/workflows/ci.yml`, `.github/workflows/captures.yml`, `.github/workflows/load-test.yml`, `scripts/verify.sh`, `docker-compose.yml`, `infra/docker-compose.real.yml`, `apps/admin/src/middleware.ts`, `apps/web/e2e-captures/captures.spec.ts`, `apps/web/e2e/zz-admin-default-filter/admin-default-filter.spec.ts` e `aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/build-and-test/build-and-test-summary.md` [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Assumptions & Open Questions

None.

## Decisões já registradas (sem pergunta)

A U5 não cria recurso AWS, tabela, migração, índice, métrica nem alarme, não muda imagem, composição, flag, CSP nem workflow, e não implanta nada (`team.md`, Deployment: "Fidelidade ao canvas e publicação") [scope]. Ela não muda servidor, worker, TxSigner nem contrato (BR12.8; NFR7.1).

| Assunto | Decisão já registrada | Onde |
|---|---|---|
| Portão de carga | não aciona: mudança só de visual e texto num app web, mesmo nas telas do REAL do admin | `team.md` (Testing Posture, "Desempenho"; Q6 do intent `261210-restyle-v2`); NFR7.2 |
| Portão da publicação | o mesmo da U2: `ci` e `security` verdes no SHA final, aprovação do fundador e run verde do cenário `charts` com a busca no mesmo SHA | `team.md` (Deployment); NFR7.3 |
| Flags do REAL | todas sem mudança; desligadas por padrão nos `application.yml`; só a camada de teste `infra/docker-compose.real.yml` as liga | `team.md` (Deployment, Flags) |
| CSP do admin | a de hoje, inteira, com o `'unsafe-inline'` do `style-src` (limitação aceita R-07) | NFR12.1 |
| Linha nova no `verify.sh` | nenhuma: os cinco specs do admin já estão nas 30 pastas das linhas 161 e 162; só o caso 5 do `real-ui` muda | NFR3.1, NFR1.1 |
| Métricas, logs e alertas | nenhum novo; a Unit só muda o navegador | NFR13.2, NFR13.3 |
| Capturas | `captures.spec.ts` sem mudança; nenhuma espera usa um `data-testid` que sai; um run só, no fim do intent, depois da U5 | `project.md` (Walking Skeleton, 2026-12-14); NFR4.3 |
| Mudanças fora do `apps/admin` | os seis arquivos do `apps/web` autorizados (BR12.8 e o par `text-secondary` sobre `muted` autorizado pelo fundador) | NFR7.1; revisão 1 do desenho de NFR, R-06 |

## Perguntas

### Q1. Quando e como o fundador roda o `zz-admin-default-filter` mudado pela U5?

O spec muda pela Q8 (C) do desenho funcional, mas está fora do `verify.sh` (linhas 161 e 162 conferidas no `e0d6245`), então nenhum job da CI o executa. O `build-and-test-summary.md` do intent `261201-bot-delete-discovery` (linhas 20 e 85) registra que ele nunca foi executado. A máquina local não aguenta o `verify.sh` (`project.md`, Walking Skeleton), e o spec precisa do ambiente inteiro (API, banco, `admin`, carteira de administrador do smoke). Hoje a mudança é provada pelo `DefaultFilterPage.test.tsx` no job `admin` e pelo `tsc`, ESLint e Prettier do spec no job `frontend`; nada prova que o spec passa. Como ele confere a auditoria `DEFAULT_FILTER_VERSION_CREATED` e a regra "a mudança do filtro padrão é auditada e só o papel ADMIN consegue fazê-la" (`team.md`), a resposta fica com o fundador.

A. O fundador roda o spec à mão antes de aprovar o ponto de controle da U5, no ambiente que escolher; a saída vai ao resumo da Unit, e o ponto de controle só fecha com ele verde.
B. A prova da U5 é o Jest e a compilação do spec na CI; o fundador roda o spec à mão uma vez no fim do intent, na mesma ocasião do run do `captures` (o `captures` roda uma cópia do `verify.sh` mais a suíte `e2e-captures` e não executa o `zz-admin-default-filter`); até lá, o resumo da Unit registra o spec como "não executado".
C. O fundador acrescenta `e2e/zz-admin-default-filter` à linha 162 do `verify.sh` (a linha é dele), e o spec passa a rodar nos jobs `smoke` e `e2e`. Atenção: pela ordem alfabética do Playwright (`project.md`, Testing Posture), ele rodaria antes de `zz-bot-deletion` e `zz-discovery-paper`, e o filtro padrão que ele grava pode mudar o que a descoberta automática desses specs escolhe; a referência de casos do `verify.sh` também sobe e precisa ser medida de novo.
D. Manter como hoje: o spec fica sem execução e entra no resumo da Unit como "Unverified".
X. Other (please specify)

[Answer]: X. Other (please specify): decisão do fundador em 2026-12-15. O spec `zz-admin-default-filter` fica "não executado, registrado": na U5, a prova é o Jest do `DefaultFilterPage.test.tsx` no job `admin` e a compilação, o lint e o Prettier do spec no job `frontend`; o resumo da Unit registra o spec como não executado, e rodá-lo de verdade é pendência do fundador antes da publicação.
