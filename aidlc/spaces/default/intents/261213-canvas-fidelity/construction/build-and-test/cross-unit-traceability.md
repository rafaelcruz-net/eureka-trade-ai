# Rastreabilidade entre as Units — Fidelidade ao canvas

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- O `code-generation/traceability.json` das cinco Units (586 linhas de cobertura) e o `inception/user-stories/traceability.json` (86 linhas: FR1 a FR23 e NFR1 a NFR15).
- `inception/user-stories/stories.md`: os 88 critérios de aceitação.
- O `test-results.md` e o `build-and-test-summary.md` desta pasta.

**Como foi montado.** O brief deste estágio pede que nenhum comando `aidlc engine` rode. Por isso esta conferência não vem do `aidlc engine sensor-traceability --stage build-and-test`. Ela foi feita direto sobre os `traceability.json` acima, com um script `node` só de leitura que:
- cruza os 88 critérios de `stories.md` com os `upstream_ids` das Units;
- lista toda linha diferente de `OK`.

O orquestrador pode rodar o comando do engine para confirmar a mesma conta.

## Veredito

**Falha.** Pela conta dos arquivos, todo requisito tem dono e alvo:
- os 88 critérios de aceitação (AC1.1.1 a AC5.4.1) estão nos `traceability.json` das Units, e nenhum ficou de fora;
- os FR1 a FR23 e os NFR1 a NFR15 da concepção chegam às histórias (86 de 86 `OK`).

O que falha é a prova: 7 linhas das Units continuam `Deferred`, e há critérios marcados `OK` cuja prova é um run que ainda não aconteceu. Esse run é o `captures` nos dois temas, com a revisão visual do fundador, ou o `load-test`. A lista está em "Elementos sem prova".

## Cobertura por Unit

| Unit | Critérios (AC) | Regras (BR) | NFR | Estado nos arquivos | Estado depois do Build and Test |
|---|---|---|---|---|---|
| U1 `u1-base-comum` | 33: AC1.1.1 a AC1.6.13 | 40 (BR1.1 a BR7.12) | 35 | 108 `OK` | código e testes verdes no `ci` 49331050464 e no SHA final; a prova visual e o tempo do `captures` estão pendentes |
| U2 `u2-scanner-painel` | 42: AC1.6.1 a AC1.6.13 e AC2.1.1 a AC2.5.4 | 48 (BR1.1 a BR7.3) | 57 | 139 `OK`, 5 `Deferred`, 3 `N/A` | o NFR3.2 está provado (`ci` 49416331491); faltam AC2.3.1, BR6.6, AC2.5.4 e NFR7.1 |
| U3 `u3-resto-paper` | 23: AC1.6.1 a AC1.6.13 e AC3.1.1 a AC3.3.3 | 59 (BR1.1 a BR9.7) | 34 | 112 `OK`, 3 `Deferred`, 1 `N/A` | o NFR3.2 e a parte de CI do AC1.6.6 e da BR9.7 estão provados (`ci` 49551928548); falta a parte das capturas |
| U4 `u4-real-web` | 16: AC1.6.1 a AC1.6.13 e AC4.1.1 a AC4.1.3 | 48 (BR1.1 a BR8.7) | 34 | 97 `OK`, 1 `Deferred` | o NFR3.2 está provado (`ci` 49608280525) |
| U5 `u5-admin` | 26: AC1.6.1 a AC1.6.13 e AC5.1.1 a AC5.4.1 | 55 (BR1.1 a BR12.10) | 36 | 117 `OK` | código e testes verdes no `ci` 49656009821; a BR9.3 ficou com o desvio nº 43 (opção A) |

Os critérios AC1.6.1 a AC1.6.13 são a régua comum. Eles aparecem nas cinco Units, e cada Unit os cumpre na própria parte. As linhas `N/A` são três da U2 e uma da U3:
- U2-NFR5.8: capacidade acima de 20 pessoas;
- U2-NFR5.11: nenhuma regra de alerta muda;
- U2-NFR6.8: métricas de hoje;
- U3-NFR7.3: portão da publicação sem mudança.

Todas têm justificativa no arquivo.

## Cobertura dos requisitos da concepção

