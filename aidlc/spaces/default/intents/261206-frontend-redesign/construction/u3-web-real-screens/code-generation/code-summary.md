# Resumo do código — U3 `u3-web-real-screens`

Base: `code-generation-plan.md` (passos 1 a 8), `unit-test-instructions.md`, `functional-design/` (BR3.1 a BR3.15, seção F3 do `functional-spec.md`), `nfr-requirements/`, `nfr-design/` (seções 1 e 2 do `security-design.md`), `infrastructure-design/` e `inception/contract-design/contract-summary.md`.

Metodologia: `custom`. A U3 inteira fica nas "demais camadas": cada camada foi implementada e, em seguida, testada. Nenhuma regra de negócio, chamada à API, texto que os specs leem, rota, `data-testid`, `id` ou papel mudou. Os valores do REAL continuam saindo só de `features/real/money.ts`, e o saque continua visível e habilitado com o kill switch. Nada foi commitado.

## 1. Arquivos

Lista completa em `source-manifest.json`. Por grupo:

| Grupo | Arquivos |
|---|---|
| Classes compartilhadas do REAL (sem texto) | `src/features/real/components/real-classes.ts` (novo: `main` da área, título com o selo, lado âmbar do cartão, ladrilho, grade do saldo, campo e escolha) |
| Selo, avisos e estados | `RealBadge` (`Badge` `real`, mesmo "◆ REAL"), `PauseBanner` e `ReleaseStatus` (`Alert` `warning` com ícone), `RealErrorNotice` (`Alert` `destructive` com ícone), `OrderStateBadge` (`Badge` `state`, mesmo ícone e texto), `SigningBanner` (faixa do tema), `RealArea` (título, `main` e o aviso `real-unavailable` com ícone) |
| W15 a W20 | `OverviewScreen`, `ActivationScreen`, `DepositWithdrawScreen`, `ModeScreen`, `OrdersScreen` |
| Partes e diálogos | `RealPnlCard`, `ModeSelector`, `SolAmountInput`, `ConditionalsTab`, `FiscalExportPanel`, `MoneyConfirmDialog`, `SigningDialog`, `ConditionalDialog` |
| Região de rolagem | `src/components/TableScroll.tsx` (sem a classe `table-scroll`; marcada por `data-slot="table-scroll"`; aceita `className`) |
| Classes antigas fora do REAL | `LoginScreen`, `BotRow`, `BotsCard`, `ReconciliationLine`, `DashboardModeCards` e `layout.ts` (novo `DASHBOARD_PNL_MODES_CLASSES`), `FeedbackDialog`, `ScannerTable`, `ScannerFiltersForm`, `MarketValueCell`, `AssessmentPanel` |
| CSS | `src/app/globals.css` (camada base só de `@apply`), `src/app/legacy.css` (apagado) |
| Testes novos | `src/app/styles-guard.test.ts` (7), `src/features/real/real-look.test.tsx` (9), um caso novo em `src/components/TableScroll.test.tsx`, dois casos novos em `dashboard-layout.test.ts`, `e2e/u3-real-csp/real-csp.spec.ts` (6 casos) |
| Testes ajustados | `dashboard-layout.test.ts`, `PnlModeBlock.test.tsx`, `PnlScreen.test.tsx` (seção 3) |

Nenhum pacote entrou: `package.json`, `pnpm-lock.yaml` e a lista fechada do `real-lint.test.ts` não mudaram. Nenhum componente novo em `src/components/ui`; os ícones (`Pause`, `Hourglass`, `CircleAlert`, `TriangleAlert`, `Info`) vêm do `lucide-react` já usado. Os arquivos de `.github/workflows/` e o `scripts/verify.sh` não foram tocados por esta Unit (ver seção 6 sobre a mudança que apareceu no `verify.sh` durante a sessão).

## 2. Decisões principais

