# Resumo do código da U3 (u3-resto-paper)

Intent `261216-web-canvas-fidelity`, parte B3: o resto do PAPER e as telas sem login, refeitos a partir das pranchetas, mais as leituras pequenas da API que essas telas pedem. Commit de partida: `1f4c274`.

## O que mudou

### API (`apps/api`)

- **Comparação com o período anterior (C2; BR3.1 a BR3.5).**
  - Domínio novo em `pnl.domain`: `PeriodTotals` (total de uma janela = retrato do fim menos o do início, em decimal exato), `PnlSnapshotTotal` (`Known` ou `Unknown` com o motivo `MISSING_SNAPSHOT`, `UNKNOWN_SNAPSHOT`, `BEFORE_HISTORY` ou `UNAVAILABLE`) e `PnlPeriodComparison`.
  - `JdbcPnlSnapshotStore.pointsAt` lê só os retratos das pontas das duas janelas numa consulta (`hour_start = any(...)`), mais o `firstSnapshotAt` de hoje (NFR8.18).
  - `PaperPeriodComparison` faz a leitura protegida (300 ms, savepoint e `statement_timeout`); uma falha ou um tempo-limite vira `UNAVAILABLE`, nunca zero, com o contador `pnl_period_comparison_unknown{reason}` e o log `pnl_period_comparison_read_failed` (NFR8.25).
  - `GET /api/v1/pnl` aceita `previousFrom` e `previousTo` na lista fechada; `PnlWindows.readPrevious` valida a janela anterior antes de qualquer leitura e responde 400 em `ProblemDetail` com o motivo (`PREVIOUS_WINDOW_INCOMPLETE`, `_INVERTED`, `_FUTURE`, `_TOO_LONG`, `_OUT_OF_RETENTION`) (BR3.3, NFR8.22). A comparação e o relatório rodam na mesma transação de leitura.
  - A resposta ganha `comparison` (opcional) com `current` e `previous`.
- **Ordens PAPER do período (BR3.6).** `LedgerReadModel.paperExecutionCount` faz uma única contagem agregada sobre `fill`, filtrada por tenant, pessoa, modo PAPER e janela (NFR8.19), com leitura protegida. `PaperOrdersQuery` devolve `Known(count)` ou `Unknown`, com o contador `pnl_paper_orders_unknown`. O bloco PAPER do `GET /api/v1/pnl/by-mode` ganha `paperOrders` (opcional).
- **Símbolo do token no ledger (BR3.8).** O ledger passa a ler a cadeia e o mint de cada lançamento; `LedgerTokenSymbols` lê os símbolos em lote, uma vez por página (NFR8.20), pela interface pública do `marketdata` (`MarketDataQuery.symbolsOfOrFail`). Cada lançamento ganha `tokenSymbol` (`KNOWN` com o símbolo ou `UNKNOWN`), ausente quando o lançamento não tem token.
- **Conta criada em (BR3.9).** `GET /api/v1/account` ganha `createdAt`, lido de `app_user.created_at` da própria pessoa (NFR8.27).
- **Contrato e listas fechadas.** `openapi-guest.yaml` gerado de novo (mudanças aditivas; só `createdAt` é obrigatório, NFR8.23). `NeverSumModesArchitectureTest` ganhou os tipos novos nas listas PAPER (NFR8.24). `RouteRegistryTest` e `U7ContractsTest` não mudam (não há rota nova).

### App (`apps/web`)

