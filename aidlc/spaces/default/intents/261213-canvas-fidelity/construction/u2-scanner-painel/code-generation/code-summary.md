# Resumo da geração de código — U2 `u2-scanner-painel`

Base: `code-generation-plan.md` e `unit-test-instructions.md` desta pasta (aprovados), `functional-design/rules.md` (BR1.1 a BR7.3 e a tabela "Casos afetados (BR6.1)"), `nfr-requirements/`, `nfr-design/`, `infrastructure-design/cicd-pipeline.md` e `inception/contract-design/contract-summary.md` (C1, C2, C6) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## O que foi construído

- **Busca no servidor (C1, C2).** `search` entra na lista fechada do `ScannerQueryParser`: o termo é aparado e só então validado (1 a 44 caracteres de `[A-Za-z0-9$._-]`), com mensagem fixa e sem o valor recebido; repetido, só a violação de hoje. Um termo inteiro Base58 de 32 a 44 caracteres também vale como mint exato. `TokenSearch` em `MarketListingQuery`, `ListingRequest` e `ScannerQuery` com o componente novo e os construtores de hoje mantidos. Na CTE `cand` do `JdbcMarketListingQuery`, `starts_with(lower(t.symbol), lower(:searchPrefix))` sem o símbolo `unknown`, mais `or t.mint = :searchMint` com mint; tudo com parâmetros ligados, sem `LIKE`, índice nem migração. O `filtersDigest` ganha `|search=…|mint=…` só com busca (sem busca, o digest de hoje, `140e4f1628954bce`, byte a byte). O `ScannerController` publica o parâmetro no OpenAPI, sem `pattern` nem `maxLength`; `openapi-guest.yaml` e `schema.d.ts` gerados de novo.
- **Busca na tela.** "Buscar token" (`type="search"`, sem `name`, primeiro campo), "Liquidez mínima (US$)", "Ordenar por", "Mais filtros" (botão nativo com `aria-expanded`/`aria-controls`, um `fieldset` com `legend` e os 6 campos) e "Aplicar". O termo vive só no estado da `ScannerScreen` (Q3 dos NFR): nunca no endereço, e um `search` que chegue no endereço sai por `router.replace`. Só a resposta do pedido mais recente muda a tela; um 429 suspende a releitura de 15 s até o `Retry-After` (60 s sem ele). Sem resultado: "Nenhum token encontrado para "<termo>"." com "Limpar busca", que lê sem busca e devolve o foco ao campo.
- **Scanner do canvas.** A tabela com as 7 colunas (Token, Preço, 24h, Tendência, Volume 24h, Liquidez, Cobertura) sob o h2 "Tokens", com a nota sobre "desconhecido"; Holders, Idade e Risco foram ao detalhe. O detalhe é um `aside` sempre presente (papel `complementary`, sem "Fechar"): sem token, só "Escolha um token na lista." e nenhuma chamada; com token, h2 com o símbolo, linha "fonte · horário", preço e variação, gráfico, os campos Liquidez, Volume 24h, Holders, Idade e Risco com `data-status`, o bloco do Indicador de hoje sem mudança e o link "Criar bot PAPER com este token" (`/bots/new?chain=…&mint=…`). Esc limpa a escolha e devolve o foco à linha, ignorado em campos de texto, em diálogos e com `defaultPrevented`.
- **Retorno do login (Q7).** O caminho exato `/bots/new` entrou em `GUEST_ROUTES`; o `BotCreate` guarda na origem só `chain` e `mint`, codificados.
- **Painel.** Ordem da prancheta `Main`: avisos (com "Fonte simulada ativa. Os dados de mercado não são reais."), os cartões por modo (com as duas linhas de rodapé da prancheta, nunca somados), o gráfico do P&L PAPER ao lado do cartão novo "Do scanner", e por fim o cartão de bots com "Pausar" e a contagem (Q4, desvio nº 22). O gráfico abre em 7D. O cartão "Do scanner" faz uma leitura `limit=4` em voo único por abertura; o fallback das fontes (5 s) reaproveita essa resposta, lê `limit=1` na hora se ela ainda está em voo, não lê de novo depois de um 429 e lê `limit=1` depois de outra falha. O primeiro foco vai ao título do primeiro cartão na ordem de leitura (os cartões por modo).
- **Carga (`charts`).** Mistura por `n` (metade sem busca, um quarto prefixo, um quarto mint, `minLiquidity` alternando dentro de cada tipo pela paridade de `floor(n / 4)`), prefixos fixos `CH`, `CH`, `PR`, `PR` e depois o termo tirado da primeira página, leitura do painel `limit=4` a cada 60 s, semente da busca (`market_observation` dos 100 `CHRT`, só `PRICE`), sonda do universo antes da medida (medida inválida abaixo de 5 100, 100 ou 5 000), recusa de `DURATION_S` abaixo de 270 s antes de qualquer semente e relatório com os p95 separados (lista, sem busca, com busca, `CH`, `PR`, painel, tendência), cruzamentos, menor total casado, termos e o universo.