- **Avisos (BR3.3):** os avisos que são `div` (`PauseBanner`, `ReleaseStatus`, `RealErrorNotice`) viraram `Alert` com ícone `aria-hidden` e o texto de hoje, mantendo o papel (`status` ou `alert`) e o `data-testid`. Os ícones em texto "⏸" e "⏳" desses dois avisos foram trocados pelo ícone do `lucide-react` (`Pause`, `Hourglass`); o texto lido continua o mesmo. Os avisos que são `<p role="status">` (`real-unavailable`, `real-terms-pending`, `real-kill-switch`) usam `noticeClasses()` com ícone ao lado do texto; o `real-kill-switch` mantém o "⛔" de hoje como ícone.
- **Estado de uma ordem:** o `OrderStateBadge` é um `Badge` `state` (nunca `Alert`), com o ícone em texto de hoje (○, ◔, ✔, ⟳…), o nome do estado e, numa ordem ambígua, o valor reservado; ele quebra a linha (`whitespace-normal`) para não alargar o cartão em 360 px.
- **Título:** o h1 de W15, W16, W18, W19 e W20 tem `realTitleClasses` (escala do `pageTitleClasses`) com o `RealBadge` ao lado. O `main` da área mantém a largura de hoje (1080 px, `max-w-[67.5rem]`) e empilha as partes com `gap-6`.
- **Cartões:** cada bloco é um `CardSection` com o lado âmbar (`border-l-4 border-l-real`): limite, P&L REAL, os três passos da ativação, depósito, saque, modo e exportação fiscal. O saldo da W15 virou quatro ladrilhos (`realTileClasses`) numa grade que mostra quantas colunas de 220 px couberem e uma só em 360 px.
- **Saque (BR3.4):** o cartão de saque continua sempre renderizado; com o kill switch, o aviso aparece acima e o campo, "Sacar", "Sacar tudo" e "Vender tudo e sacar" continuam habilitados.
- **Ordens (BR3.6, BR3.7):** as abas próprias continuam (`tablist`, `tab`, `aria-selected`, setas e `data-testid` de hoje), com `buttonVariants({ variant: 'ghost' })` e o sublinhado `aria-selected:border-primary`; o `@radix-ui/react-tabs` não entrou. A tabela `real-orders-table` fica num `TableScroll` (`real-orders-scroll`, `data-testid` novo) com `hidden md:block`, e os cartões `real-orders-cards` têm `grid md:hidden`: só uma das duas aparece, no mesmo corte de 767 px de hoje. A tabela de condicionais também ficou num `TableScroll` (`real-exits-scroll`, `data-testid` novo).
- **Controles (BR3.8):** os rádios do modo e das condicionais e a caixa dos termos continuam nativos, com `nativeControlClasses`. Os campos de valor (`SolAmountInput`, os preços das condicionais) e as datas da exportação usam `Input` e `Label` do kit, que são o `<input>` e o `<label>` nativos.
- **Diálogos (BR3.2):** valor, destino e efeito em pares rótulo e valor (`definitionListClasses`), o valor em negrito e o destino em fonte mono; os botões com `buttonVariants` (`outline` para "Cancelar" e "Recusar"). Nenhum passo novo; foco inicial e devolução do foco como hoje.
- **Botões:** com a regra antiga de `button` descartada, todo `<button>` de `src` tem `buttonVariants` (o teste `real-look.test.tsx` confere todos os botões de W15, W18 e W19, inclusive os da moldura).
- **Painel (P&L por modo):** o `.pnl-modes` virou `DASHBOARD_PNL_MODES_CLASSES` em `layout.ts`: uma coluna abaixo de 768 px; a partir daí, `repeat(auto-fit, minmax(min(100%, 20rem), 1fr))`, o mesmo de hoje; nenhum bloco passa da coluna. Os dois blocos continuam separados, sem soma.
- **`TableScroll`:** a classe `table-scroll` (na lista de BR3.10) saiu; a região é marcada por `data-slot="table-scroll"`, como as partes do kit.
- **Teste de guarda (BR3.10):** lê os arquivos de `src` sem os comentários e olha os literais de `className`, os argumentos de `cn()` e de `cva()` e todo literal dos arquivos `*-classes.ts` (`screen-classes.ts`, `real-classes.ts`, `line-classes.ts`). Compara tokens inteiros com a lista de BR3.10 e com todo token que começa com `real-`. Ignora `data-testid`, `id` e o valor de `variant:`/`size:` do kit. Uma classe montada em tempo de execução escapa, como o desenho previu.

## 3. Testes

### Resultados