- **Kit do canvas, só do web** (`components/ui/canvas/`): `option-card`, `step-pills`, `segmented-radio-group` (rádios nativos escondidos à vista e focáveis, D3-5), `stat-card`, `rule-chip`, `simple-header`, e `components/ui/canvas-dialog.tsx` (raio 24, 28 px, a sombra `--shadow-dialog` do tema). Cada um tem o seu teste. A variável `--shadow-dialog` já existia nos dois `theme.css` (U1); nenhum token novo de tamanho entrou no `@theme`, então o `twMerge` não muda.
- **Bots (WebBots; BR3.10; Q1, D3-1).** h1 "Bots", o filtro de estado e o filtro por modo, o contador, "Criar bot", a lista com Nome, Modo, Estado, Seleção, P&L e Ações ("Abrir" ou "Retomar"); a exclusão saiu da lista e o aviso "Desfazer" continua nela.
- **Novo bot (WebBotNovo; BR3.11; D3-2).** As etapas em pílulas, os cartões de opção para o modo e a estratégia e o cartão de 880 px nas etapas 2 a 5.
- **Detalhe do bot (WebBot; BR3.7, BR3.12, BR3.13; Q4, Q13, D3-3, D3-12).** O cartão de estado com o selo, a linha da seleção e os comandos ("Editar limites", "Editar seleção" e "Excluir"); os quatro cartões de números; "Filtros em uso" ("Filtro padrão, versão N" e as regras em chips) ao lado de "Tokens do último ciclo" (Token, Liquidez e Holders); os diálogos no visual do canvas. Saíram a linha "Modo:", as partes Resultado, Limites e Atividade e as linhas do bot REAL.
- **P&L (WebPnl; BR3.14, BR3.15, BR3.23; Q5 a Q8, D3-4, D3-6).** Só PAPER: os períodos Hoje, 7 dias, 30 dias e Tudo no controle segmentado, "Comparar com o período anterior" (só Hoje e 7 dias), os quatro cartões (Realizado, Não realizado, Total do período com a linha do período anterior e Ordens PAPER), "P&L por bot" e "Ledger e conciliação" (o selo da última conciliação, a lista "quando · o que · valor" e "Ver mais"). Saíram o bloco REAL, a comparação de dois bots, "Ver por token", "Verificar agora" e as hipóteses. Cada troca de período cancela as leituras anteriores.
- **Conta (WebConta; BR3.16; Q9, D3-7).** Três caixas (Carteira, Conta criada em, Termos aceitos), a frase com os links, os pedidos com o contador e a lista "Tipo · Recebido em · Situação" com "Abrir". Saíram Provedor, Sessão, "ver/ocultar", a introdução e a ajuda do pedido.
- **Convite e página não encontrada (WebConvite; BR3.17; Q10, D3-8).** O cabeçalho simples, o cartão de 480 px, os links e o resumo dos documentos no lugar do texto inteiro, as duas caixas de hoje e os estados no aviso do canvas. `app/not-found.tsx` novo, com o mesmo cabeçalho e cartão.
- **Novo aceite (WebNovoAceite; BR3.18).** Coluna de 720 px, sem cartão externo nem rodapé, h1 32/700, os dois resumos com os links, as duas caixas, a frase de bloqueio e "Aceitar e continuar". O registro do aceite não muda.
- **Termos e privacidade (WebTermos; BR3.19; Q11, D3-9).** O cabeçalho simples com "Entrar", o índice "Nesta página" de 220 px, o artigo de 760 px com h1 36/700, todas as seções em caixas, o aviso de risco logo depois do resumo e os blocos jurídicos de hoje. O rodapé continua.
- Catálogo: os textos novos entram em `lib/i18n/messages.ts` e nos `messages.ts` de cada feature (NFR10.2). Tipos gerados de novo (`schema.d.ts`) e clientes em `guest-api.ts`.

### Admin (`apps/admin`)

- Só a lista fechada `WEB_ONLY_KIT_FILES` do `parity.test.ts` ganhou os arquivos novos do kit do web (NFR6.1). O `theme.css` do admin não mudou, porque a linha de `--shadow-dialog` já existia. O visual do admin não muda (NFR2.1).

### Carga (`scripts/load`)