## Desvios

1. **`pnpm` fora do PATH** (o mesmo desvio da U1): os comandos rodaram pelos binários de `apps/web/node_modules/.bin` (`jest`, `eslint`, `prettier`, `tsc`, `playwright`, `openapi-typescript`) e por `node scripts/check-api-types.mjs`; o Maven pelo `apps/api/mvnw`.
2. **"Seus bots" como tabela (BR5.4) não construída — volta ao fundador.** A premissa de que o painel "já lê" o P&L por bot é falsa: o painel lê bots, última ordem e reconciliação, mas não o P&L de cada bot. Montar a tabela com as colunas Modo e P&L exigiria uma leitura nova (C4 por bot ou uma rota nova), que o plano não prevê. O cartão ficou como hoje (lista com "Estado: …", "Pausar" e a contagem, Q4 e desvio nº 22), agora no fim da página; o título "Bots PAPER" e o selo "MODO PAPER (simulado)" ficaram porque o `u9-dashboard` (que não pode mudar, BR5.5) e testes Jest os leem. Decisão do fundador em 2026-12-14: (A), a lista de hoje fica como desvio novo nº 23, e a diferença vai à comparação lado a lado do fim do intent.
3. **Títulos dos cartões por modo.** Os títulos "Simulado · PAPER" e "Real · carteira do bot" do canvas não entraram: os blocos continuam "Resultado simulado" e "Resultado real" e a seção "Resultados por modo · desde o início", porque o `zz-paper-real-unico` (fora da tabela BR6.1, portanto sem ajuste previsto) e o `u9-dashboard` leem esses textos. Entraram as duas linhas de rodapé da prancheta. Vai à comparação lado a lado do fim do intent.
4. **`u4-discovery` com "Mais filtros".** O spec preenchia `scanner-filter-minHolders`, que agora fica dentro de "Mais filtros" (fechado sem valor no endereço). Um clique em `scanner-more-filters` antes do preenchimento confere o mesmo comportamento; o ajuste não estava na tabela BR6.1 e fica listado abaixo. O mesmo vale para a captura do foco do botão "Aplicar" (`e2e-captures`).
5. **Carga durante o envio (BR2.5).** A região da tabela continua no lugar com "Carregando a lista…" (`role="status"`, região viva educada) e o esqueleto de hoje; as linhas antigas não ficam visíveis durante a carga, como hoje. O detalhe mantém o último token.
6. **Teste do `ScannerScreen` mais rápido.** O auxiliar `searchFor` dos testes novos cola o termo (`userEvent.paste`) em vez de digitar tecla por tecla: com 88 caracteres, a digitação passava do tempo do Jest na suíte inteira. O comportamento conferido é o mesmo.

## Testes ajustados (política do canvas aprovado; nenhum caso apagado)

