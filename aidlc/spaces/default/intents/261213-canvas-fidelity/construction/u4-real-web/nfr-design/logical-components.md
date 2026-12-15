# Componentes lógicos — U4 `u4-real-web`

Base: `performance-design.md` e `security-design.md` desta pasta, `functional-design/frontend-components.md`, `functional-design/rules.md` (BR6.1 a BR6.3, BR7.1 a BR7.6, BR8.7), `inception/domain-design/components.md` (`WebRealScreens`) e `inception/contract-design/contract-summary.md` (C3, C5), conferidos no código do commit `d26a904` [desc] [scope].

A U4 não cria serviço, fila, tabela, rota nem recurso de infraestrutura, e não muda o servidor. Os "componentes" são módulos de `apps/web/src/features/real` (mais os lugares do `RealBadge` fora dele) e um caso da suíte `e2e-captures`. O raio de impacto de uma falha é a tela que usa o módulo; os de maior raio são o `RealBadge` (dez arquivos, depois que o `RealPnlCard` deixa de usá-lo) e `real-classes.ts` (todas as telas do REAL). O código de produção do `apps/admin` não muda; só a cópia de teste `lib/theme/contrast.ts` ganha os mesmos dois pares do web (paridade, revisão 1, R-01).

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Inventário

| Componente | Arquivos | Muda | Teste que guarda |
|---|---|---|---|
| RealMoney (sem mudança) | `features/real/money.ts` | nada; `signOfLamports`, `formatSignedSol`, `formatSolAmount` e `UNKNOWN` são só chamados | `money.test.ts`; bloco `money.ts` do ESLint |
| RealCatalog | `features/real/messages.ts` (já na `CATALOGS`) | chaves novas e trocadas da tabela de `security-design.md` (NFR14.1), inclusive `pnl.arrow` e as duas partes de `withdrawTo` | `prohibited-terms.test.ts` |
| RealLook | `features/real/components/real-classes.ts` | `realMainClasses` em 1180 px e variante de 880 px; `realCardClasses` e `realTileClasses` saem; `realPanelClasses` nova; `realInsetClasses` e `realOptionCardClasses` com os raios da prancheta | `real-look.test.tsx`; `styles-guard.test.ts` e o contraste sem mudança |
| RealBadge | `features/real/components/RealBadge.tsx` | só o texto "REAL", sem o "◆" | `base.test.tsx`, `AppShell.test.tsx`, `real-look.test.tsx` |
| OrderStateBadge | `features/real/components/OrderStateBadge.tsx` | sem `ICONS` | `OrderStateBadge.test.tsx`, `OrdersScreen.test.tsx` |
| RealPnlCard | `features/real/components/RealPnlCard.tsx` | h2 sem selo; `realPnlArrow` nova (seta por `signOfLamports`); cartão sem borda | `real-look.test.tsx` (setas, 2^53), `OverviewScreen.test.tsx` |
| MoneyConfirmDialog | `features/real/components/MoneyConfirmDialog.tsx` | sem `amount` nem `destination`, o efeito em parágrafo (Q4) | `base.test.tsx`, `ModeScreen.test.tsx` |
| ModeSelector | `features/real/components/ModeSelector.tsx` | " (atual)" num `span`; legend de 20 px | `ModeScreen.test.tsx`, `ModeSelectorExits.test.tsx` |
| ActivationSteps (novo) | `features/real/components/ActivationSteps.tsx` | trilho sem estado, `cva` por estado, textos por propriedade | `ActivationSteps.test.tsx` |
| ActivationScreen | `features/real/screens/ActivationScreen.tsx` | trilho, sem "Passo N de 3", "Cancelar" (`Link` para `/`), "Copiar" ao lado do endereço | `ActivationScreen.test.tsx`; spec `real-bot-wallet` |
| OverviewScreen | `features/real/screens/OverviewScreen.tsx` | seção "Saldo", h2 "Modo", total na fonte do texto, cartões da prancheta | `OverviewScreen.test.tsx`; specs `real-ui`, `real-v2-exits` |
| DepositWithdrawScreen | `features/real/screens/DepositWithdrawScreen.tsx` | frase do "Depositar", destino em duas partes com `span`, nota do "Sacar" | `DepositWithdrawScreen.test.tsx`; specs `real-ui`, `real-bot-wallet` |
| ModeScreen | `features/real/screens/ModeScreen.tsx` | h1 "Modo do REAL", "Salvar modo" | `ModeScreen.test.tsx`; spec `real-ui` |
| OrdersScreen, ConditionalsTab, FiscalExportPanel | `features/real/screens/OrdersScreen.tsx`, `components/ConditionalsTab.tsx`, `components/FiscalExportPanel.tsx` | h1, tablist, região, cabeçalho da data; cartões sem borda | `OrdersScreen.test.tsx`, `ConditionalsTab.test.tsx`, `FiscalExportPanel.test.tsx`; specs `real-v1-exports`, `real-v2-exits`, `u3-real-csp` |
| Lugares do RealBadge fora do REAL (sem mudança de código) | `components/shell/PrimaryNav.tsx`, `TopBar.tsx`, `features/real/components/SigningBanner.tsx`, `features/bots/BotList.tsx`, `BotWizard.tsx`, `BotDetail.tsx`, `ModeStep.tsx`, `features/pnl/PnlModeBlock.tsx` | só o selo que recebem | os testes de cada um que leem o selo; ajustados se lerem "◆" |
| Avisos com borda (sem mudança) | `components/screen-classes.ts` (`noticeClasses('real')`), `components/ui/alert.tsx` (variante `real`) | nada | `badge-alert.test.tsx`, `RealConfirmDialog.test.tsx` |
| RealCaptures | `apps/web/e2e-captures/captures.spec.ts` | W15 a W20 com `realCaptureRoute` (quatro `GET` simulados, não-`GET` abortado, `unroute` no `finally`); W16 no consentimento; esperas sem `real-unavailable` | `tsc` e ESLint de `e2e-captures`; revisão; run do fim do intent |
| ContrastPairs | `apps/web/src/lib/theme/contrast.ts` e a cópia `apps/admin/src/lib/theme/contrast.ts` (só testes importam) | `[gain, muted]` e `[loss, muted]` no `TEXT_PAIRS` | `theme.test.ts` dos dois apps, `parity.test.ts` do admin |
| CSP e guardas (sem mudança) | `src/middleware.ts`, `real-lint.test.ts`, `lint-rules.test.ts`, `guest-bundle-test.mjs`, `styles-guard.test.ts`, `prohibited-terms.test.ts` | nada | eles mesmos na CI |

