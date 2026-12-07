# Especificação funcional — U2 `u2-web-paper-screens`

Base: `functional-design-questions.md` (Q1 e Q2), `rules.md` (BR2.1 a BR2.21), `inception/user-stories/stories.md` (US2.1, US2.2, US2.3, US5.1 e US5.2), `inception/units-generation/unit-of-work.md` (U2), `inception/refined-mockups/mockups.md` (W4 a W14), `inception/domain-design/components.md` e `inception/contract-design/contract-summary.md`.

A U2 troca o visual das telas PAPER do `apps/web`, que hoje ainda usam o CSS antigo. Comportamento, textos, rotas, chamadas à API e `data-testid` continuam os de hoje. As regras da U1 (BR1.1 a BR1.24) valem para toda tela migrada. A U2 não cria entidade nem regra de negócio nova, então não há `entities.md`.

## 1. Fluxos

### F1 — Lista de bots (W4)

1. A pessoa abre `/bots`. Enquanto a lista carrega, aparece o `Skeleton`. Se der erro, aparece o `Alert` com o `correlationId` e o botão de tentar de novo de hoje (BR2.13).
2. Com bots, a lista é uma `Table` dentro do `TableScroll`. A tabela leva o `data-testid` `bots-list`, e cada linha (`tr`) leva `bots-row-<botId>` (BR2.1). Cada célula traz o que a linha de hoje (`BotRow`) já mostra, com os mesmos `data-testid` e atributos `data-*`:
   - **Nome:** o nome do bot.
   - **Modo:** `bots-mode-<id>`, com o selo `bots-mode-badge-<id>`.
   - **Estado:** `bots-state-<id>` em texto, mais os motivos da pausa (`bots-reasons-<id>`) e o horário de retomada (`bots-restart-<id>`) quando existem.
   - **P&L:** `bots-pnl-<id>`, com `data-sign` e `data-status`, ou os textos de rascunho e de indisponível de hoje.
   - **Ações:** o link `bots-open-<id>` ("Abrir" ou "Continuar rascunho"), os botões rápidos `bots-pause-<id>` e `bots-resume-<id>` e `bots-delete-<id>`.
   A coluna "seleção de tokens" do AC2.1.1 não entra: o `BotSummary` do contrato não traz a seleção, e a U2 não muda a API. O AC2.1.1 fica registrado como ajustado (seção 6).
3. O filtro de modo continua com os três rádios nativos de hoje, `bots-mode-filter-ALL`, `-PAPER` e `-REAL` (BR2.11). Ao mostrar todos os bots, o foco volta ao rádio "Todos", como hoje. O aviso fixo do simulado e o aviso da quantidade própria continuam como `Alert`.
4. Sem bots, aparece o estado vazio de hoje com a ação "Criar bot".
5. A exclusão abre o `DeleteBotDialog` (ou o `RealCloseDialog`, quando o bot REAL tem posição). Ao confirmar, a linha sai e o `UndoToast` mostra "Desfazer" (BR2.5, BR2.6).

### F2 — Criação do bot (W5, W6)

1. `/bots/new` cria o rascunho como hoje e leva a `/bots/new/[botId]`.
2. Cada passo do assistente (modo, seleção, limites e, no REAL, limites da conta e confirmação) fica num `Card`. O título h2 do passo vem com o progresso em texto, "Passo N de M" (BR2.2).
3. Ao avançar ou voltar, o foco vai para o h2 do passo, que tem `tabIndex=-1`.
4. Os rádios e as caixas de seleção continuam nativos (BR2.11). Os erros de validação de hoje aparecem junto ao campo, ligados por `aria-describedby`.
5. A confirmação do REAL (`RealConfirmDialog`) e a edição da seleção (`EditSelectionDialog`) continuam com os passos de hoje (BR2.5).

### F3 — Detalhe do bot (W7, decisão Q1)

