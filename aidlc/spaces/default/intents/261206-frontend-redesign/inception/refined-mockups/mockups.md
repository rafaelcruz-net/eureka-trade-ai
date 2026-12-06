# Mockups refinados — Novo visual do frontend

Base: `ideation/rough-mockups/wireframes.md` e `user-flow.md`, `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md`, `inception/practices-discovery/team-practices.md`, `design-system-mapping.md` e `refined-mockups-questions.md`.

Estes mockups detalham os esboços aprovados. Os textos que aparecem entre aspas são os de hoje. Onde o esboço trazia um texto que não existe ("Atividade ao vivo", "Usar convite"), vale o texto atual da tela (FR3.1). Os nomes de cor são as variáveis do `design-system-mapping.md`.

## 1. Inventário das 37 telas

Cada tela tem a sua rota, o componente de hoje, a parte, a história, o padrão visual e os diálogos que já existem nela. O total fecha em 20 telas no `apps/web` e 17 no `apps/admin`.

### `apps/web` (20)

| # | Rota | Componente de hoje | Parte | História | Padrão | Diálogos que já existem |
|---|---|---|---|---|---|---|
| W1 | `/entrar` | `LoginScreen` | B1 | US1.4 | cartão centralizado, sem barra lateral | — |
| W2 | `/` | `DashboardScreen` | B1 | US1.4 | cartões de resumo + tabela + lista ao vivo | pausa geral (`PauseButton`) |
| W3 | `/scanner` | `ScannerScreen` | B1 | US1.4 | filtros + tabela densa + painel de avaliação | painel de avaliação (`AssessmentPanel`) |
| W4 | `/bots` | `BotList` | B2 | US2.1 | tabela com ações | exclusão (`DeleteBotDialog`), encerramento REAL (`RealCloseDialog`), desfazer (`UndoToast`) |
| W5 | `/bots/new` | `BotCreate` | B2 | US2.1 | assistente em cartão | confirmação do REAL (`RealConfirmDialog`) |
| W6 | `/bots/new/[botId]` | `BotWizard` | B2 | US2.1 | assistente em cartão | confirmação do REAL, edição da seleção (`EditSelectionDialog`) |
| W7 | `/bots/[botId]` | `BotDetail` | B2 | US2.1 | cabeçalho + abas | exclusão, encerramento REAL, edição da seleção, condicionais (`ConditionalDialog`) |
| W8 | `/pnl` | `PnlScreen` | B2 | US2.2 | blocos por modo + tabela | — |
| W9 | `/conta` | `AccountScreen` | B2 | US2.3 | cartões de formulário | pedidos de dados (`DataRequestsSection`) |
| W10 | `/convite` | `InviteScreen` | B2 | US2.3 | cartão centralizado | — |
| W11 | `/convite/[codigo]` | `InviteScreen` | B2 | US2.3 | cartão centralizado | — |
| W12 | `/novo-aceite` | `LegalDocuments` | B2 | US2.3 | leitura + aceite | — |
| W13 | `/termos` | `LegalPage` | B2 | US2.3 | leitura com índice | — |
| W14 | `/privacidade` | `LegalPage` | B2 | US2.3 | leitura com índice | — |
| W15 | `/real` | `OverviewScreen` | B3 | US3.1 | visão geral do REAL | confirmação de valor (`MoneyConfirmDialog`), assinatura (`SigningDialog`) |
| W16 | `/real/ativacao` | `ActivationScreen` | B3 | US3.1 | formulário em cartão | confirmação de valor, assinatura |
| W17 | `/real/carteira` | redireciona para `/real` | B3 | US3.1 | sem tela própria (mantém o redirecionamento) | — |
| W18 | `/real/deposito-saque` | `DepositWithdrawScreen` | B3 | US3.1 | formulário + histórico | confirmação de valor (saque), assinatura |
| W19 | `/real/modo` | `ModeScreen` | B3 | US3.1 | formulário em cartão | confirmação de valor (modo e teto), assinatura |
| W20 | `/real/ordens` | `OrdersScreen` | B3 | US3.1 | tabela com estados | — |

Elementos de todas as telas do web: o botão e o diálogo de feedback (`FeedbackButton`, `FeedbackDialog`) e a faixa de assinatura do REAL (`SigningBanner`), com visual novo e o mesmo comportamento.