- `U5_DASHBOARD_ROUTES` ganha `/api/v1/pnl` e `/api/v1/ledger`. A cada abertura do painel, a pessoa abre também a tela P&L com "7 dias" e a comparação: o bloco PAPER do `by-mode` com as ordens, o `GET /api/v1/pnl` com a janela anterior e a primeira página do ledger (`u5PnlCalls`).
- A semeadura cria 50 ordens PAPER preenchidas por bot PAPER da carga (`u5PaperFillsSql`) e 14 dias de retratos horários por pessoa (`u5SnapshotsSql`), antes da medida, e confere a contagem (`u5PnlSeedOf`).
- O relatório registra a duração, as pausas do GC (`u5GcOf` e `watchJvm`), o heap usado e o `EXPLAIN` da contagem das ordens PAPER de uma pessoa (`u5PaperCountPlanSql`), sem portão (NFR8.16).

## Step 3: os testes antes do código (núcleo financeiro)

`PeriodTotalsTest` (10 casos), `PaperPeriodComparisonIT` (6) e `PaperExecutionCountIT` (4) foram escritos antes da implementação dos Steps 4 e 5.

Primeira execução, sem as classes de produção: erro de compilação.

```
COMPILATION ERROR :
[ERROR] .../ledger/infra/PaperExecutionCountIT.java:[7,32] cannot find symbol
[ERROR] .../pnl/domain/PeriodTotalsTest.java:[5,45] package com.memetrade.pnl.domain.PeriodTotals does not exist
[ERROR] .../ledger/infra/PaperExecutionCountIT.java:[38,46] package PaperCountRead does not exist
```

Segunda execução, com os esqueletos que lançam `UnsupportedOperationException` e sem os parâmetros novos na rota:

```
Tests run: 4, Failures: 0, Errors: 4, Skipped: 0 <<< FAILURE! -- in com.memetrade.ledger.infra.PaperExecutionCountIT
Tests run: 10, Failures: 0, Errors: 10, Skipped: 0 <<< FAILURE! -- in com.memetrade.pnl.domain.PeriodTotalsTest
Tests run: 6, Failures: 5, Errors: 0, Skipped: 0 <<< FAILURE! -- in com.memetrade.pnl.web.PaperPeriodComparisonIT
Tests run: 20, Failures: 5, Errors: 14, Skipped: 0
```

As cinco falhas do `PaperPeriodComparisonIT` eram 400 `previousFrom/previousTo Unknown parameter`. Durante essa fase, o caso dos 31 dias voltou 401 porque o relógio avançava depois da entrada; o teste passou a fixar o relógio antes da entrada (correção do teste, não do requisito).

Depois dos Steps 4 e 5:

```
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- in com.memetrade.ledger.infra.PaperExecutionCountIT
Tests run: 10, Failures: 0, Errors: 0, Skipped: 0 -- in com.memetrade.pnl.domain.PeriodTotalsTest
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 -- in com.memetrade.pnl.web.PaperPeriodComparisonIT
Tests run: 20, Failures: 0, Errors: 0, Skipped: 0
```

## Resultados locais

| Verificação | Resultado |
|---|---|
| Testes da API focados (PeriodTotalsTest, PaperPeriodComparisonIT, PaperExecutionCountIT, PnlWindowsPreviousWindowTest, PnlWindowsTest, PnlRoutesU3IT, GuestOpenApiContractTest, RouteRegistryTest, U7ContractsTest, NeverSumModesArchitectureTest, PnlNoThirdNumberTest, AccountQueryServiceTest) | 115 passaram |
| Todos os `*ArchitectureTest` | passaram |
| `mvnw verify` da API (Spotless, unitários, integração, JaCoCo 80%, enforcer, ArchUnit) | incompleto: `spotless:apply` e a compilação passaram e os testes de unidade (surefire) deram `Tests run: 3037, Failures: 0, Errors: 0`; a fase de integração (failsafe) rodou sem nenhuma falha até o `LockOrderIT` e foi interrompida pelo Claude Code por falta de memória na máquina local, sem resultado final. Os ITs novos e os de lista fechada passaram nas execuções focadas acima. O `mvnw verify` completo fica com o job `backend` da CI deste commit |
| `apps/web`: `eslint .`, `prettier --check .`, `tsc --noEmit`, `check:api` | sem erro; `schema.d.ts matches openapi-guest.yaml` |
| `apps/web`: `jest --coverage` | 163 suítes, 2043 testes passaram; linhas 94,58% (piso 80%) |
| `apps/admin`: `eslint .`, `tsc --noEmit`, `check:api` | sem erro; `schema.d.ts matches openapi-admin.yaml` |
| `apps/admin`: `prettier --check .` | só um aviso num arquivo ignorado pelo git (`apps/admin/aidlc/.aidlc-sessions/*.binding.json`, criado pelo framework na máquina local); a CI não vê esse arquivo |
| `apps/admin`: `jest --coverage` | 52 suítes, 844 testes passaram; linhas 92,99% (piso 80%) |
| Listas fechadas do app (`prohibited-terms`, `real-lint`, `h1-guard`, `parity` e `theme` do admin, `theme.test.ts` do web) | passaram dentro das suítes acima |
| `node --test 'scripts/load/*.test.mjs'` | 164 testes passaram |
| `playwright test --list` nas 31 pastas do `verify.sh` | 112 casos em 33 arquivos |
| `scripts/verify.sh` | não roda na máquina local (regra do projeto); a prova é o run do `ci` do commit |
| `check:bundle` do convidado (precisa do build do Next) | não rodou na máquina local; roda no job `frontend` da CI |

