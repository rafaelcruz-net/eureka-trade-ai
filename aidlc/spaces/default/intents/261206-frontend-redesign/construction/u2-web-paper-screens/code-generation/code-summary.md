# Resumo do código — U2 `u2-web-paper-screens`

Base: `code-generation-plan.md` (passos 1 a 14), `unit-test-instructions.md`, `functional-design/` (BR2.1 a BR2.21), `nfr-requirements/`, `nfr-design/` (seção 1 do `security-design.md`), `infrastructure-design/` e `inception/contract-design/contract-summary.md` (C1, C3, C4).

Metodologia: `custom`. A U2 inteira fica nas "demais camadas": cada camada foi implementada e, em seguida, testada. Nenhuma regra de negócio, chamada à API, texto que os specs leem, rota ou `data-testid` mudou. Nada foi commitado.

## 1. Arquivos

Lista completa em `source-manifest.json`. Por grupo:

| Grupo | Arquivos |
|---|---|
| Classes compartilhadas (sem texto) | `src/components/screen-classes.ts` (novo: aviso com o visual do `Alert`, texto secundário, erro de campo, fieldset, títulos, pares rótulo e valor, ações, cores de sinal), `src/features/pnl/line-classes.ts` (novo: troca de cartões para tabela em 768 px) |
| Selo | `src/components/SimulatedBadge.tsx` (agora o `Badge` `simulated`, mesmo texto "◇ SIMULADO") |
| W4 lista de bots | `src/features/bots/`: `BotList` (tabela no `TableScroll`), `BotModeFilter`, `UndoToast`, `BotsShell`, `BotNotFound`, `DeleteBotDialog`, `RealCloseDialog` |
| W5, W6 criação | `BotCreate`, `BotWizard`, `ModeStep`, `SelectionStep`, `LimitFields`, `RealBotLimitsStep`, `RealDiscoveryAcceptance`, `RealConfirmDialog`, `EditSelectionDialog`, `Dialog` (o `Term` com classes do Tailwind) |
| W7 detalhe | `BotDetail` (cabeçalho, barra de atalhos e cinco partes em `Card`), `DetailShortcuts` (novo), `BotFilterPanel`, `LastCycleTokens`, `messages.ts` (textos `listTable` e `detailParts`) |
| W8 P&L | `src/features/pnl/`: `PnlScreen`, `PnlModeBlock`, `BotPnlLines`, `BotTradesTable`, `ComparisonView`, `LedgerList`, `ReconciliationPanel`, `PnlDeletedRow`, `ProratedLines`, `TradeHypotheses`, `PeriodSelector`, `SignedValue` |
| W9 conta | `src/features/account/AccountScreen.tsx`; `src/features/data-requests/`: `DataRequestsSection`, `DataRequestForm`, `DataRequestList`, `DataRequestDetail`, `AccessSummaryView` |
| W10, W11 convite | `src/features/auth/InviteScreen.tsx` |
| W12 novo aceite | `src/features/reacceptance/`: `ReacceptanceScreen`, `LegalSummary`, `TermsConsentBoxes`, `TermsStatusPanel` |
| W13, W14 termos e privacidade | `src/features/legal/`: `LegalPage`, `LegalDocument`, `RetentionTable`, `VersionHistory`, `DeploymentFields`, `RequestButton`, `LegalLoading` |
| CSS antigo | `src/app/legacy.css` (blocos sem uso removidos, seção 5) |
| Testes novos | `src/features/bots/DetailShortcuts.test.tsx` (12), `src/features/bots/WizardSteps.test.tsx` (7), `src/features/bots/BotListTable.test.tsx` (8), `src/features/pnl/SignedValue.test.tsx` (5), `src/features/legal/LegalLayout.test.tsx` (8), `src/app/durations.test.ts` (4), `e2e/zz-u2-screen-width/screen-width.spec.ts` (9 casos) |
| Teste ajustado | `src/features/data-requests/DataRequests.test.tsx` (seção 3) |

