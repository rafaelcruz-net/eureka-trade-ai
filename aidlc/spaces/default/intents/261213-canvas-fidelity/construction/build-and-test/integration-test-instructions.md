# Instruções dos testes de integração — Fidelidade ao canvas

A estratégia do intent é `Standard`. As fronteiras são de quatro tipos:
- entre os dois apps (kit, tema e varredura copiados);
- entre o app e a API, pelo contrato gerado;
- dentro da API, na consulta da busca sobre PostgreSQL real;
- de ponta a ponta, pela fatia do `verify.sh`.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- Os arquivos `code-summary.md` e `unit-test-instructions.md` das cinco Units.
- `inception/requirements-analysis/requirements.md` (NFR1, NFR3, NFR8) e `inception/contract-design/`.
- `team.md` (Testing Posture: "Troca de visual que segue um canvas aprovado", "Busca de token: testes obrigatórios por risco", "Paridade do tema e do kit entre os apps") e `project.md` (Testing Posture, 2026-12-13).

## Fronteiras e como cada uma é testada

| Fronteira | Units | Teste |
|---|---|---|
| Kit, tema e fontes do web ↔ admin (cópias iguais) | U1, U4, U5 | `apps/admin/src/lib/theme/parity.test.ts` (com `PageHeading`, `NavItem` e o módulo puro), `src/app/theme.test.ts` e `src/app/font-guard.test.ts` dos dois apps |
| Varredura de termos proibidos nos dois apps (lista fechada de catálogos) | U1 a U5 | `prohibited-terms.test.ts` do web e do admin, `prohibited-terms-scan.test.ts` do admin |
| App web ↔ API guest: parâmetro `search` e campo `selectionKind` | U2, U3 | `GuestOpenApiContractTest`, `U5OpenApiContractTest`, `U9OpenApiContractTest`, `U7ContractsTest`, `RouteRegistryTest` (job `backend`); `check:api` do web (job `contract`) |
| Admin ↔ API admin (sem mudança de contrato) | U5 | `check:api` do admin (job `admin`): "schema.d.ts matches openapi-admin.yaml" |
| Busca ↔ PostgreSQL (CTE de candidatos, `starts_with`, mint exato, `unknown`, isolamento, 400) | U2 | `ScannerSearchIT`, `ScannerListQueryIT` e `ScannerIT` (Testcontainers, mesmas migrações da aplicação) |
| Lista de bots ↔ agregado (`selectionKind` sem consulta nova; tenant do contexto) | U3 | `BotRoutesIT` e `BotSummaryModeTest` |
| Retorno do login para `/bots/new?chain=…&mint=…` | U2 | `origin.test.ts`, `bot-create-origin.test.tsx` e `LoginScreen.test.tsx` |
| Navegador ↔ web e admin ↔ API ↔ banco, nos dois temas, sem violação de CSP | U1 a U5 | `bash scripts/verify.sh` nos jobs `smoke` e `e2e`: 111 casos, com `canvas-fidelity-slice` (U1 e U2) e os specs ajustados (u4-discovery, u5-bots-decision, zz-discovery-paper, zz-paper-real-unico, zz-u2-screen-width, u7-ledger-pnl, u9-dashboard, u3-identity-access, zz-pnl-chart, u1-walking-skeleton, real-ui) |
| Filtro padrão do admin de ponta a ponta | U5 | `apps/web/e2e/zz-admin-default-filter/admin-default-filter.spec.ts`: mudado e compilado, **fora do `verify.sh` e de todo job**; registrado como não executado (decisão do fundador, Q1 do desenho de infraestrutura da U5) |

## Como rodar

Os testes de integração de código, antes do push (`project.md`, 2026-12-13):

```
pnpm --dir apps/web   exec jest src/app/theme.test.ts src/lib/theme src/content/prohibited-terms.test.ts
pnpm --dir apps/admin exec jest src/lib/theme src/app/theme.test.ts src/lib/i18n
cd apps/api && ./mvnw -Dtest='GuestOpenApiContractTest,U5OpenApiContractTest,U9OpenApiContractTest,U7ContractsTest,RouteRegistryTest,BotSummaryModeTest' test
cd apps/api && ./mvnw -Dit.test='ScannerSearchIT,ScannerListQueryIT,ScannerIT,BotRoutesIT' -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false verify
pnpm --dir apps/web check:api
pnpm --dir apps/admin check:api
```

A integração completa só roda na CI, nos jobs `smoke` e `e2e` (`bash scripts/verify.sh`). Nesta máquina ela não roda (`project.md`, Walking Skeleton, 2026-12-12). O spec do filtro padrão roda à mão, num ambiente com o admin e a API de pé:

```
cd apps/web && npx playwright test e2e/zz-admin-default-filter
```

## Cobertura esperada

O piso é de 80% de linhas no Jest de cada app, contando `src/components/ui`, e de 80% no JaCoCo da API, com unidade e integração mescladas. A integração de ponta a ponta não tem piso de cobertura. Para ela, valem três coisas:
- os 111 casos do `verify.sh` verdes;
- nenhum caso da base do `0367a99` apagado;
- cada ajuste de texto listado no resumo da Unit, conferindo o mesmo comportamento.

## Dados e ambiente

- **Dados de teste:** as fixtures de hoje e a conta do smoke semeada só no perfil de teste. Nenhuma carteira, mint ou pessoa real.
- **Ordem dos specs:** os specs que mudam a conta do smoke levam o prefixo `zz-` e rodam por último. O `canvas-fidelity-slice` é só de leitura e entra antes deles.
- **Rede:** o adaptador de mercado simulado, o validador Solana local e o KMS simulado. Nenhum teste usa rede real.

## Assumptions & Open Questions

None.
