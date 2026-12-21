# Resultados de build e testes — intent `261216-web-canvas-fidelity`

Data: 2026-12-17. SHA final do código: `af02447c5cd73a39d47b5049a1c70130dae4c269`. A árvore de `apps/` estava limpa durante as execuções locais; nenhum arquivo de código foi mudado nesta etapa.

## Build

| Verificação | Resultado | Evidência |
|---|---|---|
| `ci` no SHA final | sucesso, 7 de 7 jobs | run 50193142200 (`backend`, `frontend`, `admin`, `contract`, `txsigner`, `smoke`, `e2e`) |
| `security` no SHA final | sucesso | run 50193142239 |
| Build do Next e `check:bundle` | sucesso; "2189 files of the guest build, no administrative route" | job `frontend` |
| `tsc --noEmit` local (`apps/web` e `apps/admin`) | sucesso, sem erro | execução local nesta etapa |

## Testes na CI (run 50193142200)

| Job | Testes | Falhas | Cobertura de linhas |
|---|---|---|---|
| `frontend` (Jest `apps/web`) | 164 suítes, 2101 testes | 0 | 94,88% (7223/7612); comandos 94,14%, ramos 88,79%, funções 91,38% |
| `frontend` (`node:test` de `scripts/load`) | 164 | 0 | — |
| `admin` (Jest `apps/admin`) | 52 suítes, 844 testes | 0 | 92,99% (2256/2426) |
| `backend` (`mvnw verify` da API) | 3037 unitários + 2127 de integração | 0 | 92,78% (35064/37792), JaCoCo mesclado, do artefato `backend-coverage`; "All coverage checks have been met" |
| `txsigner` (`mvnw verify`) | 244 + 17 | 0 | piso atendido ("All coverage checks have been met"); o percentual não aparece no log |
| `contract` | 37 (`GuestOpenApiContractTest` 29, `AdminOpenApiContractTest` 8) e `check:api` | 0 | — |
| `smoke` (`bash scripts/verify.sh`) | 112 casos Playwright | 0 | 112 passed (24,7 min) |
| `e2e` (`bash scripts/verify.sh`, segunda vez) | 112 casos Playwright | 0 | 112 passed (24,7 min) |

Skipped: 0 em todos os jobs onde o número aparece.

## Testes locais desta etapa (comandos deduplicados)

Os comandos das instruções por Unit foram traduzidos para a forma que funciona nesta máquina (`npx --no-install` de dentro do app; ver "Problemas conhecidos" em `build-instructions.md`). Comandos iguais entre Units rodaram uma vez; os da U1 e o filtro do `captures` foram juntados numa só execução.

| Origem | Comando (de dentro do app) | Resultado |
|---|---|---|
| U1 (app e filtro do `captures`) | `jest src/app/theme.test.ts src/app/styles-guard.test.ts src/app/font-guard.test.ts src/app/layout.test.tsx src/components/ui/canvas src/components/shell src/components/ui/nav-item.test.tsx src/components/ui/page-heading.test.tsx src/features/auth/LoginScreen.test.tsx src/lib/i18n e2e-captures` | 29 suítes, 462 testes, todos verdes |
| U2 | `jest src/components/ui/canvas src/components/shell src/features/dashboard src/features/scanner src/lib/api` | 55 suítes, 520 testes, todos verdes |
| U3 | `jest src/components/ui src/features/bots src/features/pnl src/features/account src/features/data-requests src/features/auth src/features/reacceptance src/features/legal src/app src/lib/api` | 92 suítes, 1149 testes, todos verdes |
| U4 (inclui os subconjuntos `real-look` e `DepositWithdrawScreen`) | `jest src/features/real` | 21 suítes, 346 testes, todos verdes |
| U1 a U4 (admin, deduplicado) | `jest src/lib/theme src/app/font-guard.test.ts src/app/theme.test.ts` (em `apps/admin`) | 6 suítes, 236 testes, todos verdes |
| U2, U3 (carga) | `node --test 'scripts/load/*.test.mjs'` (raiz) | 164 testes, 164 verdes |
| Cobertura das telas e do kit refeitos (U1 a U3) | `jest <pastas da U1 a U3> --coverage --collectCoverageFrom=<as mesmas pastas>` | 94 suítes, 1083 testes verdes; linhas: kit do canvas 98,76%, `canvas-dialog` 92,3%, moldura 100%, painel 91,85%, scanner 97,92%, bots 94,36%, P&L 95,57%, conta 100%, pedidos 99,28%, convite 98,36%, novo aceite 99,18%, documentos legais 99,32%, `not-found` 100% |
| Listagem de ponta a ponta | `playwright test --list --project=chromium <31 pastas do verify.sh>` (em `apps/web`) | 112 casos em 33 arquivos |