Nenhum pacote entrou: `package.json`, `pnpm-lock.yaml` e a lista fechada do `real-lint.test.ts` não mudaram. Nenhum componente novo em `src/components/ui`. Os arquivos de `.github/workflows/` e o `scripts/verify.sh` não foram tocados.

## 2. Decisões principais

- **Avisos:** os três avisos da lista de bots (`bots-disclaimer`, `bots-own-quantity-notice`, `bots-pnl-failed`) e o erro da lista são `Alert` com `AlertDescription`. Nos demais avisos de uma linha, `noticeClasses()` dá o mesmo visual do `Alert` (borda lateral com a cor do tom) sem trocar o elemento de hoje (`p` ou `div`) nem o papel (`alert`, `status`, `note`). Assim nenhum teste que lê a marcação precisou mudar.
- **Botões:** `className="secondary"` virou `buttonVariants({ variant: 'outline' })`, os botões primários ganharam `buttonVariants()` e os de excluir ou encerrar `destructive`. O elemento continua `<button>` nativo, com os `ref` de hoje.
- **Progresso do assistente:** o plano fala em "Passo N de M"; o texto de hoje é "Etapa N de 5: <nome>", e os specs `u5-bots-decision`, `zz-discovery-paper` e `zz-paper-real-unico` leem esse texto exato. O progresso continua sendo o texto de hoje, agora como o h2 do `Card` do passo (`data-testid="wizard-step"` e `bot-create-step`, `tabIndex=-1`). Ao avançar ou voltar, o foco vai para esse h2; o primeiro passo mostrado mantém o primeiro foco no h1. Os títulos internos dos passos (nome da estratégia, "Revisão", "Limites REAL da conta") viraram h3.
- **Detalhe do bot (Q1):** página única com `DetailShortcuts` (um `nav` "Partes do bot") e cinco `Card` com h2 (`bot-part-summary`, `-filters`, `-result`, `-limits`, `-activity`), na ordem e nas condições da tabela F3. Uma parte só aparece quando um item dela aparece, e o atalho segue a parte. Os títulos internos viraram h3, exceto "P&L do bot" e "Linhas do P&L", que continuam h2 porque o `BotDetail.test.tsx` lê o nível 2 (são também títulos do `/pnl`). Os controles (`bot-controls`) ficam no cabeçalho com os mesmos botões; a linha do modo (`bot-mode-line`) e os avisos ficam em Resumo.
- **Lista de bots:** as células "Modo" e "P&L" não repetem mais o rótulo "Modo:" e "P&L:" dentro da linha, porque o cabeçalho da coluna já o diz. Nenhum teste nem spec lê esse rótulo na lista.
- **P&L:** os blocos Simulado e Real são `Card` lado a lado a partir de `xl` (1280 px) e empilhados abaixo, sem soma. O `.pnl-modes` do `legacy.css` continua só para o cartão do painel (U1), porque o `dashboard-layout.test.ts` o lê. As linhas do bot e as cotas rateadas mantêm as duas marcações (cartões abaixo de 768 px, tabela a partir daí), agora pelas classes de `line-classes.ts`.
- **Termos e privacidade:** a coluna tem `max-w-[70ch]`; a partir de `xl` o artigo vira uma grade de duas colunas e o índice (o único `nav` filho) fica na segunda coluna, `sticky`, cobrindo todas as linhas. A ordem no DOM não muda (o índice continua antes das seções), então a ordem do teclado é a de hoje. Abaixo de 768 px o índice começa recolhido pelo botão, como hoje. A tabela de retenção fica num `TableScroll` e, abaixo de 768 px, empilha com os rótulos `data-label` (o spec `legal-documents` confere `display: block`).
- **Convite:** cartão centralizado com o logotipo, como o de entrar (`max-w-2xl`, por causa do texto dos termos). O logotipo não recebe foco, então a ordem do teclado é a de hoje.
- **Foco:** nenhum elemento das telas da U2 usa `outline-none` sem anel. Os h2 com `tabIndex=-1` deixam o contorno global aparecer; os h2 das seções dos termos mantêm o contorno ao receber foco pelo índice (`focus:outline-2 focus:outline-ring`, como a regra antiga).
- **Movimento:** os atalhos rolam com `scrollIntoView({ behavior })`: `smooth` sem preferência e `auto` com `prefers-reduced-motion: reduce`.

