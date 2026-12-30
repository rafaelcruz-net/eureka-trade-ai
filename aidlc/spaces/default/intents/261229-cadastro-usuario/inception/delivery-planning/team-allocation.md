# Alocação

## Sources

- Etapas anteriores, em `inception/`: `requirements.md`, `stories.md`, `mockups.md`, `components.md`, `unit-of-work.md`, `unit-of-work-dependency.md`, `unit-of-work-story-map.md`, `contract-summary.md` e `team-practices.md`.
- Respostas: `delivery-planning-questions.md`, Q1 a Q5.

Um Bolt é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda. A formação de time ficou fora deste escopo: há um desenvolvedor de IA e o fundador, que decide e aprova.

| Bolt | Quem constrói (planejado) | Quem aprova | O que o fundador faz à mão |
|---|---|---|---|
| B1 | aidlc-developer-agent (IA) | Fundador | Aplica no mesmo commit os valores de exemplo no `ci.yml` e, no `verify.sh`, as chaves, a linha do spec e a busca nos logs |
| B2 | aidlc-developer-agent (IA) | Fundador | Nada |
| B3 | aidlc-developer-agent (IA) | Fundador | Leva o rascunho ao advogado e traz a resposta; lê o resultado dos testes do Terraform |
| B4 | aidlc-developer-agent (IA) | Fundador | Nada |
| B5 | aidlc-developer-agent (IA) | Fundador | Aplica a linha do spec no `verify.sh`, no mesmo commit |
| B6 | aidlc-developer-agent (IA) | Fundador | Nada |
| B7 | aidlc-developer-agent (IA) | Fundador | Nada; depois dele, dispara e aprova o run do `captures` e dispara os três cenários de carga |

Em todo Bolt, o fundador aprova o plano de código e pede o commit e o push. Os Bolts andam em fila; não há trabalho a coordenar entre times.