Comandos que falharam por forma, não por teste (registrados como problemas conhecidos):
- `npx --no-install --prefix apps/web jest --config apps/web/jest.config.ts apps/web/src/features/real/real-look.test.tsx` (raiz): o `next/jest` não acha o `package.json`.
- `node --test scripts/load`: "Cannot find module …\scripts\load" no Node 24.22.1 local.
- `pnpm --dir apps/web exec jest …`: o `pnpm` não está no `PATH` desta máquina.

Não rodaram localmente (máquina sem memória; a prova é a CI): `mvnw verify` e os `-Dtest=…` do backend das instruções da U2 e da U3, e o `scripts/verify.sh`. Os ITs das fronteiras do intent aparecem no log do job `backend`, todos com 0 falhas: `BotListLastOrderIT` (5), `LastPaperExecutionByBotIT` (4), `LastConfirmedRealOrderByBotIT` (4), `PaperEquityQueryIT` (8), `PaperEquityControllerIT` (7), `PaperEquityCalculatorTest` (9), `PeriodTotalsTest` (10), `PaperPeriodComparisonIT` (6), `PaperExecutionCountIT` (4), `PnlWindowsTest` (7), `PnlWindowsPreviousWindowTest` (8), `PnlRoutesU3IT` (11), `AccountRouteIT` (10), `Migration0037IT` (3), `GuestOpenApiContractTest` (29), `RouteRegistryTest` (9), `U7ContractsTest` (6), `NeverSumModesArchitectureTest` (6), `BotsArchitectureTest` (18), `U5AdminFilterArchitectureTest` (6), `LedgerArchitectureTest` (8), `PnlViewsArchitectureTest` (8).

## Falhas

Nenhum teste falhou, nem na CI nem localmente. Nenhum teste foi pulado.

## Contagem de casos de ponta a ponta

| Momento | SHA | Casos | Arquivos |
|---|---|---|---|
| Referência da B1 (partida da U1) | `6d0ecfc` | 112 | 33 |
| Fim da U1 | `d69a7e0` | 116 (+4 em `canvas-fidelity-slice`) | 33 |
| Fim da U2 | `1f4c274` | 116 (nenhum caso apagado) | 33 |
| Fim da U3 | `773d177` | 112 (−4 em `zz-paper-real-unico`) | 33 |
| Fim da U4 e final | `af02447` | 112 (sem mudança) | 33 |

Final: 112 casos contra a referência de 112 da B1. Os 4 casos novos da U1 continuam; os 4 apagados na U3 são decisão do fundador (Q12, D3-10), todos em `zz-paper-real-unico`:

| Caso apagado | Função que saiu | Teste que continua cobrindo o risco |
|---|---|---|
| U3 4. a tela do bot PAPER mostra o aviso do simulado | bloco de P&L do bot com aviso (Q4) | novo "U3 3" (P&L de cada bot só na unidade do modo); aviso PAPER em `/pnl` |
| U3 7. a comparação coloca dois bots da mesma estratégia lado a lado | comparação de dois bots (Q7) | caso C4 e `NeverSumModesArchitectureTest` |
| U3 9. em 360 px com dados montados: 12 rateios, "Sem bot" e duas páginas | bloco REAL do P&L e linhas do bot REAL (Q4, Q5) | "U3 8", `zz-u2-screen-width`, caso C4 e os ITs da API |
| U3 10. "Desde o início" mostra a nota no lugar da tabela por token | "Ver por token" (Q6) | Jest de `PnlScreen` e os ITs do relatório |

Na U2 nenhum caso de ponta a ponta foi apagado; os casos apagados por decisão do fundador (Q6) foram só do Jest e estão listados no resumo da U2. Na U3, 55 casos Jest em seis arquivos removidos e outros casos pontuais (Q12) estão listados no resumo da U3. A U4 não apagou caso.

## Matriz de verificação

A matriz final está em `build-and-test-summary.md` (`## Target Verification Matrix`): 91 metas, 72 `Met`, 0 `Not Met`, 16 `Unverified`, 3 `N/A`.

## Run do `load-test` `u5` (2026-12-18)

- Run 50212501866 no `af02447`, disparado com a autorização do fundador; relatório `docs/perf/u5-bots-decision-2026-12-18.md` no artefato `load-test-report`.
- 20 pessoas, 60 bots, 1800 s. p95 das rotas: `/api/v1/bots` 17 ms, `/api/v1/pnl/paper/equity` 8 ms, `/api/v1/pnl/by-mode` 28 ms, `/api/v1/pnl` 17 ms, `/api/v1/ledger` 22 ms (limite 1000 ms). Memória máxima: API 415 MB, postgres 353 MB, worker 319 MB (limite 900 MB). GC: 475 pausas, 1,338 s, maior 0,011 s; heap máximo 121 MB.
- Resultado do run: **reprovado**, só por "discovery cycles below 500, own-filter cycles below 500": o portão NFR4.1 do intent `261201-bot-delete-discovery` pede 500 ciclos por grupo, e saíram 120 e 144. O resumo da U1 daquele intent já registrava que o portão só passa com cerca de 7.800 s de run; o `u5` não rodava desde 2026-12-01, antes de esse portão entrar.
- Decisão do fundador (2026-12-18, "Aceitar e registrar"): U2-NFR8.1, NFR8.2 e U3-NFR8.15, NFR8.16 ficam `Met`; U2-NFR8.3 e U3-NFR8.17 (run verde antes de publicar) ficam `N/A` aqui, como pendência da publicação, e a falha conhecida do portão da descoberta vai para a lista de pendências do fundador.

