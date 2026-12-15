# Componentes de interface — U4 `u4-real-web`

Base: `functional-spec.md` e `rules.md` desta pasta, as pranchetas `WebReal`, `WebRealAtivacao`, `WebRealSaque`, `WebRealModo` e `WebRealOrdens`, `inception/contract-design/contract-summary.md` (C3: a moldura recebe `title` e `titleTag`; C5: catálogo e tema) e o código de `apps/web/src/features/real` no commit `9d501a0` [desc] [scope] [Q1].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1]: as perguntas de `functional-design-questions.md`, nesta pasta.

## Hierarquia

```text
AppShell (U1: moldura, h1 por title, selo por titleTag)
├── RealArea (W15, W18, W19, W20) — liberação, carteira, estados de entrada
│   ├── OverviewScreen (W15)
│   │   ├── PauseBanner, ReleaseStatus            (estados, sem prancheta)
│   │   ├── BalanceGrid  → cartão "Saldo"
│   │   ├── ModeCard     → cartão "Modo"
│   │   ├── CapSection   → cartão "Teto de operação" (+ MoneyConfirmDialog)
│   │   └── PnlPart → RealPnlCard (+ posições e ConditionalDialog, desvio nº 36)
│   ├── DepositWithdrawScreen (W18, withdrawal)
│   │   ├── avisos: termos pendentes, kill switch, PauseBanner
│   │   ├── cartão "Depositar"
│   │   ├── cartão "Sacar" (+ MoneyConfirmDialog, Progress)
│   ├── ModeScreen (W19)
│   │   └── ModeForm → ModeSelector (+ MoneyConfirmDialog)
│   └── OrdersScreen (W20)
│       ├── OrdersTabs → OrdersList (tabela ≥ 768 px; cartões abaixo) | ConditionalsTab
│       └── FiscalExportPanel (desvio nº 40)
└── ActivationScreen (W16, sem RealArea)
    ├── ActivationSteps (novo, Q2)
    ├── TermsStep | ConsentStep (+ MoneyConfirmDialog) | DoneStep
    └── estados: carregando, indisponível, liberação, erro
Peças comuns: RealBadge, OrderStateBadge, RealErrorNotice, SolAmountInput, real-classes.ts
```

## Componente novo

### ActivationSteps — BR2.2

| Propriedade | Tipo | Uso |
|---|---|---|
| `current` | `1 \| 2 \| 3` | o passo aberto; o item leva `aria-current="step"` |
| `steps` | `readonly string[]` | os três nomes do catálogo: "Termos do REAL", "Consentimento", "Pronto" |
| `label` | `string` | o `aria-label` da `ol`, do catálogo ("Etapas da ativação") |
| `doneLabel` | `string` | o texto só para leitores de tela dos passos concluídos, do catálogo ("concluído") |

Cada item é um `li` em pílula de 13 px e 600 (raio total, 6 px por 12 px): o atual no par do REAL (`real` do tema), com o texto "N · nome"; os concluídos no par de sucesso, só com o nome e o `doneLabel` em `sr-only`; os futuros na superfície discreta, com "N · nome". O separador "·" e o número vêm de uma função do catálogo (por exemplo, `activation.stepItem(n, name)`), nunca escritos no componente. Sem estado, sem `style`, sem texto próprio. Fica em `features/real/components`.

## Componentes que mudam

### RealBadge — BR6.1

Só o texto `realMessages.badge` ("REAL") na variante `real` do `Badge` do kit; o `span` com "◆" sai. Os `testId` de cada lugar ficam (`real-badge`, `real-overview-title-badge`, `real-activation-badge`, `app-nav-real-badge`, `app-real-badge`, `bot-mode-badge`, `wizard-mode-badge` e os demais).

### OrderStateBadge — BR6.2

O mapa `ICONS` e o `span aria-hidden` saem; ficam `ORDER_STATE_VARIANTS`, `orderStateVariant`, o texto do catálogo, o "· Valor reservado: …" da ordem em conferência e o `whitespace-normal`.

### real-classes.ts — BR6.3, BR6.4

