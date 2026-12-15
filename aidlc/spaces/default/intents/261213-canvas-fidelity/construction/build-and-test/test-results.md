# Resultados dos testes — Fidelidade ao canvas

O commit testado é o `181d1de`, da U5, o último commit de código do intent. A árvore de trabalho só difere dele nos registros do AI-DLC.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- Os arquivos `unit-test-instructions.md` e `code-summary.md` das cinco Units.
- `build-instructions.md`, `integration-test-instructions.md`, `performance-test-instructions.md` e `security-test-instructions.md` desta pasta.
- Os runs conferidos com `gh run view <id> --json conclusion,jobs` e `gh run list`, só leitura. O log do `ci` 49656009821 foi lido com `gh run view --log`.
- `project.md`, Walking Skeleton (2026-12-12): a prova é só o run verde do `ci`, e o `verify.sh` nunca roda na máquina local.

## Como os comandos foram executados

Os comandos de `unit-test-instructions.md` das cinco Units são recortes das suítes de cada app e de cada serviço. Sem duplicar, eles se resumem a estas suítes:
- o Jest do `apps/web` e o do `apps/admin`;
- o `mvnw verify` da API e o do TxSigner;
- o `check:api` dos dois apps;
- o `node --test` de `scripts/load/`;
- o `verify.sh`.

Pela regra do projeto, a execução que vale é a da CI no SHA final, em que cada suíte rodou uma vez. Os specs de ponta a ponta rodaram duas vezes, no `smoke` e no `e2e`. Nesta máquina não rodaram o `verify.sh`, os specs de ponta a ponta nem as suítes inteiras. O único comando rodado neste estágio foi o `node --test 'scripts/load/*.test.mjs'`, que é puro, sem servidor e sem rede.

## Build e verificação estática

| Passo | Onde | Resultado |
|---|---|---|
| `install --frozen-lockfile`, `lint`, `format:check`, `typecheck` (web) | job `frontend`, `ci` 49656009821 | ok |
| `install --frozen-lockfile`, `lint`, `format:check`, `typecheck`, `check:api` (admin) | job `admin`, `ci` 49656009821 | ok: "schema.d.ts matches openapi-admin.yaml" |
| `check:api` (web) e testes de contrato | job `contract`, `ci` 49656009821 | ok: 34 testes, 0 falhas; "schema.d.ts matches openapi-guest.yaml" |
| `mvnw verify` da API (Spotless, enforcer, ArchUnit, JaCoCo) | job `backend`, `ci` 49656009821 | ok |
| `mvnw verify` do TxSigner | job `txsigner`, `ci` 49656009821 | ok |
| Build das imagens dos quatro serviços | jobs `smoke` e `e2e`, `ci` 49656009821 | ok |

## Testes de unidade e de integração

| Suíte | Total | Passaram | Falharam | Pulados | Cobertura de linhas |
|---|---|---|---|---|---|
| `apps/web` (Jest) | 151 suítes, 1 960 testes | 1 960 | 0 | 0 | 95,09% (7651/8046); instruções 94,52%, ramos 88,22%, funções 91,9% |
| `apps/admin` (Jest) | 52 suítes, 835 testes | 835 | 0 | 0 | 92,98% (2254/2424); instruções 92,17%, ramos 86,81% |
| API, unidade (Surefire) | 3 006 | 3 006 | 0 | 0 | JaCoCo mesclado: "All coverage checks have been met" |
| API, integração (Failsafe, Testcontainers) | 2 075 | 2 075 | 0 | 0 | idem |
| TxSigner, unidade + integração | 244 + 17 | 261 | 0 | 0 | "All coverage checks have been met" |
| `scripts/load` (`node:test`, local, neste estágio) | 149 | 149 | 0 | 0 | — |

Os números de cobertura vêm do "Coverage summary" do Jest e do `jacoco:check` no log do `ci` 49656009821. O piso de 80% passa em todas as partes. Nenhum `coverageThreshold` nem exclusão mudou.

## Testes de ponta a ponta e pontos de controle

| Unit | Commit | `ci` | Resultado |
|---|---|---|---|
| U1 | `9c55737` | 49331050464 | verde na primeira tentativa, nos sete jobs. A linha `e2e/canvas-fidelity-slice` entrou no `verify.sh` neste commit, e o `captures.yml` passou a `timeout-minutes: 180` |
| U2 | `08753ae` | 49416331491 | verde na tentativa 2: o `backend` foi repetido depois de um 429 do Maven Central |
| U3 | `a496d1b` | 49551928548 | verde na tentativa 3: o `txsigner` e o `smoke` foram repetidos depois de um 429. O `e2e` foi repetido depois de duas falhas por tempo de espera (30 s), em dois casos que passaram no `smoke` do mesmo commit (ver "Defeitos") |
| U4 | `c5ec61a` | 49608280525 | verde na primeira tentativa. O run do commit anterior, o `3d697b7` (49605641352), ficou vermelho no `format:check` do `frontend` (Prettier em `DepositWithdrawScreen`), e o `c5ec61a` corrigiu no commit seguinte |
| U5 | `181d1de` | 49656009821 | verde na primeira tentativa, nos sete jobs: "Running 111 tests" e "111 passed (21.8m)" no `smoke` e no `e2e` |

