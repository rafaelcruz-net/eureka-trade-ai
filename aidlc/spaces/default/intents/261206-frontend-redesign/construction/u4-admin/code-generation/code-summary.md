# Resumo do código — U4 `u4-admin`

Base: `code-generation-plan.md` (passos 1 a 13), `unit-test-instructions.md`, `functional-design/` (BR4.1 a BR4.23), `nfr-requirements/`, `nfr-design/` (seção 1 do `security-design.md`), `infrastructure-design/` e `inception/contract-design/contract-summary.md` (C1 a C4).

Metodologia: `custom`. A U4 inteira fica nas "demais camadas": cada camada foi implementada e, em seguida, testada. Nenhuma chamada à API, rota, regra de negócio nem `data-testid` de hoje mudou. Nada foi commitado. A pasta `grading_temp/` da raiz não foi tocada.

## 1. Arquivos

Lista completa em `source-manifest.json` (91 caminhos). Por grupo:

| Grupo | Arquivos |
|---|---|
| Pacotes | `apps/admin/package.json` e `pnpm-lock.yaml`: em `dependencies`, `@radix-ui/react-dialog` 1.3.1, `@radix-ui/react-alert-dialog` 1.2.1, `@radix-ui/react-slot` 1.5.0, `@radix-ui/react-label` 2.1.17, `@radix-ui/react-separator` 1.2.0, `lucide-react` 1.84.0, `clsx` 2.1.1, `tailwind-merge` 3.7.2 e `class-variance-authority` 0.7.1; em `devDependencies`, `tailwindcss` e `@tailwindcss/postcss` 4.3.5. Todas as versões são as do `apps/web`. O `get-nonce` não entrou como dependência direta. |
| Tailwind e tema | `postcss.config.mjs` (igual ao do web), `src/app/theme.css` (cópia byte a byte, conferida com `cmp`), `src/app/globals.css` (só a entrada, o tema e a camada base), `src/lib/theme/contrast.ts` (cópia do web), `src/lib/utils.ts` (cópia do web). Removidos: `src/lib/theme/tokens.ts` e `tokens.test.ts`. |
| Fontes | `src/app/layout.tsx` (Inter 400, 500 e 600 e JetBrains Mono 400 por `next/font/google`, com `--font-inter` e `--font-jetbrains-mono`), `jest.setup.ts` (mock de `next/font/google` igual ao do web) |
| ESLint | `eslint.config.mjs`: `react/forbid-dom-props` e `react/forbid-component-props` com `forbid: ['style']` e `react/no-danger` em `src/**` |
| Componentes copiados | `src/components/ui/`: `alert`, `alert-dialog`, `badge`, `button`, `card`, `dialog`, `input`, `label`, `native-controls`, `separator`, `sheet`, `skeleton`, `table` e os testes `overlays`, `badge-alert`, `button`, `fields`, `layout-parts`. Os 18 arquivos são iguais aos do web (conferidos com `cmp`) e todos têm uso numa tela. |
| Apoio novo (fora de `ui`) | `src/components/screen-classes.ts` (classes das telas no lugar das classes antigas, sem texto), `LoadingState.tsx` (texto de carregando de hoje com o `Skeleton` ao lado), `SkipLink.tsx` (o link `admin-skip-to-content`), `TableScroll.tsx` (reescrito), `src/features/layout/AdminNav.tsx` (itens da navegação com `aria-current`) |
| Diálogos | `src/components/Dialog.tsx` (Radix `Dialog`), `src/features/real/components/AdminActionDialog.tsx` (Radix `AlertDialog`), e os usuários: `IssueInviteDialog`, `RevokeInviteDialog`, `KillSwitchDialog`, `AnonymizeAccountDialog`, `AnonymizeAccountButton` |
| Moldura | `AdminLayout.tsx`, `AdminShell.tsx`, `KillSwitchBanner.tsx` (`Alert`), `AdminSignIn.tsx` e `RestrictedAccess.tsx` (`Card` centralizado), `components/SiteFooter.tsx` |
| Telas A1 a A15 | `SystemStatusPage`, `InvitesPage`, `FeedbackListPage`, `DefaultFilterPage`, `BetaGoalsPage`, `KillSwitchPage`, `AdminDataRequestList`, `RegisterEmailRequestForm`, `AdminDataRequestDetail`, `VerificationPanel`, `ReplyToContact`, `AccessSummaryView`, `DeadlineAlert`, `AccountState`, `RealSection`, `RealUsersScreen`, `RealUserDetailScreen`, `RealDivergencesScreen`, `RealKillSwitchScreen`, `RealRestoreScreen`, `RealTokensScreen` |
| Telas A16 e A17 | `src/features/legal/`: `LegalPage`, `LegalDocument`, `RetentionTable`, `VersionHistory`, `DeploymentFields`, `RequestButton` (o mesmo visual que o web recebeu na U2) |
| Textos novos | `src/lib/i18n/messages.ts` (`app.area` "Administração", `app.menu` "Menu", `feedback.columns`, `defaultFilter.floor` e `defaultFilter.ceiling`), `src/features/real/messages.ts` (`tokens.columns`, `divergences.columns`, `detail.orderColumns`) |
| Testes novos | `src/app/theme.test.ts`, `src/app/durations.test.ts` (cópia do web), `src/app/styles.test.ts`, `src/app/layout.test.tsx`, `src/components/Dialog.test.tsx`, `src/components/TableScroll.test.tsx`, `src/components/screen-classes.test.ts`, `src/features/layout/AdminFrame.test.tsx`; casos novos em `SystemStatusPage.test.tsx`, `DefaultFilterPage.test.tsx` e `real-lint.test.ts` |
| Web | `apps/web/src/app/theme.test.ts` (o `it.todo` da paridade virou caso real), `apps/web/e2e/u4-admin-width/admin-width.spec.ts` (novo) |

