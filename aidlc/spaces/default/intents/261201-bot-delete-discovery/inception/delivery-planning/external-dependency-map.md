# Mapa de Dependências Externas — Excluir bot e descoberta automática

Base: `bolt-plan.md` e `delivery-planning-questions.md` (Q5).

Um **Bolt** é uma passada de construção sobre um pedaço do trabalho que termina em algo que roda.

| Dependência | Dono | Prazo | Bolt que bloqueia | Se atrasar |
|---|---|---|---|---|
| Amostra gravada da fonte real (CoinGecko) para a verificação de cobertura (FR3.5) | fundador | antes do fim do B3 | B3 (U5) | B3 termina sem essa verificação, e os convites PAPER esperam; o fundador decide o ajuste do filtro se a fonte não cobrir um campo |
| Aprovações do fundador nos pontos de controle | fundador | por Bolt | todos | o Bolt seguinte espera |

Fora deste plano: as etapas do REAL na mainnet (carteira do fundador com teto baixo, ensaio do kill switch e do saque) seguem o rollout já afirmado no `team.md`. Neste trabalho o REAL roda só no validador Solana local, com o KMS simulado.

## Assumptions & Open Questions

None.