| Comando | Resultado |
|---|---|
| `corepack pnpm@10.18.3 --dir apps/web exec jest` antes de qualquer mudança (passo 2) | 113 suítes, 1291 testes verdes |
| `corepack pnpm@10.18.3 --dir apps/web exec jest src/features/real src/components` depois do passo 3, antes de qualquer ajuste | 26 suítes, 307 testes verdes: nenhum teste do REAL precisou de ajuste |
| `corepack pnpm@10.18.3 --dir apps/web exec jest --coverage --coverageReporters=text-summary` (o `apps/web` inteiro, no fim) | 115 suítes, 1310 testes verdes; linhas 94,59% (6735/7120), comandos 94,03%, ramos 87,40%, funções 90,73%. Piso de 80% atendido, sem exclusão nova no `collectCoverageFrom` |
| `corepack pnpm@10.18.3 --dir apps/web exec eslint src e2e/u3-real-csp` | verde |
| `corepack pnpm@10.18.3 --dir apps/web exec tsc --noEmit` | verde |
| `corepack pnpm@10.18.3 --dir apps/web exec prettier --check src e2e/u3-real-csp` | verde |
| `corepack pnpm@10.18.3 --dir apps/web run check:api` | verde ("schema.d.ts matches openapi-guest.yaml") |
| `apps/web/node_modules/.bin/playwright test --list "spec.ts"` | antes: 30 arquivos e 101 casos; depois: 31 arquivos e 107 casos (os 6 do spec novo). Sem o filtro `"spec.ts"` o Playwright tenta carregar o `e2e/support/test-wallet.test.ts` do Jest e lista 0 casos, por isso o filtro, como na U2 |
| `docker build --target build` do `apps/web/Dockerfile` (antes e depois) | verde; tamanhos na seção 4 |

### Testes escritos e não executados

- `e2e/u3-real-csp/real-csp.spec.ts` (6 casos): **não executado**, só listado. A máquina local tem pouca memória para subir o ambiente do `verify.sh`, e o despacho pediu para não rodá-lo. Ele roda no `verify.sh` depois que o responsável acrescentar a linha (seção 6).
- Specs de hoje das telas do REAL (`real-bot-wallet`, `real-swap`, `real-ops`, `real-ui`, `real-v1-exports`, `real-v2-exits`, `zz-real-*`, `zz-paper-real-unico`) e das telas da U1 e da U2: não executados pelo mesmo motivo. Nenhum foi alterado.

### Testes Jest ajustados (mesmo comportamento, só a marcação lida mudou)

| Teste | Ajuste | Motivo |
|---|---|---|
| `src/features/dashboard/dashboard-layout.test.ts` | deixou de ler o bloco `.pnl-modes` do `legacy.css` e passou a ler `DASHBOARD_PNL_MODES_CLASSES`; o caso antigo virou dois: uma coluna abaixo de 768 px e colunas de 320 px a partir daí; bloco que nunca passa da coluna, sem largura fixa nem `nowrap` | o `legacy.css` foi apagado; o teste confere o mesmo comportamento em 360 px nas classes que a tela usa |
| `src/features/pnl/PnlModeBlock.test.tsx` ("each table sits in its own region") | `closest('.table-scroll')` virou `closest('[data-slot="table-scroll"]')` | a classe antiga `table-scroll` saiu do `TableScroll`; o teste continua conferindo a região nomeada e focável em volta da tabela |
| `src/features/pnl/PnlScreen.test.tsx` ("the table by token scrolls inside its own named, focusable region") | o mesmo ajuste | o mesmo motivo |

Nenhum teste das telas do REAL, dos diálogos ou do painel precisou de ajuste.

### Testes novos por componente

- `styles-guard.test.ts` (7): o arquivo, os imports e a ordem de camadas; nada além das peças permitidas no `globals.css`; toda regra da base é `@apply` e as regras por elemento mantidas estão lá (sem `main` nem `button`); recusa de uma declaração escrita à mão; o detector acha a classe antiga em `className`, `cn()`, `cva()` e helper; ignora classes do tema, `data-testid`, `id`, nomes de variante e comentários; varredura de `src`.
- `real-look.test.tsx` (9): `RealBadge`; `PauseBanner` e `ReleaseStatus`; `RealErrorNotice`; `OrderStateBadge`; W15 (selo no h1, ladrilhos e cartões REAL); W18 com o kill switch (aviso com ícone, saque visível e habilitado); W19 (rádios nativos no fieldset do tema); W20 (tabela na região `hidden md:block` e cartões `grid md:hidden`); W20 (abas com papéis, seta e classes do tema).
- `TableScroll.test.tsx` (+1): `data-slot`, sem a classe antiga e com as classes da tela.

