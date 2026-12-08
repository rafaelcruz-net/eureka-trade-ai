# Especificação funcional — U3 `u3-web-real-screens`

Base: `functional-design-questions.md` (Q1 a Q3), `rules.md` (BR3.1 a BR3.15), `inception/user-stories/stories.md` (US3.1, US3.2, US5.1 e US5.2), `inception/units-generation/unit-of-work.md` (U3), `inception/refined-mockups/mockups.md` (W15 a W20), `inception/domain-design/components.md` e `inception/contract-design/contract-summary.md`.

A U3 troca o visual das telas do REAL do `apps/web` e apaga o CSS antigo do app. Comportamento, textos, rotas, chamadas à API, `data-testid` e a formatação dos valores do REAL (só por `features/real/money.ts`) continuam os de hoje. A U3 não cria entidade nem regra de negócio nova, então não há `entities.md`.

## 1. Fluxos

### F1 — Telas do REAL

| Tela | Rota | Componente | O que muda no visual | Regras |
|---|---|---|---|---|
| W15 | `/real` | `OverviewScreen` | saldo, P&L REAL e teto em `Card`; selo REAL no título | BR3.1, BR3.3, BR3.4 |
| W16 | `/real/ativacao` | `ActivationScreen` | formulário em `Card`; consentimento da carteira principal | BR3.1, BR3.2 |
| W17 | `/real/carteira` | redirecionamento para `/real` | nenhum | BR3.5 |
| W18 | `/real/deposito-saque` | `DepositWithdrawScreen` | depósito e saque em `Card`, histórico em tabela | BR3.1, BR3.2, BR3.4, BR3.7 |
| W19 | `/real/modo` | `ModeScreen` | rádios nativos de modo e teto em `Card` | BR3.1, BR3.2, BR3.8 |
| W20 | `/real/ordens` | `OrdersScreen` | abas próprias, tabela de ordens, condicionais e exportação | BR3.1, BR3.6, BR3.7 |

Em todas as telas:

1. **Título:** o h1 tem o `RealBadge`, âmbar, com ícone e o texto "REAL", ao lado. Os valores em SOL vêm sempre do `money.ts` (BR3.1).
2. **Estados:** REAL desligado, kill switch acionado, saque pendente e ordem ambígua mostram a mensagem de hoje com ícone e texto (BR3.3). Cada aviso mantém o elemento e o papel de hoje:
   - **`div`:** usa o `Alert` (`PauseBanner`, `SigningBanner`, `ReleaseStatus`, `RealErrorNotice`);
   - **`<p role="status">`:** usa as classes `noticeClasses` da U2, como os avisos inline `real-terms-pending` e `real-kill-switch` da `DepositWithdrawScreen`;
   - **estado de uma ordem:** o `OrderStateBadge` vira `Badge` com texto, nunca `Alert`.
3. **Saque:** com o kill switch acionado, o formulário e o botão de saque continuam visíveis e habilitados como hoje (BR3.4).
4. **Diálogos de dinheiro:** `MoneyConfirmDialog`, `SigningDialog` e `ConditionalDialog` já usam os diálogos base da U1. Eles ganham o visual novo no conteúdo (valor, destino e efeito) e mantêm texto, botões, passos e `data-testid` (BR3.2).
5. **Tabelas:** todas ficam no `TableScroll`, com o `tbody`, o `tr` e o `td` que os specs leem (BR3.7).
   - **Ordens em duas formas:** a tela de ordens tem a tabela `real-orders-table` e a lista de cartões `real-orders-cards`. Hoje quem alterna as duas é o `legacy.css`, no corte de 767 px, e isso continua com classes do Tailwind no mesmo corte: a tabela com `hidden md:block`, dentro do `TableScroll`, e os cartões com `md:hidden` e `grid`. O `real-ui` lê a tabela em 1440 px e os cartões em 320 px. O spec novo confere que só uma das duas está visível em 1280 px e em 360 px.
6. **Controles:** os rádios, os valores e os `<select>` dirigidos por testes continuam nativos (BR3.8).

### F2 — Abas da tela de ordens (decisão Q1)

As abas de hoje continuam: `tablist`, `tab` com `aria-selected`, o `tabpanel` e a troca pelas setas `ArrowRight` e `ArrowLeft`, que o `onKeyDown` da aba já trata e o teste Jest das abas cobre. Os textos e os `data-testid` (`real-orders-tabs` e os das abas) não mudam; só as classes passam a ser as do tema (BR3.6).

### F3 — Fim do CSS antigo (decisão Q2)

1. **Classes antigas:** cada uso em `src` vira classes do Tailwind ou um componente de `src/components/ui`:
   - `notice`, `notice-warning` e `notice-error` viram `Alert`;
   - `muted` vira `text-muted-foreground`;
   - `field-error` vira `text-destructive text-sm`;
   - `visually-hidden` vira `sr-only`;
   - `value-unknown` vira o `Badge` `unknown`;
   - `tag` vira `Badge`;
   - `pnl-modes` vira as classes do layout do painel;
   - `real-*` vira as classes do tema;
   - `button.secondary` vira `buttonVariants({ variant: 'outline' })`;
   - `dialog-actions` vira as classes de linha de ações dos diálogos (`flex flex-wrap justify-end gap-2`).

   Os usos fora do REAL também trocam de classe: `LoginScreen` (`muted`, `field-error`), `BotRow` e `BotsCard` (`tag`), `ReconciliationLine` (`muted`), `FeedbackDialog` (`field-error`), `DashboardModeCards` (`pnl-modes`) e os quatro componentes com `dialog-actions`. A geração de código lista no resumo cada arquivo trocado, a partir de uma busca em `src`.