## 3. Testes

### Resultados

| Comando | Resultado |
|---|---|
| Jest da Unit (comando do `unit-test-instructions.md`) antes de qualquer mudança (passo 2) | 44 suítes, 557 testes verdes e 1 `todo` |
| Jest da Unit depois (o mesmo comando) | 50 suítes, 601 testes verdes e 1 `todo` |
| `corepack pnpm@10.18.3 --dir apps/web exec jest --coverage --coverageReporters=text-summary` (o `apps/web` inteiro) | 112 suítes, 1288 testes verdes e 1 `todo`; linhas 94,52% (6641/7026), comandos 93,95%, ramos 87,39%, funções 90,73%. Piso de 80% atendido, sem exclusão nova no `collectCoverageFrom` |
| `corepack pnpm@10.18.3 --dir apps/web exec eslint src/features/bots src/features/pnl src/features/account src/features/auth src/features/data-requests src/features/reacceptance src/features/legal src/app src/components e2e/zz-u2-screen-width` | verde |
| `corepack pnpm@10.18.3 --dir apps/web exec tsc --noEmit` | verde |
| `corepack pnpm@10.18.3 --dir apps/web exec prettier --check` (as mesmas pastas) | verde |
| `playwright test --list "spec.ts"` (pelo `node_modules/.bin/playwright` do app; o `exec playwright` do pnpm não acha o binário nesta máquina) | antes: 28 arquivos e 86 casos; depois: 29 arquivos e 95 casos (os 9 do spec novo) |
| `docker build --target build` do `apps/web/Dockerfile` | verde; tamanhos na seção 4. No CSS gerado conferi as classes arbitrárias novas (`content: attr(data-label) ": "`, `group-data-[open=false]:hidden`, `row-span-[99]`) |

### Testes escritos e não executados

- `e2e/zz-u2-screen-width/screen-width.spec.ts` (9 casos): **não executado**, só listado. A máquina local tem pouca memória para subir o ambiente do `verify.sh`, e o despacho pediu para não rodá-lo. Ele roda no `verify.sh` depois que o responsável acrescentar a linha (seção 6).
- Specs de hoje das telas da U2 (`u5-bots-decision`, `u7-ledger-pnl`, `u3-identity-access`, `legal-documents`, `reacceptance`, `data-requests`, `zz-paper-real-unico`, `zz-discovery-paper`, `zz-bot-deletion`): não executados pelo mesmo motivo. Nenhum foi alterado.

### Testes Jest ajustados (mesmo comportamento, só a marcação lida mudou)

| Teste | Ajuste | Motivo |
|---|---|---|
| `src/features/data-requests/DataRequests.test.tsx` ("renders a response with a script tag literally") | `toHaveClass('pre-wrap')` virou `toHaveClass('whitespace-pre-wrap')` | a classe antiga `pre-wrap` do `legacy.css` virou a classe do Tailwind; o teste continua conferindo que o texto mantém as quebras de linha como texto puro |

Nenhum outro teste de hoje precisou de ajuste: os testes de `BotList`, `BotModeFilter`, `UndoToast`, `DeleteBotDialog`, `RealCloseDialog`, `BotDetail`, `BotWizard`, do P&L, da conta, do convite, do novo aceite e dos termos passaram sem mudança.

### Testes novos por componente

`DetailShortcuts` e partes do `BotDetail` (12: nome do `nav`, Enter leva o foco ao h2, rolagem `smooth` e `auto`, alvo ausente, sem partes, sem `matchMedia`, sem `outline-none`, atalhos em DRAFT, VALIDATED, PAPER ativo e REAL, foco pelo teclado no detalhe), passos do assistente (7), lista de bots em tabela (8), `SignedValue` e `PnlAmountView` (5), leitura dos termos e privacidade (8), teste das durações (4).