Os arquivos de `.github/workflows/`, o `scripts/verify.sh` e a CSP do admin (`src/middleware.ts`) não foram tocados.

## 2. Decisões principais

- **Navegação abaixo de 1280 px (desvio, decisão do responsável):** o plano pede a navegação em painel (`Sheet`) abaixo de 1280 px. Mas o spec `zz-admin-default-filter`, que não pode mudar, entra no admin em 360 px, espera `admin-navigation` visível e clica `admin-nav-default-filter` e `admin-nav-beta-goals` direto, sem abrir menu. Para os dois valerem, abaixo de 1280 px o bloco da barra lateral fica no topo da página, com o nome do app e a mesma navegação `admin-navigation` numa linha que rola dentro de si (a página não rola de lado), e o botão "Menu" do topo abre a mesma navegação no `Sheet` (foco no primeiro item, foco preso, Esc fecha e o foco volta ao botão). A cópia do painel não tem `data-testid`, então todo id de hoje continua único. Ficam duas formas de navegar abaixo de 1280 px; ver a seção 8.
- **Moldura:** a partir de 1280 px, barra lateral fixa de 240 px com "MemeTrade Admin" (`admin-app-name`, um só elemento), um `Separator` e os 8 itens na ordem de hoje, com `aria-current="page"` no item da rota (o "REAL" também nas sub-rotas). O topo tem o botão "Menu" (só abaixo de 1280 px), "Administração", a carteira (`admin-wallet`), "Sair" (`admin-sign-out`) e, abaixo deles, a nota `admin-no-personal-data` (antes no fim do conteúdo). O `KillSwitchBanner` é um `Alert` destrutivo acima do conteúdo, com o mesmo `role="status"`, ids e textos. O conteúdo vai até 1200 px e o `SiteFooter` fecha a página. A barra lateral vem primeiro no DOM, então o Tab depois do "Pular para o conteúdo" chega em "Estado", como hoje (`layout.test.tsx`).
- **Rota atual:** `AdminNav` lê `usePathname` do App Router. Três testes de hoje simulam `next/navigation` sem `usePathname`; nesse caso a navegação só não marca item atual. Assim nenhum desses testes precisou de ajuste.
- **Diálogos (Q1):** `Dialog.tsx` usa o Radix `Dialog` e o `AdminActionDialog` usa o `AlertDialog`, os dois sem portal (`portal={false}`), como no web. Ficam iguais as propriedades, os títulos (o nome acessível, pelo `aria-labelledby` do Radix), os papéis, os textos e os `data-testid`. O primeiro foco vai ao primeiro controle (ao "Cancelar" nas ações do REAL), o Esc fecha sem efeito (no `AdminActionDialog`, o Esc durante o envio continua sem efeito), o clique fora nunca fecha e o foco volta a `returnFocusTo`. Novidade: o `AdminActionDialog` passa a ter o parágrafo do efeito como descrição acessível (`aria-describedby`). O admin não usa nonce na trava de rolagem, porque a CSP dele aceita estilo inline (BR4.6).
- **Listas densas:** convites, feedback, pedidos, usuários REAL, ordens recentes, tokens, divergências, histórico do filtro e convidados das metas são `Table` dentro do `TableScroll`, com o cabeçalho `sticky top-0`. Feedback, tokens, divergências e ordens recentes eram listas (`ol`/`ul`) e viraram tabela com os mesmos ids nas linhas e textos de cabeçalho novos no catálogo. O texto do comentário continua texto puro, com as quebras de linha. O `TableScroll` do admin ganhou altura máxima de 70% da tela com rolagem vertical própria, para o cabeçalho fixo valer de verdade numa lista longa; o do web não tem isso.
- **Estados:** o carregando é o texto `role="status"` de hoje com um `Skeleton` decorativo ao lado (`LoadingState`); o erro é um aviso com a borda vermelha, com o texto e o "Tentar de novo" de hoje; o vazio é texto secundário. As telas do REAL ganharam `data-testid` no carregando (`admin-real-*-loading`), ids novos.
- **Filtro padrão (BR4.11):** formulário em `Card`, com `Label`, `Input` e, abaixo de cada campo, o piso ("Piso: 10000.", ou "Teto: 69, ..." no risco) ligado pelo `aria-describedby`; com erro, a descrição passa a ser o piso e o erro. A partir de 1280 px o histórico fica ao lado do formulário.
- **Kill switch (BR4.12):** o estado em texto e ícone no topo de um `Card` com a borda esquerda do tom (vermelha ligado, verde desligado), nas duas telas. A confirmação é a de hoje, sem passo novo.
- **Estado do sistema (BR4.13):** cada parte é um `<div>` simples com as classes do `Card`, que leva o `data-state`; nada do Radix.
- **Controles nativos (BR4.14):** `issue-invite-tenant`, `admin-real-network`, `data-requests-filter`, `register-type` e `data-request-release` continuam nativos, com `nativeControlClasses`.
- **Termos e privacidade (BR4.15):** fora da moldura, com o mesmo visual do web da U2: coluna de 70 caracteres, índice lateral fixo a partir de 1280 px e recolhido abaixo de 768 px, e tabela de retenção empilhada abaixo de 768 px.
- **Foco (BR4.19):** a camada base desenha o contorno de foco (anel amarelo) em todo elemento; os componentes desenham o anel do tema. Nenhum `outline-none` fica sem anel visível (`styles.test.ts`). Os títulos com `tabIndex=-1` usam o contorno global.

