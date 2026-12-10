# Requisitos de segurança — U1 `u1-theme-base`

Base: `construction/u1-theme-base/functional-design/functional-spec.md` e `rules.md` (BR3.1 a BR3.5), `inception/requirements-analysis/requirements.md` (NFR3, NFR9, NFR10, NFR11), `inception/contract-design/contract-summary.md` (C2), `nfr-requirements-questions.md` (Q3), `technology-stack.md` da base de conhecimento do código e as regras do projeto (`project.md`: CSP do `apps/web` só afrouxada com decisão registrada do fundador).

## Ameaças consideradas

| Ameaça | Onde | Defesa |
|---|---|---|
| Script injetado aproveitando a exceção da `react/no-danger` | `ThemeScript` | texto fixo, sem valor montado na hora; a exceção vale só para esse arquivo; teste de guarda compara o texto aprovado |
| CSP afrouxada para o script rodar | `middleware.ts` | o script leva o nonce da requisição; a CSP fica igual; o spec falha em qualquer violação |
| Valor do armazenamento usado como código ou HTML | `ThemeScript`, `readTheme` | o valor só é comparado com `'dark'`; nunca é inserido no DOM nem avaliado |
| Pacote de terceiro com acesso à página | `package.json` | nenhum pacote novo; o `real-lint.test.ts` confere a lista fechada |
| Dado pessoal no armazenamento | `theme.ts` | só a palavra `light` ou `dark`; nada da conta, da carteira ou da sessão |

## Requisitos

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR3.1 | A CSP do `apps/web` continua sem `'unsafe-inline'` em `script-src` e `style-src` | teste do middleware de hoje; spec de CSP no navegador |
| NFR3.2 | O script do tema leva o nonce da requisição (`x-nonce`); sem nonce, ele não é emitido | teste Jest do `ThemeScript` e do `layout.tsx` |
| NFR3.3 | O script só lê `memetrade.theme` e só põe ou tira a classe `dark`; nenhuma outra leitura ou escrita (Q3) | teste de guarda do texto do script |
| NFR9.1 | Nenhum pacote novo de produção entra; o tema é feito sem `next-themes` | `real-lint.test.ts` (lista fechada de 17 pacotes) |
| NFR10.1 | Nenhum componente usa `style=` nem gera `<style>` sem nonce | regras `react/forbid-dom-props` e `react/forbid-component-props`; spec de CSP |
| NFR11.1 | `real-lint.test.ts`, `lint-rules.test.ts`, `prohibited-terms.test.ts` e `guest-bundle-test.mjs` continuam verdes | Jest e CI |
| NFR11.2 | A exceção da `react/no-danger` vale só para `src/lib/theme/ThemeScript.tsx`, num bloco depois dos blocos atuais do `eslint.config.mjs`; um teste confere que nenhum outro arquivo usa `dangerouslySetInnerHTML` | teste de guarda e ESLint |

## Assumptions & Open Questions

None.