### `apps/admin` (17)

| # | Rota | Componente de hoje | Parte | História | Padrão | Diálogos que já existem |
|---|---|---|---|---|---|---|
| A1 | `/` | `SystemStatusPage` | B4 | US4.3 | cartões de estado (o elemento com `data-state` fica fora do Radix) | — |
| A2 | `/convites` | `InvitesPage` | B4 | US4.2 | tabela + ação | emitir (`IssueInviteDialog`), revogar (`RevokeInviteDialog`) |
| A3 | `/feedback` | `FeedbackListPage` | B4 | US4.2 | tabela | — |
| A4 | `/filtro-padrao` | `DefaultFilterPage` | B4 | US4.2 | formulário + histórico | confirmação da nova versão |
| A5 | `/metas` | `BetaGoalsPage` | B4 | US4.2 | cartões de meta | — |
| A6 | `/kill-switch` | `KillSwitchPage` | B4 | US4.3 | estado + ação | kill switch geral (`KillSwitchDialog`) |
| A7 | `/pedidos` | `AdminDataRequestList` | B4 | US4.2 | tabela | — |
| A8 | `/pedidos/novo` | `RegisterEmailRequestForm` | B4 | US4.2 | formulário em cartão | — |
| A9 | `/pedidos/[id]` | `AdminDataRequestDetail` | B4 | US4.2 | detalhe + ações | anonimização (`AnonymizeAccountDialog`) |
| A10 | `/real` | `RealUsersScreen` | B4 | US4.3 | tabela | — |
| A11 | `/real/usuarios/[id]` | `RealUserDetailScreen` | B4 | US4.3 | detalhe + ações | ação administrativa (`AdminActionDialog`) |
| A12 | `/real/divergencias` | `RealDivergencesScreen` | B4 | US4.3 | tabela + ações | ação administrativa |
| A13 | `/real/kill-switch` | `RealKillSwitchScreen` | B4 | US4.3 | estado + ação | kill switch do REAL (`AdminActionDialog`) |
| A14 | `/real/restauracao` | `RealRestoreScreen` | B4 | US4.3 | formulário + ação | ação administrativa |
| A15 | `/real/tokens` | `RealTokensScreen` | B4 | US4.3 | tabela + ações | ação administrativa |
| A16 | `/termos` | `LegalPage` | B4 | US4.2 | leitura (fora do `AdminShell`) | — |
| A17 | `/privacidade` | `LegalPage` | B4 | US4.2 | leitura (fora do `AdminShell`) | — |

### Diálogos do FR3.3: todos já existem

| Ação | Diálogo de hoje | Tela |
|---|---|---|
| Excluir bot | `DeleteBotDialog` | W4, W7 |
| Saque | `MoneyConfirmDialog` | W18 |
| Ativação do REAL | `MoneyConfirmDialog` | W16 |
| Mudança de modo e teto | `MoneyConfirmDialog` | W19 |
| Kill switch geral | `KillSwitchDialog` | A6 |
| Kill switch do REAL | `AdminActionDialog` | A13 |

Nenhum passo de confirmação novo é criado. Os 3 componentes base passam a usar o Radix por dentro, com as mesmas propriedades, títulos e `data-testid` (Q1).

## 2. Moldura do `apps/web` (1280 px ou mais)

```
+--------------------------------------------------------------------------------------------+
| [Pular para o conteúdo]  (visível só no foco)                                              |
+---------------------+----------------------------------------------------------------------+
| MemeTrade Analytics |  [Simulado]                          [ (o) 7xKX…9fQa  v ]  (Dropdown) |
| (card, 240 px)      +----------------------------------------------------------------------+
|                     |  [Alert: avisos do sistema, quando houver]                           |
|  [#] Painel     <-- |                                                                      |
|  [~] Scanner        |  Título (24/32, 600)                                                 |
|  [B] Bots PAPER     |  Descrição (14/20, muted-foreground)                                  |
|  [P] P&L PAPER      |  --------------------------------------------------------------      |
|  [W] Carteira do    |  conteúdo (max 1200 px, margem 24 px)                                 |
|      bot  [REAL]    |                                                                      |
|  [U] Conta          |                                                                      |
|  -----------------  |                                                                      |
|  Termos             |                                                                      |
|  Privacidade        |                                          [Enviar feedback]           |
+---------------------+----------------------------------------------------------------------+
```