| Arquivo e caso | Ajuste | Regra |
|---|---|---|
| `e2e/u4-discovery/smoke.spec.ts` — "U4: filter, unknown counter, assessment panel and Esc back to the row" | clique em "Mais filtros" antes de `minHolders` (desvio 4); o símbolo vem direto de `#assessment-title` (o `replace(/^Avaliação de /, '')` saiu); depois do Esc, `assessment-detail` escondido, `assessment-empty` visível e o foco na linha | BR3.2, BR4.1, BR4.7 |
| `e2e/u1-walking-skeleton/smoke.spec.ts` — "F7: login, scanner list with source, time and unknown, and nonce replay refused" | escolhe linhas até o detalhe mostrar `assessment-holders` com `data-status="UNKNOWN"` e "desconhecido"; "24h" logo depois de "Preço" | BR3.1, BR4.2 |
| `e2e/canvas-fidelity-slice/slice.spec.ts` — "the common base of the canvas, in both themes…" | o mesmo ajuste de Holders; mais a busca de um começo de símbolo (o endereço sem `search=`), o estado sem resultado com "Limpar busca" e o `href` do link, só leitura, com as violações de CSP coletadas | BR4.2, BR2.4, BR6.2 |
| `e2e/u1-walking-skeleton/keyboard.spec.ts` | sem ajuste: o laço de até 30 Tabs tem agora menos paradas antes de `scanner-price-*` (5 campos do formulário à vista em vez de 9) | BR2.1, BR4.1 |
| `e2e/zz-pnl-chart/pnl-chart.spec.ts` — "the card opens on 1D with the line, the gap of the unknown hour and its legend" | confere 7D com `aria-pressed`, ativa "1D" e confere a lacuna e a legenda (título do caso sem mudança) | BR5.6 |
| `e2e/u9-dashboard/smoke.spec.ts` | sem mudança | BR5.5 |
| `e2e-captures/captures.spec.ts` | captura nova `W03-scanner-detalhe` (espera `assessment-detail`, dois temas); o foco do "Aplicar" parte de "Mais filtros" | BR6.3 |
| `AssessmentPanel.test.tsx` — "closes with "Fechar" and with Esc" | vira "Esc clears the choice and there is no "Fechar"": sem `assessment-close`, Esc chama o retorno uma vez, Esc com foco num `input` não chama | BR4.7 |
| `AssessmentPanel.test.tsx` — "is a labelled non-modal dialog next to the list" | vira "is a complementary region named by the token symbol, not a dialog" | BR4.1 |
| `AssessmentPanel.test.tsx` — os 7 casos de hoje | só o auxiliar de render (prop `token`) | BR4.1, BR4.2 |
| `AssessmentPanel.test.tsx` — casos novos | sem token ("Escolha um token na lista.", nenhuma chamada); link com `chain` e `mint` codificados; campos com `data-status` e "desconhecido" quando a linha sumiu; Esc ignorado em diálogo e quando já tratado | BR4.1, BR4.2, BR4.4, BR4.7 |
| `DataSourceNotice.test.tsx` e `token-price-detail.test.tsx` | só a prop `token` do `AssessmentPanel` | BR4.1 |
| `ScannerScreen.test.tsx` — "opens the panel without reloading the list and Esc gives the focus back to the same row" | o clique em `assessment-close` virou a escolha de outra linha (troca o detalhe sem nova leitura); depois do Esc, `assessment-detail` some, `assessment-empty` aparece, o foco volta à linha e ela perde `aria-selected` | BR4.3, BR4.7 |
| `ScannerScreen.test.tsx` — "is operable by keyboard: tab reaches the filters, the row buttons and the value cells" | primeiro Tab do formulário em `scanner-filter-search`; espera `assessment-detail` | BR2.1, BR4.1 |
| `ScannerScreen.test.tsx` — "shows loading only in the list area…", "shows unknown as text…", "reveals source, time and freshness…", "shows an unavailable risk as "--"…" | Idade, Risco e Holders conferidos no detalhe (`assessment-age`, `assessment-risk`, `assessment-holders`) depois de escolher a linha | BR3.1, BR4.2 |
| `ScannerScreen.test.tsx` — "puts "24h" right after the price and "Tendência" last…" | vira "… and "Tendência" right after it…": "Tendência" logo depois de "24h" e "Cobertura" por último | BR3.1 |
| `ScannerScreen.test.tsx` — 9 casos novos ("S3 token search") | busca no pedido e não no endereço; endereço com `search` ignorado; página seguinte com a busca; recusa no navegador (frase, 45 e 88 caracteres); 400 da busca e com `minLiquidity`; resposta antiga; 429; sem resultado com símbolo e com mint e "Limpar busca"; h2 "Tokens", nota e região do detalhe | BR2.2 a BR2.7, BR3.1 |
| `DashboardScreen.test.tsx` — "without data.status in 5 s, the sources come from the scanner list" | uma só chamada `listTokens({ cursor: null, limit: 4 })` na abertura; o aviso "Fonte A sem atualização" só aos 5 s, sem segunda chamada | BR5.8 |
| `DashboardScreen.test.tsx` — "the first focus goes to the title "Bots PAPER"; the cards by mode…" | vira "the first focus goes to the title of the first card, the cards by mode…": foco no h2 "Resultados por modo · desde o início"; o cartão de bots vem depois e ainda tem "MODO PAPER (simulado)" | BR5.7 |
| `DashboardScreen.test.tsx` — "announces only changes, joined within 2 s, and never the heartbeat" | o foco que não se move é o do título dos cartões por modo | BR5.7 |
| `DashboardScreen.test.tsx` — 3 casos novos | "Do scanner" (ordem, "desconhecido" por campo, sem link, sem tendência), 429 isolado com "Tentar de novo", aviso, rodapé sem soma, "Pausar", contagem e a ordem da prancheta | BR5.2 a BR5.8 |
| `dashboard-state.test.ts` — "reads the sources from the scanner list of one row…" | sem mudança; 5 casos novos de reaproveitamento (200, 503, 429, 500 e em voo aos 5 s) | BR5.8 |
| `PnlChartCard.test.tsx` — "opens on 1D, …" | vira "opens on 7D, …" | BR5.6 |
| `PnlChartCard.test.tsx` — "a change of period…", "with the screen open it reads again…", "a failure stays inside the card…" | a sequência e as leituras esperadas partem de 7D | BR5.6 |
| `origin.test.ts` | a lista esperada ganha `/bots/new`; aceitos `/bots/new` e `/bots/new?chain=solana&mint=<mint de teste>`; recusados novos `/bots/new/../admin`, `/bots/newx`, `/bots/new/3f2a`, `/bots/3f2a` (decisão Q7) | BR4.5 |
| `LoginScreen.test.tsx` | caso novo: volta a `/bots/new?chain=…&mint=…` intacto depois do login | BR4.5 |
| `bot-create-origin.test.tsx` (novo) | origem só com `chain` e `mint`, sessão ausente e expirada | BR4.5, NFR15.4 |
| `filters.test.ts`, `ScannerFiltersForm.test.tsx` (novo), `ScannerTable.test.tsx` (novo) | `validateSearch`, endereço sem `search`, "Mais filtros", campo sem `name`, envio cancelado, 7 colunas, "desconhecido", sem `style` | BR2.1 a BR2.4, BR3.1 a BR3.5 |
| API: `ScannerQueryParserTest`, `ScannerCursorTest`, `GuestOpenApiContractTest` (casos novos), `JdbcMarketListingQueryBuildTest` e `ScannerSearchIT` (novos) | busca, digest, contrato, SQL sem o termo, resultados conhecidos, `unknown`, isolamento, 400 | BR1.1 a BR1.9 |
| `scripts/load/load-test-charts.test.mjs` — "every person reads the list every 15 s and the trend once a minute…" | 270 s em vez de 120 s (o mínimo que mede `CH` e `PR`), as rotas da lista com busca e a do painel, e o limite de 60 leituras com a leitura do painel | BR7.1 |
| `scripts/load/load-test-charts.test.mjs` — "the scanner gates fail on a p95 above 1 s…" | o objeto do scanner ganha as leituras da busca, do painel, os cruzamentos e o menor total casado | BR7.2 |
| `scripts/load/load-test-charts.test.mjs` — 8 casos novos | mistura de 0 a 15, `CH`/`CH`/`PR`/`PR`, termos, semente, sonda, duração mínima, run de 270 s, portões | BR7.1 |