## 4. Tamanho do JavaScript por rota ("First Load JS")

"Antes" é a tabela "depois" da U1 (commit `36c5bb6`). "Depois" vem do `next build` do estágio `build` do `apps/web/Dockerfile`, na árvore desta Unit.

| Rota | Antes (U1, 36c5bb6) | Depois (U2) | Variação |
|---|---|---|---|
| `/bots` | 182 kB | 185 kB | +1,6% |
| `/bots/[botId]` | 196 kB | 200 kB | +2,0% |
| `/bots/new` | 176 kB | 178 kB | +1,1% |
| `/bots/new/[botId]` | 181 kB | 184 kB | +1,7% |
| `/pnl` | 188 kB | 191 kB | +1,6% |
| `/conta` | 176 kB | 178 kB | +1,1% |
| `/convite` | 126 kB | 139 kB | +10,3% |
| `/convite/[codigo]` | 126 kB | 139 kB | +10,3% |
| `/novo-aceite` | 112 kB | 125 kB | +11,6% |
| `/termos` | 115 kB | 127 kB | +10,4% |
| `/privacidade` | 115 kB | 127 kB | +10,4% |
| Compartilhado por todas | 103 kB | 103 kB | 0 |

Nenhuma rota passou de 20%. O aumento de cerca de 12 a 13 kB em convite, novo aceite, termos e privacidade vem do `tailwind-merge` e do `class-variance-authority` (por `cn()` e `buttonVariants()`), que essas rotas sem a moldura ainda não carregavam; nas rotas com a moldura eles já vinham da U1, por isso o aumento ali é de 2 a 4 kB (o `Table`, o `Card` e o `DetailShortcuts`). As rotas fora da U2 ficaram como na U1, com `/` em 191 kB (+1,1%, o `SimulatedBadge` e o `PnlModeBlock` compartilhados com o painel).

## 5. `legacy.css`

Busca por cada classe nos atributos `className` de `src` (arquivos de produção). **Removidos** (sem uso): `.money-unknown`; `.totals` e `.hypotheses` (com as regras de `dt`/`dd` e o bloco de 767 px); `.ledger-groups` e `.ledger-groups > li`; `.term`, `.term-tip` e `.term:hover/.term:focus .term-tip`; `.wizard-steps`; todo o bloco das páginas legais (`.legal-page main`, `.legal-header`, `.legal-document .notice`, `.legal-document h2` e `:focus`, `.legal-toc`, `.legal-toc-toggle`, `.legal-toc-title`, `.button-link`, `.retention-table` e suas células, `.legal-deployment dt/dd`, `.legal-skeleton span` e o bloco de 767 px dessas classes); `.pre-wrap`; `.data-requests .card`; `.simulated-badge`; `.pnl-mode-block table, .bot-cards`; `.mode-step .mode-card[aria-disabled='true'] label`; `.bot-cards` e `.bot-card`; todo o bloco da U3 do intent `261121-paper-real-unico` (`.mode-filter fieldset`, `.period-selector fieldset`, `.mode-filter-options`, `.period-options`, `.mode-filter-option`, `.period-option`, as regras de `:focus-visible`, `.period-range`, `.pnl-lines-cards`, `.pnl-line-card` e `dl`/`dd`, `.prorated-summary`, `.pnl-nobot`, `.comparison-selects` e `.comparison-sides`, e o bloco de 767 px).

**Ficam para a U3:** os padrões do navegador por elemento (`h1` a `h3`, `p`, listas, `dd`, `strong`, `body`, `a`, campos, `main`, `button`, `button.secondary`, `button:disabled`, `fieldset`, `fieldset label`), usados pelas telas do REAL; `.notice`, `.notice-warning`, `.notice-error`, `.muted`, `.field-error`, `.visually-hidden` (telas do REAL, `LoginScreen`, `FeedbackDialog` e scanner da U1); `.value-unknown` (`MarketValueCell` e `AssessmentPanel` da U1); `.tag` (`BotsCard` do painel, U1); `.real-*` com o bloco de 767 px; `.pnl-modes`, `.pnl-modes > *` e o seu bloco de 767 px (o cartão de modos do painel e o `dashboard-layout.test.ts`).