2. **Regras por elemento:** o inventário do `legacy.css` define o destino de cada regra.

   | Regra de hoje | Destino |
   |---|---|
   | `body` (fundo, texto, fonte) | `@layer base`, que já existe no `globals.css` da U1 |
   | `h1`, `h2`, `h3` (tamanho e espaço) | `@layer base` com `@apply` do tema |
   | `p`, `ul`, `ol`, `dd` (espaço) | `@layer base` com `@apply` |
   | `a` (cor e sublinhado) | `@layer base` com `@apply text-primary underline-offset-4` |
   | `table`, `th` (largura e alinhamento) | `@layer base` com `@apply` |
   | `textarea`, `select` sem classe | `@layer base` com `@apply` das classes de `fieldClasses` |
   | `fieldset`, `fieldset label` | `@layer base` com `@apply` |
   | `main` (`padding` e `max-width`) | descartada: a `main` das telas logadas já vem do `AppShell` e a das páginas legais do `LegalPageView`, com classes próprias |
   | `button`, `button.secondary`, `button:disabled` | descartadas: todo botão passa a usar `buttonVariants`; a busca em `src` lista os `<button>` ainda sem classe, que ganham `buttonVariants` |

   A camada `legacy` sai da ordem `@layer theme, base, legacy, components, utilities`, que vira `theme, base, components, utilities`. Assim a precedência fica a do Tailwind: base abaixo dos componentes e das utilidades.
3. **Arquivo:** o `src/app/legacy.css` é apagado, e o `globals.css` fica só com o `@import "tailwindcss"`, o tema e a camada base (BR3.9).
4. **Teste de guarda:** um teste Jest novo falha se o `legacy.css` voltar a existir ou se uma das classes antigas aparecer num `className` de `src` (BR3.10).
5. **Testes afetados:** os testes que liam o CSS antigo, como o `dashboard-layout.test.ts`, que lê o bloco `.pnl-modes` do `legacy.css`, passam a ler as classes do componente. O ajuste confere o mesmo comportamento e fica listado no resumo.

### F4 — Prova (decisão Q3)

O spec novo `e2e/u3-real-csp` (BR3.11):

1. **Molde:** segue o `csp-radix` da U1 e o `zz-u2-screen-width` da U2, com `test.describe.serial`, ouvintes de CSP registrados antes da primeira navegação e um `afterEach` que esvazia a lista e falha em qualquer violação.
2. **Entrada:** entra com a conta do smoke, que os specs `real-*` já deixaram liberada no REAL. A ordem alfabética põe `u3-real-csp` depois dos `real-*`, e o cabeçalho do spec registra essa dependência.
3. **Telas:** abre W15, W16, W18, W19 e W20 e confere que `/real/carteira` redireciona para `/real`. Antes de medir 360 px, espera um `data-testid` da tela pronta.
4. **Diálogo:** abre o `MoneyConfirmDialog` sem confirmar, pela subida de modo na tela W19, que não depende de saldo livre. Se a carteira tiver saldo livre, abre também o do saque com um valor pequeno. O cabeçalho do spec registra a pré-condição: carteira ativa, deixada pelos `real-*`. Confere que a trava de rolagem coloca um `<style>` com o nonce e fecha pelo "Cancelar", conferindo a devolução do foco.
5. **Só leitura:** não confirma nenhuma ação, então a pasta não leva `zz-`. O responsável o acrescenta ao `verify.sh`, depois de `e2e/real-v2-exits` na linha.
6. **Telas da U1 e da U2:** como a saída do `legacy.css` mexe em regras por elemento que essas telas também usam, o spec mede em 360 px, sem violação de CSP, também `/`, `/scanner`, `/bots` e `/conta`. As capturas do ponto de controle cobrem essas quatro telas além de W15 a W20 (BR3.15).

## 2. Transições de estado das telas

As telas não ganham estado novo. Além do diagrama de carregando, pronta, vazia, erro e diálogo das Units anteriores, cada tela do REAL tem os estados de hoje vindos da API:

```mermaid
stateDiagram-v2
    [*] --> Carregando
    Carregando --> Pronta
    Carregando --> Erro
    Pronta --> Pausada: kill switch ou REAL desligado
    Pausada --> Pronta: kill switch desligado
    Pronta --> DialogoDeValor: ação com dinheiro
    DialogoDeValor --> Assinatura: confirmar (modo Assinada)
    DialogoDeValor --> Pronta: cancelar (foco volta ao botão)
    Assinatura --> Pronta: assinada, recusada ou expirada
```

Texto alternativo:

- **Carregamento:** a tela carrega e fica pronta ou mostra erro.
- **Pausa:** o kill switch ou o REAL desligado mostram o aviso de hoje, e o saque continua disponível.
- **Ação com dinheiro:** abre o diálogo de valor. Confirmar, no modo Assinada, leva à assinatura; cancelar devolve a tela e o foco.

## 3. Testes Jest afetados

- **Ajustes:** um teste Jest só é ajustado quando a marcação que ele lê muda, por exemplo a classe `notice` virando `Alert`, ou um teste que lia o `legacy.css`. Cada ajuste confere o mesmo comportamento e fica listado no resumo da Unit.
- **Specs de ponta a ponta:** os `real-bot-wallet`, `real-swap`, `real-ops`, `real-ui`, `real-v1-exports`, `real-v2-exits`, `zz-real-*` e `zz-paper-real-unico` não mudam.

## 4. Resumo das regras (derivado de `rules.md`)

- **Telas do REAL:** BR3.1 a BR3.8.
- **Fim do CSS antigo:** BR3.9 e BR3.10.
- **Prova e qualidade:** BR3.11 a BR3.15.