## Resultados locais

| Parte | Comando | Resultado |
|---|---|---|
| API, testes da Unit e listas fechadas | `./mvnw -Dtest='ScannerQueryParserTest,ScannerCursorTest,JdbcMarketListingQueryBuildTest,GuestOpenApiContractTest,U7ContractsTest,RouteRegistryTest,ScannerServiceTest,ScannerControllerTest' test` | 117 testes, 0 falhas (`U7ContractsTest` 6, `RouteRegistryTest` 9, `GuestOpenApiContractTest` 26, `ScannerQueryParserTest` 34, `ScannerCursorTest` 10, `JdbcMarketListingQueryBuildTest` 5) |
| API, integração (Testcontainers, Docker 29.9.2) | `./mvnw -Dit.test='ScannerSearchIT,ScannerListQueryIT,ScannerIT' -Dtest=none verify` | `ScannerSearchIT` 7 de 7 verdes (os 3 erros do primeiro run eram do próprio teste, que montava a query à mão; corrigido) |
| API, suíte inteira | `./mvnw verify` (Spotless, unidade, integração, JaCoCo 80%, enforcer, ArchUnit) | **não concluída na máquina local**: o processo foi interrompido pelo Claude Code por falta de memória no sistema (não é falha do comando) e não foi repetido; o JaCoCo 80% e a suíte inteira da API ficam provados pelo job `backend` da CI. O Spotless foi aplicado (`spotless:apply`) antes dos testes |
| `apps/web`, Jest com cobertura | `node_modules/.bin/jest --coverage` | 147 suítes, 1 808 testes verdes; linhas 95,07%, instruções 94,50%, ramos 88,15%, funções 91,69% |
| `apps/web`, lint, formatação e tipos | `eslint .`, `prettier --check .`, `tsc --noEmit` | sem erro |
| `apps/web`, contrato | `node scripts/check-api-types.mjs` (`check:api`) | `schema.d.ts matches openapi-guest.yaml` |
| Guardas e paridade | `theme.test.ts`, `font-guard.test.ts`, `prohibited-terms.test.ts`, `middleware.test.ts`, `real-lint.test.ts`, `lint-rules.test.ts` (web) e `apps/admin/src/lib/theme/parity.test.ts` | 222 + 23 testes verdes, sem mudança nesses arquivos |
| Carga | `node --test scripts/load/load-test-charts.test.mjs` e `node --test 'scripts/load/*.test.mjs'` | 20 e 149 testes verdes; `node --check scripts/load/load-test.mjs` sem erro |
| Casos do `verify.sh` | `playwright test --list` sobre as pastas do `verify.sh` | **111 testes em 32 arquivos** (referência 111) |