## 6. Pedido ao responsável

Antes do commit, acrescentar ao fim da lista do `playwright test` no `scripts/verify.sh` o spec novo `e2e/zz-u2-screen-width`, **depois de `e2e/zz-real-close-delete`** (ele cria e apaga um rascunho na conta do smoke, por isso o prefixo `zz-` e a última posição). Os arquivos de `.github/workflows/` e o `scripts/verify.sh` não foram tocados.

## 7. Defeito D-U1-1 (teste instável), resultado da investigação

- **Caso:** run `47722627335` do `ci` (commit `36c5bb6`), job `e2e`, `zz-paper-real-unico` "at 360 px neither /pnl nor /bots scrolls sideways": `bots-list` não apareceu em 30 s em `/bots`. Passou no `smoke` do mesmo commit e na nova execução do `e2e`.
- **O que li:** o caminho de carregamento do `BotList` (lista e P&L por modo em paralelo, cada um com o seu `AbortController`; o filtro por modo pela URL; os estados carregando, erro e vazio) e o cliente da API (`src/lib/api/client.ts`).
- **O que não é a causa:** o `BotList` não trata erro como lista vazia (um erro mostra `bots-error` na hora); o filtro inválido de `?mode=` só troca o endereço uma vez; uma resposta cancelada (`RequestCancelled`) só é ignorada quando outra requisição a substituiu, e a substituta sempre põe o estado; a conta do smoke tem bots, então a lista não fica vazia.
- **Causa mais provável, fora do `BotList`:** o cliente da API espera 10 s por tentativa e repete um GET até 2 vezes em tempo esgotado (com 0,3 s e 0,6 s de espera), ou seja, até cerca de 31 s antes de mostrar o erro. O spec espera `bots-list` por 30 s. Se a API ficar lenta na hora (no job `e2e`, que roda depois dos outros seis, logo após as leituras de P&L do `/pnl`; o `project.md` já registra que um contêiner de 1 GB usa o GC serial e uma pausa da JVM derruba todas as leituras ao mesmo tempo), a tela fica em "Carregando os bots…" além dos 30 s, sem erro. Outra possibilidade, também fora do `BotList`, é a renovação da sessão por cookie falhar na troca de página e levar a tela para `/entrar`.
- **Evidência que falta:** o run não guardou captura nem trace do `e2e`, então não dá para escolher entre as duas. Nenhuma mudança foi feita no `BotList` nem no cliente (mudar o tempo de espera muda comportamento e está fora de uma troca de visual).
- **Proposta:** se o caso voltar, guardar o trace do job `e2e` (o `trace: 'retain-on-failure'` já existe; falta subir a pasta `test-results` como artefato no workflow, decisão do responsável) e as pausas do GC da API no mesmo intervalo. O defeito continua aberto e registrado.

## 8. Desvios do plano

