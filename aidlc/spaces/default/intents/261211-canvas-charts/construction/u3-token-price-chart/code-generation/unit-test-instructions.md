# Instruções de teste — U3 `u3-token-price-chart`

Base: `code-generation-plan.md` desta Unit, `team.md` (Testing Posture) e o Testing Contract do plano (`custom`, estratégia `standard`, piso de 80%).

## Ferramentas

- **Backend (`apps/api`):** JUnit 5, Testcontainers com PostgreSQL real e as migrações da aplicação, ArchUnit e JaCoCo, pelo Maven Wrapper. Não há configuração nova.
- **Tela (`apps/web`):** Jest com Testing Library e `coverageThreshold.global.lines = 80`, que já existem, e o Playwright para o spec `u4-discovery`.
- **Carga:** `node:test` em `scripts/load/`, que já existe.

Nesta máquina o `pnpm` pode não estar no PATH; nesse caso, `npx jest` dentro de `apps/web` roda a mesma coisa. A máquina tem pouca memória: o Maven roda por classe ou por grupo pequeno, nunca o `mvnw verify` completo.

## Como rodar só os testes desta Unit

Todos os comandos rodam a partir da raiz do repositório.

**Backend, unidade e integração da Unit:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Djacoco.skip=true -Dtest='HourlyPriceRulesTest,PriceSeriesAssemblerTest,HourlyPricePassTest,TokenPriceHistoryControllerTest,ScannerRateLimitFilterTest,RouteRegistryTest,U7ContractsTest,GuestOpenApiContractTest,U4ArchitectureTest' -Dit.test='HourlyPriceTableIT,HourlyPricePassIT,JdbcPriceHistoryQuerySeriesIT,TokenPriceHistoryControllerIT,MetricsLabelsIT' -Dsurefire.failIfNoSpecifiedTests=false -Dfailsafe.failIfNoSpecifiedTests=false verify
```

Os nomes das classes novas seguem o plano; se a geração de código usar outro nome, o `code-summary.md` registra o comando final.

**Comando pronto antes do primeiro teste escrito antes do código (Step 1 do plano).** Ele roda com os testes de hoje, antes de criar os novos:

```bash
./apps/api/mvnw -f apps/api/pom.xml -Djacoco.skip=true -Dtest='TrendAssemblerTest,ChartSeriesSchedulerTest' -Dsurefire.failIfNoSpecifiedTests=false test
```

**Tela, Jest da Unit:**

```bash
pnpm --dir apps/web exec jest src/components/charts src/features/scanner src/lib/api --coverage=false
```

**Spec do detalhe (Playwright), com o ambiente do `verify.sh` no ar (na CI, jobs `smoke` e `e2e`):**

```bash
pnpm --dir apps/web exec playwright test e2e/u4-discovery
```

**Cenário de carga, a lógica da semeadura e do relatório:**

```bash
node --test scripts/load/load-test-charts.test.mjs
```

O piso de 80% é conferido no build completo de cada parte (`mvnw verify` e Jest com `--coverage`), que a CI roda. A prova do ponto de controle é o run verde do `ci` do commit; o `verify.sh` não roda na máquina local.

## Cobertura esperada

- 80% de linhas no backend, com unidade e integração mescladas, e no `apps/web`, sem exclusão nova.
- Nas funções puras novas (faixa de recuperação, orçamento, ponto horário e montagem da série), a meta é passar de 90%.

## Volume (estratégia `standard`)

| Componente | Testes |
|---|---|
| Regras do ponto horário, recuperação e orçamento (unidade, antes do código) | 12 |
| Montagem da série por janela (unidade, antes do código) | 12 |
| Limpeza de 7 dias (unidade e integração, antes do código) | 3 |
| Tabela horária (integração) | 4 |
| `HourlyPricePass` e gravação (integração, com `EXPLAIN`) | 8 |
| `series` do `JdbcPriceHistoryQuery` (integração, com `EXPLAIN`) | 6 |
| Rota da série (integração) | 12 |
| Limitador, métricas e medidor | 5 |
| Contrato, catálogo de erros, registro de rotas e ArchUnit | ajustes nas listas fechadas |
| `price-chart-view` (tabela de exemplos) | 17 |
| `TokenPriceSummary`, `TokenDetailPriceChart`, hook e painel | 14 |
| `LineChart` (props aditivas) | 3 |
| Spec `u4-discovery` | conferências novas |
| Cenário de carga | 3 |

## Dublês e dados de teste

- **Relógio:** sempre o `Clock` injetável, fixado em instantes UTC exatos (por exemplo, `14:03`, `14:05`, `14:20`), para as faixas `H + 1 h 5 min`, `C − 23 h` e o orçamento de 4 min. Nunca `now()` no domínio.
- **Amostras e pontos:** nos testes de integração, gravados só dentro do `marketdata` (o ArchUnit proíbe as tabelas fora dele), com tokens e mints fictícios, duas fontes simuladas, uma desabilitada num caso, e amostras `UNKNOWN` num caso.
- **Decimal:** valores esperados escritos como texto exato, nunca calculados com ponto flutuante no teste.
- **Navegador:** no Jest, o cliente da API é dublado com respostas montadas a partir dos tipos gerados; temporizadores falsos para a releitura de 5 min, o descarte de resposta atrasada e o cancelamento ao fechar o painel.
- **Isolamento:** cada teste de integração cria os próprios tokens e não depende da ordem de execução.
- **Spec `u4-discovery`:** usa a conta do smoke; o banco nasce vazio, então o 1h e o 4h ganham pontos conforme a coleta simulada roda e o 1D quase sempre está sem ponto.

## Regras

- Um teste instável é um defeito e nunca é ignorado.
- Os testes escritos antes do código (Step 3) falham antes da implementação; o commit mostra a passagem do vermelho para o verde.
- Antes do push, rodar os testes de lista fechada que a Unit alcança (Step 17).