Defeito encontrado e corrigido: no `jest --coverage` da suíte inteira, o caso "refuses a name of 61 characters after trimming and creates nothing" do `BotCreate.test.tsx` passou dos 5 s do Jest ao digitar 61 teclas (sozinho passava 3 de 3 vezes). O teste passou a colar o nome (`userEvent.paste`), conferindo a mesma recusa. Teste instável é defeito (team.md), por isso a correção.

## Casos de ponta a ponta (BR3.21, NFR5.2)

Referência no commit de partida `1f4c274`, com `playwright test --list` sobre as 31 pastas do `verify.sh`: **116 casos em 33 arquivos**. Depois da U3: **112 casos em 33 arquivos**. Nenhuma pasta nova; o `verify.sh` não muda.

Specs ajustados, sem mudar o comportamento conferido:
- `u3-identity-access` e `anonymization`: o convite espera o resumo dos documentos (`invite-doc-summary`) no lugar do texto inteiro; a versão dos termos é lida no link "Termos de uso (versão N)".
- `u5-bots-decision`: h1 "Bots"; o selo do modo no lugar da linha "Modo: Simulado".
- `u7-ledger-pnl`: "7 dias" pelo `pnl-period-LAST_7`, o bloco PAPER vazio, o ledger vazio ou só com o saldo inicial e o selo da conciliação. Saíram "Ver por token" e "Verificar agora" (Q6).
- `zz-bot-deletion`: a exclusão pelo detalhe do bot (o do rascunho também) e o "Desfazer" na lista; o caso confere que a lista não tem mais o botão de excluir.
- `zz-discovery-paper` e `zz-real-discovery`: "Filtro padrão, versão N" no detalhe; as colunas Token, Liquidez e Holders. O assistente continua com "Filtro padrão (versão N)".
- `zz-paper-real-unico`: a tela de P&L só PAPER (o bot REAL nunca aparece nela); h1 "Bots"; a largura de 360 px lida pelos cartões PAPER e pelos cartões do bot; o pedido do período com `market=PAPER`.
- `zz-real-close-delete`: o bot REAL excluído continua no bloco REAL do C4, conferido pela API; a tela de P&L não mostra o REAL.
- `zz-u2-screen-width`: o sinal de pronto do `/pnl` passa a ser `pnl-block-PAPER-cards`.
- Os demais specs da lista do plano (`reacceptance`, `legal-documents`, `data-requests`, `u4-admin-width`) não precisaram de ajuste: os `data-testid`, textos e estruturas que eles leem continuam.

Casos apagados, todos em `zz-paper-real-unico` (decisão do fundador, Q12, D3-10):