- Item ativo: fundo `muted`, texto `foreground`, barra de 2 px em `primary` à esquerda e `aria-current="page"`.
- Os ícones da navegação são do lucide (`LayoutDashboard`, `Radar`, `Bot`, `LineChart`, `Wallet`, `User`), sempre ao lado do texto, com `aria-hidden`.
- O selo "Simulado" é um `Badge` de variante `simulated`, com borda `primary` e o texto de hoje.

## 3. Moldura abaixo de 1280 px (até 360 px)

```
+--------------------------------------+
| [=]  MemeTrade        [Simulado]     |
+--------------------------------------+
| [Alert] Melhor no computador...      |   <- aviso de hoje (não aparece em termos e privacidade)
+--------------------------------------+
| Título                               |
| [cartões em uma coluna]              |
| [tabela: rola dentro da região]      |
+--------------------------------------+
```

- O botão `[=]` (`Menu` do lucide, rótulo de hoje para o menu) abre o `Sheet` pela esquerda, com a mesma lista da barra lateral.
- O admin segue a mesma moldura, sem o aviso de computador, que ele não tem hoje (FR2.5).

## 4. Telas da parte B1

### W1 Entrar

```
           +--------------------------------------------+
           |          MemeTrade Analytics               |
           |  Entrar (h1)                               |
           |  texto de hoje sobre a carteira            |
           |  +--------------------------------------+  |
           |  | [icon] Phantom            [Conectar] |  |
           |  | [icon] Solflare           [Conectar] |  |
           |  +--------------------------------------+  |
           |  (i) A assinatura serve só para entrar e   |
           |      não autoriza operações.               |
           |  link de convite de hoje                   |
           +--------------------------------------------+
```

Cartão de 420 px centralizado sobre o `background`. Erro: `Alert` `destructive` acima da lista, com a mensagem de hoje.

### W2 Painel

```
+----------------------------------------------------------------------------+
| Painel                                                                     |
| +-----------------------------------+ +----------------------------------+ |
| | Simulado (US$)        [Simulado]  | | Real (SOL)            [REAL]     | |
| | Saldo         US$ 1.000,00        | | Saldo          0,000 SOL         | |
| | P&L      +US$ 12,40  (+1,2%) ▲    | | P&L       −0,010 SOL  ▼          | |
| | Bots ativos   2                   | | Bots ativos    0                 | |
| | aviso fixo de dinheiro simulado   | |                                  | |
| +-----------------------------------+ +----------------------------------+ |
| Bots (h2)                                               [Criar bot]       |
| [ Table: nome | modo | estado | P&L | última ação ]                        |
| atividade (h2, texto de hoje)   [ lista com horário ]   [Pausar tudo]      |
+----------------------------------------------------------------------------+
```

- O ganho usa `gain`, com "+" e a seta `TrendingUp`; a perda usa `loss`, com "−" e `TrendingDown`.
- O cartão Real só aparece com o REAL ligado.
- Os dois cartões nunca têm total somado.

### W3 Scanner

```
+----------------------------------------------------------------------------+
| Scanner                                                                    |
| Fonte: coingecko · 12:41 · cobertura 78% [(i) Tooltip do Radix]            |
| [ busca      ] [<select> liquidez] [<select> volume] [Limpar]              |
| +------------------------------------------------------------------------+ |
| | Token  | Preço        | Liquidez     | Volume 24h  | Holders | Risco    | |
| | BONK   | US$ 0,000014 | US$ 1,2 mi   | US$ 3,4 mi  | 52.364  | Médio    | |
| | XYZ    | US$ 0,0001   | [? unknown]  | US$ 12 mil  | [? unk] | —        | |
| +------------------------------------------------------------------------+ |
| [ painel de avaliação do token selecionado (Card) ]                        |
+----------------------------------------------------------------------------+
```

- **Filtros:** são `<select>` nativos, porque os specs os dirigem.
- **Ícone (i) da cobertura:** é o Tooltip do Radix que prova a CSP.
- **Selo `unknown`:** `Badge` `unknown` com o ícone `CircleHelp` e o texto "unknown". A dica de valor continua dentro da célula.

## 5. Telas da parte B2

### W4 Bots (lista)

