# Verificação da passagem Construction → Operation

**Veredito: PASS com uma pendência aceita.** As quatro Units estão construídas, testadas e com ponto de controle aprovado, e nenhum `GAP`, `ORPHAN` ou alvo inválido sobra nos registros. O portão de rastreabilidade entre Units só falha em `FR5.2`, `FR5.3`, `NFR8`, `AC5.1.8` e `AC5.2.3`: todos pedem a conferência à mão fora do Chromium (Safari do computador e, no web, Chrome do Android e Safari do iPhone). O fundador aceitou essa pendência no Build and Test ("Accept failure", 2026-12-09), até a publicação na AWS. O Firefox e o WebKit já passaram na CI (`captures` 48359093598).

Base: `construction/build-and-test/cross-unit-traceability.md`, `build-and-test-summary.md` e `test-results.md`, os `traceability.json` da Code Generation das quatro Units e `construction/ci-pipeline/quality-gates.md`.

## Registros de rastreabilidade da Code Generation

| Unit | Linhas | OK | Deferred | N/A | GAP / ORPHAN / inválidos |
|---|---|---|---|---|---|
| `u1-web-foundation` | 75 | 71 | 4 (`AC5.1.8`, `AC5.2.3`, `NFR8.1`, `BR1.24`: conferência à mão) | 0 | 0 |
| `u2-web-paper-screens` | 64 | 49 | 4 (`AC5.1.8`, `AC5.2.3`, `NFR8.2`, `BR2.19`: conferência à mão) | 11 (com motivo) | 0 |
| `u3-web-real-screens` | 47 | 42 | 4 (`AC5.1.8`, `AC5.2.3`, `NFR8.4`, `BR3.15`: conferência à mão) | 1 (com motivo) | 0 |
| `u4-admin` | 63 | 57 | 4 (`AC5.1.8`, `AC5.2.3`, `NFR8.3`, `BR4.20`: conferência à mão) | 2 (com motivo) | 0 |

## Conferências

| Conferência | Resultado |
|---|---|
| Todas as Units construídas e com ponto de controle aprovado | sim: U1 `36c5bb6`, U2 `4278429`, U4 `6fd45cd`, U3 `43aa917`, todos com `ci` verde |
| Registros sem achado aberto | sim; as linhas `Deferred` citam a evidência de motor e a conferência à mão pendente |
| Portão de rastreabilidade entre Units | FAIL só nos 5 IDs da conferência à mão; 81 de 86 cobertos |
| Portões da CI cobrem os comandos do Build and Test | sim: `ci` (frontend, admin, contract, backend, txsigner, smoke, e2e) e `security` verdes no `04b582f`; capturas pelo `captures` manual; o spec `zz-admin-default-filter` entra quando o responsável acrescentar a linha no `verify.sh` |
| Metas sem verificação | 10, todas de conferência à mão; aceitas pelo fundador como falha registrada |

## O que a Operation herda

- **Antes de implantar:** o `deploy.yml` (pendência do responsável) e um run do `captures` no SHA a implantar.
- **Depois de publicar na AWS:** a conferência à mão no Safari do computador, no Chrome do Android e no Safari do iPhone, registrada nas colunas em branco do `manual-check.md`; uma diferença vira defeito na Unit dona.
- **Defeitos abertos:** D-U1-1 e D-BT-1 (instáveis, com hipótese); D-BT-2 é infraestrutura.

- [ ] Aprovado pelo fundador
