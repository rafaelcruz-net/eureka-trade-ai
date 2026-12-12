# Rastreabilidade entre as Units — Reestilização v2

Base: a saída de `aidlc engine sensor-traceability --stage build-and-test` sobre os `traceability.json` das cinco Units, e `test-results.md` e `build-and-test-summary.md` desta pasta.

## Veredito

**Falha.** A conferência marca 24 IDs como não construídos, todos os que as Units deixaram `Deferred`. A prova desses IDs não é código: são os specs de ponta a ponta, as capturas nos dois temas ou um intent futuro. Desses 24 IDs, alguns já têm prova e outros não:

- **Com prova agora:** a parte de tema claro dos critérios que pedem specs verdes e 360 px.
- **Sem prova:**
  - a parte de tema escuro desses critérios;
  - os critérios das capturas;
  - os três critérios dos gráficos, que ficam para um intent futuro.

## Cobertura por ID

| ID | Unit dona | Alvo | Estado depois do Build and Test |
|---|---|---|---|
| FR1.1 a FR6, NFR1, NFR2, NFR4, NFR6, NFR8 a NFR11, NFR13 | U1 a U4 | arquivos listados pela conferência (por exemplo, `apps/web/src/app/theme.css`, `apps/admin/src/features/layout/ThemeToggle.tsx`) | coberto |
| AC1.1.1 a AC1.6.1, AC1.6.3 a AC1.7.1 | U1 | arquivos do web listados pela conferência | coberto |
| AC1.6.2 | U1 | specs do `verify.sh` verdes sem mudança | provado: `verify.sh` e `ci` 48801887765 verdes |
| AC1.7.2, AC1.7.3 | U1 | run do `captures` em até 180 min e revisão do fundador | sem prova: `captures` sem run nos dois temas; o `timeout-minutes` ainda é 90 |
| AC2.1.1 a AC2.1.3, AC2.2.1, AC2.2.2, AC2.3.1, AC2.3.2 | U2 | telas e selos do PAPER | coberto |
| AC2.1.4, AC2.2.3, AC2.3.3, AC2.3.4 | U2 | specs verdes e 360 px nos dois temas | claro provado (`zz-u2-screen-width` e specs do PAPER verdes); escuro sem prova (capturas) |
| AC3.1.1 a AC3.1.4 | U3 | telas, `money.ts` e saque | coberto |
| AC3.1.5 | U3 | specs do REAL verdes e 360 px nos dois temas | claro provado (`real-ui`, `u3-real-csp`); escuro sem prova (capturas) |
| AC4.1.1 a AC4.2.3, AC4.3.1, AC4.3.2 | U4 | arquivos do admin listados pela conferência | coberto |
| AC4.2.4, AC4.3.3 | U4 | testes verdes e 360 px nos dois temas | claro provado (`u4-admin-width` e Jest do admin); escuro sem prova (capturas) |
| AC5.1.2 | U5 | conferência das séries e lista do intent futuro | coberto |
| AC5.1.1, AC5.1.3, AC5.1.4 | U5 | um gráfico com série da API | fora deste intent: nenhuma série na API de hoje (U5, BR1.2); fica para o intent futuro dos gráficos |
| FR7.1, FR7.2, FR7.3, FR8, FR9, FR10 | U1 a U4 | pelos critérios acima | parcial: a parte de tema escuro em 360 px depende das capturas |
| FR11 | U5 | pelos critérios da U5 | parcial: só a conferência; os gráficos ficam para o intent futuro |
| NFR3, NFR5 | U2, U3, U4 | specs de CSP e do `verify.sh` | provado no claro e na CI; os IDs ficaram `Deferred` nas Units só pela execução |
| NFR7, NFR12 | U1 a U4 | 360 px no escuro e tempo das capturas | sem prova: capturas |

## Elementos sem prova

1. **A parte de tema escuro dos critérios de 360 px** (AC2.1.4, AC2.2.3, AC2.3.3, AC2.3.4, AC3.1.5, AC4.2.4 e AC4.3.3; NFR7). Ela depende do run do `captures` nos dois temas.
2. **Os critérios das capturas** (AC1.7.2, AC1.7.3; NFR12). Dependem do mesmo run, que pede antes o `timeout-minutes` de 180 no `captures.yml`, mudança que só o fundador faz.
3. **Os critérios dos gráficos** (AC5.1.1, AC5.1.3, AC5.1.4). Ficam fora deste intent, pela regra FR11.

## Assumptions & Open Questions

None.
