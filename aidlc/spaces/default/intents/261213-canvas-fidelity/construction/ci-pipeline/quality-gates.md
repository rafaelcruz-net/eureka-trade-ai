# Portões de qualidade — intent `261213-canvas-fidelity`

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- `construction/build-and-test/`:
  - `build-and-test-summary.md`, a matriz de metas, com as 22 `Unverified` aceitas pelo fundador como pendências dele ("Accept failure");
  - `test-results.md`, `build-instructions.md`, `security-test-instructions.md` e `cross-unit-traceability.md`.
- Os `code-summary.md` das cinco Units e o `u2-scanner-painel/infrastructure-design/cicd-pipeline.md`.
- `.github/workflows/`: `ci.yml`, `security.yml`, `load-test.yml` e `captures.yml`. Também `ci-config.md` desta pasta.
- `team.md`: "Piso de cobertura", "Portão de carga da busca de token", "Capturas nos dois temas", "Troca de visual que segue um canvas aprovado", "Segurança na CI" e Deployment, "Fidelidade ao canvas e publicação". `project.md`: Walking Skeleton, regras de 2026-12-12 e de 2026-12-14, e Mandated, sobre o commit com a CI verde e o portão de implantação.

## Portões antes de o commit valer (ponto de controle ou implantação)

Os commits entram direto em `main`, e o `ci` roda depois do push. Um vermelho se corrige no commit seguinte. Só um commit com o `ci` verde vale (`project.md`, Mandated).

| Portão | O que reprova | Workflow / job | Situação no `181d1de` (`ci` 49656009821, `security` 49656010002) |
|---|---|---|---|
| Composições | `docker compose config` inválido | `ci` / `backend` | verde |
| Formatação e lint | Spotless no backend e no TxSigner; ESLint (inclusive `react/forbid-dom-props`, `react/forbid-component-props` e `react/no-danger`) e Prettier nos dois apps | `ci` / `backend`, `txsigner`, `frontend`, `admin` | verde |
| Tipos | `tsc --noEmit` (modo `strict`) nos dois apps | `ci` / `frontend`, `admin` | verde |
| Unitários e integração | qualquer falha; teste instável é defeito | `ci` / `backend`, `frontend`, `admin`, `txsigner` | API 3 006 + 2 075; web 1 960; admin 835; TxSigner 261; 0 falhas |
| Cobertura de linhas ≥ 80% | qualquer parte abaixo do piso. O piso não é reduzido e não entra exclusão nova (`team.md`) | JaCoCo (`check-line-coverage`, API e TxSigner); Jest (`coverageThreshold.global.lines = 80`, web e admin) | web 95,09%; admin 92,98%; API e TxSigner com "All coverage checks have been met" |
| Arquitetura e listas fechadas | ArchUnit, enforcer (SDK Solana fora do escopo de teste), listas de rotas (`RouteRegistryTest`, `U7ContractsTest`), contagens de changesets, `WorkflowsTest` | `ci` / `backend` | verde |
| Guardas que leem o código | `real-lint`, `lint-rules`, `prohibited-terms` (os dois apps), `font-guard`, `styles-guard`, `h1-guard`, `theme-script-guard`, paridade entre os apps | `ci` / `frontend`, `admin` | verde |
| Contrato | OpenAPI gerado diferente de `openapi-guest.yaml` ou `openapi-admin.yaml`; `schema.d.ts` diferente (`check:api` nos dois apps) | `ci` / `contract`, `admin` | verde (`search` e `selectionKind` no contrato) |
| Ponta a ponta, 111 casos | qualquer falha no `bash scripts/verify.sh`. A contagem por `playwright test --list` não pode cair abaixo de 111, nem um caso da base `0367a99` ser apagado | `ci` / `smoke` (todo PR e push) e `e2e` (push para `main`, depois dos seis jobs) | 111 de 111 nos dois jobs |
| Regras de alerta | `promtool check rules` nos 7 arquivos de `infra/observability/` | `ci` / `backend` | verde; o intent não mudou regra |
| Segredos | qualquer achado do Gitleaks | `.githooks/pre-commit` e `security` / `secrets` | verde |
| SAST | achado CodeQL de nível `error` (Crítico/Alto) bloqueia; `warning` (Médio) só avisa | `security` / `sast` | verde |
| Dependências | CVSS ≥ 7 no Dependency-Check; Alto ou Crítico no `pnpm audit`; exceção vencida em `security/exceptions.yml` | `security` / `dependencies` | verde; nenhum pacote nem exceção nova |

**Comandos do Build and Test x portões da CI.** Os comandos do `build-instructions.md` são os passos dos jobs do `ci`:
- `mvnw verify` da API e do TxSigner;
- `lint`, `format:check`, `typecheck`, `jest --coverage` e `check:api`;
- os testes de contrato;
- `bash scripts/verify.sh`.

Dois comandos do Build and Test **ainda não estão em nenhum job**:
- `node --test 'scripts/load/*.test.mjs'`, que deu 149 de 149 em local;
- `pnpm --dir apps/web build && pnpm --dir apps/web check:bundle`, verde só na U4, em local.