O `verify.sh` tem **111 casos** desde a U1: os 110 da base `0367a99` mais o caso da fatia. Nenhum caso foi apagado. As contagens por `playwright test --list` nos resumos das U1 a U5 dão 111 casos em 32 arquivos.

A causa da diferença entre 110 e 125 casos foi apurada na U1. Medido com `--list`, o `6dab7e7` tem 105 casos, e não 125. A correção do `team.md` está com o fundador.

**Não executado:** `apps/web/e2e/zz-admin-default-filter/admin-default-filter.spec.ts`. O spec foi mudado na U5 e compilado (`tsc`, ESLint e Prettier), mas fica fora do `verify.sh` e de todo job, por decisão do fundador (Q1 do desenho de infraestrutura da U5). O run dele é pendência do fundador antes da publicação.

## Segurança

| Evidência | Resultado |
|---|---|
| `security` 49656010002, `181d1de` | ok nos quatro jobs: `secrets`, `sast (java-kotlin)`, `sast (javascript-typescript)` e `dependencies` |
| `security` 49551928423, `a496d1b` (U3) | ok |
| `security` 49608280685, `c5ec61a` (U4) | falhou no `dependencies`: "wget: Failed to fetch … apache-maven-3.9.11-bin.zip" (download do Maven, falha de infraestrutura). Não foi repetido; o SHA final está verde |
| `security` 49416331302, `08753ae` (U2), e 49331050422, `9c55737` (U1) | falharam num job de CodeQL ou do Dependency-Check, com "Process completed with exit code 1". A causa não foi apurada neste estágio. Os mesmos jobs estão verdes no SHA final |
| `check:bundle` (`guest-bundle-test.mjs`) | verde só na U4, local: "926 files of the guest build, no administrative route". Não roda em nenhum job do `ci.yml`; o `team.md` diz que roda no `frontend` |

## Capturas e carga

- **`captures`:** não rodou neste intent. O último run é o 48359093598, no commit `04b582f`, de 2026-12-09, do intent anterior. O `timeout-minutes` já está em 180. Pela decisão do fundador de 2026-12-14, o run nos dois temas e a comparação lado a lado acontecem uma vez só, depois da U5, ou seja, agora.
- **`load-test`:** o `load-test.yml` ainda não tem a opção `charts`, e o último run é de 2026-12-01 (46555212466). O portão de carga da busca está sem prova.
- **`node:test` de `scripts/load`:** 149 de 149 verdes nesta máquina, em 0,34 s. Nenhum job do `ci.yml` roda esses testes. `scripts/load` não mudou desde o `08753ae`.

## Defeitos registrados neste estágio

Pela regra do `team.md`, teste instável é defeito e fica aberto para investigar:

1. **`e2e/u4-admin-width`**, "the menu opens the navigation in its side panel…": a espera por `status-guests` passou de 30 s no `e2e` do `ci` 49551928548 (U3). Passou no `smoke` do mesmo commit e na repetição.
2. **`e2e/zz-paper-real-unico`**, "U3 8. at 360 px no new screen scrolls sideways": o mesmo run e o mesmo sintoma.
3. **`apps/web/src/features/bots/BotCreate.test.tsx`**, "refuses a name of 61 characters…": falhou uma vez na suíte inteira local da U5 e passou sozinho, 10 de 10. Verde no `ci` 49656009821.
4. **`apps/web/src/components/charts/chart-geometry.test.ts`**, "computes the 100 sparklines of a page (2 400 points) in less than 16 ms (NFR1.10)": passou do limite uma vez, sob a instrumentação da cobertura, na U1. O código não mudou neste intent.
5. **Falhas de infraestrutura do Maven Central (429 ou download):**
   - repetidas: o `backend` da U2, o `txsigner` e o `smoke` da U3;
   - não repetidas: o `smoke` do `2eb035a` (49640365670), que é só um commit de documentação, e o `dependencies` do `security` do `c5ec61a`.

   A proteção do download do Maven continua nas pendências da CI do fundador.

## Desvios aprovados pelo fundador (nº 22 a nº 43)

Todos vão à comparação lado a lado do fim do intent.

