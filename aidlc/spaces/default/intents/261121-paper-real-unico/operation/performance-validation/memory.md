<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-01T05:45:39Z — Um erro 429 do Maven Central na CI ou no build da imagem é falha de infraestrutura, não do código: repete-se só o job que falhou e registra-se o caso como defeito, sem mudar código para contorná-lo. Aconteceu duas vezes no Loop-back 2 e não cabe ao assistente corrigir, porque o Dockerfile e os workflows são do responsável.

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-01T05:45:39Z — Todo cenário de carga da API registra no relatório, sem portão, as pausas do GC e o heap usado. Num contêiner de 1 GB, a JVM escolhe o GC serial, e uma pausa da JVM inteira derruba todas as leituras ao mesmo tempo. No Loop-back 2, isso custou duas medidas até aparecer, porque o relatório não mostrava o GC.

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
