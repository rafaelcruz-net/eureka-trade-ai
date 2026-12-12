# Alocação — Gráficos do canvas

Base: `bolt-plan.md`, `team-practices.md` (Way of Working) e o plano do intent, em que a formação de time foi pulada, porque o projeto é de um desenvolvedor só.

Neste arquivo, um Bolt é uma passada de construção sobre uma parte do trabalho que termina em algo que roda. Um mob é o grupo que constrói um Bolt junto. Aqui não há mob humano.

## Bolts e responsáveis

| Bolt | Unit | Quem constrói | Quem aprova | Ações só do fundador |
|---|---|---|---|---|
| B1 | U1 `u1-pnl-chart` | aidlc-developer-agent (IA) | o fundador, nos pontos de controle e nas aprovações | a linha do spec novo no `verify.sh` |
| B2 | U2 `u2-scanner-trend` | aidlc-developer-agent (IA) | o fundador | nenhuma além da revisão |
| B3 | U3 `u3-token-price-chart` | aidlc-developer-agent (IA) | o fundador | o `timeout-minutes` e o run do `captures`; o `load-test` completo |

## Regras de revisão

- Um time só e um responsável só: o quadro de vários times não se aplica.
- O fundador é o único revisor humano. Como trabalhamos sozinhos, não há revisão por outra pessoa, e cada mudança passa pelas aprovações do AI-DLC e pelos portões da CI (`team.md`).
- Só o fundador altera `.github/workflows/` e as linhas de spec do `verify.sh`. Os textos dessas mudanças saem prontos em cada Bolt.

## Assumptions & Open Questions

None.