## 3. Testes

### Resultados

| Comando | Resultado |
|---|---|
| `corepack pnpm@10.18.3 --dir apps/admin exec jest --coverage --coverageReporters=text-summary` antes de qualquer mudança (passos 1 e 2) | 22 suítes, 234 testes verdes; linhas 89,42% (1682/1881) |
| O mesmo comando no fim | 34 suítes, 362 testes verdes; linhas 90,82% (1990/2191), comandos 90,2%, ramos 85,02%, funções 81,25%. Piso de 80% atendido, contando `src/components/ui`, sem exclusão nova no `collectCoverageFrom` |
| `corepack pnpm@10.18.3 --dir apps/admin exec eslint src` (e `eslint .`) | verde |
| `corepack pnpm@10.18.3 --dir apps/admin exec tsc --noEmit` | verde |
| `corepack pnpm@10.18.3 --dir apps/admin exec prettier --check src` (e `prettier --check .`) | verde |
| `corepack pnpm@10.18.3 --dir apps/admin run check:api` | verde ("schema.d.ts matches openapi-admin.yaml") |
| `corepack pnpm@10.18.3 --dir apps/web exec jest src/app/theme.test.ts` | 42 testes verdes, sem `todo`; o caso "is equal to the theme of apps/admin" passa |
| `corepack pnpm@10.18.3 --dir apps/web exec eslint e2e/u4-admin-width src/app/theme.test.ts`, `prettier --check` das mesmas pastas e `tsc --noEmit` do web | verdes |
| `playwright test --list "spec.ts"` (pelo `node_modules/.bin/playwright` do web, como na U2) | antes: 29 arquivos e 95 casos; depois: 30 arquivos e 101 casos (os 6 do spec novo) |
| `docker build --target build` do `apps/admin` antes e depois | verdes; tabela na seção 4 |

