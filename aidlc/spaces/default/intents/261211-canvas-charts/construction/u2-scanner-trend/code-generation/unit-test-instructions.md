# Instruções de teste — U2 `u2-scanner-trend`

Base: `code-generation-plan.md` desta Unit, `team.md` (Testing Posture) e o Testing Contract do plano (`custom`, estratégia `standard`, piso de 80%).

## Ferramentas

- **Backend (`apps/api`):** JUnit 5, Testcontainers com PostgreSQL real e as migrações da aplicação, ArchUnit e JaCoCo, pelo Maven Wrapper. Não há configuração nova.
- **Tela (`apps/web`):** Jest com Testing Library e `coverageThreshold.global.lines = 80`, que já existem, e o Playwright para o spec do scanner.
- **Carga:** `node:test` em `scripts/load/`, que já existe.

Nesta máquina o `pnpm` pode não estar no PATH; nesse caso, `npx jest` dentro de `apps/web` roda a mesma coisa.

## Como rodar só os testes desta Unit

Todos os comandos rodam a partir da raiz do repositório.

**Backend, unidade e integração da Unit:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Djacoco.skip=true -Dtest='PriceChangeCalculatorTest,TrendAssemblerTest,ScannerServiceTest,ScannerRateLimitFilterTest,RuntimeSettingsGuard*Test,U4ArchitectureTest,RouteRegistryTest,U7ContractsTest,GuestOpenApiContractTest' -Dit.test='JdbcPriceHistoryQueryIT,ScannerTrendsControllerIT,ScannerListChange24hIT' -Dsurefire.failIfNoSpecifiedTests=false -Dfailsafe.failIfNoSpecifiedTests=false verify
```

Os nomes das classes novas seguem o plano; se a geração de código usar outro nome, o `code-summary.md` registra o comando final.

**Comando pronto antes do primeiro teste escrito antes do código (Step 1 do plano).** Ele roda com os testes de hoje, antes de criar os novos:

```bash
./apps/api/mvnw -f apps/api/pom.xml -Djacoco.skip=true -Dtest='U4ArchitectureTest,RouteRegistryTest' -Dsurefire.failIfNoSpecifiedTests=false test
```

**Tela, Jest da Unit:**

```bash
pnpm --dir apps/web exec jest src/components/charts src/features/scanner src/lib/api --coverage=false
```

**Spec do scanner (Playwright), com o ambiente do `verify.sh` no ar (na CI, jobs `smoke` e `e2e`):**

```bash
pnpm --dir apps/web exec playwright test e2e/u1-walking-skeleton/smoke.spec.ts
```

**Cenário de carga, a lógica do relatório e da URL:**

```bash
node --test scripts/load/load-test-charts.test.mjs
```

O piso de 80% é conferido no build completo de cada parte (`mvnw verify` e Jest com `--coverage`), que a CI roda. A prova do ponto de controle é o run verde do `ci` do commit; o `verify.sh` não roda na máquina local.

## Cobertura esperada

- 80% de linhas no backend, com unidade e integração mescladas, e no `apps/web`, sem exclusão nova.
- Nas classes novas das regras (`PriceChangeCalculator`, `TrendAssembler`, função de direção), a meta é passar de 90%.

## Volume (estratégia `standard`)

| Componente | Testes |
|---|---|
| `PriceChangeCalculator` (unidade, antes do código) | 10 |
| `TrendAssembler` e direção (unidade, antes do código) | 10 |
| `JdbcPriceHistoryQuery` (integração, com `EXPLAIN`) | 8 |
| Lista com `change24h` (serviço e integração) | 5 |
| Rota da tendência (integração) | 10 |
| Limitador e métricas | 5 |
| Trava da propriedade | 3 |
| Contrato, registro de rotas e ArchUnit | ajustes nas listas fechadas |
| `Sparkline` e `chart-geometry` | 8 |
| `Change24hCell`, formatação, `TrendCell` | 12 |
| Hook da tendência e `ScannerScreen` | 8 |
| Spec do scanner | conferências novas no `smoke.spec.ts` |
| Cenário de carga | 3 |

## Dublês e dados de teste

- **Relógio:** sempre o `Clock` injetável, fixado em instantes UTC exatos (por exemplo, `12:30:00`, para que as pontas 23 h 50 min e 24 h caiam em `12:40:00` e `12:30:00` do dia anterior). Nunca `now()` no domínio.
- **Amostras:** nos testes de integração, gravadas direto em `observation_sample` só dentro do `marketdata` (o ArchUnit proíbe a tabela fora dele), com tokens e mints fictícios, duas fontes simuladas, uma delas desabilitada num caso, e amostras `UNKNOWN` num caso.
- **Decimal:** os valores esperados são escritos como texto exato (`0.10000000`), nunca calculados com ponto flutuante no teste.
- **Navegador:** no Jest, o cliente da API é dublado com respostas montadas a partir dos tipos gerados; temporizadores falsos (`jest.useFakeTimers`) para a releitura de 5 min e o descarte de resposta atrasada.
- **Isolamento:** cada teste de integração cria os próprios tokens e não depende da ordem de execução.
- **Spec do scanner:** usa a conta do smoke; o banco nasce vazio, então a variação sai `unknown` e a tendência tem só os pontos da última hora.

## Regras

- Um teste instável é um defeito e nunca é ignorado.
- Os testes escritos antes do código (Step 3) falham antes da implementação; o commit mostra a passagem do vermelho para o verde.
- Antes do push, rodar os testes de lista fechada que a Unit alcança (Step 17).