1. A pessoa abre `/bots/[botId]`. O cabeçalho mostra o h1 com o nome, o selo do modo, o estado (`bot-state`) e os controles de hoje (pausar, retomar, parar, editar limites, excluir).
2. Logo abaixo do cabeçalho fica a barra de atalhos, um `nav` com `aria-label`. Os links são Resumo, Filtros e último ciclo, Resultado, Limites e uso e Atividade, e cada um aparece só quando a parte dele está na tela (BR2.4).
3. As partes ficam empilhadas, cada uma num `Card` com h2, e todas visíveis, sem aba (BR2.3). A ordem e as condições de hoje não mudam:

   | Parte (atalho) | Conteúdo | Aparece quando |
   |---|---|---|
   | Resumo | linha do modo, avisos (`bot-notice`, `bot-paused-positions`) | sempre |
   | Filtros e último ciclo | `BotFilterPanel`; `LastCycleTokens` | o painel, sempre; o último ciclo, fora de DRAFT |
   | Resultado | `PnlModeBlock`; `BotPnlLines` | o bloco, quando o P&L do bot existe; as linhas, só no REAL |
   | Limites e uso | `LimitsInUse`; `DayUsagePanel` | os limites, quando o bot tem limites; o uso do dia, só no PAPER e fora de DRAFT e VALIDATED |
   | Atividade | `StaleDataNotice`, `TradesPanel`, `RejectionsPanel`; `DecisionsList` | os três primeiros, só no PAPER; as decisões, sempre |

   Uma parte aparece quando ao menos um item dela aparece, e o atalho dela segue a parte. O aviso de dado antigo (`StaleDataNotice`) fica em Atividade, logo antes das operações, onde está hoje.
4. Ao ativar um atalho, a página rola até a parte, e o foco vai para o h2 dela (`tabIndex=-1`). Com `prefers-reduced-motion`, a rolagem é instantânea (BR2.18).
5. Os diálogos de parar, editar limites, excluir, encerrar o REAL e editar a seleção abrem como hoje. Eles prendem o foco e o devolvem ao botão que os abriu (BR2.5).

### F4 — P&L (W8)

1. `/pnl` mostra o seletor de período nativo de hoje.
2. Os blocos Simulado (US$) e Real (SOL) são dois `Card` (`pnl-modes`). A partir de 1280 px ficam lado a lado; abaixo disso, empilhados. Não existe total geral (BR2.7).
3. O aviso fixo fica só no bloco Simulado. O bloco Real só aparece com o REAL ligado.
4. A tabela por bot fica dentro do `TableScroll`, com o `Badge` "Excluído" nos bots excluídos. Os valores mostram o sinal e o texto (BR2.8).
5. A comparação, o razão e a reconciliação ficam como hoje, só com o visual novo.

### F5 — Conta, convite e novo aceite (W9 a W12)

1. **Conta:** os dados da conta e a seção de pedidos de dados ficam em `Card`, e os formulários usam `Label` e `Input` (BR2.9).
2. **Convite (`/convite` e `/convite/[codigo]`):** um cartão centralizado, como o de entrar, com o campo do código e o texto de hoje.
3. **Novo aceite:** o resumo dos termos fica num cartão de leitura, as caixas de aceite continuam nativas e o botão de aceite fica no fim do conteúdo.

### F6 — Termos e privacidade (W13, W14)

1. As páginas abrem sem sessão, como hoje.
2. O texto fica numa coluna de leitura de cerca de 70 caracteres (`max-w-[70ch]` ou equivalente do tema).
3. A partir de 1280 px, o índice fica numa coluna lateral fixa durante a rolagem. Abaixo disso, ele fica acima do texto, recolhido como hoje (BR2.10).
4. "Pular para o conteúdo" continua sendo o primeiro foco, e o índice move o foco pelo teclado como hoje.
5. A tabela de retenção fica dentro do `TableScroll` e, em 320 px, empilha como hoje.

### F7 — Fim da Unit

1. As telas da U2 deixam de usar as classes antigas. Saem do `legacy.css` os blocos que ficaram sem uso, conferido por busca em `src`, e o resumo da Unit lista os blocos removidos (BR2.12).
2. O teste instável D-U1-1 é investigado ao migrar o `BotList` (BR2.21).
3. O ponto de controle traz as capturas de W4 a W14, o tamanho do JS por rota e a conferência à mão (BR2.19).

