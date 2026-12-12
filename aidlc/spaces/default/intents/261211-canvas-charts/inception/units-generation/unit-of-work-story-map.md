# Mapa de histórias por Unit — Gráficos do canvas

Base: `inception/user-stories/stories.md` (US1.1 a US4.5), `unit-of-work.md` e `unit-of-work-dependency.md`.

| Story | Unit ID | Directory |
|---|---|---|
| US1.1 | U1 | u1-pnl-chart |
| US1.2 | U1 | u1-pnl-chart |
| US1.3 | U1 | u1-pnl-chart |
| US1.4 | U1 | u1-pnl-chart |
| US1.5 | U1 | u1-pnl-chart |
| US2.1 | U2 | u2-scanner-trend |
| US2.2 | U2 | u2-scanner-trend |
| US2.3 | U2 | u2-scanner-trend |
| US3.1 | U3 | u3-token-price-chart |
| US3.2 | U3 | u3-token-price-chart |
| US4.1 | U1 | u1-pnl-chart |
| US4.2 | U1; U3 | u1-pnl-chart; u3-token-price-chart |
| US4.3 | U1; U2; U3 | u1-pnl-chart; u2-scanner-trend; u3-token-price-chart |
| US4.4 | U1 | u1-pnl-chart |
| US4.5 | U3 | u3-token-price-chart |

## Histórias em mais de uma Unit

- **US4.2 (métricas):** a U1 cobre as métricas da passada do P&L, e a U3 as da passada de preço. A U2 não tem passada.
- **US4.3 (carga):** cada Unit acrescenta as próprias rotas ao cenário. A U1 cria o cenário com a série do P&L e a passada; a U2 acrescenta a lista e a tendência; a U3, a rota de preço.

## Ordem dentro de cada Unit

- **U1:**
  - US4.1, os retratos e a passada, com o teste antes do código;
  - US1.2, as regras do `unknown`;
  - US1.1, a rota e o cartão;
  - US1.4, o isolamento;
  - US1.3, os estados;
  - US1.5, a acessibilidade e o spec da fatia;
  - US4.4, os dados pessoais;
  - US4.2, as métricas;
  - US4.3, a carga.
- **U2:**
  - US2.1, a variação, com o teste antes do código;
  - US2.2, a tendência;
  - US2.3, a falha da tendência;
  - US4.3, a carga.
- **U3:**
  - US4.5, o preço horário e a passada, com o teste antes do código;
  - US3.1, a série e o gráfico;
  - US3.2, os estados;
  - US4.2, as métricas;
  - US4.3, a carga.

## Conferência de cobertura

- As 15 histórias têm Unit, e nenhuma ficou sem Unit.
- Cada Unit tem histórias:
  - **U1:** US1.1 a US1.5, US4.1, US4.2, US4.3 e US4.4;
  - **U2:** US2.1 a US2.3 e US4.3;
  - **U3:** US3.1, US3.2, US4.2, US4.3 e US4.5.

## Assumptions & Open Questions

None.