| Caso apagado | Função que saiu | Teste que continua cobrindo o risco obrigatório |
|---|---|---|
| U3 4. a tela do bot PAPER mostra o aviso do simulado | o bloco de P&L do bot com aviso (Q4) | separação REAL/PAPER: o novo "U3 3" confere o P&L de cada bot só na unidade do próprio modo; o aviso PAPER continua conferido em `/pnl` |
| U3 7. a comparação coloca dois bots da mesma estratégia lado a lado | a comparação de dois bots (Q7) | modos nunca somados: o caso do C4 ("C4 answers only the period and the two blocks…") e o `NeverSumModesArchitectureTest` |
| U3 9. em 360 px com dados montados: 12 rateios, "Sem bot" e duas páginas de linhas | o bloco REAL do P&L e as linhas do bot REAL (Q4, Q5) | largura de 360 px: "U3 8" e `zz-u2-screen-width`; P&L REAL por bot: o caso do C4 e os ITs da API |
| U3 10. "Desde o início" mostra a nota no lugar da tabela por token | "Ver por token" (Q6) | P&L com dado `unknown`: os testes Jest de `PnlScreen` e os ITs do relatório |

O antigo "U3 3" (linhas do bot REAL) foi reescrito como "U3 3. the screen of each bot shows its P&L only in the unit of its own mode". O arquivo de dados montados `e2e/zz-paper-real-unico/mounted-pnl-fixtures.ts` foi apagado porque só o "U3 9" o usava.

Os riscos obrigatórios desta área continuam cobertos: isolamento entre contas (`PnlRoutesU3IT`), separação REAL/PAPER e modos nunca somados (`NeverSumModesArchitectureTest`, `PnlNoThirdNumberTest`, o caso do C4 e "U3 3"), dado ausente como `unknown` (`PeriodTotalsTest`, `PaperPeriodComparisonIT`, `PnlRoutesU3IT`, `PnlScreen.test.tsx`), ledger sem edição (os testes do ledger de antes, sem mudança), exclusão de bot (`zz-bot-deletion` e os ITs de exclusão de antes).

## Casos Jest apagados (Q12) e ajustes

Arquivos apagados com as funções que saíram (55 casos): `ComparisonView.test.tsx` (13), `pnl-screen-state.test.ts` (10), `LedgerList.test.tsx` (10), `BotPnlLines.test.tsx` (9), `PnlScreenViews.test.tsx` (8) e `PeriodSelector.test.tsx` (5).

Nos arquivos que continuam, casos apagados porque a função saiu:
- `BotList.test.tsx`: "\"Excluir\" opens the dialog; MARKED shows the notice…", "a new deletion replaces the notice of the previous one", "a draft really deleted has no notice \"Desfazer\"" (exclusão pela lista, Q1); "\"Desfazer\" undoes the deletion…" foi adaptado ao aviso entregue pelo detalhe.
- `BotScreens.test.tsx`: "a refused resume says why and reloads the confirmed state" (o comando "Retomar" saiu da lista, Q1).
- `BotDetail.test.tsx`: os casos da parte Atividade e Limites ("rejections: a 404 of C21…", "a duplicate rejection…", "a rejection failure…", "shows the stale-data notice…", "a stale decision without observation time…", "with operations shows the trades table of U7…"), os do bloco de P&L do bot com linhas do REAL ("a REAL bot: one getBot, one C4…", "a PAPER bot: one C4 with market PAPER, the disclaimer…", "a bot without a line in C4 shows \"—\"", "a 404 of C5…", "an unavailable block of C4…", passados para o cartão de P&L quando o comportamento continua) e os onze casos das partes (`bot-part-*`: ids, foco, cartões vazios, ordem) (Q4, Q13).
- `AccountScreen.test.tsx`: "a version whose text is not available says so instead of showing nothing" ("ver/ocultar" saiu, Q9); os casos de Provedor, Sessão e "ver" foram trocados pelos casos das três caixas.
- `DataRequests.test.tsx`: "keeps the deadline of 15 days and the warning about secrets" foi trocado pelo caso do contador (a ajuda saiu, Q9).
- `InviteScreen.test.tsx`: os casos que liam o texto inteiro dos termos e do aviso de risco passaram a conferir o resumo e os links (Q10); nenhum caso apagado.
- `LegalLayout.test.tsx`: "keeps the text in a column of about 70 characters" passou a conferir o artigo de 760 px, o índice de 220 px e o aviso de risco depois do resumo.
- `theme.test.ts`: `features/bots/UndoToast.tsx` saiu da lista fechada da guarda das sombras (o aviso do canvas não tem sombra).

