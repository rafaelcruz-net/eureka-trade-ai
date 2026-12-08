# Desenho de segurança — U3 `u3-web-real-screens`

Base: `construction/u3-web-real-screens/nfr-requirements/security-requirements.md` (NFR2.3, NFR3.11, NFR3.12, NFR4.11, NFR5.3, NFR10.5, NFR10.6), `nfr-design-questions.md` (Q1), `construction/u3-web-real-screens/functional-design/` e `apps/web/src/app/globals.css`.

As camadas da U1 continuam valendo: o teste do `buildCsp`, o ESLint sem `style` e sem HTML cru e o `NonceProvider`. A U3 acrescenta duas peças.

## 1. Spec novo `e2e/u3-real-csp`

1. **Molde:** segue o `csp-radix` da U1 e o `zz-u2-screen-width` da U2, com `test.describe.serial`, `test.setTimeout` folgado e ouvintes do evento `securitypolicyviolation` e das mensagens de CSP do console registrados antes da primeira navegação. Um `afterEach` esvazia a lista e falha em qualquer violação.
2. **Entrada:** entra com a conta do smoke. A pré-condição, escrita no cabeçalho do spec, é a carteira do bot ativa e a conta liberada no REAL, como os `real-*` deixam. A ordem vem do nome do arquivo: com um worker, o Playwright roda os arquivos em ordem alfabética, e `u3-` fica depois de `real-` e antes de `zz-`. A posição na linha do `verify.sh`, depois de `e2e/real-v2-exits`, é só organização. Uma asserção inicial falha com mensagem clara se a carteira do bot não estiver ativa ou se o REAL não estiver liberado.
3. **Telas:** abre W15, W16, W18, W19 e W20, mais `/`, `/scanner`, `/bots` e `/conta`, que a saída do `legacy.css` também toca. Em cada uma, espera um `data-testid` da tela pronta e mede 360 px. Confere também que `/real/carteira` redireciona para `/real`.
4. **Ordens:** confere que só uma lista está visível. Em 1280 px aparece `real-orders-table`; em 360 px aparece `real-orders-cards`.
5. **Diálogo de valor:** o `real-v2-exits` deixa a conta em `AUTO_FULL`, o último modo, então não há subida possível. Na W19, o spec escolhe um modo abaixo do atual (por exemplo `AUTO_EXITS`) e clica em `real-mode-save`. O `ModeForm` abre o mesmo `MoneyConfirmDialog` para qualquer escolha diferente do modo atual, e isso não depende de saldo livre. O spec confere que a trava de rolagem coloca um `<style>` com o nonce, fecha pelo "Cancelar" e confere a devolução do foco. Nenhuma ação é confirmada e o modo da conta não muda. O cabeçalho do spec registra a pré-condição: existe ao menos um modo selecionável diferente do atual.
6. **HTML do servidor:** nas rotas do REAL e nas telas com sessão, o HTML do servidor é só a casca, porque a sessão fica na memória do navegador. A garantia vem do evento `securitypolicyviolation` e do ESLint, como a U2 já registrou.

## 2. Teste de guarda do CSS (BR3.10 e Q1)

Um teste Jest, por exemplo `src/app/styles-guard.test.ts`, falha quando:

1. **`legacy.css`:** o arquivo `src/app/legacy.css` existe.
2. **Conteúdo do `globals.css`:** o arquivo tem algo além de:
   - comentários;
   - `@layer theme, base, components, utilities;`, sem a camada `legacy`;
   - `@import 'tailwindcss'` e `@import './theme.css'`;
   - `@layer base { … }` com regras feitas só de `@apply`.

   Qualquer declaração de propriedade escrita à mão, como `color:` ou `padding:`, falha. A exceção prevista na Q1, para a regra de `:focus-visible` da U1, acabou não sendo usada: essa regra já é só `@apply`.
3. **Classe antiga:** uma classe antiga aparece como token inteiro em `src`. O teste varre os literais de `className`, os argumentos de `cn()` e os helpers de `screen-classes.ts`, separando por espaço e comparando cada token inteiro com a lista de BR3.10. Ficam de fora os valores de `data-testid` e de `id`. Uma classe antiga montada dinamicamente, por template string ou concatenação, escapa do teste. Esse caso fica com a revisão do código e com os specs de largura.

## 3. REAL

- **Saque com o kill switch:** continua visível e habilitado. Os testes de hoje do `DepositWithdrawScreen` e o `real-ops` provam isso (NFR10.5).
- **Valores:** saem só do `money.ts`. O `real-lint.test.ts` de hoje proíbe `bigint` fora dele.
- **Avisos e estados:** têm ícone e texto, e os testes Jest dos avisos e do `OrderStateBadge` conferem os dois (NFR5.3).

## 4. Dependências e qualidade

- **Pacotes:** nenhum pacote novo. O `real-lint.test.ts` compara os nomes exatos, e a revisão do código confere as versões (NFR4.11).
- **Job `frontend`:** roda o Jest com o piso de 80%, o ESLint, o Prettier e o TypeScript em modo `strict`.
- **Job `contract`:** roda o `check:api` (NFR2.3, NFR10.6).