- **"Passo N de M":** o progresso continua sendo o texto de hoje, "Etapa N de 5: <nome>", lido pelos specs (seção 2). Os testes conferem esse texto em cada passo.
- **Testes do `DetailShortcuts`:** 12 em vez de 5 a 8, porque os casos por estado do `BotDetail` ficaram no mesmo arquivo.
- **Teste das durações:** varre também os `.ts` (as classes compartilhadas ficam em `screen-classes.ts` e `line-classes.ts`), além dos `.tsx` pedidos.
- **Tabela de pedidos de dados:** entrou num `TableScroll` (`data-requests-scroll`, id novo), para a conta não rolar de lado em 360 px.
- **`playwright test --list`:** rodado pelo binário do `node_modules/.bin` do app; o comando com `pnpm exec` não acha o binário nesta máquina.
- **Passo 14:** capturas e conferência à mão pendentes (seção 9).
- **Defeito D-U2-1, corrigido:** no run do `ci` do commit `293ea3b`, o spec novo `zz-u2-screen-width` falhou no job `smoke` porque `/conta` rolava 141 px para o lado em 360 px. O DOM gravado no trace, medido em 360 px no Chromium, mostrou a causa: o texto `sr-only` "Ver detalhes" do cabeçalho da tabela de pedidos tem posição absoluta, e o `TableScroll` (U1) não era um bloco posicionado, então o texto escapava da rolagem da região e alargava a página. A correção põe `relative` no `TableScroll`, e o mesmo DOM passa a 0 px de rolagem. O teste de regressão é o `src/components/TableScroll.test.tsx` (classe `relative` na região), além do próprio spec de ponta a ponta.
- **Defeito D-U2-2, teste instável (aberto):**
  - **Falha:** no run `47753054925` do `ci` (commit `4278429`), o job `e2e` falhou uma vez em `e2e/legal-documents/smoke.spec.ts` ("Fazer um pedido" leads to the entry…). Em `/privacidade`, o localizador `site-footer` → `site-footer-terms-link` achou dois links iguais (strict mode).
  - **Outras execuções:** o mesmo caso passou no `smoke` do mesmo commit, e o job `e2e` foi rodado de novo.
  - **Hipótese:** o primeiro link não tem papel acessível, então provavelmente é a cópia escondida que o streaming do Next deixa enquanto troca o `loading.tsx` pela página. O spec teria lido a página no meio da troca.
  - **Pendência:** a hipótese não foi provada e nada mudou no código. O caso fica registrado como defeito para investigar com o trace, se voltar.

## 9. Evidências do ponto de controle

### Capturas (pendentes)

Pendentes: a máquina local não sobe o ambiente do `verify.sh` (memória), e o despacho pediu para não rodá-lo. Com o ambiente de pé, capturar com o Playwright em 1280 px e 360 px, em `code-generation/screenshots/`: W4 `/bots`, W5 `/bots/new`, W6 `/bots/new/[botId]`, W7 `/bots/[botId]`, W8 `/pnl`, W9 `/conta`, W10 `/convite`, W11 `/convite/[codigo]`, W12 `/novo-aceite`, W13 `/termos`, W14 `/privacidade`; mais um erro (`bots-error`), um vazio (`bots-empty`) e um `unknown` (`bots-pnl-<id>` com `data-status="UNKNOWN"`).

### Conferência à mão (lista para o fundador)

Em cada navegador (Firefox e Safari no computador; Chrome do Android e Safari do iPhone), abrir W4 a W14 e conferir:

1. Nenhum erro de CSP no console, inclusive ao abrir os diálogos de excluir, parar, editar limites, editar a seleção e o "Desfazer".
2. W4: tabela com nome, modo, estado, P&L e ações; em 360 px a tabela rola dentro da própria região e a página não rola de lado; os três rádios do filtro funcionam pelo teclado.
3. W5 e W6: cada passo num cartão, com "Etapa N de 5" no título; ao avançar e voltar, o foco vai para o título; rádios e caixas nativos (o seletor do sistema abre no celular).
4. W7: barra de atalhos abaixo do cabeçalho; cada atalho leva ao cartão e põe o foco no título; com "reduzir movimento" ligado, a rolagem é instantânea.
5. W8: Simulado (US$) e Real (SOL) lado a lado a partir de 1280 px e empilhados abaixo, nunca somados; ganho e perda com sinal e palavra.
6. W9 a W12: cartões com rótulos visíveis; convite centralizado; no novo aceite, links, caixas e botão nessa ordem pelo Tab.
7. W13 e W14: coluna de leitura estreita, índice ao lado e fixo durante a rolagem a partir de 1280 px, recolhido em 360 px; tabela de retenção empilhada em 320 px.
8. Foco visível (contorno amarelo) em todo controle pelo teclado.
