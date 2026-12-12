# Desenho não funcional — U1 `u1-pnl-chart` — Perguntas

Base:
- `construction/u1-pnl-chart/nfr-requirements/`, com a revisão `reviews/review-01.md`;
- `construction/u1-pnl-chart/functional-design/`;
- `inception/domain-design/decisions.md`;
- no código: os limitadores de hoje (`LegalDocumentsRateLimiter`, `ReconciliationRunLimiter`) e os jobs de limpeza deles (`ReconciliationRunLimiterEvictionJob`, `ScannerRateLimitEvictionJob`), a `RuntimeSettingsGuard`, o `EquityMarkingJob` e o `MarketHistoryCleanup`.

Não há pergunta aberta para o fundador nesta etapa. As decisões de desenho seguem padrões que o projeto já usa, e cada uma está registrada no artefato correspondente:
- **limpeza do limitador novo:** entra no job de limpeza que o `pnl/web` já tem (`ReconciliationRunLimiterEvictionJob`), sem thread nova na API (`performance-design.md`);
- **tenant em cada conta da passada:** a passada fixa o tenant da conta antes de calcular e gravar, como as tarefas de fundo de hoje (`security-design.md`);
- **nomes das métricas:** os de `observability-requirements.md`, no padrão `snake_case` dos jobs de hoje (`observability-design.md`).

## Consolidated Summary Confirmation

- A limpeza do limitador novo da rota da série entra no job de limpeza que o `pnl/web` já tem, sem thread nova na API.
- A passada fixa o tenant de cada conta antes de calcular e gravar, como as tarefas de fundo de hoje.
- As métricas usam os nomes `charts_pass_*` e `charts_series_reads_total`, sem identificador de conta nos rótulos.
- A janela de gravação vai de `hh:00` a `hh:20`, e a tentativa final é a primeira passada que começa entre `hh:15` e `hh:20`. O total é lido numa transação só de leitura, e o retrato é gravado depois, numa transação própria.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