## Isolamento e raio de impacto

- **Servidor:** fora da Unit. Nenhuma chamada nova, retirada ou alterada; o contrato `openapi-guest.yaml` e o `schema.d.ts` não mudam, então nenhum cliente nem teste de contrato é alcançado.
- **Peças comuns:** o `RealBadge` aparece em dez arquivos; uma falha nele aparece em todos, e por isso o `base.test.tsx` confere o texto exato e a ausência de filho escondido, e o `AppShell.test.tsx` o confere no menu. `real-classes.ts` alcança as cinco telas; a troca de `realCardClasses` por `realPanelClasses` é feita nos oito arquivos no mesmo commit, e o `tsc` reprova um import que ficou.
- **Telas:** cada tela é independente. O de maior risco é o `DepositWithdrawScreen`, porque esconder o saque é a falha mais grave da Unit; as mudanças nele ficam fora dos ramos que decidem os botões (`security-design.md`, NFR15.3). O `ActivationScreen` ganha o único elemento interativo novo ("Cancelar"), que só navega e fica inalcançável com a confirmação aberta.
- **Valores:** a seta, a cor e o "+" saem do mesmo `signOfLamports` do `money.ts`; a Unit não acrescenta função ao `money.ts`.
- **Modos:** o `RealPnlCard` continua recebendo só o P&L REAL; nenhum componente recebe os dois modos.
- **Captura:** a rota simulada vive só durante as seis capturas do REAL, num só teste fora do `verify.sh`, e não deixa sair nenhum método que grava.
- **Fica de fora:** o código de produção do `apps/admin`, `apps/api`, worker, TxSigner, banco, migrações, `src/components/ui`, `scripts/` e `.github/workflows/`.

## Assumptions & Open Questions

None.
