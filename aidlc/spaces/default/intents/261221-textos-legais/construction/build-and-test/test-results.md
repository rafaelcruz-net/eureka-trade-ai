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
