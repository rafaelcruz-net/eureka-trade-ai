# Resumo do código — U1 `u1-web-foundation`

Base: `code-generation-plan.md` (passos 1 a 16), `unit-test-instructions.md`, `functional-design/` (BR1.1 a BR1.24), `nfr-requirements/`, `nfr-design/` e `inception/contract-design/contract-summary.md` (C1 a C5).

Metodologia: `custom`. A U1 inteira fica nas "demais camadas": cada camada foi implementada e, em seguida, testada. Nada foi commitado.

## 1. Arquivos

Lista completa em `source-manifest.json`. Por grupo:

| Grupo | Arquivos |
|---|---|
| Dependências | `apps/web/package.json`, `apps/web/pnpm-lock.yaml` |
| Tailwind e tema | `postcss.config.mjs` (novo), `src/app/theme.css` (novo), `src/app/globals.css` (reescrito), `src/app/legacy.css` (novo), `src/lib/theme/tokens.ts` (removido), `src/lib/theme/contrast.ts` (novo) |
| Fontes, ícone e nonce | `src/app/layout.tsx` (agora `async`), `src/app/icon.svg` (novo), `src/lib/csp/NonceProvider.tsx` (novo), `jest.setup.ts` (mock do `next/font/google`) |
| Lint | `eslint.config.mjs` (`react/forbid-dom-props`, `react/forbid-component-props` e `react/no-danger` em `src/**`) |
| UI kit | `src/lib/utils.ts` (`cn`), `src/components/ui/`: `button`, `badge`, `alert`, `card`, `table`, `skeleton`, `sheet`, `dialog`, `alert-dialog`, `input`, `label`, `separator`, `native-controls.ts`; `src/components/Address.tsx` |
| Diálogos base | `src/features/bots/Dialog.tsx`, `src/features/real/components/ModalDialog.tsx`, `src/features/feedback/FeedbackDialog.tsx` |
| Moldura | `src/components/shell/AppShell.tsx`, `PrimaryNav.tsx`, `NoticesRegion.tsx`, `TopBar.tsx` (novo), `Logo.tsx` (novo), `SiteFooter.tsx`, `WalletBadge.tsx`; `src/components/DesktopOnlyNotice.tsx`, `src/components/TableScroll.tsx`; `src/features/feedback/FeedbackButton.tsx`, `src/features/auth/SignOutButton.tsx`; `src/features/dashboard/messages.ts` (texto `menu`) |
| W1 | `src/features/auth/LoginScreen.tsx` |
| W2 | `src/features/dashboard/`: `DashboardScreen`, `DashboardHeader`, `DashboardModeCards`, `BotsCard`, `BotRow`, `CardError`, `PauseButton`, `DataNoticesBanner`, `LastTradeLine`, `ReconciliationLine`, `layout.ts` (novo) |
| W3 | `src/features/scanner/`: `ScannerScreen`, `ScannerTable`, `ScannerFiltersForm`, `DataSourceNotice`, `MarketValueCell`, `RiskCell`, `AssessmentPanel` |
| Testes novos | `src/app/theme.test.ts`, `src/lib/csp/NonceProvider.test.tsx`, `src/components/ui/{button,badge-alert,layout-parts,fields,overlays}.test.tsx`, `src/components/shell/TopBar.test.tsx`, `src/features/scanner/cells.test.tsx`, `e2e/csp-radix/csp.spec.ts` |
| Testes com casos novos | `src/middleware.test.ts` (política fixada), `src/features/real/real-lint.test.ts` (lista fechada, `devDependencies`, amostras de `style` e `dangerouslySetInnerHTML`) |

Dependências instaladas com versão exata e `--config.minimum-release-age=7200` (5 dias), todas publicadas até 2026-11-30:

- `dependencies`: `@radix-ui/react-dialog` 1.3.1, `@radix-ui/react-alert-dialog` 1.2.1, `@radix-ui/react-slot` 1.5.0, `@radix-ui/react-label` 2.1.17, `@radix-ui/react-separator` 1.2.0, `lucide-react` 1.84.0, `clsx` 2.1.1, `tailwind-merge` 3.7.2, `class-variance-authority` 0.7.1 e `get-nonce` 1.0.1 (a mesma que o `react-style-singleton` do Radix resolve).
- `devDependencies`: `tailwindcss` 4.3.5 e `@tailwindcss/postcss` 4.3.5. O plugin pede `postcss ^8.5.25`, então aceita o 8.5.28 do `pnpm.overrides`, que não mudou.

## 2. Decisões principais

