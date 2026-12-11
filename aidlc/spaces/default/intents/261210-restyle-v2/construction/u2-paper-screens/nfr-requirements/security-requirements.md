# Requisitos de segurança — U2 `u2-paper-screens`

Base: `construction/u2-paper-screens/functional-design/functional-spec.md` e `rules.md` (BR3.1, BR3.2, BR5.2, BR6.3, BR6.4), `inception/requirements-analysis/requirements.md` (NFR3, NFR5, NFR8, NFR9, NFR10, NFR11), `inception/contract-design/contract-summary.md` (C1 a C3) e as regras do projeto (`project.md`: CSP do `apps/web` só afrouxada com decisão registrada do fundador; PAPER e REAL nunca somados).

## Ameaças consideradas

| Ameaça | Onde | Defesa |
|---|---|---|
| Estilo inline que a CSP estrita bloqueia, ou pedido para afrouxar a CSP | telas W4 a W14 | nenhum `style=`; regras `react/forbid-dom-props` e `react/forbid-component-props`; a CSP fica igual |
| Soma de PAPER e REAL ao juntar os blocos em cartões | W8 e comparação de bots | cartões separados, sem nenhum valor somado; testes de separação de hoje |
| Valor do REAL formatado fora do `money.ts` | W4, W7, W8 | o kit não formata valor; `real-lint.test.ts` |
| Texto legal mudado ao trocar o visual | W12, W13, W14 | só classe muda; specs e testes do documento de hoje |
| Pacote novo de interface | `package.json` | nenhum pacote novo; lista fechada do `real-lint.test.ts` |

## Requisitos

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR3.1 | A CSP do `apps/web` continua igual; nenhuma página de W4 a W14 viola a CSP no navegador | tema claro: specs de CSP do `verify.sh` (`csp-radix`, `zz-u2-screen-width`); tema escuro: sem prova automática em W4 a W14, porque o script do tema e a CSP são da U1 e não mudam por tela, e o `theme-first-paint` prova o tema escuro sem violação no painel; a U2 não muda o `middleware.ts` (conferido no diff) |
| NFR5.1 | Todos os specs do `verify.sh` continuam verdes sem mudança; a referência passa a 126 casos em 30 arquivos, com o `theme-first-paint` que o fundador acrescentou na U1 | `verify.sh` no ponto de controle da U2, pela CI do commit |
| NFR5.2 | Os textos, `data-testid`, `id`, papéis, rótulos, `data-status` e `data-deleted` lidos pelos specs não mudam, inclusive `bots-state-<id>`, `bot-state` e `data-requests-row-status` | specs e testes Jest de hoje |
| NFR8.1 | Os selos de estado e de `unknown` sempre mostram o texto, nunca só a cor; o foco continua visível nos dois temas | testes Jest dos selos; capturas |
| NFR9.1 | Nenhum pacote novo de produção entra | `real-lint.test.ts` |
| NFR10.1 | Nenhum componente da U2 usa `style=` nem cor fora do tema; os sinônimos antigos do selo saem dos arquivos que a U2 toca | ESLint (`react/forbid-dom-props`, `react/forbid-component-props`) e um teste Jest novo que lê os arquivos de `features/bots`, `features/pnl`, `features/account`, `features/data-requests`, `features/legal` e `features/reacceptance` e falha se algum usar `variant="state"`, `"simulated"` ou `"unknown"` no `Badge` |
| NFR11.1 | `real-lint.test.ts`, `lint-rules.test.ts`, `prohibited-terms.test.ts` e `guest-bundle-test.mjs` continuam verdes, sem mudança | Jest e CI |

## Assumptions & Open Questions

None.