```
| Bots (h1)                                                  [Criar bot]  |
| [ Table: Nome | [PAPER]/[REAL] | [Ativo]/[Pausado] | Seleção | P&L | ⋯ ] |
|   ações de hoje como botões ghost com ícone e texto                     |
| [UndoToast: "bot excluído" + Desfazer]  (canto inferior, 8 s de hoje)   |
```

### W5/W6 Criação do bot

```
| Criar bot (h1)                         Passo 2 de 4   [====------]      |
| +-------------------------------------------------------------------+   |
| | Tokens (h2)                                                       |   |
| | (o) Descoberta automática      ( ) Escolher tokens   <- rádios nativos |
| | Filtro padrão em uso: texto de hoje                               |   |
| +-------------------------------------------------------------------+   |
| [Voltar]                                              [Continuar]       |
```

### W7 Detalhe do bot

```
| Nome do bot (h1)  [PAPER] [Ativo]            [Pausar] [Excluir]        |
| [ Resumo | Ordens | Posições | Filtros em uso ]   <- Tabs do Radix      |
| conteúdo da aba: Cards e Tables                                         |
```

### W8 P&L

Os blocos Simulado (US$) e Real (SOL) são dois `Card` lado a lado, ou empilhados abaixo de 1280 px, sem total. Abaixo vem a tabela por bot, com o `Badge` "excluído" nos bots excluídos.

### W9 a W14 Conta, convite, novo aceite, termos e privacidade

- **Conta:** dados e pedidos de dados em `Card`.
- **Convite:** cartão centralizado como em entrar.
- **Novo aceite:** leitura com o botão de aceite fixo no fim.
- **Termos e privacidade:** coluna de leitura de 70 caracteres, com índice lateral a partir de 1280 px e uma coluna a partir de 320 px.

## 6. Telas da parte B3 (REAL)

```
| Carteira do bot (h1)  [REAL]                                            |
| [Alert real: REAL desligado | kill switch acionado | assinatura pendente]|
| +--------------------------------+ +----------------------------------+ |
| | Saldo           1,250 SOL      | | Endereço  7xKX…9fQa  [Copiar]    | |
| | Teto autorizado 2,000 SOL      | | Modo      assinado               | |
| +--------------------------------+ +----------------------------------+ |
| [Depositar]  [Sacar]   <- Sacar sempre visível, inclusive com kill switch |
```

- **Estados:**
  - REAL desligado: `Alert` com borda `real`;
  - kill switch acionado: `Alert` `destructive`;
  - saque pendente e ordem ambígua: `Badge` com texto e o ícone `Clock` ou `TriangleAlert`.

  A mensagem é sempre a de hoje.
- **Confirmação de valor (`MoneyConfirmDialog`):** `AlertDialog` com o valor em SOL, o destino em JetBrains Mono, o efeito em texto e os botões de hoje.

## 7. Telas da parte B4 (admin)

- **Moldura:** a mesma, com "Administração" no topo e a barra lateral com Início, Convites, Feedback, Pedidos de dados, Filtro padrão, Metas, Kill switch e REAL (com subitens).
- **Termos e privacidade (A16, A17):** ficam fora do `AdminShell`, como hoje.
- **Filtro padrão (A4):** segue o esboço, com os pisos como texto de ajuda (`aria-describedby`).
- **Kill switch (A6, A13):** estado atual em texto grande, com `Badge` "Ligado" ou "Desligado" e ícone, e o botão que abre o diálogo de hoje.

## 8. Capturas de cada parte (FR5.2, Q3)

| Parte | Capturas em 1280 px e 360 px |
|---|---|
| B1 | W1, W2, W3; um erro (W2 sem API), um vazio (W2 sem bots), um `unknown` (W3) |
| B2 | W4 a W14; um erro, um vazio (W4 sem bots), um diálogo de exclusão aberto |
| B3 | W15, W16, W18, W19, W20; REAL desligado, kill switch acionado, saque pendente, ordem ambígua, confirmação de saque aberta |
| B4 | A1 a A17; um erro, um vazio (A2 sem convites), o diálogo de kill switch aberto |

A conferência à mão em cada parte cobre o Firefox e o Safari no computador e o Chrome do Android e o Safari do iPhone entre 360 e 390 px (Q4; NFR8).
