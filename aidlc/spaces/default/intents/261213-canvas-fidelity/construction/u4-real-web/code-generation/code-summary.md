# Resumo da geração de código — U4 `u4-real-web`

Base: `code-generation-plan.md` e `unit-test-instructions.md` desta pasta (passos 1 a 17), `functional-design/` (BR1.1 a BR8.7, tabela "Casos afetados (BR8.1)", decisões do fundador Q1 a Q14, todas A, desvios nº 34 a nº 40), `nfr-requirements/`, `nfr-design/`, `infrastructure-design/cicd-pipeline.md` e o código do commit de partida `cc6ae6a` [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## O que foi feito

As cinco telas do REAL do `apps/web` passaram ao layout das pranchetas `WebReal`, `WebRealAtivacao`, `WebRealSaque`, `WebRealModo` e `WebRealOrdens`, só no visual, nos textos de tela e na marcação. Nenhuma chamada, `Idempotency-Key`, desafio (`ACTIVATE`, `RAISE_CAP`, `RAISE_MODE`), teto, modo, flag, saída ou caminho do saque mudou. O servidor, o contrato, o `money.ts`, `src/components/ui`, a CSP, as fontes e os `package.json` ficaram sem diff.

Ordem seguida (Testing Contract `custom`, "demais camadas": implementar a camada e, em seguida, escrever e rodar os testes dela): linha de base; marcas comuns e os testes que as leem; pares de contraste; visão geral; ativação; modo; depósito e saque; ordens; capturas; guardas; documentação.

## Arquivos

| Arquivo | O que mudou |
|---|---|
| `apps/web/src/features/real/messages.ts` | chaves novas: `overview.section`, `pnl.arrow` (tipo `Record<Exclude<LamportsSign,'zero'>,string>` vindo do `money.ts`), `activation.stepsLabel`, `stepNames`, `stepDone`, `stepItem(n, nome)`, `mode.screenTitle`, `orders.tabsLabel`, `orders.tableLabel`, `depositWithdraw.depositIntro`, `withdrawToBefore`, `withdrawToAfter`, `alwaysAvailable`; trocadas: `mode.save` ("Salvar modo"), `orders.title` ("Ordens"), `orders.columns.date` ("Data e hora (seu fuso)"); saíram `activation.step` ("Passo N de 3"), `depositText` e `withdrawTo`, sem outro uso |
| `features/real/components/real-classes.ts` | `realMainClasses` em 1180 px; `realNarrowMainClasses` (880 px); `realCardClasses` e `realTileClasses` saíram; novas `realPanelClasses` (padding de 28 px a partir de 768 px) e `realPanelCompactClasses` (24 px); `realInsetClasses` com raio e padding de 14 px; `realOptionCardClasses` com raio de 16 px |
| `features/real/components/RealBadge.tsx` | só o texto "REAL", sem o `span` do "◆" |
| `features/real/components/OrderStateBadge.tsx` | sem o mapa `ICONS` e sem o `span` do glifo |
| `features/real/components/RealPnlCard.tsx` | h2 sem o `RealBadge`; "Separado do PAPER…" na mesma linha a partir de 1280 px; função pura `realPnlArrow` e a seta num `span aria-hidden` antes do texto; cartão `realPanelClasses` |
| `features/real/components/ActivationSteps.tsx` (novo) | trilho "Etapas da ativação" sem estado e sem texto próprio; `stepState` e `activationStepVariants` (`cva`) exportados |
| `features/real/components/MoneyConfirmDialog.tsx` | sem valor e sem destino, o efeito é um `<p data-testid="<testId>-effect">`; com um dos dois, a `dl` de hoje |
| `features/real/components/ModeSelector.tsx` | " (atual)" num `span` de peso 400 na cor discreta, dentro do mesmo `label` |
| `features/real/components/ConditionalsTab.tsx`, `FiscalExportPanel.tsx` | só a classe do cartão (`realPanelClasses`) |
| `features/real/screens/OverviewScreen.tsx` | seção "Saldo"; total na fonte do texto, 44 px a partir de 768 px (32 px abaixo), `tabular-nums`; partes em blocos de 14 px com base de 180 px; h2 "Modo" e o nome em 22 px; teto com o campo e "Salvar teto" numa linha que quebra |
| `features/real/screens/ActivationScreen.tsx` | main de 880 px; trilho nos passos 1, 2 e 3; sem "Passo N de 3"; nota do consentimento em bloco de 14 px; campo até 320 px; "Assinar na carteira" de 48 px e "Cancelar" (`Link` para `/`, sem chamada, fora da tela com a confirmação aberta); rótulo do endereço sem os dois-pontos |
| `features/real/screens/ModeScreen.tsx` | h1 "Modo do REAL" |
| `features/real/screens/DepositWithdrawScreen.tsx` | cartões da prancheta (h2 de 22 px, 20 px entre eles); frase do "Depositar"; destino em duas partes com o endereço abreviado na Mono; nota "O saque … a qualquer momento" no fim do cartão, fora dos ramos dos botões |
| `features/real/screens/OrdersScreen.tsx` | tablist "Ordens"; região "Tabela de ordens REAL" num cartão de 20 px de raio com padding de 8 por 12 px; cabeçalhos em caixa alta de 12 px; valores na Mono de 13 px à direita; cartões abaixo de 768 px com `realPanelCompactClasses` |
| `apps/web/src/lib/theme/contrast.ts` e `apps/admin/src/lib/theme/contrast.ts` | `['gain','muted']` e `['loss','muted']` no `TEXT_PAIRS`; a cópia do admin é a única linha fora do `apps/web` (exigida pelo `parity.test.ts`) |
| `apps/web/e2e-captures/captures.spec.ts` | `realCaptureRoute` e `withRealRoute`; W15 a W20 com respostas simuladas só de leitura |
| Testes | `ActivationSteps.test.tsx` (novo), `real-look.test.tsx`, `base.test.tsx`, `OrderStateBadge.test.tsx`, `OverviewScreen.test.tsx`, `ActivationScreen.test.tsx`, `ModeScreen.test.tsx`, `DepositWithdrawScreen.test.tsx`, `OrdersScreen.test.tsx`, `components/shell/AppShell.test.tsx`, `app/theme.test.ts` |

`git diff --stat cc6ae6a -- apps`: 27 arquivos alterados, 1252 inserções e 262 remoções, mais 2 arquivos novos (`ActivationSteps.tsx`, 84 linhas; `ActivationSteps.test.tsx`, 112 linhas).

## Decisões

- `realPanelClasses` no lugar de `realCardClasses` e `realTileClasses`, nos oito usuários, na mesma mudança; ela leva as classes completas do cartão do kit (`bg-card`, `border-border`) e o raio de 20 px, então serve a um `CardSection` e a um elemento comum (cartão de ordem). Abaixo de 768 px o padding é de 20 px, porque 360 px não tem prancheta e o cartão de 28 px apertaria os valores.
- `realPnlArrow(value)` devolve `null` para `Unknown` e para `'zero'` e, nos demais casos, `text.pnl.arrow[signOfLamports(value)]`; é o mesmo sinal da cor (`realPnlColorClasses`) e do "+"/"-" (`formatSignedSol`). O componente não compara o valor com nada.
- Os pares `gain`/`loss` sobre `muted` passam nas duas paletas dos dois apps (`theme.test.ts`: claro e escuro, 4,5:1); nenhuma cor do `theme.css` mudou.
- A tablist ganhou a chave própria `orders.tabsLabel` ("Ordens") para não depender do h1.
- O total do saldo fica em 32 px abaixo de 768 px e em 44 px a partir dele, como a tela de entrada já faz com o título grande; 360 px não tem prancheta.
- Na rota simulada das capturas, a leitura `GET /api/v1/real/orders?state=QUOTED` (a do aviso "Ordem para assinar" da moldura) recebe uma página vazia, para nenhum aviso aparecer por cima da tela; as demais leituras de ordens recebem as três ordens fixas. É só dado de teste.

## Decisões do fundador aplicadas (Q1 a Q14, todas A)

- Q1: "◆" sai do `RealBadge`, os símbolos saem dos estados das ordens e a borda violeta sai só dos cartões; os avisos (`noticeClasses('real')`) e o `Alert` `real` mantêm a borda, e o aviso ⛔ do kill switch continua.
- Q2: trilho "Etapas da ativação". Q3: captura da W16 no consentimento, por `page.route`. Q4: efeito em parágrafo nos diálogos de troca de modo.
- Q5 a Q14: desvios nº 34 (linha da conferência do saldo), nº 35 (teto atual e frase do caminho), nº 36 (posições com "Definir stop e alvo"), nº 37 ("Copiar" no "Pronto"), nº 38 (rótulo do valor livre, inclusive "Disponível para saque agora"), nº 39 (oito colunas das ordens) e nº 40 (exportação do histórico abaixo das abas); Q7 setas ▲/▼; Q9 "Cancelar"; Q11 frase do depósito; Q12 nota do saque.
- Nenhum desvio novo: o nº 41 não foi preciso.

## Testes ajustados (tabela "Casos afetados (BR8.1)")

Nenhum caso foi apagado; cada ajuste confere o mesmo comportamento.

| Arquivo e caso | Ajuste | Regra |
|---|---|---|
| `components/shell/AppShell.test.tsx` — "shows "Carteira do bot" with the REAL label before "Conta"…" | `app-nav-real-badge` com o texto exato "REAL" e sem filho `aria-hidden` (era "◆ REAL") | BR6.1 |
| `features/real/components/base.test.tsx` — "RealBadge has text and icon…" (título passa a "RealBadge has text, never the color alone…") | `real-badge` com "REAL" exato e sem filho escondido; o contraste continua | BR6.1 |
| `features/real/components/OrderStateBadge.test.tsx` — os oito casos da tabela de estados (títulos sem o glifo) | só o texto e a variante, sem filho `aria-hidden` | BR6.2 |
| `OrderStateBadge.test.tsx` — "a state outside the map…" | "ARCHIVED" sem o "•" e sem filho escondido | BR6.2 |
| `OrderStateBadge.test.tsx` — "shows the reserved amount only on an ambiguous order…" | "Em conferência · Valor reservado: 0,200000000 SOL" sem "⟳" | BR6.2 |
| `OrderStateBadge.test.tsx` — "passes the test id of the row and of the card through" | "Confirmada" sem "✔" | BR6.2 |
| `features/real/screens/OrdersScreen.test.tsx` — "shows date in the time zone, token, side, amounts…" | `real-order-row-state-*` com "Confirmada" | BR6.2 |
| `OrdersScreen.test.tsx` — "an ambiguous order is "Em conferência" with its icon…" → "…with its text and the reserved amount" | texto sem o glifo | BR6.2 |
| `OrdersScreen.test.tsx` — "every order is also a card…" | "Falhou" sem "✖" | BR6.2 |
| `features/real/real-look.test.tsx` — "RealBadge is the real Badge of the UI kit, with icon and text" → "…with its text and no hidden glyph" | "REAL" exato, sem filho escondido | BR6.1 |
| `real-look.test.tsx` — "OrderStateBadge is a Badge with icon and text…" → "…with its text, never an Alert, and no hidden glyph" | mesma variante, sem filho escondido | BR6.2 |
| `real-look.test.tsx` — "W15: the title carries the REAL badge, the balance sits in REAL tiles and the cap in a REAL Card" → "…in muted blocks and the cap in a card of the artboard" | partes em `bg-muted` com raio de 14 px; saldo, teto e P&L com `bg-card` e `border-border`, sem `border-l-real` | BR6.3, BR6.4 |
| `real-look.test.tsx` — "W15: a gain … no arrow (BR3.2)" → "…the hidden arrow ▲ (BR1.6)" | seta ▲ no primeiro filho `aria-hidden`, "+" no texto, `text-gain` | BR1.6 |
| `real-look.test.tsx` — "W15: a loss takes the loss color…" | mais a seta ▼ e o "-" | BR1.6 |
| `real-look.test.tsx` — "W15: zero and an unknown unrealized P&L…" | mais: nenhuma seta em zero nem em "sem preço" | BR1.6, NFR15.8 |
| `real-look.test.tsx` — "W15: the total … in JetBrains Mono (BR2.1)" → "…the total of the server in the font of the text… (BR1.2)" | `real-overview-total` com `tabular-nums` e sem `font-mono`, texto igual; partes e P&L na Mono; sem `[style]` | BR1.2, NFR12.2 |
| `real-look.test.tsx` — "W18: the deposit address…" | cartões sem `border-l-real`, com `bg-card` e `border-border`; sem `[style]` | BR6.3 |
| `real-look.test.tsx` — "W19: each mode is an option card…" | raio de 16 px (`rounded-2xl`, `p-4`) no lugar de `rounded-md`; formulário no cartão da prancheta; sem `[style]` | BR6.3, BR6.4 |
| `real-look.test.tsx` — "W20: the tabs sit in the segmented rail…" | região, cartão de ordem e exportação sem `border-l-real`; sem `[style]` | BR6.3, BR5.3 |
| `features/real/screens/ActivationScreen.test.tsx` — "without the current terms it starts at step 1…", "after the acceptance … goes to step 2", "with the terms accepted it starts at step 2…", "confirms, signs … and activates…" | "Passo N de 3" passa ao item com `aria-current="step"` ("1 · Termos do REAL", "2 · Consentimento", "3 · Pronto") e ao "concluído" dos anteriores; no passo 3, o rótulo sem os dois-pontos | BR2.2, BR2.5 |
| `features/real/screens/OverviewScreen.test.tsx` — "shows the parts of the balance with 9 decimals…" | `real-overview-mode` com "Assinada" e o h2 "Modo" no cartão (era "Modo: Assinada") | BR1.4 |
| `OverviewScreen.test.tsx` — "…in its own card with the REAL label (S31)" → "…in its own card titled "P&L REAL (com taxas)" (S31)" | h2 "P&L REAL (com taxas)", nenhum selo no cartão, só o P&L REAL lido | BR1.6 |
| `app/theme.test.ts` | caso novo `toContainEqual` dos pares `gain`/`muted` e `loss`/`muted` (os pares rodam nas duas paletas pelo `it.each`) | NFR9.1 |

Casos novos: `ActivationSteps.test.tsx` (7); `ActivationScreen.test.tsx` (9: trilho ausente nos quatro estados sem passo, "Cancelar", confirmação aberta, "Copiar" e armazenamento, leituras do consentimento e do passo 1); `OverviewScreen.test.tsx` (3: seção "Saldo", endereços dos links, leituras); `ModeScreen.test.tsx` (5); `DepositWithdrawScreen.test.tsx` (7: 5 casos e os 2 do `it.each` do saque com kill switch e termos pendentes ou REAL desligado); `OrdersScreen.test.tsx` (5); `base.test.tsx` (1, o efeito em parágrafo); `real-look.test.tsx` (1, o caso de 2^53). Sem mudança e verdes: `badge-alert.test.tsx` (variante `real` do `Alert` com `border-l-real` e o exemplo "◆ REAL" do kit), `RealConfirmDialog.test.tsx`, `styles-guard.test.ts`, `SigningBanner.test.tsx`, `ExitsScreens.test.tsx`, `ConditionalDialog.test.tsx`, `DashboardRealPnl.test.tsx`, `ModeSelectorExits.test.tsx`, `ConditionalsTab.test.tsx`, `FiscalExportPanel.test.tsx`, `conditionals.test.ts`, `money.test.ts` e os testes de `features/bots` e `features/pnl`.

Leitores dos símbolos e da borda (passo 1): os mesmos da tabela; nenhum leitor fora dela.

### Duas expectativas do plano corrigidas pela medida (sem mudança de código)

O plano pedia "uma leitura de cada" ao abrir as telas. A medida mostra que a moldura também lê, desde a U1 e antes desta Unit, a liberação (item "Carteira do bot" do menu) e a carteira (aviso de assinatura, `session-real.ts`), com a mesma API simulada. Os testes novos conferem o número medido e dizem de onde vem cada leitura:

- W15, W16 (consentimento) e W19: `getRealRelease` 2 vezes e `getBotWallet` 2 vezes (uma da moldura e uma da tela); `getRealPnl` 1 vez na W15; `getCurrentLegalDocuments` nunca no consentimento e 1 vez no passo 1.
- W18: o plano dizia "`getRealRelease` nunca"; a tela tem, desde a U6 do intent `261113-trading-real-bot`, a sondagem do novo aceite (`useEffect` com `api.getRealRelease()`, que mostra a faixa "Aceite os termos novos"), além da leitura do menu. O `RealArea` desta tela continua sem ler a liberação (BR6.4). Medido: `getRealRelease` 2 vezes e `getBotWallet` 2 vezes.
- W20: `listRealOrders` uma vez com `limit: 20` e `listRealConditionals` só depois da troca de aba, como no plano.

## Contagem dos casos do `verify.sh`

`playwright test --list` sobre as pastas das linhas 161 e 162 do `scripts/verify.sh`, sem subir servidor:

| Momento | Casos |
|---|---|
| Partida (`cc6ae6a`, antes da primeira mudança) | 111 testes em 32 arquivos |
| Fim (árvore desta Unit) | 111 testes em 32 arquivos |

`git diff --quiet cc6ae6a -- scripts/verify.sh apps/web/e2e .github apps/api apps/txsigner apps/web/package.json apps/admin/package.json apps/web/pnpm-lock.yaml apps/admin/pnpm-lock.yaml apps/web/src/middleware.ts apps/web/src/components/ui apps/web/src/app/fonts infra scripts`: sem diff.

## Resultados locais

`pnpm` não está no PATH (o mesmo desvio da U1 a U3): os comandos rodaram pelos binários de `apps/web/node_modules/.bin` e `apps/admin/node_modules/.bin`.

| Comando | Resultado |
|---|---|
| Linha de base `jest src/features/real src/components/shell/AppShell.test.tsx src/app/theme.test.ts src/lib/theme` (web), antes da mudança | 24 suítes, 468 testes verdes |
| Mesmo comando, no fim | 25 suítes, 511 testes verdes |
| Linha de base `jest src/lib/theme src/app/theme.test.ts` (admin), antes | 5 suítes, 213 testes verdes |
| `jest src/lib/theme src/app/theme.test.ts src/lib/i18n/prohibited-terms.test.ts` (admin), no fim | 6 suítes, 222 testes verdes (os 4 pares novos nas duas paletas) |
| Guardas e listas fechadas do web (`real-lint`, `lint-rules`, `styles-guard`, `prohibited-terms`, `theme-script-guard`, `font-guard`, `middleware` com a CSP inteira, `theme.test.ts`, `lib/theme`, `money.test.ts`, `features/real`, `app/real`, `components/shell`, `badge-alert`, `features/bots`, `features/pnl`) | 76 suítes, 1101 testes verdes; nenhum arquivo de guarda mudou |
| `jest --coverage` (web, suíte inteira) | 151 suítes, 1954 testes verdes; linhas 95,09%, instruções 94,52%, ramos 88,22%, funções 91,9% (piso de 80% mantido) |
| `eslint .` (web) | sem erro nem aviso |
| `prettier --check .` (web) | verde |
| `tsc --noEmit` (web, inclui `e2e-captures/**`) | verde |
| `jest --coverage` (admin, suíte inteira, inclui `parity.test.ts`) | 48 suítes, 697 testes verdes; linhas 92,77% |
| `eslint .` e `tsc --noEmit` (admin) | verdes |
| `prettier --check .` (admin) | `src/` verde; o único aviso é o arquivo `apps/admin/aidlc/.aidlc-sessions/<sessão>.binding.json`, criado pelos hooks do AI-DLC em 2026-12-11, ignorado pelo git e fora do repositório; a CI não o vê |
| `next build` (web) | a compilação terminou (novo `.next/BUILD_ID`); o passo final falhou com `EPERM: operation not permitted, symlink` ao copiar a saída `standalone`, porque o Windows desta máquina não deixa criar links simbólicos; não é falta de memória nem erro do código. O job `smoke` da CI constrói a imagem do web e é o sinal desse passo |
| `check:bundle` (`guest-bundle-test.mjs`) sobre a compilação acima | verde: "926 files of the guest build, no administrative route" |

## Testes deixados para a CI

- Os specs de ponta a ponta e o `verify.sh` inteiro: só na CI (jobs `smoke` e `e2e`), pela regra do `project.md` de 2026-12-12; nenhum spec mudou.
- A suíte `e2e-captures`: não roda na máquina local nem na CI desta Unit; o run nos dois temas e a comparação lado a lado das pranchetas `WebReal*` ficam para o fim do intent, depois da U5 (`project.md`, 2026-12-14). O handler, o aborto dos métodos que gravam e o `unroute` no `finally` são conferidos na revisão do diff; o `tsc` e o ESLint são o sinal automático.
- Os jobs `backend`, `contract` e `txsigner`: a Unit não muda `apps/api` nem `apps/txsigner`.

## Portão de carga (NFR7.2)

Sem portão de carga: a Unit é só de visual nos apps web, sem código do servidor, do worker nem do TxSigner (`team.md`, "Desempenho": uma mudança só de visual nos apps web, mesmo nas telas do REAL, não aciona o `load-test`).

## Errata do NFR4.3 e do NFR15.10

O `performance-design.md` (NFR4.3) e o `security-design.md` (NFR15.10) dizem que o servidor do `captures` sobe com o REAL desligado. Isso está errado: o `run-captures.sh` roda uma cópia do `verify.sh` com a camada `infra/docker-compose.real.yml`, então o REAL está ligado lá, com o validador local e o KMS simulado (`infrastructure-design/cicd-pipeline.md`). A rota simulada continua necessária, para pôr cada tela no estado da prancheta (carteira ativa em `SIGNED`, P&L com ganho e perda, três ordens; carteira ausente para o consentimento da W16) e para impedir qualquer gravação durante as fotos: todo método diferente de `GET` é abortado.

## Pendências do fundador

- Vindas da U2 e ainda abertas: a opção `charts` com a busca de token no `load-test.yml` (pré-requisito do portão da publicação) e o passo `node --test 'scripts/load/*.test.mjs'` no job `frontend` do `ci.yml`.
- Desta Unit: nenhuma linha nova no `verify.sh` e nenhuma mudança de workflow.
- O único arquivo fora do `apps/web` é a cópia de teste `apps/admin/src/lib/theme/contrast.ts`, igual à do web, como pede o `parity.test.ts` do admin; ela só é importada por testes.

## Ponto de controle (passo 18)

Pendente: nada foi commitado. O ponto de controle é o run verde do `ci` do commit (jobs `smoke`, `e2e`, `frontend` e `admin`), com a árvore limpa fora dos registros do AI-DLC e o commit no remoto, conferido por `bash scripts/verify-checkpoint.sh` sem rodar o `verify.sh` local, e a aprovação do fundador. O SHA e o número do run entram aqui quando existirem.

## Assumptions & Open Questions

None.