## 4. Tamanho do JavaScript por rota e do CSS

"Antes" e "depois" vêm do `next build` do estágio `build` do `apps/web/Dockerfile` (`docker build --target build`). "Antes" foi medido no commit `6fd45cd`, antes da primeira mudança em `apps/web`; "depois", na árvore final desta Unit.

| Rota | Antes (6fd45cd) | Depois (U3) | Variação |
|---|---|---|---|
| `/real` | 178 kB | 182 kB | +2,2% |
| `/real/ativacao` | 176 kB | 179 kB | +1,7% |
| `/real/carteira` | 103 kB | 103 kB | 0 |
| `/real/deposito-saque` | 175 kB | 179 kB | +2,3% |
| `/real/modo` | 174 kB | 177 kB | +1,7% |
| `/real/ordens` | 177 kB | 180 kB | +1,7% |
| `/` | 191 kB | 192 kB | +0,5% |
| `/scanner` | 180 kB | 182 kB | +1,1% |
| `/bots` | 185 kB | 186 kB | +0,5% |
| `/conta` | 178 kB | 179 kB | +0,6% |
| Compartilhado por todas | 103 kB | 103 kB | 0 |

Nenhuma rota passou de 20%. O aumento de 3 a 4 kB nas rotas do REAL vem do `Card`, do `Table`, do `Label` (Radix, já usado pela U2) e dos ícones do `lucide-react` que essas rotas ainda não carregavam.

**CSS gerado** (`.next/static/css/*.css`, um arquivo): antes 47.408 bytes (9.706 com gzip); depois 48.769 bytes (9.561 com gzip): +2,9% sem compressão e −1,5% com gzip. O desenho previa que o CSS diminuísse; ele ficou praticamente igual, porque as regras do `legacy.css` saíram e entraram as classes do Tailwind das telas do REAL (as grades, `md:hidden`, `md:block`, `aria-selected:` das abas e os ladrilhos). No CSS gerado conferi: nenhuma camada `legacy`, nenhum `.real-card`, `.notice` ou `.pnl-modes`; presentes `md:hidden`, `md:block`, `aria-selected:border-primary`, as grades `minmax(min(100%,13.75rem),1fr)` e `minmax(min(100%,20rem),1fr)` e a regra `select:not([class]),textarea:not([class])` da base.

## 5. `legacy.css` e classes antigas

### Classes trocadas por arquivo (busca em `src`)

