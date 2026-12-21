# Instruções de teste da U2 (u2-painel-scanner)

## Ferramentas

- Backend: JUnit 5, Testcontainers (PostgreSQL com as migrações da aplicação), ArchUnit e JaCoCo (piso de 80%), pelo Maven wrapper de `apps/api`.
- App: Jest com Testing Library em `apps/web` e `apps/admin` (piso de 80% de linhas em cada um).
- Ponta a ponta: Playwright pelo `verify.sh`, só na CI (jobs `smoke` e `e2e`); localmente só `--list`.
- Carga: `node:test` em `scripts/load/`.

## Comandos desta Unit

Conferir o runner do backend antes do primeiro teste:

```bash
sh apps/api/mvnw -f apps/api/pom.xml -B -ntp -q test -Dtest=GuestOpenApiContractTest -Djacoco.skip=true
```

Testes do patrimônio PAPER (escritos antes do código; rodar e registrar a falha antes de implementar):

```bash
sh apps/api/mvnw -f apps/api/pom.xml -B -ntp test -Dtest='PaperEquity*' -Djacoco.skip=true
```

Testes do backend da Unit (leituras em lote, lista, rota, contrato, arquitetura, migração):

```bash
sh apps/api/mvnw -f apps/api/pom.xml -B -ntp test -Dtest='*LastOrder*,*LastPaperExecution*,*LastConfirmedRealOrder*,PaperEquity*,BotRoutesIT,GuestOpenApiContractTest,RouteRegistryTest,U7ContractsTest,BotsArchitectureTest,U5AdminFilterArchitectureTest,NeverSumModesArchitectureTest,Migration00*IT'
```

Backend completo (com o piso de 80%):

```bash
sh apps/api/mvnw -f apps/api/pom.xml -B -ntp verify
```

Testes do app da Unit:

```bash
pnpm --dir apps/web exec jest src/components/ui/canvas src/components/shell src/features/dashboard src/features/scanner src/lib/api
```

Paridade do admin:

```bash
pnpm --dir apps/admin exec jest src/lib/theme/parity.test.ts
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

- Backend: o código novo (leituras em lote, patrimônio, `lastOrder`) com pelo menos 90% de linhas; a API continua acima de 80%.
- App: os componentes novos do kit e as telas refeitas com pelo menos 90%; cada app continua acima de 80%.
- Nenhuma exclusão nova na configuração de cobertura.

## Testes previstos

| Área | O que confere |
|---|---|
| Patrimônio PAPER (antes do código) | uma e várias contas; conta de bot excluído aberta na soma; conta `CLOSED` fora; `last_equity` vazio, sem marcação e marcação vencida (4 min 59 s e 5 min 1 s) → `UNKNOWN`; pessoa sem conta = US$ 0,00; outra pessoa nunca entra; decimal exato |
| Leituras em lote | resultado conhecido por modo; só `CONFIRMED` no REAL; bot sem ordem fora do mapa; outra conta nunca volta; tempo-limite 57014 → `Unavailable` e a próxima leitura com o tempo-limite padrão; `updated_at` de ordem confirmada imutável |
| Lista de bots | `lastOrder` nos três casos; modo em falha → `UNKNOWN` e 200; contagem de consultas (1 e 100 bots) pelo `DataSource` de contagem; isolamento |
| Rota do patrimônio | `AT` e `UNKNOWN`; `userId`/`tenantId` na consulta ignorados; teste negativo do registro de rotas |
| Contrato e arquitetura | `lastOrder` fora de `required`; esquemas do patrimônio; listas fechadas do PAPER; fronteiras de módulo; contagem de changesets |
| Kit do canvas | aviso de atenção, seletor segmentado, avatar, ponto de estado, tempo relativo (5 a 8 casos cada) |
| Painel | cartões de saldo, P&L do período com cancelamento, tabela "Seus bots", estados de cada cartão, nenhuma chamada a `listBotTrades`, sem `style` |
| Scanner | filtros, tabela, células, detalhe, busca e estados; casos das funções removidas apagados e listados |
| Carga | rotas novas em `U5_ROUTES` e semeadura |

## Simulação e dados

- Relógio injetável no backend e nos testes do tempo relativo; nenhum `now()` direto.
- Fixtures sem carteira, mint ou dado pessoal real; nenhum acesso à rede.
- O `verify.sh` não roda na máquina local; os specs rodam na CI.
