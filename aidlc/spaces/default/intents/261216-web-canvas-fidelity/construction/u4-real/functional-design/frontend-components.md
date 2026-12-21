# Componentes do app na U4 (u4-real)

Valores das pranchetas WebReal, WebRealAtivacao, WebRealSaque, WebRealModo e WebRealOrdens. As regras de sempre continuam:
- cores, raios e sombras vêm do tema;
- nada usa `style`;
- todo texto, inclusive `aria-label`, vem do catálogo `features/real/messages.ts`;
- dinheiro é formatado só por `features/real/money.ts`;
- nenhum `localStorage` nem biblioteca de transação nas pastas do REAL.

O kit compartilhado com o admin (`button.tsx`, `card.tsx`, `dialog.tsx`, `alert-dialog.tsx`, `input.tsx` e `label.tsx`) não muda. O visual novo vem dos arquivos só do web, `components/ui/canvas/*` e `components/ui/canvas-dialog.tsx`, e das classes do REAL em `features/real/components/real-classes.ts`. Continuam iguais os `data-testid`, os `id`, os papéis (`alertdialog`, `tab`, `tabpanel`, `region`, `radio`, `list`), os rótulos lidos por `getByLabel` exato e a ordem do Tab.

## Medidas comuns das telas do REAL

- `main`: a moldura de hoje; 1180 px (`realMainClasses`) e 880 px na ativação (`realNarrowMainClasses`).
- Cartão grande: fundo `card`, borda 1 px, raio 20, padding 28 a partir de 768 px. Vale para Saldo, Consentimento, Termos, Depositar, Sacar e o formulário de modo.
- Cartão compacto: raio 20, padding 24. Vale para Modo, Teto de operação, P&L REAL e Pronto (`CanvasCard`, mantendo `data-slot="card"`).
- h2: 17/700 nos cartões compactos (`canvasCardTitleClasses`); 22/700 em Consentimento, Depositar e Sacar; 20/700 em Pronto e na legenda do modo.
- Bloco interno: `bg-muted`, raio 14, padding 14 (12 no saque), rótulo 12 px `muted`, valor em JetBrains Mono 15 px sem peso 500.
- Endereço: Mono 14 px sobre `bg-muted`, raio 12.
- Nota: 13 px `muted`.

## Kit do canvas: uso nesta Unit

| Peça | Onde | Observação |
|---|---|---|
| `canvasButtonVariants` (`canvas/button.tsx`) | todos os botões e links-pílula | `primary`: "Depósito e saque", "Salvar teto", "Continuar", "Assinar na carteira" (48 px, padding 24), "Ir para Depósito e saque", "Sacar" (padding 22), "Salvar modo" (padding 24), "Confirmar". `secondary`: "Ordens", "Trocar modo" (40 px), "Cancelar", "Copiar", "Sacar tudo", "Vender tudo e sacar", "Carregar mais", "Tentar de novo", "Cancelar saída". A variante `money` nunca é usada no REAL |
| `CanvasCard` e `canvasCardTitleClasses` | Modo, Teto, P&L REAL e Pronto | o Pronto acrescenta `border-dashed border-btn-border` |
| `canvasInputClasses` e `canvasLabelClasses` (`canvas/field.tsx`) | dentro do `SolAmountInput` | o componente continua dono do `id`, da dica, do erro e do `errorTestId`; o campo do saque ocupa a largura do cartão |
| `CanvasNotice` | aviso da assinatura (escudo `Shield`) e avisos de estado (variante de atenção, BR4.12) | ícone com `aria-hidden` ao lado do texto |
| `optionCardClasses` (só a constante) | cartões do modo | a estrutura continua: `<p>` com o rádio nativo e o `<label htmlFor>` só com o nome; a descrição por `aria-describedby` |
| `segmentedGroupClasses` (só a constante) | trilho das abas das ordens | as abas continuam `role="tab"` com `aria-selected` |
| classes de `canvas-dialog.tsx` | `ModalDialog` e `MoneyConfirmDialog` | aplicadas ao `AlertDialogContent` e ao `AlertDialogTitle` de hoje; o papel continua `alertdialog` |
| `Badge` | `OrderStateBadge`, estado das condicionais, `RealBadge` | sem mudança no componente |
| `Table`, `TableScroll` e `plainTableClasses` | ordens e condicionais | o cabeçalho passa a caixa alta 12 px 600 `muted` com 0,04em nas duas tabelas |

Nenhum arquivo novo entra no kit. Se a geração de código precisar de um, ele fica só no web e entra na lista fechada do `parity.test.ts` do admin (BR4.14).

## Visão geral (`screens/OverviewScreen.tsx`, `components/RealPnlCard.tsx`)