| Arquivo | Classe antiga | Troca |
|---|---|---|
| `features/real/components/RealArea.tsx` | `real-area`, `notice` | `realMainClasses`; `noticeClasses()` com ícone `Info` |
| `features/real/components/RealBadge.tsx` | `real-badge`, `real-badge-icon` | `Badge` `real` |
| `features/real/components/PauseBanner.tsx` | `notice notice-warning` | `Alert` `warning` + `Pause` |
| `features/real/components/ReleaseStatus.tsx` | `notice notice-warning` | `Alert` `warning` + `Hourglass` |
| `features/real/components/RealErrorNotice.tsx` | `notice notice-error`, `muted` | `Alert` `destructive` + `CircleAlert`; `mutedText`; "Tentar de novo" com `buttonVariants` |
| `features/real/components/OrderStateBadge.tsx` | `order-state order-state-*` (sem CSS), `muted` | `Badge` `state`; `text-muted-foreground` |
| `features/real/components/SigningBanner.tsx` | `real-signing-banner`, `visually-hidden` | classes da faixa do tema; `sr-only`; "Ver" com `buttonVariants` |
| `features/real/components/RealPnlCard.tsx` | `real-card`, `muted`, `real-positions` | `CardSection` + `realCardClasses`; `mutedText`; `dividedListClasses` |
| `features/real/components/SolAmountInput.tsx` | `field`, `muted`, `field-error` | `realFieldClasses`, `Label`, `Input`; `mutedText`; `fieldErrorText` |
| `features/real/components/ModeSelector.tsx` | `muted` | `fieldsetClasses`, `legendClasses`, `nativeControlClasses.radio`, `text-muted-foreground` |
| `features/real/components/MoneyConfirmDialog.tsx` | `dialog-actions`, `secondary` | `dialogActionsClasses`; `buttonVariants({ variant: 'outline' })` |
| `features/real/components/SigningDialog.tsx` | `dialog-actions`, `secondary` | o mesmo |
| `features/real/components/ConditionalDialog.tsx` | `muted` | `mutedText`, `noticeClasses`, `fieldErrorText`, `Label`, `Input`, `nativeControlClasses.radio` |
| `features/real/components/ConditionalsTab.tsx` | `real-table`, `visually-hidden` | `TableScroll` + `Table` com `plainTableClasses`; `sr-only` |
| `features/real/components/FiscalExportPanel.tsx` | `muted` | `CardSection`, `mutedText`, `Label`, `Input` |
| `features/real/screens/OverviewScreen.tsx` | `real-grid`, `real-card`, `muted` | `realGridClasses`, `realTileClasses`, `CardSection`; `mutedText` |
| `features/real/screens/ActivationScreen.tsx` | `real-area`, `notice`, `muted`, `real-terms-text`, `mono`, `secondary` | `realMainClasses`, `noticeClasses()` com ícone, `mutedText`, caixa de rolagem do tema, `font-mono`, `buttonVariants` |
| `features/real/screens/DepositWithdrawScreen.tsx` | `notice notice-warning`, `real-card`, `mono`, `secondary`, `muted`, `dialog-actions` | `noticeClasses('warning')` com ícone, `CardSection`, `font-mono`, `buttonVariants`, `mutedText`, `actionsClasses` |
| `features/real/screens/ModeScreen.tsx` | `muted` | `CardSection`, `mutedText`, `noticeClasses` |
| `features/real/screens/OrdersScreen.tsx` | `real-orders-table`, `real-orders-cards`, `real-card`, `mono`, `secondary` | `TableScroll` (`hidden md:block`) + `Table`; `grid md:hidden`; `realTileClasses`; `font-mono`; `buttonVariants` |
| `components/TableScroll.tsx` | `table-scroll` | `data-slot="table-scroll"` |
| `features/auth/LoginScreen.tsx` | `muted` | `text-muted-foreground` |
| `features/dashboard/BotRow.tsx` | `muted` (2) | `text-muted-foreground` |
| `features/dashboard/BotsCard.tsx` | `tag` | removida (o `Badge` `simulated` já dá o visual) |
| `features/dashboard/ReconciliationLine.tsx` | `muted` (2) | `text-muted-foreground` |
| `features/dashboard/DashboardModeCards.tsx` | `pnl-modes` | `DASHBOARD_PNL_MODES_CLASSES` |
| `features/feedback/FeedbackDialog.tsx` | `field-error` (2), `dialog-actions` | removidas (`text-destructive` já estava); `DialogFooter` com `flex-wrap` |
| `features/scanner/ScannerTable.tsx` | `muted` | removida (o `TableCaption` já é `text-muted-foreground`) |
| `features/scanner/ScannerFiltersForm.tsx` | `field-error` | removida (`text-destructive` já estava) |
| `features/scanner/MarketValueCell.tsx`, `AssessmentPanel.tsx` | `value-unknown` | removida (o `Badge` `unknown` já dá a cor e o itálico) |

### Regras por elemento

**Levadas ao `@layer base` do `globals.css`, só com `@apply`:** `body` (`leading-normal`, junto com a regra da U1); `h1`, `h2`, `h3` (escala do tema: `text-2xl`, `text-lg`, `text-base`, `font-semibold`, sem margem); `p`, `dl`, `ul`, `ol`, `table` (`my-4`, o espaço de 1em de hoje); `ul`, `ol` (`pl-10`, `list-disc`, `list-decimal`); `dd` (`ml-10`); `strong`, `b`, `th` (`font-bold`); `a` (`text-primary underline underline-offset-4`); `select` e `textarea` sem classe (as classes de `fieldClasses`, e `textarea` com `min-h-20`); `fieldset` (`rounded-md border border-border px-4 py-3`); `fieldset label` (`ml-2`). As regras de `html` e `:focus-visible` da U1 continuam.

**Descartadas:** `main` (`padding` e `max-width`, e o `padding` de 16 px abaixo de 768 px): a `main` das telas com sessão vem do `AppShell` e a das páginas legais do `LegalPageView`. `button`, `button.secondary` e `button:disabled`: todo `<button>` tem `buttonVariants` (a busca em `src` não acha nenhum `<button>` sem ele). `input` sem classe: nenhum `<input>` de `src` fica sem classe (os do REAL usam `Input` ou `nativeControlClasses`), então a regra não foi levada; o inventário F3 só pedia `select` e `textarea`. Todas as classes (`.notice*`, `.muted`, `.field-error`, `.visually-hidden`, `.value-unknown`, `.tag`, `.real-*`, `.pnl-modes`) e os blocos de 767 px saíram com o arquivo.

