# Desenho de segurança — U3 `u3-real-screens`

Base:
- `construction/u3-real-screens/nfr-requirements/security-requirements.md`: NFR3.1, NFR5.1, NFR5.2, NFR8.1, NFR8.2, NFR9.1, NFR10.1 e NFR11.1.
- `construction/u3-real-screens/functional-design/rules.md`: BR1.1 a BR1.4, BR3.1, BR3.2, BR4.1, BR4.2 e BR5.1 a BR5.3.
- `inception/contract-design/contract-summary.md`.
- As regras do projeto, em `project.md` e `team.md`.

## CSP e estilo (NFR3.1, NFR10.1)

- Só classes do Tailwind e variáveis do tema. Nenhum `style=` nem `<style>`: as regras `react/forbid-dom-props` e `react/forbid-component-props` barram no lint.
- O `middleware.ts`, o `layout.tsx`, o `ThemeScript` e o `eslint.config.mjs` não mudam, e a revisão do código confere o diff.
- Os diálogos do REAL (`ModalDialog`, `MoneyConfirmDialog`, `SigningDialog`, `ConditionalDialog`) continuam com o `<style>` do Radix com o nonce. O `u3-real-csp` prova isso no tema claro.

## Saída dos sinônimos do selo (BR1.4, NFR10.1)

Tudo num só commit, nesta ordem dentro da mesma mudança:
1. O `OrderStateBadge` passa ao mapa de BR1.1.
2. `state`, `simulated` e `unknown` saem do cva de `components/ui/badge.tsx` do `apps/web`, e o `defaultVariants` continua `neutral`.
3. O caso dos sinônimos sai de `badge-alert.test.tsx`.
4. A lista de pastas da guarda `features/badge-variants.test.ts` ganha `features/real`.

A rede de segurança contra um uso esquecido é o `tsc --noEmit` sobre todo o `apps/web`. A variante do `Badge` é tipada pelo cva, então um `variant="state"` que sobrar em qualquer tela ou teste de outra Unit falha na compilação do job `frontend`. A guarda pega o que o `tsc` não vê: um texto de exemplo e um `badgeVariants({ variant: … })` montado.

O `badge.tsx` do admin não muda e fica para a U4. O teste de paridade do kit entre os apps compara só o arquivo de tema e o script, não o `badge.tsx`, e a revisão do código confere isso.

## Valores do REAL e separação dos modos (BR3.1, BR3.2)

- A cor do P&L REAL vem de uma função nova do `money.ts`, `signOfLamports(lamports: bigint): LamportsSign`, que faz a comparação com `0n`. O `lamportsSign(texto)` de hoje passa a ser `signOfLamports(toBaseUnits(texto))`, de modo que existe uma só regra de sinal e nenhum `bigint` fora do `money.ts`. O nome evita a `solSign(lamports: string)` que já existe em `features/pnl/money-format.ts`; essa continua passando por `lamportsSign` e não muda.
- O `RealPnlCard` lê o sinal pela função e escolhe a classe `text-gain` ou `text-loss`. O texto continua vindo de `formatSignedSol` e `formatSolAmount`, sem mudança.
- O `RealPnlCard` continua recebendo só o P&L REAL. Nenhum componente da U3 recebe valores dos dois modos.

## Saque sempre disponível (BR4.1, NFR8.2)

- As condições de `disabled` e de exibição dos botões Sacar, Sacar tudo e Vender tudo e sacar não mudam. A U3 só troca as classes dos cartões em volta.
- A prova são os testes de hoje, sem mudança: o caso de `real-look.test.tsx` do saque com o kill switch acionado, `DepositWithdrawScreen.test.tsx` e o spec `real-bot-wallet`.

## Sem guardar nada no navegador (BR4.2, NFR11.1)

- As telas não leem nem escrevem `localStorage` ou `sessionStorage`. O ESLint das pastas do REAL continua proibindo isso, e o botão "Tema escuro" vem da moldura da U1.
- `real-lint.test.ts`, `lint-rules.test.ts`, `prohibited-terms.test.ts` e `guest-bundle-test.mjs` não mudam.

## Textos e marcadores lidos pelos specs (NFR5.1, NFR5.2, NFR8.1)

- O h1 de cada tela, o `real-badge`, os test ids do saldo, do teto, do P&L e das ordens, os papéis das abas e a estrutura da tabela ficam como estão. Só mudam classes e os elementos de cartão em volta.
- O `OrderStateBadge` mantém o símbolo (`aria-hidden`), o texto e o valor reservado. O `RealBadge` não muda.
- Na ativação, "Passo N de 3" e os h2 das etapas ficam, sem o trilho com os nomes das etapas.
- A prova é o `verify.sh` inteiro no ponto de controle da U3, na referência de 126 casos em 30 arquivos, pelo run do `ci` do commit.

## Pacotes (NFR9.1)

Nenhum pacote novo. A lista fechada do `real-lint.test.ts` não muda.

## Assumptions & Open Questions

None.
