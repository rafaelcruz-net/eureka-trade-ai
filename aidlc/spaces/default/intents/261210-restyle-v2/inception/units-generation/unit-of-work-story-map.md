# Mapa de histórias por Unit — Reestilização v2

Base: `inception/user-stories/stories.md` (US1.1 a US5.1), `unit-of-work.md`, `unit-of-work-dependency.md`, `inception/domain-design/components.md` e `inception/requirements-analysis/requirements.md`.

## Mapa

| História | Unit ID | Diretório |
|---|---|---|
| US1.1 | U1 | u1-theme-base |
| US1.2 | U1 | u1-theme-base |
| US1.3 | U1 | u1-theme-base |
| US1.4 | U1 | u1-theme-base |
| US1.5 | U1 | u1-theme-base |
| US1.6 | U1 | u1-theme-base |
| US1.7 | U1 | u1-theme-base |
| US2.1 | U2 | u2-paper-screens |
| US2.2 | U2 | u2-paper-screens |
| US2.3 | U2 | u2-paper-screens |
| US3.1 | U3 | u3-real-screens |
| US4.1 | U4 | u4-admin |
| US4.2 | U4 | u4-admin |
| US4.3 | U4 | u4-admin |
| US5.1 | U5 | u5-canvas-charts |

## Histórias que cruzam Units

Nenhuma história é implementada por mais de uma Unit. Duas histórias valem para as Units seguintes, mas sem trabalho delas:
- **US1.7** (revisão pelas capturas): a U1 entrega o primeiro run nos dois temas e o critério de saída. Cada Unit seguinte roda o `captures` no fim da própria parte, como prova, sem código novo.
- **US1.2 e US1.3** (botão e script): a U4 repete esse comportamento no admin pela US4.1, que é dela.

## Ordem dentro de cada Unit

| Unit | Ordem |
|---|---|
| U1 | US1.1 (paletas e contraste) → US1.3 (script com o nonce) → US1.2 (botão) → US1.4 (fontes e selo) → US1.5 (kit e moldura) → US1.6 (entrar, painel, scanner) → US1.7 (primeiro run das capturas) |
| U2 | US2.1 → US2.2 → US2.3 |
| U3 | US3.1 |
| U4 | US4.1 (tema, script, kit e moldura do admin) → US4.2 → US4.3 |
| U5 | US5.1 |

## Conferência de cobertura

- As 15 histórias têm Unit: US1.1 a US1.7, US2.1 a US2.3, US3.1, US4.1 a US4.3 e US5.1.
- As 5 Units têm histórias: U1 tem 7, U2 tem 3, U3 tem 1, U4 tem 3 e U5 tem 1.

## Assumptions & Open Questions

None.