A ordem de camadas virou `@layer theme, base, components, utilities;`, o `@import './legacy.css'` saiu e o `src/app/legacy.css` foi apagado.

## 6. Pedido ao responsável

- **Spec novo:** acrescentar `e2e/u3-real-csp` ao `playwright test` do `scripts/verify.sh`, **logo depois de `e2e/real-v2-exits`**. O spec só lê (nada é confirmado e o modo da conta não muda), por isso a pasta não tem `zz-`; a ordem real vem do nome (`u3-` depois de `real-` e antes de `zz-`).
- **Pendência da U4:** a linha `e2e/u4-admin-width` já aparece no `verify.sh` da árvore de trabalho, depois de `e2e/u8-admin-feedback`, como mudança não commitada que surgiu durante esta sessão (não foi feita por esta Unit). Falta só o commit dela.
- **`e2e/zz-admin-default-filter`:** a pasta existe no `apps/web/e2e`, mas não está na lista do `verify.sh`, então ela não roda no `smoke` nem no `e2e`. Decidir se ela entra (no fim da lista, pelo prefixo `zz-`) ou se fica de fora de propósito.

## 7. Desvios do plano

- **W16 com carteira ativa:** a ativação não tem tela própria quando a carteira já existe (vai para `/real`, BR1.2); o spec confere esse redirecionamento junto com o de `/real/carteira` e mede `/real` em 360 px. O visual da ativação (os três passos) é coberto pelos testes Jest de hoje da `ActivationScreen`.
- **Histórico em tabela na W18:** o `functional-spec.md` cita "histórico em tabela" no depósito e saque, mas a tela de hoje não tem tabela de histórico (só o acompanhamento do saque em texto). Nada foi criado; o acompanhamento ganhou só as classes do tema.
- **Ícones dos avisos:** "⏸" e "⏳" viraram ícones do `lucide-react` dentro do `Alert` (o texto lido é o mesmo); "⛔" do kill switch e os ícones em texto do `OrderStateBadge` e do `RealBadge` ficaram, porque os testes de hoje leem o ícone em texto do selo e do estado.
- **`data-testid` novos:** `real-orders-scroll` e `real-exits-scroll`, nas regiões de rolagem novas. Nenhum `data-testid` de hoje mudou.
- **Spec novo, movimento:** além do pedido, o caso do diálogo de valor confere a duração da animação com e sem `prefers-reduced-motion` (BR3.14), como o `csp-radix`.
- **CSS gerado:** praticamente igual ao de antes (seção 4), não menor.
- **Regra de arquivos do despacho:** uma edição do `RealArea.tsx` (as primeiras trocas de classe) foi gravada por um `node -e` no shell, e não pela ferramenta de edição de arquivos; o conteúdo foi relido e as edições seguintes do arquivo usaram a ferramenta. O `prettier --write` rodou nos arquivos mudados (o formatador do projeto), e o `legacy.css` foi apagado com `rm`, como o plano manda. Um script auxiliar temporário em `apps/web/node_modules/.cache/` (ignorado pelo git) foi usado para listar elementos sem classe e apagado no fim.

### Defeitos do run do `ci` do commit `279c50b`