Ajustes que conferem o mesmo comportamento com o texto ou a estrutura do canvas: `BotListTable.test`, `BotModeFilter.test`, `LastCycleTokens.test`, `BotFilterPanel.test`, `WizardSteps.test`, `ReacceptanceScreen.test`, `PnlScreen.test` (reescrito, 19 casos) e `pnl-routes.test` (+2). Testes novos: os sete do kit, `pnl-period.test.ts` (6) e `app/not-found.test.tsx` (5).

## Desvios D3-1 a D3-12, como implementados

| Desvio | Implementação |
|---|---|
| D3-1 | `BotList`: h1 "Bots", colunas com Modo e o filtro por modo (`BotModeFilter` em controle segmentado sobre rádios nativos) |
| D3-2 | `BotCreate`: modo e estratégia modelo na etapa 1 em cartões de opção; `BotWizard`: etapas 2 a 5 no cartão de 880 px |
| D3-3 | `BotDetail`: "Editar limites" e "Editar seleção" no cartão de estado; todas as regras em chips em "Filtros em uso" |
| D3-4 | `PnlScreen`: só o cartão "Total do período" mostra "Período anterior (até a última hora cheia)" |
| D3-5 | `SegmentedRadioGroup`: rádios nativos focáveis, dirigidos por `check()`; desde o commit `a860439`, cada rádio cobre a própria pílula, transparente, em vez de `sr-only` (ver "Correções depois do primeiro push") |
| D3-6 | `PaperLedger`: "Ver mais" com o cursor da página seguinte |
| D3-7 | `DataRequestForm` e `DataRequestList`: contador de caracteres e "Abrir" com o detalhe |
| D3-8 | Convite e novo aceite: as duas caixas de hoje e a versão única; o registro do aceite não muda |
| D3-9 | `LegalDocument`: o conteúdo jurídico de hoje (retenção, local e encarregado, pedidos, histórico, aviso PAPER, versão antiga, não publicável) em caixas |
| D3-10 | Casos apagados listados acima |
| D3-11 | Nenhum run do `captures` nesta Unit; o run completo fica para o fim do intent |
| D3-12 | `LastCycleTokens`: Token, Liquidez e Holders, sem a coluna "Decisão" |

## Pontos para o fundador

- A ajuda do formulário de pedidos ("Não inclua frase secreta, chave privada nem senha.") saiu da conta por decisão Q9. A frase "Nunca pedimos sua frase secreta nem sua chave privada." continua no convite. Vale conferir se a retirada no pedido de dados é a intenção.
- Durante a Unit, duas mudanças de arquivo foram feitas por comando de shell (um ajuste no `PaperPeriodComparisonIT` e uma troca no `features/bots/Dialog.tsx`), contra a instrução de usar só as ferramentas de arquivo. O conteúdo foi conferido e passou nos testes; o resto foi feito pelas ferramentas de arquivo.

## Correções da validação manual

