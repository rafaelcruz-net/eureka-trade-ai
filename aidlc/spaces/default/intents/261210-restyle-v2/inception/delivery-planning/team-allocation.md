# Alocação dos Bolts — Reestilização v2

Base: `bolt-plan.md`, `delivery-planning-questions.md` (Q2, Q3), `inception/units-generation/unit-of-work.md` e `inception/practices-discovery/team-practices.md` (Way of Working: trabalho solo, revisão pelo fundador nos gates).

Um **Bolt** é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda e que o fundador aprova. Uma **mob** é o grupo que constrói o Bolt junto.

## Alocação

O escopo `mvp` não forma times. Todos os Bolts são construídos pelo agente de desenvolvimento (`aidlc-developer-agent`, IA), um de cada vez. O fundador é o revisor de todos e o único que faz as mudanças em `.github/workflows/` e nas linhas de spec do `scripts/verify.sh`.

| Bolt | Unit | Quem constrói | Quem revisa e aprova | Ações do fundador |
|---|---|---|---|---|
| 1 | U1 `u1-theme-base` | aidlc-developer-agent | fundador | spec novo no `verify.sh`; `timeout-minutes` 180 no `captures.yml`; revisão das capturas |
| 2 | U2 `u2-paper-screens` | aidlc-developer-agent | fundador | revisão das capturas |
| 3 | U3 `u3-real-screens` | aidlc-developer-agent | fundador | revisão das capturas |
| 4 | U4 `u4-admin` | aidlc-developer-agent | fundador | revisão das capturas do admin |
| 5 | U5 `u5-canvas-charts` | aidlc-developer-agent | fundador | revisão das capturas |

Há um time só, então não existe quadro de programa entre times.

## Assumptions & Open Questions

None.