| Constante | Mudança |
|---|---|
| `realMainClasses` | máximo de 1180 px (`max-w-[73.75rem]`) no lugar de 1080 px; uma variante de 880 px (`max-w-[55rem]`) para a ativação |
| `realCardClasses`, `realTileClasses` | saem (Q1); quem as usa passa às classes de cartão da prancheta |
| nova: cartão do REAL | superfície e linha do tema, raio de 20 px, padding de 28 px ou 24 px, coluna com 12 a 20 px entre os itens |
| `realInsetClasses` | raio de 14 px (hoje `rounded-md`), padding de 14 px, superfície discreta |
| `realValueClasses` | sem mudança (JetBrains Mono com dígitos de largura igual) |
| `realOptionCardClasses` | raio de 16 px e padding de 16 px da prancheta; o resto como hoje |
| `realSegmentRailClasses`, `realSegmentTabClasses` | sem mudança de comportamento; altura de 40 px e 14 px, como a prancheta |

Nenhuma cor solta: as cores vêm das variáveis do tema (`bg-card`, `border-border`, `bg-muted`, `text-muted-foreground`, `text-text-secondary`, os pares `real`, `success`, `warning`, `error`).

### OverviewScreen — BR1.1 a BR1.8

| Parte | Estrutura | Textos (catálogo) |
|---|---|---|
| `BalanceGrid` | `section` com `aria-label` "Saldo" (novo); linha com o rótulo e o total (44 px, 700, −0,03em, `tabular-nums`, fonte do texto) e as duas pílulas à direita; `dl` com as quatro partes (blocos de 14 px de raio, 180 px de base, valor na Mono de 15 px) | `overview.section` (novo: "Saldo"), `overview.total`, `overview.deposit`, `overview.orders`, as quatro partes; `overview.lastReconciliation` (desvio nº 34) |
| `ModeCard` | `section` com `aria-labelledby` no h2 "Modo" (17 px, 700); o nome (22 px, 700) no `real-overview-mode`; a descrição; "Trocar modo" (pílula de contorno de 40 px) | `overview.mode`, `mode.options`, `overview.changeMode` |
| `CapSection` | h2 "Teto de operação"; `form` em linha com o `SolAmountInput` (160 px de base) e "Salvar teto"; acima, a linha do teto atual com o aviso do administrador, e abaixo a frase do caminho (desvio nº 35) | `cap.*` |
| `RealPnlCard` | linha com o h2 e "Separado do PAPER…" à direita (`ml-auto`, 13 px); grade de três blocos; as posições com "Definir stop e alvo" (desvio nº 36); seta ▲ ou ▼ escondida antes do valor, na cor do sinal, e o h2 sem selo (Q7) | `pnl.*` |

Estado: o de hoje (`useLoad` da carteira, do P&L e da liberação; `value`, `touched`, `confirming`, `signing`, `notice` e `problem` do teto). Nenhuma leitura nova.

### ActivationScreen — BR2.1 a BR2.6

| Parte | Mudança |
|---|---|
| tela | `ActivationSteps` acima do cartão do passo, só nos passos 1, 2 e 3; main de 880 px |
| `TermsStep` | sai o `p` "Passo 1 de 3"; h2 de 22 px |
| `ConsentStep` | sai o "Passo 2 de 3"; h2 "Consentimento" de 22 px; nota com o escudo num bloco de 14 px de raio; campo até 320 px; "Assinar na carteira" em pílula de 48 px; "Cancelar" como link em pílula de contorno para "/", sem chamada (Q9) |
| `DoneStep` | sai o "Passo 3 de 3"; h2 "Pronto" de 20 px; rótulo sem os dois-pontos; endereço na Mono de 14 px num bloco de 12 px de raio; "Copiar" ao lado do endereço (desvio nº 37) |

### DepositWithdrawScreen — BR3.1 a BR3.5

| Parte | Mudança |
|---|---|
| "Depositar" | h2 de 22 px; a frase da prancheta (Q11); endereço na Mono de 14 px num bloco; "Copiar" em pílula de contorno de 44 px; a nota em 13 px |
| "Sacar" | h2 de 22 px; o destino com o endereço abreviado num `span` na Mono, entre as duas partes do texto de `withdrawTo` (as palavras não mudam, e o `real-withdraw-destination` fica no parágrafo inteiro); `dl` em duas colunas com blocos de 14 px de raio; os dois rótulos de hoje do valor livre (desvio nº 38) e a nota da prancheta em 13 px (Q12); os três botões numa linha que quebra |

As condições de exibição e de habilitação dos botões e a lógica de `limited`, `parsed`, `pending`, do acompanhamento e da venda total não mudam.