## 2. Transições de estado das telas

As telas não ganham estado novo. O mesmo diagrama vale para W4 a W12:

```mermaid
stateDiagram-v2
    [*] --> Carregando
    Carregando --> Pronta: resposta com dados
    Carregando --> Vazia: resposta sem itens
    Carregando --> Erro: falha (Alert com correlationId)
    Erro --> Carregando: tentar de novo
    Pronta --> DialogoAberto: ação com confirmação
    DialogoAberto --> Pronta: cancelar ou concluir (foco volta ao botão)
```

Texto alternativo: a tela começa carregando. Dali vai para pronta, vazia ou erro; do erro volta a carregar quando a pessoa tenta de novo. Na tela pronta, uma ação com confirmação abre o diálogo, que, ao fechar, devolve a tela e o foco.

O assistente de criação (W6) segue os passos de hoje: Modo → Seleção → Limites → (REAL: limites da conta e confirmação) → Validado. "Voltar" retorna ao passo anterior, e cada mudança de passo leva o foco ao h2 do passo.

## 3. Telas da Unit

| Tela | Rota | Componente | Diálogos |
|---|---|---|---|
| W4 | `/bots` | `BotList` | `DeleteBotDialog`, `RealCloseDialog`, `UndoToast` |
| W5 | `/bots/new` | `BotCreate` | `RealConfirmDialog` |
| W6 | `/bots/new/[botId]` | `BotWizard` | `RealConfirmDialog`, `EditSelectionDialog` |
| W7 | `/bots/[botId]` | `BotDetail` | parar, limites, `DeleteBotDialog`, `RealCloseDialog`, `EditSelectionDialog` |
| W8 | `/pnl` | `PnlScreen` | — |
| W9 | `/conta` | `AccountScreen` | pedidos de dados (`DataRequestsSection`) |
| W10, W11 | `/convite`, `/convite/[codigo]` | `InviteScreen` | — |
| W12 | `/novo-aceite` | `ReacceptanceScreen` | — |
| W13, W14 | `/termos`, `/privacidade` | `LegalPage` | — |

O `ConditionalDialog` do REAL, que a maquete W7 cita, pertence às telas do REAL (U3). Na U2 ele só recebe o visual do diálogo base da U1, que já está em uso.

## 4. Testes Jest afetados

Um teste Jest só é ajustado quando a marcação que ele lê muda, por exemplo a lista de bots, que passa de `ul` para `Table`. O ajuste confere o mesmo comportamento e fica listado no resumo da Unit. Os specs de ponta a ponta não mudam.

## 5. Resumo das regras (derivado de `rules.md`)

- **Telas de bots:** BR2.1 a BR2.6 (lista em tabela, assistente em cartões, detalhe sem abas com atalhos, diálogos de hoje e `UndoToast` próprio).
- **P&L:** BR2.7 e BR2.8 (dois blocos, nunca somados, e sinal com texto).
- **Conta, convite, novo aceite, termos e privacidade:** BR2.9 e BR2.10.
- **Comuns:** BR2.11 a BR2.20 (controles nativos, `legacy.css`, estados, specs e cobertura, CSP, foco, 360 px, movimento, ponto de controle e lint).
- **Defeito herdado:** BR2.21 (D-U1-1).

## 6. Ajustes registrados

O AC2.1.1 ("seleção de tokens" na lista de bots) foi ajustado pela revisão desta Unit: a lista não ganha essa coluna, porque o `BotSummary` do contrato não traz a seleção e a U2 é só visual, sem mudança de API. A seleção continua no detalhe do bot (Filtros e último ciclo).

O AC2.1.3 ("abas que funcionam pelas setas do teclado") foi ajustado pela decisão Q1 desta Unit: o detalhe do bot usa uma barra de atalhos no lugar das abas, porque as abas esconderiam o que os specs sem mudança leem. O `@radix-ui/react-tabs` não entra na lista fechada de dependências.
