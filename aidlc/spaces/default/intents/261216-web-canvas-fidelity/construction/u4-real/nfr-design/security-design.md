# Desenho de segurança da U4 (u4-real)

Entradas:
- `construction/u4-real/nfr-requirements/security-requirements.md` (NFR1.4, NFR2.3, NFR3.3 a NFR3.5, NFR5.3 a NFR5.6, NFR6.2, NFR7.2, NFR10.3);
- `construction/u4-real/functional-design/functional-spec.md`, `rules.md` e `frontend-components.md`;
- as respostas de `nfr-design-questions.md`.

## Saque (NFR5.3)

O saque é protegido por uma regra de desenho: a troca de visual só mexe em classes e em componentes de apresentação dentro do `DepositWithdrawScreen`. Não mexe em nada abaixo:
- `RealArea` com `withdrawal`: a liberação não é lida antes da carteira, e a API é a quieta (`useQuietApi`), que não redireciona ao novo aceite;
- os três botões ("Sacar", "Sacar tudo", "Vender tudo e sacar") sem `disabled` em qualquer estado do REAL;
- a validação, só do valor de "Sacar": `parseSol(amount, { positive: true, max: free })`. Sem saldo lido, `free` é indefinido, o cliente não limita o valor e o servidor decide. "Sacar tudo" e "Vender tudo e sacar" não pedem valor;
- o destino, `wallet.mainWalletAddress` vindo do servidor, mostrado abreviado, sem campo para editar;
- o corpo do pedido: `{ amount: { lamports } }` ou `{ amount: { all: true } }`, e a liquidação sem corpo, sem destino em nenhum dos casos.

Os testes que guardam a regra:
- os testes de hoje de `DepositWithdrawScreen.test.tsx`, inclusive o caso `KILL_SWITCH` com os três botões habilitados;
- caso novo: com `KILL_SWITCH`, "Sacar" habilitado e com `bg-primary` (variante `primary` de `canvasButtonVariants`, nunca `money`);
- caso novo: sem `balance` na carteira, "Sacar" habilitado, e um valor positivo abre a confirmação;
- a lista fechada de leituras da tela (`performance-design.md`), que falha se a liberação passar a ser lida antes da carteira;
- os specs `real-bot-wallet`, `real-ui` e `u3-real-csp`.

## Dinheiro (NFR5.4)

Nenhum código novo formata dinheiro, e os valores continuam passando por `money.ts` com 9 casas. O ESLint das pastas do REAL continua proibindo `BigInt`, `Number()`, `toFixed`, `parseFloat` e `Math.round` fora de `money.ts`. Nenhuma coluna nova de valor entra nas ordens (D4-9).

## CSP e diálogos (NFR1.4)

- Todos os diálogos do REAL passam pelo `ModalDialog`, que tem dois ramos:
  - `role="alertdialog"`: o `AlertDialogContent` do kit compartilhado, usado pelo `MoneyConfirmDialog` (teto, ativação, saque, modo);
  - `role="dialog"`, o padrão: o `DialogContent`, usado pelo `ConditionalDialog` (definir stop e alvo, cancelar saída) e pelo `SigningDialog` (assinar ordem).

  O papel de cada um não muda. O visual do canvas entra no `ModalDialog`, nos dois ramos, por `className` com as classes de `canvas-dialog.tsx`: `canvasDialogContentClasses` no `AlertDialogContent` e no `DialogContent`, e `canvasDialogTitleClasses` no `AlertDialogTitle` e no `DialogTitle`. Assim um só arquivo muda, e os três diálogos ganham o mesmo visual.
- O `<style>` que o Radix põe para travar a rolagem leva o nonce pelo mesmo provedor (`NonceProvider`) nos dois ramos, e as classes não mexem nisso. Os dois ramos já têm prova no navegador:
  - o ramo `alertdialog`: o spec `u3-real-csp`, no diálogo do modo;
  - o ramo `dialog`: o spec `csp-radix`, no diálogo de feedback, que usa o mesmo `Dialog` do kit.
- Um teste Jest por diálogo confere o papel de hoje (`alertdialog` no `MoneyConfirmDialog`, `dialog` no `ConditionalDialog` e no `SigningDialog`), o nome acessível e a ausência do atributo `style` em todo elemento renderizado.
- O cartão tracejado (`border-dashed border-btn-border`), as abas (`aria-selected:bg-segment-active`) e os avisos vêm de classes do tema, sem `style`.

## Classes sobre o kit (NFR5.5)