### Testes escritos e não executados

- `e2e/u4-admin-width/admin-width.spec.ts` (6 casos): **não executado**, só listado. A máquina local tem pouca memória para subir o ambiente do `verify.sh`, e o despacho pediu para não rodá-lo. Ele roda no `verify.sh` depois que o responsável acrescentar a linha (seção 6).
- Specs de hoje que passam pelo admin (`u8-admin-feedback`, `real-ui`, `real-ops`, `anonymization`, `data-requests`, `zz-admin-default-filter`): não executados pelo mesmo motivo. Nenhum foi alterado. Conferi no código o que cada um lê do admin (ids, textos, `selectOption` nos controles nativos, `admin-nav-*` em 1280 px e em 360 px, o `h1` único de "Kill switch REAL").
- O Jest completo do web não foi rodado de novo: no web só mudou o `theme.test.ts` (rodado acima); o spec novo está fora do Jest.

### Testes Jest ajustados (mesmo comportamento, só a marcação lida mudou)

| Teste | Ajuste | Motivo |
|---|---|---|
| `src/features/real/real-admin.test.tsx` ("is a modal with the first focus on Cancelar") | `toHaveAttribute('open')` virou `toHaveAttribute('data-state', 'open')` e `toHaveAttribute('aria-modal', 'true')` | o `<dialog>` nativo virou o `AlertDialog` do Radix, que marca o diálogo aberto com `data-state`; o teste continua conferindo que é um modal aberto com o primeiro foco em "Cancelar" |
| `src/features/real/real-admin.test.tsx` ("the REAL label keeps 4.5:1 on its amber") | as cores vêm do `theme.css` por `themeColors` (de `contrast.ts`), no lugar de `tokens.ts` | o `tokens.ts` saiu (BR4.1); o teste continua conferindo 4,5:1 do texto escuro sobre o âmbar do REAL |
| `src/lib/theme/tokens.test.ts` (removido) | substituído por `src/app/theme.test.ts` | o plano tira o `tokens.ts`; o contraste passa a ser lido do `theme.css`, com mais pares (4,5:1 no texto, 3:1 em `--input` e `--ring`) e os mesmos casos de 21:1 e de cor inválida |

Previstos no plano, não são ajustes de comportamento: a lista fechada do `real-lint.test.ts` (pacotes novos) e o `it.todo` do `theme.test.ts` do web, que virou caso real. `SystemStatusPage.test.tsx` e `DefaultFilterPage.test.tsx` só ganharam casos novos (o `data-state` do estado do sistema e os pisos do filtro padrão em `aria-describedby`), sem nenhuma asserção removida ou alterada. Nenhum outro teste de hoje precisou de ajuste: os testes do layout, da entrada, do estado do sistema, dos convites, do feedback, do kill switch, dos pedidos LGPD, da anonimização, do filtro padrão, das metas, do REAL e dos termos passaram sem mudança.

### Testes novos por componente

Componentes copiados (os mesmos 5 arquivos de teste do web), `Dialog` e `AdminActionDialog` (11: nome acessível, `aria-modal`, primeiro foco, foco preso, Esc com foco devolvido, clique fora sem fechar, Esc e clique fora ignorados no envio, descrição pelo efeito), moldura `AdminFrame.test.tsx` (10: `aria-current` com sub-rotas, `Sheet` com foco no primeiro item, Esc com foco devolvido, fechar ao escolher, topo, rodapé, sem aviso de computador, banner como `Alert`, link de pular), `TableScroll` (4), `screen-classes` (9), tema (contraste por par, variáveis de C1, movimento reduzido, paridade com o web), durações (4), estilos (4: `globals.css`, classes antigas, `outline-none` com anel, leitor das classes), layout raiz (3: fontes, link de pular primeiro, metadados), `SystemStatusPage` (+1: `data-state` num `<div>` simples), `DefaultFilterPage` (+1: pisos no `aria-describedby`), `real-lint` (+8: amostras de `style` e `dangerouslySetInnerHTML`, `className` aceito, versões iguais às do web, `devDependencies` exatas, SDK Solana recusado).