- **Convivência com o CSS antigo:** o `globals.css` declara `@layer theme, base, legacy, components, utilities` e importa o `legacy.css` com `layer(legacy)`. Assim as regras antigas vencem o reset do Tailwind nas 17 telas não migradas, e as classes do Tailwind sempre vencem as regras antigas nas telas migradas. O `legacy.css` traz de volta os padrões do navegador que o reset tira (títulos, listas, margens, borda dos campos) e lê só as variáveis do tema. As regras da moldura, do painel, do scanner e dos diálogos base saíram com a migração deles. O CSS gerado no build confere a ordem das camadas.
- **Variável aditiva `--warning` (#ffcc66):** os avisos "Desatualizado" e "Fontes divergem" de hoje precisam de uma cor de aviso, que o C1 não tinha. É uma mudança que só acrescenta (regra do contrato), coberta pelo teste de contraste.
- **Fontes:** o `next/font` publica `--font-inter` e `--font-jetbrains-mono` no `<html>`; o `theme.css` define `--font-sans` e `--font-mono` a partir delas (nomes do C1), para não haver variável circular.
- **Movimento:** como o `tw-animate-css` não está na lista de pacotes, as animações de entrada e saída (150 a 200 ms) ficam como `@keyframes` no `@theme` do `theme.css`; a regra de `prefers-reduced-motion` zera todas.
- **Diálogos base sem portal:** o `Dialog` de bots e o `ModalDialog` passam `portal={false}` (propriedade opcional acrescentada ao `DialogContent` e ao `AlertDialogContent`). Assim o conteúdo existe no mesmo render da tela, e o foco que a tela põe ao montar ("Cancelar", por exemplo) é mantido, como hoje. A devolução do foco a `returnFocusTo` continua síncrona; o `onCloseAutoFocus` do Radix é anulado para não roubar o foco de onde a tela o pôs. Um clique fora continua sem fechar o diálogo. O `FeedbackDialog` usa o `Dialog` do UI kit com portal, e é ele que o spec da CSP abre.
- **Menu abaixo de 1280 px:** o `Sheet` contém uma cópia do `PrimaryNav` (`inPanel`), que só existe com o painel aberto e não leva `data-testid`, para todos os ids de hoje continuarem únicos. Ao abrir, o foco vai ao primeiro item (o Radix pularia os links). O texto do botão vem do catálogo (`navMessages.menu = 'Menu'`, texto novo no catálogo, não no UI kit).
- **Sem links legais na barra lateral:** o rodapé já tem "Termos de uso" e "Privacidade"; repetir os links criaria elementos e nomes duplicados. A barra lateral leva só o logotipo e a navegação.
- **Logotipo também na tela de entrar e no topo abaixo de 1280 px:** a barra lateral some abaixo de 1280 px, então o topo mostra o logotipo nessa largura.
- **`WalletBadge`:** continua um `<span>` sem menu nem foco; inteiro em JetBrains Mono, porque o texto "Carteira X" precisa ficar num único nó de texto (os testes leem assim).
- **Tabela do scanner dentro de `TableScroll`** (`scanner-table-scroll`, id novo), para a página não rolar de lado em 360 px. A dica própria das células continua dentro da célula.
- **`layout.ts` do painel:** as classes do grid e dos cartões ficam num módulo, para o teste de layout ler exatamente o que a tela usa.
- **Nenhum `correlationId`, ação, temporizador ou estado novo.** Os estados de carregando ganharam só um `Skeleton` decorativo (`aria-hidden`) ao lado do `role="status"` de hoje.

## 3. Testes

### Resultados

| Comando | Resultado |
|---|---|
| Jest da Unit (comando do `unit-test-instructions.md`) antes de qualquer mudança (passo 2) | 46 suítes, 580 testes verdes |
| Jest da Unit depois | 55 suítes, 717 testes verdes e 1 `todo` (paridade com o admin, "liga na U4") |
| `jest --coverage` do `apps/web` inteiro | 106 suítes, 1244 testes verdes e 1 `todo`; linhas 94,27% (6384/6772), comandos 93,7%, ramos 87,29%, funções 90,58%. Piso de 80% atendido, sem exclusão nova no `collectCoverageFrom` |
| `eslint .` | verde |
| `tsc --noEmit` | verde |
| `prettier --check` (arquivos da Unit) | verde. No `prettier --check .` do app aparece só `apps/web/aidlc/.aidlc-sessions/*.binding.json`, arquivo local do AI-DLC que não é versionado e não existe na CI |
| `check:api` | verde (`schema.d.ts` igual ao `openapi-guest.yaml`) |
| `guest-bundle-test.mjs` (no build da imagem) | verde: 2185 arquivos, nenhuma rota administrativa |

### Testes escritos e não executados

- `e2e/csp-radix/csp.spec.ts` (5 casos): **não executado**. O ambiente local que está de pé roda a imagem do web anterior à U1 com a composição `infra/docker-compose.market-real.yml`, sem o perfil de teste nem a carteira do smoke, que o `scripts/verify.sh` gera a cada execução. O spec só prova algo com a imagem nova e a conta do smoke, ou seja, dentro do `verify.sh`.
- Specs de hoje das telas da U1 (`u1-walking-skeleton`, `u3-identity-access`, `u4-discovery`, `u9-dashboard`): não executados pelo mesmo motivo. O `verify.sh` completo não foi rodado, como pedido.

### Testes Jest ajustados (mesmo comportamento, só a marcação lida mudou)

| Teste | Ajuste | Motivo |
|---|---|---|
| `src/lib/shell.test.tsx` ("dark theme tokens") | lê as cores do `theme.css` pelo `contrast.ts` e confere 4,5:1 nos pares | o `tokens.ts` saiu (plano, passo 5) |
| `src/features/real/components/base.test.tsx` (RealBadge) | lê `--real`, `--background`, `--card` e `--popover` do `theme.css` | idem |
| `src/features/real/components/base.test.tsx` (MoneyConfirmDialog) | `toHaveAttribute('open')` virou `toHaveAttribute('data-state', 'open')` | o `<dialog open>` nativo virou o AlertDialog do Radix (C3); o teste continua conferindo que o diálogo está aberto, o foco em "Cancelar" e a devolução |
| `src/features/dashboard/dashboard-layout.test.ts` | lê as classes de `features/dashboard/layout.ts` e o bloco `.pnl-modes` do `legacy.css` | as regras do painel saíram do CSS para as classes (plano, passo 13); confere o mesmo: uma coluna abaixo de 768 px, cartão que não passa da coluna, sem largura fixa nem `nowrap` |
| `src/features/scanner/ScannerScreen.test.tsx` (teclado) | depois da navegação, espera o botão "Menu" antes de "Enviar feedback" | o jsdom não aplica CSS; no navegador o botão some a partir de 1280 px (`xl:hidden`) e não entra na ordem do Tab |
| `src/features/scanner/cells.test.tsx` (dica do `MarketValueCell`) | `toHaveClass('focus-visible:ring-2')` virou `not.toHaveClass('outline-none')` | correção do run vermelho do `ci` no `24066d2` (job `smoke`, `e2e/u1-walking-skeleton/keyboard.spec.ts` lê `outlineStyle` da célula focada): `MarketValueCell` e `RiskCell` deixam o contorno global de `:focus-visible` (AX-3) aparecer em vez de trocá-lo por um anel; o teste confere o mesmo foco visível |
| `src/features/real/real-lint.test.ts` | lista fechada com os 10 pacotes novos e casos novos | decisão registrada do responsável (team.md, "Lista fechada de dependências", Q1) e plano, passos 3 e 9 |

Nenhum spec de ponta a ponta de hoje foi alterado.

### Testes novos por componente

`NonceProvider` (6), `theme.css` (9 casos parametrizados + `todo`), `buildCsp` (6 novos), `Button` (11), `Badge` e `Alert` (11), `Card`, `Table`, `Skeleton` e `Separator` (8), `Input`, `Label` e controles nativos (6), `Dialog`, `AlertDialog` e `Sheet` (11), moldura e `Logo` (9), células do scanner, `Address` e `CardError` (6).

## 4. Desvios do plano

- **Passo 1, `next build` no Windows:** o build local falha ao copiar a saída `standalone` (EPERM ao criar links simbólicos). Os tamanhos "antes" e "depois" vêm do `next build` do estágio `build` do `apps/web/Dockerfile` (`docker build --target build`), sem mexer na árvore. O "antes" foi medido antes de qualquer mudança, com o `apps/web` igual ao do `182af9b`.
- **Linha de base de specs:** a contagem real é de 27 arquivos e 81 casos (o número 79 vinha do intent anterior). Depois da U1: 28 arquivos e 86 casos.
- **Rotas:** o build lista 22 rotas (as 20 de página mais `/_not-found` e `/api/health`); a tabela traz as 22.
- **Links legais na barra lateral** e **`--warning`:** ver as decisões acima.
- **Passo 16:** capturas pendentes (seção 7).
- **Defeito D-U1-1, teste instável (aberto):** no run `47722627335` do `ci` (commit `36c5bb6`), o job `e2e` falhou uma vez em `e2e/zz-paper-real-unico/paper-real-unico.spec.ts` ("at 360 px neither /pnl nor /bots scrolls sideways"): `bots-list` não apareceu em 30 s em `/bots` a 360 px. O mesmo caso passou no `smoke` do mesmo commit e na nova execução só do `e2e`, que ficou verde. A U1 não muda `features/bots/BotList.tsx`; o run não guardou captura do `e2e`. Fica registrado como defeito (team.md: teste instável nunca é ignorado em silêncio) para investigar na U2, que migra a tela de bots.

## 5. Tamanho do JavaScript por rota ("First Load JS")

| Rota | Antes (182af9b) | Depois | Variação |
|---|---|---|---|
| `/` | 160 kB | 189 kB | +18,1% |
| `/_not-found` | 104 kB | 104 kB | 0 |
| `/api/health` | 103 kB | 103 kB | 0 |
| `/bots` | 154 kB | 182 kB | +18,2% |
| `/bots/[botId]` | 169 kB | 196 kB | +16,0% |
| `/bots/new` | 149 kB | 176 kB | +18,1% |
| `/bots/new/[botId]` | 154 kB | 181 kB | +17,5% |
| `/conta` | 148 kB | 176 kB | +18,9% |
| `/convite` | 126 kB | 126 kB | 0 |
| `/convite/[codigo]` | 126 kB | 126 kB | 0 |
| `/entrar` | 122 kB | 136 kB | +11,5% |
| `/novo-aceite` | 112 kB | 112 kB | 0 |
| `/pnl` | 161 kB | 188 kB | +16,8% |
| `/privacidade` | 114 kB | 115 kB | +0,9% |
| `/real` | 150 kB | 178 kB | +18,7% |
| `/real/ativacao` | 148 kB | 175 kB | +18,2% |
| `/real/carteira` | 103 kB | 103 kB | 0 |
| `/real/deposito-saque` | 148 kB | 175 kB | +18,2% |
| `/real/modo` | 146 kB | 174 kB | +19,2% |
| `/real/ordens` | 149 kB | 177 kB | +18,8% |
| `/scanner` | 150 kB | 180 kB | +20,0% |
| `/termos` | 114 kB | 115 kB | +0,9% |
| Compartilhado por todas | 103 kB | 103 kB | 0 |

Nenhuma rota passou de 20%; o `/scanner` ficou exatamente no limite (+30 kB sobre 150 kB). Explicação: o aumento de cerca de 27 a 30 kB nas rotas com sessão é a moldura nova, que toda tela logada carrega: o Dialog do Radix (para o `Sheet` do menu, com o foco preso e a trava de rolagem), o `class-variance-authority`, o `tailwind-merge` e os ícones do `lucide-react` (importados um a um). No `/scanner` soma-se a tabela e os alertas novos; no `/entrar`, o `Card`, o `Alert` e o `Button`. O CSS do Tailwind é um arquivo à parte (43 kB) e não entra nessa coluna. Como a moldura é compartilhada, as Units seguintes não devem repetir esse custo.

## 6. Pedido ao responsável

Antes do commit, acrescentar ao `scripts/verify.sh` o spec novo `e2e/csp-radix`, que só lê a conta do smoke e por isso não leva o prefixo `zz-`. Sugestão: na linha do `playwright test`, logo depois de `e2e/u9-dashboard`, por exemplo `... e2e/u9-dashboard e2e/csp-radix e2e/u3-identity-access ...`. Os arquivos de `.github/workflows/` e o `scripts/verify.sh` não foram tocados.

## 7. Evidências do ponto de controle

### Capturas (pendentes)

Pendentes, porque o ambiente local roda a imagem anterior à U1 e sem a conta do smoke. Com o `verify.sh` de pé, capturar com o Playwright em 1280 px e 360 px, em `code-generation/screenshots/`:

- W1 `/entrar`; W2 `/`; W3 `/scanner`;
- um erro (por exemplo, `login-rejected` ou `scanner-error`), um vazio (`dashboard-bots-empty` ou `scanner-empty-filtered`) e um `unknown` (célula `scanner-holders-*` com `data-status="UNKNOWN"`).

### Conferência à mão (lista para o fundador)

Em cada navegador (Firefox e Safari no computador; Chrome do Android e Safari do iPhone), abrir W1, W2 e W3 e conferir:

1. Fontes Inter e JetBrains Mono carregadas, sem pedido a servidor externo (aba de rede).
2. Nenhum erro de CSP no console, inclusive ao abrir "Enviar feedback" e o menu.
3. A partir de 1280 px: barra lateral de 240 px, item atual destacado. Abaixo: botão "Menu", painel pela esquerda, foco no primeiro item, Esc ou toque fora fecham e o foco volta ao botão.
4. Selo "MODO PAPER (simulado)" no topo e a carteira abreviada sem menu.
5. W2: cartões Simulado (US$) e Real (SOL) separados, nunca somados; em 360 px, uma coluna e sem rolagem lateral.
6. W3: filtros nativos funcionam (o seletor nativo do sistema abre no celular), tabela rola dentro da própria região em 360 px, dica da célula aparece ao focar ou passar o mouse, `unknown` com "?" e texto.
7. Foco visível (anel amarelo) em todo controle pelo teclado; com "reduzir movimento" ligado no sistema, diálogos e menu abrem sem animação.
8. As demais telas (bots, P&L, REAL, conta, termos) continuam legíveis com o tema novo (CSS antigo lendo as variáveis novas).