| Nº | Unit | Desvio |
|---|---|---|
| 22 | U2 | painel: o cartão de bots com "Pausar" e a contagem (Q4) |
| 23 | U2 | "Seus bots" fica como a lista de hoje, sem a tabela com Modo e P&L por bot (decisão A, 2026-12-14) |
| 24 | U3 | lista de bots com os botões rápidos e os avisos de hoje |
| 25 | U3 | detalhe do bot com as partes de hoje |
| 26 | U3 | P&L com "Ver por token", intervalo, "Sem bot", rateadas e a comparação |
| 27 | U3 | sem a caixa "Comparar com o período anterior" |
| 28 | U3 | conta com provedor, sessão, texto aceito e situação dos termos |
| 29 | U3 | convite com o texto dos termos por extenso |
| 30 | U3 | novo aceite com a nota dos bots e a versão |
| 31 | U3 | cartão "Taxas" no P&L PAPER |
| 32 | U3 | detalhe REAL só com o cartão "P&L" |
| 33 | U3 | linha de taxas do REAL |
| 34 | U4 | linha da conferência do saldo |
| 35 | U4 | teto atual e a frase do caminho |
| 36 | U4 | posições com "Definir stop e alvo" |
| 37 | U4 | "Copiar" no passo "Pronto" |
| 38 | U4 | rótulo do valor livre, inclusive "Disponível para saque agora" |
| 39 | U4 | oito colunas das ordens |
| 40 | U4 | exportação do histórico abaixo das abas |
| 41 | U5 | controles de LGPD de hoje mantidos no detalhe do pedido (Q9, B) |
| 42 | U5 | liberação do REAL com "Vigente · data e hora" (Q12) |
| 43 | U5 | "Resposta", "Concluir" e "Recusar" ficam no cartão das ações, na ordem do Tab de hoje (opção A, 2026-12-15) |

Também vão à comparação, sem número: os títulos dos cartões por modo do painel (desvio 3 da U2), a linha do ciclo com a data e os rótulos "7 dias" e "30 dias" (decisões 4 e 5 da U3).

## Tratamento da falha

**Classificação (degrau 2).** O estágio não passa: 22 metas estão `Unverified`, e nenhuma está `Not Met`. Nenhuma causa está no código gerado nem numa escolha da geração de código:
- todos os comandos que rodaram passaram;
- o que falta são runs e mudanças de workflow que só o fundador dispara ou faz.

Por isso não há correção que uma volta à geração de código possa aplicar, e não houve volta. A decisão volta ao fundador com estas ações e o impacto estimado:

| Ação do fundador | Metas que fecha | Impacto estimado |
|---|---|---|
| Disparar o `captures` no `181d1de` (`gh workflow run captures --ref main`) e aprovar a comparação lado a lado das pranchetas das cinco partes, nos dois temas | CAPTURES-RUN, VISUAL-REVIEW, U1-NFR4.2, NFR4.3 das U2 a U5, NFR11.1 das U1 a U5 (12) | de 1,5 a 2 h de run (limite de 180 min), em minutos do Actions da cota do plano; a revisão visual é trabalho do fundador. Risco: se passar de 180 min, a divisão do run volta a ele |
| Pôr a opção `charts` no `load-test.yml` e o passo `node --test` no `ci.yml`, a partir do texto pronto da U2, e rodar o `charts` no SHA final | LOAD-GATE, LOAD-NODETEST-CI, U2-NFR5.3, U2-NFR5.4, U2-NFR7.1, NFR7.3 das U3 a U5 (8) | edição de dois workflows; run de 100 a 140 min (limite de 180), em minutos do Actions. Se o p95 passar de 1 s, a decisão de um índice com migração volta ao fundador (NFR5.2) |
| Rodar `pnpm --dir apps/web build && pnpm --dir apps/web check:bundle` no SHA final, ou pôr o passo no job `frontend` | GUARD-BUNDLE (1) | minutos de build; risco baixo, porque a U5 só mudou `page-heading.tsx` no web |
| Rodar o spec `zz-admin-default-filter` num ambiente com o admin e a API de pé | E2E-ZZADMIN (1) | um run manual; o spec muda a conta do smoke (prefixo `zz-`) |
| Aceitar a falha, como no intent `261210-restyle-v2`, e levar as 22 metas para a lista do fundador antes da publicação | nenhuma; ficam registradas sem prova | nenhum custo agora; a publicação continua barrada pelo portão de carga e pelo run do `captures` |

Nenhuma meta foi relaxada, e nenhum piso mudou.

## Matriz final

A matriz de metas, com o veredito de cada uma, está em `build-and-test-summary.md`, seção `## Target Verification Matrix`: 185 `Met`, 22 `Unverified`, 0 `Not Met` e 2 `N/A` (TC-CI, de `ci-pipeline`, e U2-NFR5.8, regra condicional).

## Assumptions & Open Questions

- [assumption] As falhas do `security` nos commits `9c55737` e `08753ae` não pedem ação neste intent, porque o `security` do SHA final está verde nos mesmos jobs. Se o fundador quiser a causa, ela está nos logs dos runs 49331050422 e 49416331302.

## Decisão do fundador sobre a falha (2026-12-15)

Build and Test falhou só por 22 metas `Unverified` (nenhum comando vermelho, nenhuma meta `Not Met`). Sem correção possível em código (variante sem correção do halt-and-ask), o fundador escolheu **Accept failure**: as 22 metas ficam registradas como pendências dele — o run do `captures` nos dois temas e a revisão visual; a opção `charts` no `load-test.yml` e o run no SHA final (portão da publicação); o passo `node --test` e o `check:bundle` no `ci.yml`; o run do `zz-admin-default-filter` — e a etapa segue para a aprovação.
