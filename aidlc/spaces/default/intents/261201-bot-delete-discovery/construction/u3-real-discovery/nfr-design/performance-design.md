# Desenho de desempenho — U3 `u3-real-discovery`

## PD-1 — Leitura do ciclo de um bot REAL em descoberta (NFR4.5, NFR4.6, NFR4.7)

- **Ordem dos passos da leitura da U1** (cada um na sua transação `REQUIRES_NEW` somente leitura, com prazo de 1 s, `READ COMMITTED`), sempre sem trava de linha:
  1. a linha do bot;
  2. o filtro padrão;
  3. `RealRiskGate.blockedSolanaMints()`, só quando `market = REAL` e `kind = DISCOVERY`;
  4. a consulta dos candidatos.
- **Consulta dos candidatos.** `MarketListingQuery.SelectionRequest` ganha `excludedMints` (`Set<String>`, vazio por padrão). O resultado ganha `excludedCount` (`int`).
  - A consulta passa os mints como um único parâmetro `text[]` e filtra `mint <> ALL(:excluded)` antes do `ORDER BY` e do `LIMIT 11`.
  - Na mesma instrução, uma janela `count(*) FILTER (WHERE mint = ANY(:excluded))` sobre as linhas que passam nas regras dá a contagem. Assim é uma consulta só, sem ler a tabela da lista, que é de outro módulo.
  - Com `excludedMints` vazio, a consulta é a de hoje e a contagem é 0 (PAPER e REAL fora da descoberta).
- **`CycleMarketReader.candidates(rules, now, excluded)`.** A sobrecarga atual de dois argumentos continua chamando com o conjunto vazio.
- **Trava e transação do ciclo.** Nada da lista entra na transação de escrita do ciclo nem sob a trava do bot (NFR4.5). O teste conta as consultas por transação com o contador de instruções usado na U1.
- **Plano.** `RealDiscoveryCandidatesPlanIT` registra o `EXPLAIN (ANALYZE, BUFFERS)` com 1.000 mints e a semente do cenário. O plano esperado é a varredura atual dos candidatos com um filtro de array, sem uma junção por mint (NFR4.7). O teste não tem portão de tempo.

## PD-2 — Aceite nas rotas (NFR4.4)

- **Gravação.** O aceite é um `INSERT` na transação do comando, que já segura a trava do bot. Não há leitura nova, exceto em `start` e `resume` de bot REAL em DISCOVERY. Nesses dois, `EXISTS (SELECT 1 ... WHERE bot_id = ? AND tenant_id = ?)` usa o índice `(bot_id)` (NFR4.9).
- **Medida.** `RealDiscoveryAcceptanceTimingIT` registra o p95 da etapa 3 e de `PUT /selection` com 20 aquecimentos e 200 medidas, sem portão. Antes de medir, ele espera o pool de blocos do P&L ficar livre, pela regressão do `MismatchAuditAfterTheBlockIT`.

## PD-3 — Prova de carga no cenário `real` (NFR4.1, NFR4.2, NFR4.3, NFR4.10)

- **`scripts/load/real.mjs`.**
  - O bot 2 de cada carteira passa a ser criado em descoberta, com o aceite pela etapa 3.
  - Antes do tráfego, o cenário semeia 50 mints na lista de bloqueio pela rota do administrador. 20 deles estão entre os candidatos que passam no filtro padrão da semente.
  - O relatório mostra quantos bots estão em descoberta e o tamanho da lista.
- **`scripts/load/real-stats.mjs`.**
  - Agrupa as linhas `Loadtest cycle timing ... kind=REAL selection=<kind>` que o `CycleStopwatch` já escreve. A linha já tem o tipo da seleção, e a série `loadtest.bots.cycle` não muda.
  - Aplica a mesma regra do `DISCOVERY_LIMITS` de `scripts/load/u5-discovery.mjs`: razão de no máximo 1,2 entre o p95 de `selection=DISCOVERY` e o de `selection=CUSTOM_RULES`, com pelo menos 500 ciclos em cada grupo.
  - A função de grupos e de p95 é importada de `u5-discovery.mjs`, não copiada.
  - Os testes `node:test` de `load-test-real.test.mjs` cobrem os grupos, a razão e a falta de ciclos.
- **Limites atuais.** Todos os alvos de `real-stats.mjs`, inclusive o `CICLO-WORKER` de 2.000 ms, continuam (NFR4.2). O cenário `u5` não muda (NFR4.3).
- **Portão.** Na implantação, o run verde do `load-test` `real` do mesmo SHA é exigido, porque a mudança toca o REAL.

## Sources

- `construction/u3-real-discovery/nfr-requirements/performance-requirements.md`: NFR4.1 a NFR4.7.
- `construction/u3-real-discovery/nfr-requirements/scalability-requirements.md`: NFR4.9 e NFR4.10.
- Código lido: `bots/worker/DiscoverySelectionReader.java`, `bots/loadtest/CycleStopwatch.java` (linha com `selection=<kind>`), `scripts/load/u5-discovery.mjs` e `scripts/load/real-stats.mjs`.

## Assumptions & Open Questions

1. [assumption] A janela de contagem na mesma instrução custa uma passada a mais sobre as linhas que passam nas regras, que já são lidas para ordenar. O plano do IT confirma. Se não confirmar, a contagem vira uma segunda instrução na mesma transação e sob o mesmo prazo.