As classes passadas por `className` passam pelo `cn()` (`clsx` com `tailwind-merge`, configuração de `lib/utils.ts`). Os testes conferem duas coisas:
- presença:
  - no conteúdo dos dois ramos (`AlertDialogContent` e `DialogContent`): `shadow-(--shadow-dialog)`, `rounded-xl` (raio 24), `p-7`, `bg-card`, `text-card-foreground`, `flex` e `gap-3.5` (as classes de `canvasDialogContentClasses`);
  - no título dos dois ramos: `text-[1.25rem]` e `font-bold`;
  - no botão da ativação: `h-12` e `px-6`;
  - no "Sacar": `px-[1.375rem]`;
  - no "Salvar modo": `px-6`.
- ausência:
  - no conteúdo dos dois ramos: `shadow-lg`, `p-6`, `rounded-lg`, `bg-popover`, `text-popover-foreground`, `grid` e `gap-4`, que o canvas substitui;
  - no título: `text-lg` e `font-semibold`.

  No botão, não se espera que `min-h-11` saia. O `h-12` convive com ele e dá 48 px.

Esses testes conferem também que o `tailwind-merge` de hoje (3.7.2, com a configuração de `lib/utils.ts`) reconhece `shadow-(--shadow-dialog)` como sombra e `text-[1.25rem]` como tamanho, e por isso tira `shadow-lg` e `text-lg`.

Se a geração de código precisar de um token de tamanho novo no `@theme`, ele entra também no `twMerge` dos dois apps (regra do `project.md`).

## Admin e kit (NFR2.3, NFR6.2)

Nenhum arquivo do kit compartilhado muda. O cartão de opção do modo compõe `optionCardClasses`, de `apps/web/src/components/ui/canvas/option-card.tsx`, dentro de `realOptionCardClasses` (`features/real/components/real-classes.ts`), com a grade de duas colunas de hoje. O componente `OptionCard` não é usado, para não mudar o nome acessível do rádio (NFR3.4). Nenhum arquivo novo entra no kit. Se entrar, vai para a lista fechada do `parity.test.ts`.

## Acessibilidade (NFR3.3 a NFR3.5)

- Os avisos usam o `CanvasNotice`, que aceita `role` e `data-testid`. Cada aviso passa `role="status"` e o testid de hoje (`real-pause-banner`, `real-release-status`, `real-kill-switch`, `real-terms-pending`). O ícone do `lucide-react` tem `aria-hidden` e fica ao lado do texto.
- Rádios e caixa dos termos continuam nativos. O rótulo do rádio do modo é só o nome (e "(atual)"), com a descrição por `aria-describedby`.
- Um h1 por tela, pela moldura de hoje, e o estado das ordens e das condicionais com texto no selo.

## Contagem de casos (NFR5.6)

- No commit de partida da U4, o resumo da Unit registra o SHA e a listagem de `playwright test --list` sobre as pastas do `verify.sh`, uma linha por caso no formato `arquivo > describe > título`, só no projeto Chromium. Assim cada linha é única, e a listagem não se repete por projeto.
- No fim da U4, a listagem do commit final é comparada com a de partida como multiconjunto de linhas, e a contagem por arquivo também é comparada. Nenhuma linha pode sumir. Um título renomeado aparece como uma linha que sai e outra que entra, no mesmo arquivo, e a tabela do resumo liga as duas com o motivo.
- Um caso cujo corpo foi esvaziado não aparece nessa comparação. Por isso a revisão do código confere os diffs dos specs: nenhum caso perde a asserção que tinha, a não ser trocada por outra que confira o mesmo comportamento.
- No fim do intent, a mesma comparação é feita contra a referência da B1, com os títulos apagados nas U2 e U3 por decisão do fundador listados um a um.

## Textos (NFR10.3)

Todo texto novo vai para `features/real/messages.ts`. Ficam os textos que os specs leem. O `prohibited-terms.test.ts` varre o catálogo.

## Ameaças consideradas

- Saque escondido ou com destino trocado ao refazer a tela: regra de desenho, casos novos e lista fechada de leituras.
- Nonce perdido ao trocar o visual do diálogo: um único ponto de mudança (`ModalDialog`), o mesmo primitivo e o spec `u3-real-csp`.
- Admin mudado por efeito colateral: o kit compartilhado não é tocado, e `parity.test.ts` e `theme.test.ts` continuam.
- Classe do canvas apagada em silêncio pelo `twMerge`: testes de presença e ausência.

## Assumptions & Open Questions

None.
