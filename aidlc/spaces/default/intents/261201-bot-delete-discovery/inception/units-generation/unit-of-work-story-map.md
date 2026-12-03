# Mapa de Histórias por Unit

Base: `inception/user-stories/stories.md` e `unit-of-work.md`.

| Story | Unit ID | Directory |
|---|---|---|
| US1.1 | U1 | u1-discovery-paper |
| US1.2 | U1 | u1-discovery-paper |
| US1.3 | U1 | u1-discovery-paper |
| US1.4 | U1 | u1-discovery-paper |
| US1.5 | U1 | u1-discovery-paper |
| US2.1 | U2 | u2-bot-deletion |
| US2.2 | U2 | u2-bot-deletion |
| US2.3 | U2; U4 | u2-bot-deletion; u4-real-close-delete |
| US2.4 | U2 | u2-bot-deletion |
| US2.5 | U2 | u2-bot-deletion |
| US2.6 | U2 | u2-bot-deletion |
| US3.1 | U2 | u2-bot-deletion |
| US3.2 | U2 | u2-bot-deletion |
| US4.1 | U3 | u3-real-discovery |
| US4.2 | U3 | u3-real-discovery |
| US4.3 | U4 | u4-real-close-delete |
| US5.1 | U5 | u5-admin-filter |
| US5.2 | U5 | u5-admin-filter |
| US5.3 | U5 | u5-admin-filter |
| US5.4 | U5 | u5-admin-filter |

## Histórias em mais de uma Unit

- **US2.3** (saber por que não pode excluir e como resolver): U2 entrega a recusa, o diálogo e o encerramento PAPER; U4 entrega o encerramento REAL.

## Ordem dentro de cada Unit

- **U1:** filtro v1 no `discovery` → seleção no `decision` (testes antes) → criação com seleção vazia e ciclo no `bots` → telas M1, M2, M4, M10 → spec `zz-`.
- **U2:** regras de exclusão (testes antes) → marca, desfazer e atualização condicional → consulta de dono e 404 → leituras e P&L → encerrar PAPER → telas.
- **U3:** aceite do REAL → lista de bloqueio na seleção → telas M3 e M10.
- **U4:** ordens de encerramento REAL (testes antes de estados e idempotência) → regra de exclusão REAL → telas.
- **U5:** versão nova no `discovery` → rota do `administration` com recontagem → metas → métricas e alerta → tela M9.

## Verificação de cobertura

- Todas as 20 histórias (US1.1 a US5.4) estão atribuídas.
- Todas as 5 Units têm histórias.

## Assumptions & Open Questions

None.
