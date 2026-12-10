# Avaliação das histórias de usuário — Reestilização v2

Base: `inception/requirements-analysis/requirements.md`, `inception/practices-discovery/team-practices.md`, a base de conhecimento do código (`business-overview.md`, `component-inventory.md`) e `user-stories-questions.md` (Q1 a Q3).

## Decisão

**Executar.**

## Justificativa

A mudança é toda de interface e atinge as 37 telas dos dois apps, usadas por duas personas com objetivos diferentes: o convidado do beta, no `apps/web`, e o fundador, no `apps/admin` (`business-overview.md`). As histórias dão a cada grupo de telas um critério de pronto que a pessoa consegue conferir nas capturas, nos dois temas. Esses critérios vão para os testes e para a revisão visual de cada parte.

## Fatores considerados

| Fator | Avaliação |
|---|---|
| Tipo de projeto | código existente (brownfield), troca de visual sem regra nova |
| Interface para o usuário | sim: todas as telas dos dois apps e um controle novo, o botão "Tema escuro" |
| Personas | duas: o convidado e o fundador |
| Complexidade | baixa por tela; o risco fica na base do tema (o contraste e o script sob a CSP) |
| Coordenação | um responsável só, mas com mudanças que só ele faz (o `verify.sh` e o `captures.yml`) |

## Onde as histórias ajudam mais

- **A base do tema:** o comportamento novo (o botão, a escolha guardada, a primeira pintura sem piscar) precisa de critérios exatos.
- **As telas:** cada grupo de telas ganha um critério de pronto que junta o visual nos dois temas, os 360 px e os specs sem mudança, que são as provas da revisão do fundador.
- **Os gráficos:** a história deixa claro quando um gráfico entra e quando fica para depois.

## Assumptions & Open Questions

None.