| ID | Histórias e Units | Estado depois do Build and Test |
|---|---|---|
| FR1, FR2 (régua comum: igual à prancheta; estados que o canvas não desenha) | US1.6; as cinco Units | coberto; a igualdade às pranchetas depende da revisão visual |
| FR3 a FR6 (tipografia, moldura do web, "desconhecido", login) | US1.x; U1 | coberto e provado no Jest, na fatia `canvas-fidelity-slice` e no `ci` 49331050464; a igualdade às pranchetas `Estilo`, `WebNav`, `WebTop` e `Entrar` depende da revisão visual |
| FR7, FR8 (busca de token no servidor e na tela) | US2.x; U2 | coberto e provado: `ScannerSearchIT`, testes do parser e do digest, contrato, `ScannerScreen.test.tsx` e a fatia, verdes no `ci` |
| FR9 ("Criar bot PAPER com este token") | US2.x; U2 | coberto e provado: `AssessmentPanel.test.tsx`, `origin.test.ts`, `bot-create-origin.test.tsx` e a fatia (o `href`) |
| FR10, FR11 (scanner e painel no layout do canvas) | US2.x; U2 | coberto; a igualdade às pranchetas `Scanner`, `ScannerEscuro`, `Main` e `PainelEscuro` depende da revisão visual (AC2.3.1, BR6.6) e leva os desvios nº 22 e nº 23 |
| FR12 a FR18 (resto do PAPER: bots, assistente, detalhe, P&L, conta, convite, novo aceite e páginas legais) | US3.x; U3 | coberto e provado no Jest e nos specs ajustados; a igualdade às pranchetas depende da revisão visual (desvios nº 24 a nº 33) |
| FR19 (as cinco telas do REAL do web) | US4.1; U4 | coberto; o saque sempre à vista, o REAL desligado por padrão e os valores só por `money.ts` estão provados no Jest e no `verify.sh` (desvios nº 34 a nº 40) |
| FR20 a FR23 (moldura, entrada, telas e páginas legais do admin) | US5.x; U5 | coberto; os controles de LGPD estão caracterizados (52 combinações) e o motivo do kill switch REAL está na tela (desvios nº 41 a nº 43) |
| NFR1, NFR2, NFR3, NFR6, NFR8 a NFR10, NFR12 a NFR14 | as cinco Units | provado no `ci` e no `security` do SHA final |
| NFR4 (capturas e prova visual) | as cinco Units | sem prova: nenhum run do `captures` neste intent |
| NFR5, NFR7 (carga da busca e portão da publicação) | U2 (e o portão nas U3 a U5) | sem prova: nenhum run do `charts`; o NFR5.1 está verde só na máquina local |
| NFR11 (360 px nos dois temas) | as cinco Units | claro provado pelos specs de largura; escuro sem prova (capturas) |
| NFR15 (guardas que leem o código) | as cinco Units | `real-lint` e `lint-rules` provados no `ci`; o `guest-bundle-test.mjs` não roda em nenhum job (verde só na U4, local) |

## Elementos sem prova

1. **Revisão visual lado a lado e capturas nos dois temas.** Os IDs:
   - da U1: AC1.5.4 e AC1.6.6, na parte do tempo e da aprovação do run;
   - da régua comum: AC1.6.1, a lista de diferenças, e AC1.6.9, a parte do tema escuro;
   - da U2: AC2.3.1 e BR6.6 (`Deferred`);
   - da U3: a parte de capturas da BR9.7 (`Deferred`);
   - os critérios de "igual à prancheta" das Units: AC1.2.1, AC1.4.1, AC1.4.2, AC2.4.1, AC3.1.1, AC3.1.2, AC3.1.5, AC3.2.1, AC3.3.1 a AC3.3.3, AC4.1.1, AC5.1.1, AC5.1.2, AC5.1.5, AC5.2.1 a AC5.2.3, AC5.3.1, AC5.3.2 e AC5.4.1.

   O código e os testes deles estão verdes. O que falta é o run do `captures` e a aprovação do fundador, que acontecem uma vez só, no fim do intent (`project.md`, 2026-12-14).
2. **Portão de carga da busca**: AC2.5.4 e U2-NFR7.1 (`Deferred`), mais U2-NFR5.3 e U2-NFR5.4 e o NFR5.1 da concepção na parte "verde na CI". Faltam a opção `charts` no `load-test.yml`, o passo `node --test` no `ci.yml` e um run do `charts` no SHA final. Tudo isso é do fundador.
3. **AC1.6.13, a parte do `guest-bundle-test.mjs`.** O critério pede o teste verde "quando a CI roda", mas nenhum job o roda.
4. **O spec `zz-admin-default-filter` da U5**, mudado e não executado, por decisão do fundador.

## Assumptions & Open Questions

- [assumption] A conta acima foi feita sobre os arquivos, e não pelo comando do engine, por causa do limite do brief. Se o `aidlc engine sensor-traceability --stage build-and-test` der outra conta, vale a do engine, e este arquivo deve ser refeito a partir dela.

## Resultado do `aidlc engine sensor-traceability --stage build-and-test` (2026-12-15)

`pass: false`. Os itens sem cobertura são todos os que dependem das pendências do fundador já aceitas na decisão "Accept failure" (`test-results.md`):

| Item | Por quê | Pendência do fundador |
|---|---|---|
| AC2.3.1, FR10.1 a FR10.4 (pelo AC2.3.1) | comparação lado a lado do scanner (U2, `Deferred`) | run do `captures` e revisão visual |
| AC2.5.4, NFR7 (u2 NFR7.1) | run verde do cenário `charts` no SHA final (portão da publicação) | opção `charts` no `load-test.yml` e o run |
| NFR3 (u2, u3, u4 NFR3.2) | prova visual do ponto de controle pelo `captures` | run do `captures` |
| NFR4 (u5 NFR4.2) | capturas do admin nos dois temas | run do `captures` |

Nenhum item sem cobertura depende de código a escrever.