## Correções da validação manual do fundador (2026-12-20)

Depois da primeira passada desta etapa, o fundador validou o app à mão no ambiente local e pediu correções no painel, nos gráficos, no scanner, nos bots, no assistente, na moldura, no rodapé e no menu. Elas estão nos resumos da U1, da U2 e da U3 (seção "Correções da validação manual"). Commits: `971e6d3` (correções) e `7729996` (o spec `u9-dashboard` passou a conferir a faixa de avisos vazia).

| Verificação | Resultado | Evidência |
|---|---|---|
| `ci` no `971e6d3` | `smoke` vermelho: o `u9-dashboard` esperava a faixa de avisos visível | run 50691125073; corrigido no commit seguinte, `7729996` |
| `ci` no `7729996`, tentativa 1 | `backend` vermelho só no `KillSwitchRaceIT` ("audit outbox still has events after 1000 batches", 207 s); os demais 2126 testes de integração passaram | run 50694335267, tentativa 1 |
| `ci` no `7729996`, tentativa 2 (só o job que falhou) | sucesso, 7 de 7 jobs | run 50694335267, tentativa 2 |
| `security` no `7729996` | sucesso | run 50694335223 |

Testes no run 50694335267: Jest `apps/web` 2110 (cobertura de linhas 94,9%, 7231/7619), `node:test` 164, Jest `apps/admin` 844, API 3037 unitários + 2127 de integração, `smoke` 112 casos Playwright (22,4 min), `e2e` 112 (21,7 min). Nenhuma falha e nenhum teste pulado. A contagem de ponta a ponta continua em 112 casos, igual à referência da B1; nenhum caso foi apagado.

**Defeito: teste instável `KillSwitchRaceIT`.** Falhou na tentativa 1 sem nenhuma mudança no backend desde o `af02447`, e passou ao repetir só o job. Pela regra do time, teste instável é defeito e não pode ser ignorado: fica na lista de pendências do fundador para uma correção própria (a espera pelo esvaziamento da fila de auditoria parece sensível ao tempo da máquina da CI). Não é efeito deste intent, que não muda o backend.

## Diagnóstico da falha (escada de falhas)

O predicado de falha da etapa vale: nenhum comando falhou, mas 16 metas aplicáveis estão `Unverified`, todas à espera do run completo do `captures`.

- **Degrau 1 (correção dentro da etapa):** não se aplica. As metas dependem de dois workflows manuais que só o responsável dispara, porque os minutos do Actions são dele: o run completo do `captures` (app e `apps/admin`, dois temas, 1280 e 360 px, três motores) e o run do cenário `u5` do `load-test`. Esta etapa não muda workflow nem dispara esses runs.
- **Degrau 2 (classificação):** a causa não está no código gerado nem numa escolha da geração de código. Reabrir a geração de código não produz a evidência que falta. Não há correção de código a estimar.
- **Degraus 3 e 4:** sem correção de código, não há volta automática. A decisão é do fundador.

Opções, com o impacto estimado:

| Opção | O que acontece | Impacto estimado |
|---|---|---|
| A. Rodar agora o `captures` completo e o `load-test` `u5` | O fundador dispara os dois no SHA `af02447`; a etapa roda de novo com as capturas, a tabela por tela (FR10.4) e o relatório de carga | `captures`: 1,5 a 2 h de Actions (limite de 180 min), mais a revisão lado a lado; `load-test`: um run manual (minutos do Actions do responsável); nenhum código muda, salvo desvios que a comparação encontre |
| B. Aceitar as metas como pendências antes da publicação | O fundador aceita, de forma registrada, que o `captures` completo e os runs `u5` e `charts` fiquem para antes da publicação, como o `team.md` já exige para publicar | sem custo agora; o risco é achar um desvio visual ou de carga depois do fim do intent, com nova Unit de correção |

Desistir de alguma meta é decisão do fundador, nunca da etapa.

**Decisão do fundador (2026-12-20, "Accept failure"):** a falha foi aceita. As 22 metas `Unverified` continuam `Unverified` e ficam como pendência antes da publicação: o run completo do `captures` no SHA a publicar, com a tabela por tela e a comparação aprovada pelo fundador. Nenhuma meta foi relaxada.