- 2026-12-20, achado do fundador com print, na tela `/bots`: (1) o filtro por modo ficava uns 26 px acima do filtro por estado, porque a linha "Mostrando N de M bots." ficava dentro do bloco dele e a barra alinha os itens pela base; a linha passa a ser um item próprio da barra, depois do filtro, e os dois controles se alinham; (2) sai da tela o aviso "O resultado simulado não garante o resultado real." (`bots-disclaimer`) e a chave `disclaimer` do catálogo dos bots; a tela de P&L continua com o aviso no bloco PAPER (vindo da API). Testes: os casos do `BotList.test.tsx` que esperavam o aviso passaram a conferir a ausência dele, e entrou o caso do alinhamento; o spec `e2e/zz-paper-real-unico` confere a ausência do aviso em `/bots` e continua conferindo o aviso na tela de P&L.
- 2026-12-20, pedido do fundador: na coluna "Modo" da lista de bots, o selo mostra só o texto ("SIMULADO" ou "REAL"), sem ícone; sai o "◇" do selo do simulado nessa coluna (`SimulatedBadge` ganhou `icon={false}`; nas outras telas o selo não muda). O selo REAL já era só texto. A cor e o texto continuam dizendo o modo. Teste novo no `BotList.test.tsx`.
- 2026-12-20, pedido do fundador com print: no passo "Modo do bot" do assistente (`/bots/new`), as opções mostram só o título ("Simulado" e "Real") e a explicação, sem os selos "◇ SIMULADO" e "REAL" (`ModeStep`); o selo do título do assistente (`wizard-mode-badge`) não muda. O nome acessível de cada rádio passa a ser só o título; teste do `ModeStep.test.tsx` ajustado.
- 2026-12-20, achado do fundador com print, depois da retirada dos selos: o rádio de cada opção ficava acima do centro do título (a grade do cartão alinha pelo topo e o selo antes dava outra altura à linha); o rádio passa a ficar centralizado na linha do título (`[&>input]:self-center`).
- 2026-12-20, pedido do fundador com print (o detalhe `/bots/{id}` ainda mostrava "◇ SIMULADO"): o selo do simulado (`SimulatedBadge`) perde o "◇" em todas as telas (detalhe do bot, assistente, lista e P&L), como o selo REAL; sai a propriedade `icon` do item anterior. A cor e o texto continuam dizendo o modo.

## Pendências

- Commit `d0d593b` em `main`, enviado ao remoto; o run `ci` 50144059345 dele ficou vermelho (ver "Correções depois do primeiro push"). A prova do ponto de controle passa a ser o run verde do `ci` do commit de correção `a860439` (jobs `smoke` e `e2e`, e o `backend` com o `mvnw verify` completo).
- O run do `captures` (todas as telas, nos dois temas) e a comparação com as pranchetas ficam para o fim do intent (D3-11, AC3.10.1).
- Antes da publicação, um run verde do cenário `u5` do `load-test` no mesmo SHA (NFR8.17), com a semeadura e as rotas novas desta Unit.

## Correções depois do primeiro push

O run `ci` 50144059345 do commit `d0d593b` ficou vermelho em dois jobs: `backend` (1 falha em 2127 testes) e `smoke` (5 falhas, 10 casos que não rodaram por estarem depois de uma falha no mesmo `describe` serial, 97 aprovados). A correção está no commit `a860439` em `main`, enviado ao remoto. Nenhum teste foi enfraquecido nem pulado, e nenhum spec de ponta a ponta mudou.

