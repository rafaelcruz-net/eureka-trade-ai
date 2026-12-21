# Decisões de tecnologia da U2 (u2-painel-scanner)

Entradas: `construction/u2-painel-scanner/functional-design/functional-spec.md` e `frontend-components.md`; `inception/requirements-analysis/requirements.md`; a base de conhecimento do código (`codekb/eureka-trader-ai/technology-stack.md`); as práticas de Code Style do `team.md`.

Nenhuma tecnologia nova. A U2 usa o que o projeto já tem:

| Item | Escolha | Motivo |
|---|---|---|
| Leituras em lote | SQL com `unnest(:ids)` e `cross join lateral ... limit 1` no JDBC de cada módulo, como em `JdbcPaperFirstOrder`, mas com filtro de tenant e de pessoa | uma consulta por modo e por página (NFR8.4) |
| Índice novo | migração Liquibase aditiva com índice parcial em `real_order` | prática expand-contract; sem remover nada |
| Patrimônio PAPER | contas abertas pelo `ledger.api` e leitura de `equity_peak` (tabela do `pnl`) pela chave primária, com `BigDecimal` e o tipo `unknown` selado | decimal exato; `unknown` nunca zero |
| Contrato | DTOs Java com anotações do springdoc; `openapi-guest.yaml` gerado e conferido por `GuestOpenApiContractTest`; tipos do app por `openapi-typescript` (`gen:api`) | tipos nunca escritos à mão |
| Interface | Tailwind CSS v4 com o tema; componentes do kit do canvas em `src/components/ui/canvas/`; SVG próprio para tendência e gráficos | sem pacote novo de produção |
| Tempo relativo | `Intl.RelativeTimeFormat` e `Intl.DateTimeFormat` do navegador, com o relógio injetável nos testes | sem biblioteca de datas |
| Contagem de consultas | `DataSource` de teste que embrulha o real com `java.lang.reflect.Proxy` e conta os comandos, no código de teste | sem biblioteca nova (NFR8.4, NFR8.5) |
| Carga | cenário `u5` de `scripts/load/load-test.mjs`, com o seu teste `node:test` | prática do time |
| Testes | JUnit 5, Testcontainers e ArchUnit no backend; Jest com Testing Library e Playwright no app | ferramentas do time |

## Assumptions & Open Questions

None.
