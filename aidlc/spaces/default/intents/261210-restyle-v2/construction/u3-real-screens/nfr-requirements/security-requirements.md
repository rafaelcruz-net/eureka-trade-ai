# Requisitos de segurança — U3 `u3-real-screens`

Base:
- `construction/u3-real-screens/functional-design/functional-spec.md` e `rules.md` (BR1.2, BR1.4, BR3.1, BR4.1, BR4.2, BR5.1);
- `inception/requirements-analysis/requirements.md` (NFR3, NFR5, NFR8, NFR9, NFR10, NFR11);
- `inception/contract-design/contract-summary.md`;
- as regras do projeto em `project.md` e `team.md`:
  - a CSP do `apps/web` só é afrouxada com decisão registrada do fundador;
  - PAPER e REAL nunca são somados;
  - o saque para a carteira principal fica disponível a qualquer momento;
  - `bigint` só existe dentro de `features/real/money.ts`;
  - não há `localStorage` nas pastas do REAL.

As telas da U3 são as que mexem com dinheiro real. A troca de visual não pode mudar nenhuma condição de assinatura, de saque nem de envio. Ela só muda classes e marcação.

## Ameaças consideradas

| Ameaça | Onde | Defesa |
|---|---|---|
| A troca de visual esconde ou desabilita o saque com o kill switch acionado, o REAL desligado ou sem liberação | W18 e o atalho em W15 | as condições dos botões não mudam; `DepositWithdrawScreen.test.tsx`, `real-look.test.tsx` e o spec `real-bot-wallet` |
| Valor do REAL formatado fora do `money.ts`, ou `bigint` fora dele (a cor do P&L pede o sinal do valor) | W15, W18, W20 | a função de sinal fica no `money.ts`, e `lamportsSign` passa a usá-la; o ESLint e o `real-lint.test.ts` das pastas do REAL |
| Soma de PAPER e REAL ao montar os cartões | W15 (P&L REAL) | o cartão do P&L REAL continua só com valores do REAL; testes de separação de hoje |
| O estado de uma ordem passa a ser lido só pela cor | W20 | o selo mantém o símbolo e o texto (BR1.2) |
| Estilo inline que a CSP estrita bloqueia, ou um pedido para afrouxar a CSP | W15 a W20 | nenhum `style=`; regras `react/forbid-dom-props` e `react/forbid-component-props`; a CSP fica igual |
| Valor guardado no navegador pelas telas do REAL | `features/real`, `app/real` | o ESLint dessas pastas proíbe `localStorage`; o tema vem da moldura da U1 |
| Pacote novo de interface | `package.json` | nenhum pacote novo; lista fechada do `real-lint.test.ts` |

## Requisitos

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR3.1 | A CSP do `apps/web` continua igual, e nenhuma página de W15 a W20 viola a CSP no navegador | tema claro: specs de CSP do `verify.sh` (`u3-real-csp`, `csp-radix`). Tema escuro: sem prova automática por tela, porque o script do tema e a CSP são da U1 e não mudam por tela; o `theme-first-paint` prova o escuro sem violação. A U3 não muda o `middleware.ts` (conferido no diff) |
| NFR5.1 | Todos os specs do `verify.sh` continuam verdes sem mudança, na referência de 126 casos em 30 arquivos | `verify.sh` no ponto de controle da U3, pela CI do commit |
| NFR5.2 | Os textos, os `data-testid`, os `id`, os papéis, os rótulos e a estrutura lidos pelos specs não mudam: o h1 de cada tela, o `real-badge`, os test ids do saldo, do teto, do P&L e das ordens, as abas com `tablist`, `tab` e `tabpanel` e a tabela com `tbody`, `tr`, `td` e `columnheader` | specs e testes Jest de hoje |
| NFR8.1 | O selo do estado da ordem e o selo REAL sempre mostram o texto, nunca só a cor; a cor de alta e baixa acompanha o sinal escrito; o foco continua visível nos dois temas | testes Jest dos selos e do `RealPnlCard`; capturas |
| NFR8.2 | O saque continua disponível e habilitado com o kill switch acionado, com o REAL desligado e sem a liberação vigente | `DepositWithdrawScreen.test.tsx`, `real-look.test.tsx` (saque com o kill switch acionado) e o spec `real-bot-wallet`, sem mudança |
| NFR9.1 | Nenhum pacote novo de produção entra | `real-lint.test.ts` |
| NFR10.1 | Nenhum componente da U3 usa `style=` nem cor fora do tema. Os sinônimos `state`, `simulated` e `unknown` saem do `badge.tsx` do `apps/web`, e a guarda `badge-variants.test.ts` passa a varrer `features/real`, tudo no mesmo commit da troca do `OrderStateBadge`; a remoção só é segura porque o `tsc` falha em qualquer uso restante de uma variante que saiu, em todo o `apps/web/src` (telas e testes de outras Units inclusive) | ESLint (`react/forbid-dom-props`, `react/forbid-component-props`), `tsc --noEmit` sobre todo o `apps/web` e a guarda |
| NFR11.1 | `real-lint.test.ts`, `lint-rules.test.ts`, `prohibited-terms.test.ts` e `guest-bundle-test.mjs` continuam verdes, sem mudança; o ESLint das pastas do REAL (sem `localStorage`) continua valendo | Jest, ESLint e CI |

## Assumptions & Open Questions

None.