### ModeScreen, ModeSelector — BR4.1 a BR4.5

| Parte | Mudança |
|---|---|
| `ModeScreen` | `title` passa a `mode.screenTitle` (novo: "Modo do REAL"); "Salvar modo" (`mode.save` muda de "Salvar") |
| `ModeSelector` | dentro do `label`, " (atual)" num `span` de peso 400 na cor discreta; o nome acessível continua "<nome> (atual)"; legend de 20 px |
| `MoneyConfirmDialog` | sem `amount` e sem `destination`, o efeito é um `p` com `${testId}-effect`; com um dos dois, a `dl` de hoje |

### OrdersScreen, OrdersTabs, OrdersList — BR5.1 a BR5.6

| Parte | Mudança |
|---|---|
| tela | `title` passa a "Ordens" (`orders.title` muda de "Ordens REAL") |
| `OrdersTabs` | `aria-label` da tablist do catálogo ("Ordens") |
| `OrdersList` | `TableScroll` com o rótulo `orders.tableLabel` (novo: "Tabela de ordens REAL"), num cartão com padding de 8 por 12 px; cabeçalhos em caixa alta de 12 px, 600, cor discreta, espaçamento 0,04em; valores na Mono de 13 px, alinhados à direita; as oito colunas de hoje, com "Data e hora (seu fuso)" (desvio nº 39) |
| cartões abaixo de 768 px | como hoje |
| `FiscalExportPanel` | abaixo das abas, no cartão da prancheta, sem a borda lateral (desvio nº 40) |

## Validação dos formulários

| Campo | Regra (sem mudança) | Mensagem (catálogo de hoje) |
|---|---|---|
| Novo teto em SOL | `parseSol` com máximo de 10 SOL; vazio, inválido, negativo, mais de 9 casas, acima do máximo e zero recusados antes do envio | `cap.invalid.*` |
| Teto inicial em SOL (máximo 10) | a mesma regra, com 1 por padrão | `cap.invalid.*` |
| Valor do saque em SOL | `parseSol` positivo, até o saldo livre, até 9 casas | `depositWithdraw.invalid.*` |
| Modo | um dos três; o mesmo do atual deixa "Salvar modo" desabilitado | `mode.unchanged` |
| Caixa dos termos do REAL | marcada para "Continuar" | `activation.continueDisabled` |

## Integração com a API

Nenhuma chamada nova, retirada ou alterada. As telas continuam usando `realReads` (liberação, carteira, P&L, ordens, saques), `realCall` com `changeRealPreferences`, `requestRealChallenge` (`ACTIVATE`, `RAISE_CAP`, `RAISE_MODE`), `activateBotWallet`, `changeRealMode`, `acceptTerms`, `getCurrentLegalDocuments` e as chamadas de saque e de venda total, com as `Idempotency-Key` de `useMoneyAction`, como hoje.

## Textos novos no catálogo `features/real/messages.ts`

| Chave (sugestão) | Texto | Origem |
|---|---|---|
| `overview.section` | "Saldo" | `WebReal` (`aria-label` da seção) |
| `activation.stepsLabel` | "Etapas da ativação" | `WebRealAtivacao` |
| `activation.stepNames` | "Termos do REAL", "Consentimento", "Pronto" | `WebRealAtivacao` (o primeiro já existe em `termsTitle`) |
| `activation.stepDone` | "concluído" | Q2 (só para leitores de tela) |
| `mode.screenTitle` | "Modo do REAL" | `WebRealModo` |
| `mode.save` | "Salvar modo" (no lugar de "Salvar") | `WebRealModo` |
| `orders.title` | "Ordens" (no lugar de "Ordens REAL") | `WebRealOrdens` |
| `orders.tableLabel` | "Tabela de ordens REAL" | `WebRealOrdens` |
| `depositWithdraw.depositIntro` | "Envie SOL da sua carteira principal para o endereço da carteira do bot:" | `WebRealSaque` (Q11) |
| `depositWithdraw.alwaysAvailable` | "O saque para a carteira principal fica disponível a qualquer momento, inclusive com o REAL pausado." | `WebRealSaque` (Q12) |
| `orders.columns.date` | "Data e hora (seu fuso)" (no lugar de "Data (seu fuso)") | Q13 |

## Assumptions & Open Questions

- Os nomes das chaves novas são sugestões; a geração de código pode escolher outros, desde que os textos fiquem no catálogo do REAL.
