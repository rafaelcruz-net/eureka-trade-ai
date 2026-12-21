# Resultados dos testes — textos legais v4

Commit `db06e94` em `main` ("feat: textos-legais - v4 of the terms, risk notice and privacy policy for the launch").

## CI

| Workflow | Run | Job | Resultado |
|---|---|---|---|
| `ci` | 50714612890 | `backend` (`mvnw verify`, ITs, JaCoCo 80%, ArchUnit) | verde |
| `ci` | 50714612890 | `frontend` (lint, tipos, Jest com piso de 80%) | verde |
| `ci` | 50714612890 | `admin` (lint, tipos, Jest com piso de 80%, `check:api`) | verde |
| `ci` | 50714612890 | `contract` | verde |
| `ci` | 50714612890 | `txsigner` | verde |
| `ci` | 50714612890 | `smoke` (`scripts/verify.sh`, com o spec `legal-documents`) | verde |
| `ci` | 50714612890 | `e2e` (`scripts/verify.sh` de novo) | verde |
| `security` | 50714612848 | `secrets`, `dependencies` | verde |
| `security` | 50714612848 | `sast (java-kotlin)`, `sast (javascript-typescript)` | verde na segunda tentativa |

## Falha de infraestrutura

Na primeira tentativa do `security`, o `sast (java-kotlin)` falhou no build do Maven: o Maven Central respondeu 429 (Too Many Requests) ao baixar `maven-jar-plugin:3.4.2`. Com isso, o `sast (javascript-typescript)` foi cancelado. O código não mudou. Como manda a regra do projeto (`project.md`, Corrections), repetimos só os jobs que falharam (`gh run rerun --failed`), e os dois ficaram verdes. O caso fica registrado como defeito de infraestrutura, sem mudança de código.

## Testes locais (antes do commit)

Estão em `construction/code-generation/code-summary.md`: 131 casos da API nas classes legais, sem falha; Jest do `apps/web` (55 + 13) e do `apps/admin` (39), sem falha; `spotless:check`, `tsc`, ESLint e Prettier limpos.

## Desempenho

Não se aplica (`performance-test-instructions.md`). O portão do `load-test` não é acionado.

## Testes apagados

Nenhum. Os ajustes estão listados no `code-summary.md`.

## Commit `28696ce`: v4 em 2027-01-01, REAL exigindo a v4, páginas só com a versão vigente

| Workflow | Run | Resultado |
|---|---|---|
| `ci` | 50801270059 | verde nos sete jobs, com o `e2e` verde na segunda tentativa |
| `security` | 50801270089 | verde nos quatro jobs |

**Defeito: teste instável.** Na primeira tentativa do `e2e`, o caso F7 de `e2e/u1-walking-skeleton/smoke.spec.ts` falhou ("a token with holders unknown in the detail"). Com a busca "BONK", nenhuma linha das páginas do scanner abriu um detalhe com "Holders" `UNKNOWN`. Os outros 111 casos passaram.

O mesmo caso passou no job `smoke` do mesmo commit, e a mudança não toca o scanner. Repetimos só o job que falhou, e ele ficou verde. Pela regra do `team.md`, o teste instável é um defeito e não é ignorado: a correção fica pendente com o fundador, junto com o `KillSwitchRaceIT`. A causa provável é o token simulado sem holders não estar sempre entre os resultados da busca.
