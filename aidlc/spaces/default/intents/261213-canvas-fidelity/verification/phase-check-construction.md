# Verificação do fim da Construction

**Veredito: PASS com pendências aceitas.**
- As cinco Units estão construídas e testadas, com o ponto de controle de cada uma provado por um run verde do `ci`.
- As cinco revisões da Code Generation dão `READY`.
- Nenhum `GAP`, `ORPHAN` ou `reverse` sobra nos registros de rastreabilidade.
- O que falta de prova são as 22 metas `Unverified` do Build and Test. O fundador as aceitou como pendências dele ("Accept failure"), e nenhuma delas pede código.

O intent é de escopo `mvp` e não tem fase de operação. A publicação na AWS fica fora dele e espera os portões de `construction/ci-pipeline/quality-gates.md`.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- `construction/build-and-test/cross-unit-traceability.md`, inclusive o resultado do `aidlc engine sensor-traceability --stage build-and-test` registrado lá, `build-and-test-summary.md` e `test-results.md`.
- Os `code-generation/traceability.json` e `reviews/review-01.md` das cinco Units, contados nesta etapa por script só de leitura.
- `construction/ci-pipeline/ci-config.md` e `quality-gates.md`.

## Registros de rastreabilidade da Code Generation

| Unit | Linhas | OK | Deferred | N/A | GAP / ORPHAN | `reverse` | Revisão |
|---|---|---|---|---|---|---|---|
| `u1-base-comum` | 108 | 108 | 0 | 0 | 0 | vazio | `READY` |
| `u2-scanner-painel` | 147 | 139 | 5 | 3 | 0 | vazio | `READY` |
| `u3-resto-paper` | 116 | 112 | 3 | 1 | 0 | vazio | `READY` |
| `u4-real-web` | 98 | 97 | 1 | 0 | 0 | vazio | `READY` |
| `u5-admin` | 117 | 117 | 0 | 0 | 0 | vazio | `READY` |

As linhas `Deferred` dependem do run do `captures` com a revisão visual ou do run do `charts`. As `N/A` têm motivo no arquivo.

## Conferências

| Conferência | Resultado |
|---|---|
| Todas as Units construídas e testadas | sim. Pontos de controle: `ci` 49331050464 (U1), 49416331491 (U2), 49551928548 (U3), 49608280525 (U4) e 49656009821 (U5, `181d1de`). No SHA final: API 3 006 + 2 075, web 1 960, admin 835, TxSigner 261, Playwright 111 + 111, 0 falhas; web 95,09% e admin 92,98% de linhas; JaCoCo cumprido |
| Revisões sem achado em aberto | sim; as cinco dão `READY` |
| Portão FR/NFR/AC entre as Units | os 88 critérios e os FR1 a FR23 e NFR1 a NFR15 têm dono e alvo. O `sensor-traceability` dá `pass: false` só por itens cuja prova é um run do fundador: AC2.3.1 e FR10 (revisão visual), AC2.5.4 e NFR7 (`charts`), NFR3 e NFR4 (capturas). Nenhum item pede código, e todos estão entre as metas aceitas |
| Portões da CI rodam os comandos do Build and Test | sim, menos dois: `node --test 'scripts/load/*.test.mjs'` e `next build` + `check:bundle`. Os dois têm texto pronto (`ci-config.md`, itens b e c) e decisão nas Q1 e Q2 de `ci-pipeline-questions.md` |
| Metas sem verificação | 22 `Unverified` e 0 `Not Met`, todas aceitas pelo fundador como pendências dele |

## Pendências registradas e seus donos

| Pendência | Metas | Dono |
|---|---|---|
| Run do `captures` nos dois temas e revisão visual lado a lado | CAPTURES-RUN, VISUAL-REVIEW, U1-NFR4.2, U2 a U5 NFR4.3, U1 a U5 NFR11.1 | fundador, no fim do intent |
| Opção `charts` no `load-test.yml` (texto a) e run no SHA final | LOAD-GATE, U2-NFR5.3, U2-NFR5.4, U2-NFR7.1, U3 a U5 NFR7.3 | fundador, antes da publicação |
| Passo `node --test` no `ci.yml` (texto b) | LOAD-NODETEST-CI | fundador (Q1) |
| Passo `check:bundle` no `ci.yml` (texto c) | GUARD-BUNDLE | fundador (Q2, decisão de segurança em aberto) |
| Run do `zz-admin-default-filter` | E2E-ZZADMIN | fundador, antes da publicação |

- [ ] Aprovado pelo fundador

## Assumptions & Open Questions

- [assumption] As contagens de `traceability.json` foram feitas por script só de leitura nesta etapa. O brief não permite comandos `aidlc engine`. O resultado do engine que vale é o já registrado no `cross-unit-traceability.md`.