## 4. Tamanho do JavaScript por rota ("First Load JS")

"Antes" veio do `next build` do estágio `build` do `apps/admin/Dockerfile` (`docker build --target build --no-cache-filter build`), rodado no commit `4278429` antes da primeira mudança em `apps/admin`. "Depois" veio do mesmo build na árvore desta Unit. Ele foi tirado antes de duas mudanças pequenas (duas classes no `TableScroll` e testes), que não mexem no JavaScript de forma mensurável.

| Rota | Antes | Depois | Variação |
|---|---|---|---|
| `/` (A1) | 121 kB | 149 kB | +23,1% |
| `/convites` (A2) | 122 kB | 151 kB | +23,8% |
| `/feedback` (A3) | 120 kB | 149 kB | +24,2% |
| `/filtro-padrao` (A4) | 123 kB | 152 kB | +23,6% |
| `/metas` (A5) | 121 kB | 149 kB | +23,1% |
| `/kill-switch` (A6) | 121 kB | 150 kB | +24,0% |
| `/pedidos` (A7) | 121 kB | 150 kB | +24,0% |
| `/pedidos/novo` (A8) | 121 kB | 150 kB | +24,0% |
| `/pedidos/[id]` (A9) | 124 kB | 153 kB | +23,4% |
| `/real` (A10) | 124 kB | 153 kB | +23,4% |
| `/real/usuarios/[id]` (A11) | 127 kB | 157 kB | +23,6% |
| `/real/divergencias` (A12) | 125 kB | 155 kB | +24,0% |
| `/real/kill-switch` (A13) | 124 kB | 154 kB | +24,2% |
| `/real/restauracao` (A14) | 124 kB | 153 kB | +23,4% |
| `/real/tokens` (A15) | 125 kB | 155 kB | +24,0% |
| `/termos` (A16) | 109 kB | 121 kB | +11,0% |
| `/privacidade` (A17) | 109 kB | 121 kB | +11,0% |
| `/_not-found` | 104 kB | 104 kB | 0 |
| `/api/health` | 103 kB | 103 kB | 0 |
| Compartilhado por todas | 103 kB | 103 kB | 0 |
| Middleware | 34,5 kB | 34,5 kB | 0 |

**Rotas acima de 20% (A1 a A15), explicação:** o aumento é de 28 a 30 kB em toda tela com a moldura, o mesmo valor absoluto que o web teve na U1 (+27 a 30 kB). É o custo da moldura nova, carregada uma vez e compartilhada por todas as telas: o Dialog do Radix (para o `Sheet` do menu, com o foco preso e a trava de rolagem), o `Separator` e o `Slot` do Radix, o `class-variance-authority`, o `tailwind-merge`, o `clsx` e o ícone `Menu` do `lucide-react` (importado sozinho). Nas rotas do REAL soma-se cerca de 1 kB do `AlertDialog`. A porcentagem passa de 20% só porque a base do admin era menor (cerca de 121 kB, contra cerca de 150 kB do web). Os componentes não usados não foram copiados (NFR9.10). Reduzir esse custo exigiria tirar o `Sheet` da moldura, o que é decisão do responsável (ver a seção 8). Em `/termos` e `/privacidade`, os 12 kB a mais são o `tailwind-merge` e o `class-variance-authority` (por `cn()` e `buttonVariants()`), como na U2 do web (+12 a 13 kB). O CSS do Tailwind é um arquivo à parte (41 kB) e não entra nessa coluna; nele conferi as classes arbitrárias novas (`row-span: span 99`, `content: attr(data-label)`, `[&_thead]:sticky`). As fontes saem em 13 arquivos `woff2`, servidos pelo próprio app. As imagens temporárias do build foram apagadas.

## 5. CSS antigo removido

O `globals.css` do admin tinha 457 linhas. Todas saíram; ficaram só `@import 'tailwindcss'`, `@import './theme.css'` e a camada base (`html`, `body` e `:focus-visible`). Para onde foi cada regra:

