<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-03T05:10:00Z — u1-discovery-paper: a linha CYCLE_SELECTION_RECORDS do RetentionCatalog não entrou, porque o RetentionConformanceTest exige o catálogo igual à tabela dos termos v3 publicados; o expurgo de 30 dias está no código e a decisão sobre os termos fica com o fundador.
- 2026-12-03T05:10:00Z — u1-discovery-paper: BOT_SELECTION_CHANGED leva os mints abreviados, porque a trilha de auditoria recusa palavras Base58 de 32 bytes; a seleção inteira fica em cycle_selection_record.
- 2026-12-03T05:10:00Z — u1-discovery-paper: os dois @Scheduled novos do worker exigiram subir os pools para 30 threads e 38 conexões (Compose REAL 31/39, Terraform junto); o plano não previa essa mudança.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-03T05:10:00Z — u1-discovery-paper: o mvnw verify completo do backend morre por memória nesta máquina; o piso de 80% do JaCoCo e os ITs não repetidos ficam para o run ci do commit da Unit.
- 2026-12-03T05:10:00Z — u1-discovery-paper: o portão NFR4.1 (500 ciclos por grupo) não passa com o DURATION_S padrão do cenário u5; precisa de cerca de 7.800 s ou mais pessoas.
