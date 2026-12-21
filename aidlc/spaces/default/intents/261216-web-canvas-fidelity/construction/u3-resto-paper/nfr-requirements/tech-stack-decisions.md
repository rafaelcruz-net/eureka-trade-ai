# Decisões de tecnologia da U3 (u3-resto-paper)

Entradas:
- `construction/u3-resto-paper/functional-design/functional-spec.md` e `frontend-components.md`;
- `inception/requirements-analysis/requirements.md`;
- a base de conhecimento do código (`codekb/eureka-trader-ai/technology-stack.md`);
- as práticas de Code Style do `team.md`.

Nenhuma tecnologia nova. A U3 usa o que o projeto já tem:

| Item | Escolha | Motivo |
|---|---|---|
| Comparação | um método novo do `JdbcPnlSnapshotStore` que lê só os retratos das pontas (`hour_start = any(:horas)`), mais o `firstSnapshotAt` de hoje, no próprio módulo `pnl`; `BigDecimal` e o tipo `unknown` selado | duas consultas, no máximo 4 linhas de retrato (NFR8.18); decimal exato; `unknown` nunca zero; sem tabela nova |
| Janelas no app | `Intl.DateTimeFormat` com o fuso do navegador e o relógio injetável nos testes | sem biblioteca de datas |
| Contagem de ordens | consulta agregada no JDBC do `ledger`, exposta no `LedgerReadModel`, pelo índice `fill_owner_filled_idx` | uma consulta, sem migração |
| Símbolo no ledger | leitura em lote pela interface pública dos dados de mercado (a mesma dependência `ledger` → `marketdata` de hoje) | uma leitura por página |
| Contrato | DTOs Java com anotações do springdoc; `openapi-guest.yaml` conferido por `GuestOpenApiContractTest`; tipos do app por `openapi-typescript` (`gen:api`) | tipos nunca escritos à mão |
| Interface | Tailwind CSS v4 com o tema; kit do canvas em `src/components/ui/canvas/`; o diálogo do canvas num arquivo só do web sobre o Dialog do Radix que o kit já usa | sem pacote novo de produção; admin igual |
| Página não encontrada | `app/not-found.tsx` do Next.js | recurso do framework |
| Contagem de consultas | o `DataSource` de contagem da U2, no código de teste | sem biblioteca nova |
| Carga | cenário `u5` de `scripts/load/load-test.mjs`, com o seu teste `node:test` | prática do time |
| Testes | JUnit 5, Testcontainers e ArchUnit no backend; Jest com Testing Library e Playwright no app | ferramentas do time |

## Assumptions & Open Questions

None.