- `:root` com as cores antigas, `*`, `body`, `:focus-visible`: o `theme.css` copiado e a camada base.
- `a`: `textLinkClasses` nos links das telas.
- `.skip-link` e `:focus`: classes do `SkipLink`.
- `header.app-header` e `main` (com o bloco de 767 px): `AdminLayout`.
- `button`, `button.secondary`, `button.danger`, `button:disabled`: variantes do `Button`.
- `input`, `select`, `textarea`: `Input`, `nativeControlClasses.select` e `textareaClasses`.
- `.field-error`, `.unknown`, `.note`, `.notice`: `fieldErrorText`, `unknownValueClasses`, `mutedText` e `noticeClasses`.
- `.kill-switch-banner`: `Alert` destrutivo.
- `.status-grid`: grade com as classes do `Card`.
- `table`, `th`, `td`, `.feedback-list`: `Table` com `denseTableClasses`.
- `.plain-text`, `.pre-wrap`: `plainTextClasses`.
- `.dialog-backdrop`, `.dialog`, `dialog.dialog` e `::backdrop`: `overlayClasses` e `dialogContentClasses` do Radix.
- `.dialog-actions`: `dialogActionsClasses`.
- Bloco das páginas legais (`.legal-page main`, `.legal-header`, `.legal-notice*`, `.legal-note`, `.legal-document h2` e `:focus`, `.legal-toc*`, `.button-link`, `.retention-table*`, `.legal-deployment`, e o bloco de 767 px): classes do `LegalPage`, `LegalDocument`, `RetentionTable` e `DeploymentFields`, como na U2 do web.
- `.site-footer`: classes do `SiteFooter`.
- `.visually-hidden`: `sr-only`.
- `.deadline-alert*`, `.account-anonymized`: classes de cor e peso no próprio elemento.
- `.real-badge`: `Badge` `real`.
- `.table-scroll`: `TableScroll`.
- `.goal-indicators`, `.filter-current`, `.filter-form label`: `cardGridClasses`, `Card` e `fieldClasses`.

O `styles.test.ts` confere que o `globals.css` só tem a entrada, o tema e a base, e que nenhuma dessas classes antigas voltou ao código.

## 6. Pedido ao responsável

Antes do commit, acrescentar ao `scripts/verify.sh` o spec novo `e2e/u4-admin-width`, **logo depois de `e2e/u8-admin-feedback`**. Ele só lê (não envia nada nem muda conta), por isso a pasta não tem `zz-`. A posição na linha não muda a ordem: o Playwright roda os arquivos em ordem alfabética, e `u4-admin-width` roda depois de `data-requests` e dos `real-*`, que deixam o pedido de dados e o usuário REAL das telas A9 e A11. O cabeçalho do spec registra essa dependência. Sem item na lista, o caso falha com "sem item para medir".

A navegação do spec é por `page.goto`, uma renovação de sessão por tela (cerca de 17). Conferi no código da API que a renovação do admin (`/api/v1/admin/auth/refresh`) não tem limite de taxa: o `AdminLoginLimiter` só conta `challenge` e `verify`.

## 7. Defeitos

Nenhum defeito novo foi encontrado nesta Unit. Os avisos `act(...)` do `AdminSessionProvider` no console do Jest já existiam na linha de base.

## 8. Desvios do plano e pontos para o responsável