- **D-U3-1, corrigido:** o `real-ui` (caso 6) achou o botão `real-withdraw-submit` focado pelo teclado sem contorno (`outlineStyle` igual a `none`). A U3 deu `buttonVariants` aos botões do REAL, e a classe base do `Button` tinha `outline-none`, que tira o contorno global de `:focus-visible` e deixa só o anel. A correção tira o `outline-none` do `buttonVariants`, nos dois apps e com o mesmo código: o botão passa a mostrar o contorno global e o anel por cima. O teste de regressão é o caso "never removes the focus outline" do `button.test.tsx`, nos dois apps. É a mesma lição do D da U1 (`MarketValueCell`).
- **D-U3-2, corrigido no `u3-real-csp`:** o `u9-dashboard` falhou de novo no run do `cbb321e`, então não é instabilidade. Antes da U3, o `u4-discovery` batia no limite e esperava 65 s, e essa espera espaçava os logins seguintes. Agora o login do `u3-real-csp` cai na mesma janela de um minuto que os do `u4-discovery`, `u5`, `u7` e `u8`, e o do `u9` passa do limite. A correção fica no spec novo, sem mudar specs de hoje: o `afterAll` do `u3-real-csp` espera uma janela do limite (`LOGIN_WINDOW_MS`) depois de fechar a página, e o login dele sai da conta dos specs seguintes. O próprio `smoke` do commit da correção é o teste de regressão.
- **Análise inicial do D-U3-2 (substituída pelo item acima):** o `u9-dashboard` ficou parado na entrada, com "Muitas tentativas. Aguarde um minuto e tente de novo." O limite de login de convidado é de 10 por minuto por IP, e o limite do admin é separado. O `u9-dashboard` não espera a janela do limite, e esse spec não pode mudar. Os specs novos fazem login uma vez cada, com a espera do `signInWithinLoginLimit`, mais de um minuto antes do `u9`. Por isso a causa provável é a concentração de logins de convidado no minuto anterior, por tempo de execução. O caso fica registrado. Se voltar, a proposta é dar ao `u9-dashboard` a mesma espera dos outros specs, o que exige decisão registrada do responsável, porque os specs de hoje não mudam.

## 8. Comandos para o responsável

```bash
corepack pnpm@10.18.3 --dir apps/web exec jest
corepack pnpm@10.18.3 --dir apps/web exec eslint src e2e/u3-real-csp
corepack pnpm@10.18.3 --dir apps/web exec tsc --noEmit
corepack pnpm@10.18.3 --dir apps/web exec prettier --check src e2e/u3-real-csp
corepack pnpm@10.18.3 --dir apps/web run check:api
corepack pnpm@10.18.3 --dir apps/web exec playwright test e2e/u3-real-csp   # com o ambiente do verify.sh de pé
```

## 9. Evidências do ponto de controle

### Capturas (pendentes)

Pendentes: a máquina local não sobe o ambiente do `verify.sh` (memória), e o despacho pediu para não rodá-lo. Com o ambiente de pé e a conta do smoke deixada pelos `real-*`, capturar com o Playwright em 1280 px e 360 px, em `code-generation/screenshots/`: W15 `/real`, W16 (`/real/ativacao`, que vai para `/real` com carteira ativa; o passo 1 da ativação só aparece numa conta sem carteira), W17 `/real/carteira` (redireciona), W18 `/real/deposito-saque` (também com o kill switch acionado), W19 `/real/modo` (também com o diálogo de valor aberto), W20 `/real/ordens` (aba "Ordens" em tabela e em cartões, aba "Condicionais"), e `/`, `/scanner`, `/bots` e `/conta`.

### Conferência à mão (lista para o fundador)

Em cada navegador (Firefox e Safari no computador; Chrome do Android e Safari do iPhone), abrir W15 a W20 e `/`, `/scanner`, `/bots` e `/conta` e conferir:

1. Nenhum erro de CSP no console, inclusive ao abrir o diálogo de valor (modo, limite, saque), o de assinatura e o das condicionais.
2. Título de cada tela do REAL com o selo âmbar "◆ REAL" ao lado; valores em SOL com 9 casas.
3. Avisos (REAL pausado, kill switch, novo aceite pendente, liberação fora de vigor, erros) com ícone e texto, nunca só cor.
4. Com o kill switch acionado, o saque continua visível e os botões "Sacar", "Sacar tudo" e "Vender tudo e sacar" funcionam.
5. W20: em 1280 px aparece só a tabela; abaixo de 768 px aparecem só os cartões; as setas trocam as abas "Ordens" e "Condicionais".
6. W19: rádios nativos; o diálogo de valor abre com o foco em "Cancelar" e, ao fechar, o foco volta a "Salvar modo"; com "reduzir movimento" ligado, o diálogo aparece sem animação.
7. Em 360 px nenhuma tela rola para o lado; as tabelas rolam dentro da própria região.
8. Painel, scanner, bots e conta com o mesmo visual de antes da U3 (espaços de texto e listas, links, campos sem classe).
9. Foco visível (contorno ou anel) em todo controle pelo teclado, inclusive nas abas e na caixa de texto dos termos da ativação.