O `apps/admin` não foi tocado. O `verify.sh`, os specs de ponta a ponta e as capturas não rodaram na máquina local (a prova é a CI e o run do `captures` no fim do intent).

## Texto pronto para o fundador

Copiado de `infrastructure-design/cicd-pipeline.md` (seções 1 e 2). Nenhum workflow foi mudado pelo AI-DLC e nenhuma linha nova entra no `verify.sh` (a linha da fatia existe desde `9c55737`).

### 1. `.github/workflows/load-test.yml` — opção `charts` com a busca (pré-requisito do portão de carga no SHA final)

Logo antes da linha 26 (`name: load-test`), acrescente:

```yaml
# 261211-canvas-charts U1 to U3 and 261213-canvas-fidelity U2 (NFR5.1 to NFR5.6, NFR7.1): charts reuses the pnl seed
# of 20 people and seeds by SQL 1 000 more synthetic accounts, 100 synthetic tokens CHRT (24 h of 5-minute samples and,
# since U2, a current price observation that puts them in the scanner list) and 5 000 synthetic tokens PRCE in the list.
# After 60 s of warm-up, for 10 minutes (never less than 270 s), the people read the series of the P&L PAPER, the trend,
# the price series, the scanner list every 15 s (one read in four with a symbol prefix and one in four with a mint, half
# of them with minLiquidity; the fixed prefixes CH and PR are read first) and the dashboard card (limit=4) every minute.
# Gates: p95 at most 1 s for the list without search, with search, with CH, with PR and for the dashboard card, only 200
# answers, api and worker below 900 MB, and an INVALID MEASURE when the probe finds fewer than 5 100 tokens, 100 for CH
# or 5 000 for PR, or when no price pass that wrote more than one hour ended in the window. GC and heap are recorded
# without a gate. Publication with the token search needs a green charts run on the same SHA.
```

