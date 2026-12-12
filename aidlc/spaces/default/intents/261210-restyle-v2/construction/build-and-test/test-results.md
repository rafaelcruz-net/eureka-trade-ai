# Resultados dos testes — Reestilização v2

Base: os `unit-test-instructions.md` e `code-summary.md` das cinco Units, `build-instructions.md`, `integration-test-instructions.md`, `performance-test-instructions.md` e `security-test-instructions.md` desta pasta. Commit testado: `c4b3d80` (o código de aplicação é o mesmo do `903311f`; o `c4b3d80` só acrescenta registros do AI-DLC).

## Build e verificação estática

| Comando | Resultado |
|---|---|
| `npx -y pnpm@10.18.3 install --frozen-lockfile` (web e admin) | ok, o lockfile já estava em dia |
| `tsc --noEmit` (web) | ok, saída 0 |
| `tsc --noEmit` (admin) | ok, saída 0 |
| `eslint .` (web) | ok, saída 0 |
| `eslint .` (admin) | ok, saída 0 |
| `prettier --check src e2e` (web) | ok, saída 0 |
| `prettier --check src` (admin) | ok, saída 0 |

## Testes de unidade (Jest)

Os comandos das cinco Units foram reunidos: cada comando de Unit é um recorte da suíte completa do próprio app. Cada suíte completa rodou uma vez, com cobertura, pelo `pnpm exec`.

| App | Suítes | Testes | Linhas | Instruções | Ramos | Funções |
|---|---|---|---|---|---|---|
| `apps/web` | 126 passaram de 126 | 1543 passaram de 1543 | 94,73% (6854/7235) | 94,17% | 87,58% | 90,94% |
| `apps/admin` | 42 passaram de 42 | 609 passaram de 609 | 91,28% (2115/2317) | 90,64% | 84,82% | 82,05% |

Nenhum teste falhou nem foi pulado. O `lint-rules.test.ts` e o `real-lint.test.ts`, que falharam pelo caminho direto do Jest nas revisões da U4 e da U5, passaram pelo `pnpm exec`. A causa era o jeito de chamar o Jest, não o código. Isso está em `build-instructions.md`.

## Testes de integração e de ponta a ponta

| Evidência | Resultado |
|---|---|
| `bash scripts/verify-checkpoint.sh`, ponto de controle da U5, rodado como `verify.sh` local em 2026-12-11 de 16:21 a 16:46 UTC | ok: "walking skeleton verified"; o último grupo do Playwright deu 106 passaram de 106 |
| `bash scripts/verify-checkpoint.sh`, ponto de controle da U4, commit `903311f` | ok: "walking skeleton verified"; 106 passaram de 106 no último grupo |
| `ci` run `48801887765`, commit `c4b3d80` | ok nos sete jobs (`backend`, `frontend`, `admin`, `contract`, `txsigner`, `smoke`, `e2e`) depois de duas repetições, ambas registradas como defeito no registro do intent: o `smoke` falhou uma vez num caso instável do `u3-real-csp` (o `bots-counter` não apareceu em `/bots` a 360 px), e o `e2e` falhou uma vez pelo 429 do Maven Central |
| `ci` run `48791684956`, commit `903311f` | ok nos sete jobs |

## Segurança

| Evidência | Resultado |
|---|---|
| `security` run `48801887631`, commit `c4b3d80` | ok em `secrets`, `sast (java-kotlin)`, `sast (javascript-typescript)` e `dependencies`, depois de duas repetições do `dependencies` e uma do `sast (java-kotlin)` pelo 429 do Maven Central, registradas como defeito |

## Capturas

O workflow `captures` não rodou neste intent depois das partes B2, B3 e B4. O último run verde é o `48359093598`, no commit `04b582f`, de antes da U2. O job ainda tem `timeout-minutes: 90` no `captures.yml`. A mudança para 180, que os dois temas pedem, é do fundador, porque só ele altera `.github/workflows/`.

## Defeitos registrados neste estágio

- O caso `e2e/u3-real-csp/real-csp.spec.ts:203` ficou instável no `ci` run `48801887765`: falhou uma vez e passou na repetição. Pela regra da equipe, teste instável é defeito; ele fica aberto para investigação.
- O 429 do Maven Central apareceu no `e2e` do `ci` e no `security` do mesmo commit. A proteção do download do Maven segue nas pendências da CI do fundador.

## Falha aceita

O fundador escolheu **Accept failure** no Build and Test. As nove metas `Unverified` ficam registradas sem prova:
- o tempo das capturas nos dois temas: `U1-NFR12.1`, `U2-NFR12.1`, `U3-NFR12.1` e `U4-NFR12.1`;
- a largura de 360 px no tema escuro: `U1-NFR7.1`, `U2-NFR7.1`, `U3-NFR7.1` e `U4-NFR7.1`;
- a primeira pintura do admin no escuro, no navegador: `U4-NFR4.1`.

Elas vão para a lista do fundador. A prova é um run do `captures` nos dois temas, depois de o `timeout-minutes` do `captures.yml` subir de 90 para 180, antes da publicação na AWS. Nenhuma meta foi relaxada.

## Matriz final

A matriz de metas, com o veredito de cada uma, está em `build-and-test-summary.md` (`## Target Verification Matrix`).

## Assumptions & Open Questions

None.