- `BalanceGrid`: o total 44/700 (32 px abaixo de 768 px), "Depósito e saque" e "Ordens" com os botões do canvas; os quatro blocos com rótulo 12 px; "Saldo conferido em …" abaixo (D4-2).
- `ModeCard`: `CanvasCard`, o nome do modo em 22/700, a descrição em `text-text-secondary` e "Trocar modo".
- `CapSection`: `CanvasCard`, a linha do teto atual (D4-3), o formulário em linha com quebra e alinhado pela base, e a nota fixa com as duas frases (`text.cap.lowerPath` e `text.cap.raisePath`, cada uma num `<span>`). A dica dinâmica do campo sai, e o aviso depois de salvar continua.
- `RealPnlCard`: `CanvasCard`, os rótulos dos blocos com 12 px e as posições com "Definir stop e alvo" (D4-4).

## Ativação (`screens/ActivationScreen.tsx`, `components/ActivationSteps.tsx`)

- `ActivationSteps`: sem mudança (já segue a prancheta).
- `TermsStep`: cartão grande, caixa de rolagem `bg-muted` com raio 14, caixa nativa, motivo do bloqueio e "Continuar".
- `ConsentStep`: cartão grande, h2 22/700, `CanvasNotice` com `Shield` (sai o `ShieldCheck` e o `font-medium`), campo do canvas com `max-w-80`, "Assinar na carteira" e "Cancelar" (link para `/`, 48 px).
- `DoneStep`: cartão compacto tracejado, h2 20/700, rótulo 13 px, endereço inteiro no bloco de raio 12 com padding 10×12, "Copiar" e "Ir para Depósito e saque".

## Depósito e saque (`screens/DepositWithdrawScreen.tsx`)

- A grade, os textos e a ordem continuam. Só as classes mudam.
- "Depositar": o endereço inteiro com raio 12, "Copiar" e a nota.
- "Sacar": os blocos em `grid-cols-2` com padding 12 e rótulo 12 px; o campo `w-full`; os três botões (BR4.2) e a nota final.
- Não mudam `withdrawal`, `useQuietApi`, a falta de `disabled` nos três botões, o destino vindo de `wallet.mainWalletAddress` nem o corpo do pedido (BR4.1).

## Modo (`screens/ModeScreen.tsx`, `components/ModeSelector.tsx`)

- O formulário vira cartão grande, com a legenda 20/700.
- `realOptionCardClasses` passa a usar `optionCardClasses` (escolhido com `border-primary` e `bg-option-selected`, gap 14), o rádio com 18 px e `accent-primary`, e o desabilitado com opacidade 60% e "Em breve".
- "Salvar modo": primary com padding 24, desabilitado com o motivo quando nada mudou.

## Ordens (`screens/OrdersScreen.tsx`, `components/ConditionalsTab.tsx`, `FiscalExportPanel.tsx`)

- `realSegmentTabClasses`: 40 px, padding 18, 14/600, texto inativo `text-text-secondary`; a selecionada com `aria-selected:bg-segment-active aria-selected:text-foreground`, sem borda; o foco visível continua.
- Tabela: as oito colunas, na ordem Data e hora (seu fuso), Lado, Token, Quantidade, Saída, Taxa, Estado e Transação; o lado em 600; valores em Mono 13 px à direita.
- `ConditionalsTab`: o mesmo cartão e cabeçalho; o estado no `Badge` (mapa da BR4.11).
- `FiscalExportPanel`: cartão grande, campos do canvas e o botão secondary.

## Fluxos de interação

| Fluxo | Passos |
|---|---|
| Salvar teto | digita → valida → abaixar: PATCH e aviso / subir: confirmação → assinatura `RAISE_CAP` → aviso "Teto salvo." |
| Ativar | aceita os termos → "Continuar" → teto inicial → "Assinar na carteira" → confirmação → assinatura `ACTIVATE` → ativação → Pronto |
| Sacar | valor → "Sacar" → confirmação (Valor, Destino, Efeito) → pedido sem destino → acompanhamento até `CONFIRMED` ou `FAILED` |
| Sacar tudo / Vender tudo e sacar | botão → confirmação → pedido → acompanhamento ou progresso da venda |
| Trocar modo | escolhe o rádio → "Salvar modo" → confirmação → assinatura (só ao subir) → aviso "Modo X salvo." |
| Ordens | abre → tabela ou cartões → "Carregar mais" / setas para "Condicionais" → "Cancelar saída" → confirmação |

## Validação de formulários

Sem mudança de regra:
- teto: vazio, inválido, negativo, zero, mais de 9 casas, acima de 10 SOL;
- teto inicial: a mesma validação;
- saque: positivo, até 9 casas, até o saldo livre;
- modo: precisa ser diferente do atual;
- termos: a caixa precisa estar marcada;
- exportação: as datas, o período de até 1 ano e a ordem das datas.

## Integração com a API

Sem mudança: as mesmas rotas, os mesmos corpos, as mesmas chaves de idempotência e o mesmo tratamento de erros (401 expira a sessão, 403 `REAL_DISABLED` vira "indisponível", `TERMS_REACCEPTANCE_REQUIRED` fora do saque leva ao novo aceite). `check:api` continua sem diferença.
