# Alocação — Novo visual do frontend

Base: `bolt-plan.md`, `delivery-planning-questions.md` (Q2), `inception/units-generation/unit-of-work.md` e `aidlc/spaces/default/memory/team.md` (Way of Working).

Um **Bolt** é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda. Uma **mob** é o grupo que executa um Bolt.

Este plano não forma times, porque o escopo `mvp` pula essa etapa. Todos os Bolts são executados pelo desenvolvedor do AI-DLC, com o fundador como responsável e revisor único nos pontos de controle e nos gates (`team.md`: "como trabalhamos sozinhos, não há revisão por outra pessoa no dia a dia").

| Bolt | Unit | Quem executa | Quem aprova |
|---|---|---|---|
| B1 | U1 `u1-web-foundation` | aidlc-developer-agent (AI) | fundador |
| B2 | U2 `u2-web-paper-screens` | aidlc-developer-agent (AI) | fundador |
| B3 | U3 `u3-web-real-screens` | aidlc-developer-agent (AI) | fundador |
| B4 | U4 `u4-admin` | aidlc-developer-agent (AI) | fundador |

- **Ordem:** um Bolt de cada vez (Q2).
- **O que só o fundador faz:**
  - acrescentar o spec novo da CSP ao `verify.sh`, porque as linhas de specs do `verify.sh` são dele;
  - pedir os commits;
  - aprovar as capturas.
