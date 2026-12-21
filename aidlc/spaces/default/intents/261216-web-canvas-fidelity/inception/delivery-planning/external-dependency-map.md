# Mapa de dependências externas

Entradas: `inception/units-generation/unit-of-work-dependency.md`, `inception/contract-design/contract-summary.md`, `inception/practices-discovery/team-practices.md` e `bolt-plan.md`.

Um Bolt é uma passada de construção sobre uma Unit, que termina em algo que roda.

## Itens que dependem de fora

| Item | Dono | Prazo | Bolt que bloqueia | Se atrasar |
|---|---|---|---|---|
| Campo `screens` no `captures.yml`, a partir do texto pronto da U1 | Fundador | antes do run do `captures` da U2 | B2, B3, B4 (só o run por parte) | A parte roda o `captures` completo |
| Minutos do Actions dos runs do `captures` | Fundador | em cada parte | B1 a B4 | O run espera cota |
| Aprovação da comparação lado a lado | Fundador | no fim de cada parte | o Bolt seguinte | O Bolt seguinte não começa |
| Run do cenário de carga no SHA final (exigido para publicar) | Fundador | antes da publicação | publicação, fora deste intent | A publicação espera |

## Fora do alcance

Nenhuma API de terceiros, dado externo ou outra equipe participa deste intent.