O texto pronto dos dois está em `ci-config.md`, itens (b) e (c). Enquanto o fundador não os cola, a prova deles é a saída local registrada. Os alvos ficam `Unverified`: LOAD-NODETEST-CI e GUARD-BUNDLE.

| Portão proposto | O que reprova | Job | Situação |
|---|---|---|---|
| Testes `node:test` dos cenários de carga | qualquer falha nos 149 casos puros de `scripts/load/` (sem servidor, sem rede) | `ci` / `frontend`, depois do texto (b) | não roda; decisão na Q1 |
| Bundle de convidado sem código administrativo | um arquivo do build do web com `/api/v1/admin` ou `openapi-admin`; build ausente ou vazio | `ci` / `frontend`, depois do texto (c) | não roda; decisão na Q2, sem resposta por ser de segurança |

## Portão do ponto de controle

| Portão | Critério | Fonte |
|---|---|---|
| Prova | só o run verde do `ci` do commit (jobs `smoke` e `e2e`), com a árvore limpa fora dos registros do AI-DLC e o commit no remoto. O `bash scripts/verify-checkpoint.sh` confere tudo isso sem rodar o `verify.sh` local | `project.md`, Walking Skeleton (2026-12-12) |
| 429 do Maven Central | não reprova o código: repete-se só o job que falhou (`gh run rerun <id> --failed`) e registra-se o defeito | `project.md`, Corrections |

As cinco Units passaram por esse portão: `ci` 49331050464 (U1), 49416331491 (U2, `08753ae`), 49551928548 (U3, `a496d1b`), 49608280525 (U4, `c5ec61a`) e 49656009821 (U5, `181d1de`).

## Portões antes da publicação na AWS

O intent não implanta nada (`team.md`, "Fidelidade ao canvas e publicação"). A publicação espera o fim do intent e só sai com todos os portões abaixo, no mesmo SHA.

| Portão | Critério | Situação |
|---|---|---|
| CI | `ci` e `security` verdes no SHA | cumprido no `181d1de` |
| Carga da busca de token, cenário `charts` | um run verde do `load-test` com `scenario=charts` no mesmo SHA. Reprova: p95 acima de 1 s na lista sem busca, com busca, com `CH`, com `PR` ou no cartão do painel (`limit=4`); qualquer resposta diferente de 200; `api` ou `worker` com 900 MB ou mais; **medida inválida** (a sonda acha menos de 5 100 tokens, menos de 100 para `CH` ou menos de 5 000 para `PR`, ou nenhuma passada do preço que gravou mais de uma hora termina na janela). O GC e o heap entram no relatório sem portão (`project.md`) | não executado. Pré-requisito: o texto (a) no `load-test.yml`, porque hoje o workflow não oferece `charts` |
| Capturas nos dois temas | um run do `captures` com os dois apps nos dois temas, em 1280 px e 360 px, no Chromium, no Firefox e no WebKit, em até 180 min. Reprova: tela que não fica pronta, página que rola para o lado em 360 px, botão focado sem contorno. O tempo medido vai ao resumo; se passar de 180 min, a forma de dividir o run volta ao fundador com o tempo medido | não executado. O `timeout-minutes: 180` já está aplicado. O run é único, no fim do intent (`project.md`, 2026-12-14) |
| Revisão visual | comparação lado a lado das pranchetas das cinco partes, aprovada pelo fundador. A lista de diferenças tem de ser igual à dos desvios aprovados (nº 22 a nº 43) | depende das capturas |
| `zz-admin-default-filter` | o spec mudado na U5 roda verde antes da publicação | não executado, por decisão do fundador (fora do `verify.sh` e de todo job) |
| Aprovação | o fundador aprova o Environment `mainnet` como revisor obrigatório | na implantação, pelo `deploy.yml` futuro |

## Metas que seguem com o fundador

São as 22 metas `Unverified` do Build and Test, aceitas pelo fundador como pendências dele. Nenhuma meta foi relaxada nem marcada `Met` por esta etapa.

- **Capturas e revisão visual (12):**
  - CAPTURES-RUN, VISUAL-REVIEW e U1-NFR4.2;
  - U2 a U5, NFR4.3;
  - U1 a U5, NFR11.1.
- **Carga (8):**
  - LOAD-GATE, U2-NFR5.3 e U2-NFR5.4;
  - U2-NFR7.1, U3-NFR7.3, U4-NFR7.3 e U5-NFR7.3;
  - LOAD-NODETEST-CI.
- **GUARD-BUNDLE (1).**
- **E2E-ZZADMIN (1).**

## Assumptions & Open Questions

- [assumption] A medida de 111 casos é a referência deste intent: 110 da base mais 1 da fatia. A correção do número no `team.md`, de 110 para 111, e a do "125" para 105 no `261210-restyle-v2` já foram levadas ao fundador no Build and Test. Esta etapa não as repete como pergunta.
