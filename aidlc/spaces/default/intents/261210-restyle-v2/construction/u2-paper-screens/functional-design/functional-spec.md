# Especificação funcional — U2 `u2-paper-screens`

Base: `inception/units-generation/unit-of-work.md` (U2) e `unit-of-work-story-map.md`, `inception/user-stories/stories.md` (US2.1, US2.2 e US2.3), `inception/requirements-analysis/requirements.md` (FR7.2, FR9, FR10, NFR5, NFR7), `inception/domain-design/components.md` (WebPaperScreens), `inception/contract-design/contract-summary.md` (C1 a C3), `inception/refined-mockups/mockups.md`, `ideation/rough-mockups/wireframes.md` (coluna h1), `functional-design-questions.md` (Q1 a Q3) e `rules.md` desta pasta.

A U2 implementa US2.1, US2.2 e US2.3 no `apps/web`: passa ao visual do canvas as telas do PAPER do convidado, W4 a W14. Usa o tema, o kit, o selo e a moldura da U1 sem mudá-los (C1 a C3). Esta página é a fonte dos fluxos e das transições de tela; as regras estão em `rules.md`.

## Entidades da Unit

A U2 não cria entidade nem dado no servidor. Ela só lê duas estruturas de interface que já existem, o estado do bot e o valor que pode ser `unknown`, e as liga às variantes do selo da U1:

```mermaid
erDiagram
  BotState ||--|| BadgeVariant : "mostra-se como"
  DisplayValue }o--|| BadgeVariant : "unknown mostra-se como neutral"
  BotState {
    string state "DRAFT, VALIDATED, ACTIVE, PAUSED, CLOSING_PENDING, STOPPED"
    bool deleted
  }
  DisplayValue {
    string status "KNOWN ou UNKNOWN"
    string unit "US$ no PAPER, SOL no REAL"
  }
  BadgeVariant {
    string variant "paper, real, success, warning, error, neutral"
  }
```

Em texto: cada estado do bot é mostrado por uma variante do selo (BR1.2); um valor `unknown` é mostrado pelo selo neutro (BR4.1).

## Telas da Unit

| Tela | Rota | Componente de hoje | Prancheta | h1 (sem mudança) |
|---|---|---|---|---|
| W4 | `/bots` | `features/bots/BotList` | `WebBots` | Meus bots |
| W5 | `/bots/new` | `features/bots/BotCreate` | `WebBotNovo` | Novo bot |
| W6 | `/bots/new/[botId]` | `features/bots/BotWizard` | base de `WebBotNovo` (BR2.2) | Assistente do bot, com o selo do modo |
| W7 | `/bots/[botId]` | `features/bots/BotDetail` | `WebBot` | nome do bot, com o selo do modo |
| W8 | `/pnl` | `features/pnl/PnlScreen` | `WebPnl` | Resultado |
| W9 | `/conta` | `features/account/AccountScreen` | `WebConta` | Conta |
| W10 | `/convite` | `features/auth/InviteScreen` | `WebConvite` | Entrar com convite |
| W11 | `/convite/[codigo]` | `features/auth/InviteScreen` | leiaute de W10 (BR2.2) | Entrar com convite |
| W12 | `/novo-aceite` | `features/reacceptance/ReacceptanceScreen` | `WebNovoAceite` | Novo aceite dos termos |
| W13 | `/termos` | `features/legal/LegalPage` | `WebTermos` | Termos de uso |
| W14 | `/privacidade` | `features/legal/LegalPage` | leiaute de W13 (BR2.2) | Política de privacidade |

## Selo do estado do bot

| Estado | Texto de hoje | Variante (BR1.2) |
|---|---|---|
| `DRAFT` | Rascunho | `neutral` |
| `VALIDATED` | Pronto para iniciar | `neutral` |
| `ACTIVE` | Ativo | `success` |
| `PAUSED` | Pausado | `warning` |
| `CLOSING_PENDING` | Encerramento pendente | `warning` |
| `STOPPED` | Encerrado | `neutral` |
| excluído | Excluído (com a data de hoje) | `neutral` |

O selo envolve só o texto de hoje e leva o `data-testid` de hoje: `bots-state-<id>` na lista e `bot-state` no detalhe, onde "Estado:" e o `bot-header` ficam como hoje (BR1.1); `data-status` e `data-deleted` não mudam (BR1.3). As pausas e os motivos continuam em texto ao lado do selo, em `bot-reasons`, como hoje.

## Selo do estado do pedido de dados (W9)

| Estado | Texto de hoje | Variante (BR1.4) |
|---|---|---|
| `RECEIVED` | Recebido | `neutral` |
| `AWAITING_VERIFICATION` | Aguardando verificação | `neutral` |
| `IN_PROGRESS` | Em andamento | `warning` |
| `DONE` | Concluído | `success` |
| `REFUSED` | Recusado | `error` |