- **Navegação abaixo de 1280 px:** decidido pelo responsável em 2026-12-07, opção (a), manter as duas formas. A descrição segue abaixo. o plano (passo 8, BR4.7, AC4.1.3) pede a navegação em painel abaixo de 1280 px. O `zz-admin-default-filter`, que não pode mudar, clica os itens `admin-nav-*` direto em 360 px. Implementei as duas coisas: a navegação `admin-navigation` continua visível numa linha com rolagem própria, e o botão "Menu" abre a mesma navegação no `Sheet`. Opções: (a) manter assim; (b) tirar o `Sheet` e ficar só com a linha, o que também reduz o JavaScript das telas; (c) mudar o `zz-admin-default-filter` para abrir o menu antes de clicar e esconder a linha, o que exige decisão registrada, porque os specs de hoje não mudam.
- **Nome do app abaixo de 1280 px:** o `admin-app-name` é um só elemento, no bloco da barra lateral, que abaixo de 1280 px fica no topo da página. Assim o `getByTestId('admin-app-name')` do `layout.test.tsx` continua achando um só elemento.
- **Nota de dados:** a `admin-no-personal-data` saiu do fim do conteúdo e foi para o topo, abaixo da carteira, como a especificação pede.
- **Listas viraram tabelas:** feedback, tokens, divergências e ordens recentes, com cabeçalhos novos no catálogo (`feedback.columns`, `tokens.columns`, `divergences.columns`, `detail.orderColumns`). Os separadores de texto dentro da linha ("· Motivo:", "· Aberta em") viraram colunas. Nenhum teste nem spec lê esses separadores.
- **`TableScroll` com altura máxima:** o do admin rola na vertical a partir de 70% da altura da tela, para o cabeçalho fixo ter efeito; o do web não tem isso.
- **Componentes de apoio fora do plano:** `screen-classes.ts`, `LoadingState`, `SkipLink` e `AdminNav`, e os testes `styles.test.ts`, `layout.test.tsx` e `screen-classes.test.ts`.
- **Navegação do REAL:** a linha de partes do REAL ganhou `aria-current` na parte da rota.
- **`get-nonce` no lockfile:** ele continua no `pnpm-lock.yaml` como dependência transitiva do Radix (`react-remove-scroll`), não como dependência direta; o admin não o importa.
- **`playwright test --list`:** rodado pelo binário do `node_modules/.bin` do web, como na U2.
- **Passo 13:** capturas e conferência à mão pendentes (seção 9).

## 9. Evidências do ponto de controle

### Capturas (pendentes)

Pendentes: a máquina local não sobe o ambiente do `verify.sh` (memória), e o despacho pediu para não rodá-lo. Com o ambiente de pé, capturar com o Playwright em 1280 px e 360 px, em `code-generation/screenshots/`: A1 `/`, A2 `/convites`, A3 `/feedback`, A4 `/filtro-padrao`, A5 `/metas`, A6 `/kill-switch`, A7 `/pedidos`, A8 `/pedidos/novo`, A9 `/pedidos/[id]`, A10 `/real`, A11 `/real/usuarios/[id]`, A12 `/real/divergencias`, A13 `/real/kill-switch`, A14 `/real/restauracao`, A15 `/real/tokens`, A16 `/termos`, A17 `/privacidade`; mais o menu aberto em 360 px, um diálogo de cada tipo (emitir convite e uma ação do REAL) e o banner do kill switch ligado.

### Conferência à mão (lista para o fundador)

Em cada navegador (Firefox e Safari no computador; Chrome do Android e Safari do iPhone), entrar no admin e abrir A1 a A17:

1. Nenhum erro de CSP no console, inclusive ao abrir o menu, os diálogos de convite, de kill switch, de anonimização e de cada ação do REAL.
2. A partir de 1280 px: barra lateral com os 8 itens, o item atual destacado; topo com "Administração", a carteira e "Sair"; nota de dados abaixo.
3. Em 360 px: nenhuma tela rola para o lado; a linha de navegação rola dentro de si; o botão "Menu" abre o painel, o Tab fica dentro dele, o Esc fecha e o foco volta ao botão.
4. Listas: tabelas com o cabeçalho fixo ao rolar uma lista longa; carregando, erro e vazio em texto.
5. Diálogos: primeiro foco no primeiro campo (no "Cancelar" nas ações do REAL); Esc fecha sem efeito; clique fora não fecha; foco volta ao botão que abriu.
6. Filtro padrão: piso abaixo de cada campo (lido pelo leitor de tela junto com o campo); histórico ao lado a partir de 1280 px.
7. Kill switch (geral e REAL): estado em texto e ícone; banner vermelho em toda tela com ele ligado.
8. Termos e privacidade: coluna estreita, índice ao lado a partir de 1280 px e recolhido em 360 px; tabela de retenção empilhada em 320 px.
9. Foco visível (contorno amarelo) em todo controle pelo teclado; com "reduzir movimento" ligado, o menu e os diálogos abrem sem animação.
10. Fontes Inter e JetBrains Mono carregadas do próprio app (aba de rede), sem pedido a outro domínio.
