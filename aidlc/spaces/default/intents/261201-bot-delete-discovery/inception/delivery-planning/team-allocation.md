# Alocação — Excluir bot e descoberta automática

Base: `bolt-plan.md` e `inception/practices-discovery/team-practices.md`.

Um **Bolt** é uma passada de construção sobre um pedaço do trabalho que termina em algo que roda. Uma **mob** é o grupo que constrói um Bolt junto. A Formação do Time foi pulada (projeto de um desenvolvedor só), então todos os Bolts são executados pelo agente desenvolvedor de IA (`aidlc-developer-agent`), com o fundador revisando nos pontos de controle e nos portões da CI.

| Bolt | Unit | Quem constrói | Quem aprova |
|---|---|---|---|
| B1 | U1 `u1-discovery-paper` | aidlc-developer-agent | fundador |
| B2 | U2 `u2-bot-deletion` | aidlc-developer-agent | fundador |
| B3 | U5 `u5-admin-filter` | aidlc-developer-agent | fundador |
| B4 | U3 `u3-real-discovery` | aidlc-developer-agent | fundador |
| B5 | U4 `u4-real-close-delete` | aidlc-developer-agent | fundador |

- Um Bolt por vez (Q4); como há uma só mob, não existe quadro de programa entre times.
- Os arquivos de `.github/workflows/` continuam só com o fundador; o spec `zz-` novo entra no `verify.sh` pelo fundador.

## Assumptions & Open Questions

None.