O selo leva o `data-testid` de hoje (`data-requests-row-status` na lista) e só o texto de hoje.

## Fluxos

### F1 — Abrir uma tela com sessão (W4 a W9)

1. A moldura da U1 aparece, com o menu e o topo, e o item da tela marcado em `aria-current`.
2. A tela mostra o estado carregando de hoje dentro do cartão da região (BR6.1).
3. Com a resposta da API, a tela mostra os dados nos cartões da prancheta, com o h1 de hoje (BR2.1).
4. Se a resposta falha, a tela mostra o selo de erro com o texto e a ação de recuperação de hoje (BR6.1).
5. Se não há dado, a tela mostra o texto e a ação de hoje no cartão (BR6.1).

### F2 — Criar um bot (W5 → W6 → W7)

1. Em W5, a pessoa escolhe como o bot escolhe os tokens e dá o nome, nos campos de 44 px da prancheta; os rádios e os `<select>` que um teste dirige continuam nativos (`team.md`, "Controles que os testes dirigem").
2. "Criar rascunho" leva a W6, que mostra cada etapa num cartão, com a lista "Etapa N de 5" de hoje (BR2.2).
3. Ao terminar, a pessoa chega a W7; o estado aparece no selo (BR1.2).

### F3 — Ver o resultado (W8)

1. A pessoa escolhe o período no grupo de hoje, com os rótulos de hoje ("Desde o início", "Hoje" e os demais), desenhado como o trilho de pílulas da prancheta (BR2.4).
2. O cartão Simulado mostra os valores em US$, o selo `paper` e o aviso "Simulado: não é dinheiro real." (BR3.1, BR3.3).
3. Abaixo, o cartão Real mostra os valores em SOL pelo `money.ts`, com o selo REAL (BR3.1, BR3.2).
4. Nenhum valor soma os dois cartões; a comparação de bots continua com os lados separados (BR3.1).
5. A caixa "Comparar com o período anterior" e o cartão "Ordens PAPER" da prancheta não entram (BR2.3).

### F4 — Entrar por convite (W10, W11) e aceitar os termos novos (W12)

1. A tela sem sessão mostra o cabeçalho com a marca e o botão "Tema escuro" antes do h1 (BR5.1).
2. O cartão central mostra o h1, o texto, o campo do código (só em W10) e a ação "Conectar Phantom" em botão de pílula.
3. Em W12, as caixas de aceite continuam nativas e o envio continua o de hoje; o resumo dos documentos não muda (BR5.2).

### F5 — Ler os termos e a privacidade (W13, W14)

1. O cabeçalho com a marca e o botão "Tema escuro" aparece (BR5.1).
2. O índice "Nesta página" e o documento aparecem no leiaute de `WebTermos`; abaixo de 768 px o índice começa recolhido, como hoje.
3. Versão não encontrada mostra o h1 de hoje; erro de leitura mostra o selo de erro com o texto de hoje (BR5.3).

## Transições de tela

| Tela | Estado atual | Evento | Próximo estado |
|---|---|---|---|
| W4 a W9 | carregando | resposta com dados | com dados |
| W4 a W9 | carregando | resposta vazia | vazio |
| W4 a W9 | carregando | falha | erro |
| W4 a W9 | erro | ação de recuperação de hoje | carregando |
| W7 | carregando | bot inexistente ou de outra conta (404) | não encontrado (`BotNotFound`, h1 e ação de hoje) |
| W4, W7 | com dados | excluir o bot | diálogo de exclusão; depois o aviso de desfazer (`UndoToast`) de hoje |
| W8 | com dados | troca de período | carregando |
| W13, W14 | carregando | versão não existe | não encontrada |
| qualquer | qualquer tema | ativar "Tema escuro" | a mesma tela no outro tema (U1) |

## Resumo das regras

| Grupo | Regras |
|---|---|
| Estados do bot e do pedido de dados | BR1.1 a BR1.4 |
| Prancheta e textos | BR2.1 a BR2.4 |
| Resultado | BR3.1 a BR3.3 |
| `unknown` | BR4.1 |
| Telas sem sessão | BR5.1 a BR5.3 |
| Qualidade | BR6.1 a BR6.4 |
| Prova visual | BR7.1 |

## Fora desta Unit

- A caixa "Comparar com o período anterior" e o cartão "Ordens PAPER" de `WebPnl`: vão para a lista de um intent futuro no resumo da Unit (BR2.3).
- As pastas `features/real/` e `app/real/` e o `OrderStateBadge`: são da U3. Os componentes do REAL que as telas da U2 mostram (por exemplo, `RealBadge`) são usados como estão.
- Os gráficos do canvas: são da U5.
- A seta e o sinal da variação no painel: ficaram para a U3.

## Histórias

Esta Unit implementa as histórias de `inception/user-stories/stories.md`: US2.1 (W4 a W7), US2.2 (W8 e W9) e US2.3 (W10 a W14).

## Assumptions & Open Questions

None.