| Falha | Causa | Correção |
|---|---|---|
| `backend`: `AccountRouteIT.theFullAddressNeverLeavesAndRealModeIsAlwaysUnavailableWithoutAnyControl` (linha 151) | O teste confere a lista fechada de chaves da resposta de `/api/v1/account`, e a U3 acrescentou `createdAt` (BR3.9). | `createdAt` entrou na lista fechada esperada; o teste continua provando que o endereço completo nunca sai. As demais rotas que a U3 mudou (`/api/v1/pnl`, `/api/v1/pnl/by-mode`, `/api/v1/ledger`) passaram no `mvnw verify` completo do mesmo run, então nenhuma outra lista de chaves precisou de ajuste. |
| `smoke`: `e2e/u7-ledger-pnl/smoke.spec.ts:16` e `e2e/zz-paper-real-unico/paper-real-unico.spec.ts:401` (U3 2) | O rádio nativo de `SegmentedRadioGroup` e do `BotModeFilter` era `sr-only` (1 px, recortado) dentro do `<label>` da pílula; o ponto do clique caía no `<label>`, e o `check()` do Playwright esperou até o tempo-limite com "`<label>` intercepts pointer events". | O rádio passa a cobrir a pílula inteira (`segmentedRadioInputClasses`: `absolute inset-0 m-0 h-full w-full cursor-pointer appearance-none rounded-full opacity-0`), sobre o `<label class="relative ...">`; o clique e o `check()` chegam ao próprio rádio. O teclado (setas), o nome acessível pelo rótulo e o anel de foco na pílula (`has-[input:focus-visible]`) continuam iguais. O `BotModeFilter` usa a mesma constante. O `OptionCard` e o `ModeSelector` já usam rádios visíveis e não mudaram; nenhum outro rádio ou caixa `sr-only` existe no `apps/web`. |
| `smoke`: `zz-discovery-paper.spec.ts:116`, `zz-real-discovery.spec.ts:238` e `zz-real-close-delete.spec.ts:231` (rolagem lateral de 180 px em 360 px) | Na tela do bot, a tabela de "Tokens do último ciclo" tem `min-w-[480px]` dentro do `TableScroll`, mas o conteúdo mínimo dela subia até a coluna automática do grid da tela (`BotsShell`), que crescia para 540 px (16 + 20 + 480 + 20 + bordas); a página rolava 180 px. O rascunho (sem a tabela) passava, como no `zz-u2-screen-width`. O fechamento do REAL abre o diálogo sobre a mesma tela, por isso falhou com o mesmo valor. | O `BotsShell` passa a ter uma coluna `grid-cols-[minmax(0,1fr)]`, que nunca passa da largura do `main`, e a linha "Filtros em uso" / "Tokens do último ciclo" ganha `min-w-0`; a tabela rola dentro da própria região `TableScroll` (regra do projeto), e a página não rola para o lado. |

Testes Jest acrescentados: `segmented-radio-group.test.tsx` (o rádio não é `sr-only`, cobre a pílula, e o `<label>` é `relative` com o anel de foco; o caso "focáveis" passou a conferir `opacity-0` e `appearance-none` no lugar de `sr-only`), `BotModeFilter.test.tsx` (o mesmo, mais um clique que chega ao rádio) e `BotDetail.test.tsx` (em 360 px a tabela do último ciclo fica dentro da região, o `main` tem a coluna `minmax(0,1fr)` e a linha dos cartões e os cartões são `min-w-0`).

Conferências locais (na máquina com pouca memória, só comandos focados):

- `mvnw test-compile failsafe:integration-test failsafe:verify -Dit.test=AccountRouteIT -Djacoco.skip=true`: 10 testes, 0 falhas; `spotless:check` limpo.
- Jest focado no `apps/web` (`segmented-radio-group`, `features/bots` e `features/pnl`): 37 suítes, 430 testes aprovados.
- `eslint` (`src/components/ui/canvas` e `src/features/bots`), `prettier --check src e2e` e `tsc --noEmit` no `apps/web`: sem erro.
- `playwright test --list` sobre as 31 pastas do `verify.sh`: 112 casos em 33 arquivos (a referência da U3 continua).
- O kit compartilhado com o `apps/admin` não mudou (`segmented-radio-group.tsx` é só do web), então a paridade e o visual do admin não mudam.
- Os specs de ponta a ponta não rodaram na máquina local (regra do projeto); a prova é o run do `ci` do commit `a860439`.

### Segunda correção (commit `773d177`)

O run 50152584716 do `ci` de `a860439` ficou verde no `backend`, no `frontend`, no `admin`, no `contract` e no `txsigner`. No `smoke`, só o `u7-ledger-pnl` falhou: o spec esperava o estado vazio do bloco PAPER ("Nenhuma operação simulada neste período."), mas esse estado só aparece quando a conta não tem nenhum bot PAPER, e o smoke da U5, que roda antes com a mesma conta, deixa um bot PAPER sem operações. O spec passou a conferir o mesmo comportamento, nenhuma operação no período, pelo cartão "Ordens PAPER" com 0 e pelo total do período com US$ 0,00. Nenhum caso foi apagado; a contagem continua 112 casos em 33 arquivos.