Na linha 32, troque:

```yaml
        description: Load scenario (u1, u4, u3, growth, u7, u7-jobs, u6, u5, legal, reacceptance, data-requests, real or pnl-by-mode)
```

por:

```yaml
        description: Load scenario (u1, u4, u3, growth, u7, u7-jobs, u6, u5, legal, reacceptance, data-requests, real, pnl-by-mode or charts)
```

Logo depois da linha 47 (`          - pnl-by-mode`), acrescente:

```yaml
          - charts
```

Nas linhas 59 e 60, troque:

```yaml
    # of 360 minutes, as before.
    timeout-minutes: ${{ inputs.scenario == 'real' && 75 || inputs.scenario == 'pnl-by-mode' && 90 || 360 }}
```

por (limite de **180 minutos** para o `charts`):

```yaml
    # of 360 minutes, as before. charts: the seeds of 261211-canvas-charts (the 2.9 million price samples take the
    # longest), 11 minutes of load and up to 65 minutes waiting for a writing pass of the P&L (100 to 140 minutes expected);
    # 180 leaves room for the search seeds and the universe probe of 261213-canvas-fidelity U2.
    timeout-minutes: ${{ inputs.scenario == 'real' && 75 || inputs.scenario == 'pnl-by-mode' && 90 || inputs.scenario == 'charts' && 180 || 360 }}
```

Este texto substitui os trechos do `load-test.yml` dos resumos das U1 a U3 do intent `261211-canvas-charts`. O run do portão: `gh workflow run load-test.yml --ref main -f scenario=charts`, com o `main` no SHA final do intent, antes da publicação.

### 2. `.github/workflows/ci.yml` — passo `node:test` do cenário de carga (proposta do NFR5.1)

No job `frontend`, logo depois da linha 87 (`        run: pnpm --dir apps/web exec jest --coverage`), acrescente:

```yaml
      # 261213-canvas-fidelity U2 (NFR5.1): the pure node:test cases of scripts/load (no server, no network, under 1 s).
      # The quoted glob is expanded by Node itself; a bare directory argument fails on Node 24.
      - name: Load scenario tests (node:test)
        run: node --test 'scripts/load/*.test.mjs'
```

Até o fundador aplicar o passo 2, a prova dos testes `node:test` é o run local acima (BR7.3).

## Prova do ponto de controle

O run verde do `ci` do commit (jobs `smoke` e `e2e`), com a árvore limpa fora dos registros do AI-DLC e o commit no remoto. O commit e o push são do fundador; nada foi commitado nesta geração.

## Dinheiro, segurança e jurídico

- Nenhum código do REAL, do ledger, do P&L, do TxSigner nem de dado pessoal mudou; PAPER e REAL continuam sem soma (os cartões por modo, o gráfico só PAPER e o cartão "Do scanner" só com dado de mercado).
- Segurança: o termo da busca nunca vai ao endereço, ao histórico, a log nem a métrica; no servidor é parâmetro ligado, sem `LIKE`; a mensagem do 400 é fixa. A CSP, as dependências e os testes de segurança que leem o código não mudaram. A única mudança num teste de segurança é o `origin.test.ts`, pela decisão registrada Q7 (`/bots/new` exato em `GUEST_ROUTES`).
- Risco aceito pelo fundador (Q3 dos NFR): uma chave de 32 bytes em Base58 colada no campo passa como mint e chega ao log de acesso do balanceador pela query do pedido; o app recusa frases com espaço e textos acima de 44 caracteres antes de qualquer pedido.
- Nenhum texto promete lucro; "desconhecido" nunca vira zero.

## Assumptions & Open Questions

- Desvio 2 (tabela "Seus bots" com Modo e P&L por bot): decidido pelo fundador em 2026-12-14: aceito como desvio nº 23.
- Desvio 3 (títulos "Simulado · PAPER" e "Real · carteira do bot"): vai à comparação lado a lado do fim do intent.
