# Instruções de teste da U3 (u3-resto-paper)

## Ferramentas

- Backend: JUnit 5, Testcontainers (PostgreSQL com as migrações da aplicação), ArchUnit e JaCoCo (piso de 80%), pelo Maven wrapper de `apps/api`.
- App: Jest com Testing Library em `apps/web` e `apps/admin` (piso de 80% de linhas em cada um).
- Ponta a ponta: Playwright pelo `verify.sh`, só na CI (jobs `smoke` e `e2e`); na máquina local, só a listagem `--list`.
- Carga: `node:test` em `scripts/load/`.

## Comandos desta Unit

Conferir o runner do backend antes do primeiro teste:

```bash
sh apps/api/mvnw -f apps/api/pom.xml -B -ntp -q test -Dtest=GuestOpenApiContractTest -Djacoco.skip=true
```

Testes da comparação e da contagem de ordens PAPER, escritos antes do código. Rode-os e registre a falha antes de implementar:

```bash
sh apps/api/mvnw -f apps/api/pom.xml -B -ntp test -Dtest='PeriodTotalsTest,PaperPeriodComparisonIT,PaperExecutionCountIT' -Djacoco.skip=true
```

Testes do backend da Unit (comparação, janelas, contagem, símbolo, conta, contrato, rotas e arquitetura):

```bash
sh apps/api/mvnw -f apps/api/pom.xml -B -ntp test -Dtest='PeriodTotalsTest,PaperPeriodComparisonIT,PaperExecutionCountIT,*PnlWindows*,*PreviousWindow*,*LedgerTokenSymbol*,*SymbolsOfOrFail*,*AccountCreatedAt*,PnlRoutesIT,GuestOpenApiContractTest,RouteRegistryTest,U7ContractsTest,NeverSumModesArchitectureTest,*ArchitectureTest'
```

Backend completo (com o piso de 80%):

```bash
sh apps/api/mvnw -f apps/api/pom.xml -B -ntp verify
```

Testes do app da Unit:

```bash
pnpm --dir apps/web exec jest src/components/ui src/features/bots src/features/pnl src/features/account src/features/data-requests src/features/auth src/features/reacceptance src/features/legal src/app src/lib/api
```

Paridade e tema do admin:

```bash
pnpm --dir apps/admin exec jest src/lib/theme
```

Cenário de carga:

```bash
node --test scripts/load
```

Listagem dos casos de ponta a ponta (sem navegador):

```bash
pnpm --dir apps/web exec playwright test --list
```

## Cobertura esperada

- Backend: o código novo (comparação, janelas, contagem, símbolo e conta) com pelo menos 90% de linhas; a API continua acima de 80%.
- App: os componentes novos do kit e as telas refeitas com pelo menos 90%; cada app continua acima de 80%.
- Nenhuma exclusão nova na configuração de cobertura.

## Testes previstos

| Área | O que confere |
|---|---|
| Comparação (antes do código) | hora cheia e fora dela; ponta sem retrato, ponta `unknown` e início antes do histórico → `UNKNOWN` com o motivo; total negativo; mudança de horário (23 e 25 h); limite de 31 dias com retrato purgado; outra conta nunca entra; decimal exato |
| Contagem de ordens PAPER (antes do código) | sem execução; janela com início incluído e fim excluído; `ALL`; bot excluído conta; outra pessoa e outro tenant não contam; REAL não conta |
| Janela anterior | os cinco motivos de 400 com o relógio fixo; parâmetro fora da lista (inclusive `userId` e `tenantId`) → 400 |
| Falha e tempo-limite | 57014 forçado na comparação, na contagem e nos símbolos → `UNKNOWN`, contador e a leitura seguinte da transação funcionando |
| Consultas | no máximo duas na comparação, uma na contagem, uma de símbolos por página (1 e 100 lançamentos), pelo `DataSource` de contagem |
| Conta | `createdAt` da própria pessoa; outra conta nunca aparece |
| Contrato e arquitetura | esquemas novos e campos opcionais; listas de rotas; três tipos nas listas PAPER (Q14); fronteiras de módulo |
| Kit do canvas | cartão de opção, pílulas de etapa, rádios segmentados, cartão de número, chip de regra, cabeçalho simples e diálogo do canvas (5 a 8 casos cada; sem `style`) |
| Telas | bots, novo bot, detalhe, P&L (janelas, caixa, cancelamento), conta, convite, página não encontrada, novo aceite, termos e privacidade: estrutura e textos da prancheta, estados, "desconhecido", um h1 |
| Carga | rotas novas em `U5_DASHBOARD_ROUTES` e no laço; semeadura de execuções e retratos |

## Simulação e dados

- Relógio injetável no backend e nos testes das janelas; nenhum `now()` direto.
- Fixtures sem carteira, mint ou dado pessoal real; nenhum acesso à rede.
- O `verify.sh` não roda na máquina local; os specs rodam na CI.
