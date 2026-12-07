# Desenho de segurança — U4 `u4-admin`

Base: `construction/u4-admin/nfr-requirements/security-requirements.md` (NFR2.2, NFR3.9, NFR3.10, NFR4.7 a NFR4.10, NFR5.2, NFR10.4), `nfr-design-questions.md` (Q1), `construction/u4-admin/functional-design/` e `apps/admin/src/middleware.ts`.

## 1. Camadas

| Camada | O que pega | Onde roda | Requisito |
|---|---|---|---|
| 1. Teste Jest do `buildCsp` do admin (de hoje, sem mudança) | mudança na política do admin | job `admin` | NFR3.10 |
| 2. ESLint do admin (`react/forbid-dom-props`, `react/forbid-component-props`, `react/no-danger`) com amostras no `real-lint.test.ts`: trabalho novo da U4, porque o `apps/admin/eslint.config.mjs` de hoje só tem as proibições do REAL; os arquivos seguem o molde do web | `style={...}` e HTML cru no código do admin | job `admin` | NFR3.9 |
| 3. Lista fechada do `real-lint.test.ts` do admin | pacote fora da lista, SDK Solana, biblioteca de transação | job `admin` | NFR4.7, NFR4.8 |
| 4. Spec novo `e2e/u4-admin-width` (Q1) | violação de CSP no navegador (por exemplo, script sem nonce) nas telas A1 a A17 e no menu, além da largura em 360 px | `verify.sh` (jobs `smoke` e `e2e`), depois que o responsável o acrescentar | NFR6.3 |

### O spec `e2e/u4-admin-width`

1. **Molde:** segue o `csp-radix` da U1 e o `zz-u2-screen-width` da U2, com `test.describe.serial`, `test.setTimeout` folgado e ouvintes do evento `securitypolicyviolation` e das mensagens de CSP do console registrados antes da primeira navegação. Um `afterEach` esvazia a lista e falha em qualquer violação.
2. **Entrada:** entra no admin (`ADMIN_BASE_URL`) com a carteira de administrador do smoke (`SMOKE_ADMIN_WALLET_FILE`), como o `u8-admin-feedback`.
3. **Medida:** em 360 px, espera um `data-testid` da tela pronta e confere `scrollWidth <= clientWidth` em A1 a A17. As telas de detalhe abrem pelo primeiro item da lista e, sem item, falham com "sem item para medir".
4. **Menu:** abre o menu em painel, confere o foco preso e fecha com Esc, conferindo que o foco volta ao botão.
5. **Não procura `style=`:** a CSP do admin aceita estilo inline (R-07), e o ESLint já proíbe `style` no código.
6. **Só leitura:** não envia nada nem muda conta. A pasta não leva `zz-`.
7. **Navegação:** cada tela é aberta por `page.goto`, e a sessão se reidrata pelo cookie de renovação, numa renovação por tela, cerca de 17 no spec inteiro. Antes de codificar, a geração de código confere o limite do endpoint de renovação. Se 17 renovações seguidas passarem do limite, o spec navega clicando nos links `admin-nav-*` do menu em painel, como o `u8-admin-feedback`, e usa `goto` só nas telas sem link no menu.
8. **Ordem:** o Playwright roda os arquivos em ordem alfabética (`workers: 1`, `fullyParallel: false`), e a posição na linha do `verify.sh` não muda isso. `u4-admin-width` roda depois de `data-requests` e dos `real-*`, que deixam o pedido de dados e o usuário REAL usados pelas telas A9 e A11. Essa dependência de ordem fica escrita no cabeçalho do spec.

## 2. Pacotes e variáveis

- **Pacotes:** os do web, sem o `get-nonce`, nas mesmas versões exatas (NFR4.7). O `real-lint.test.ts` do admin compara a lista inteira.
- **Ferramentas de build:** `tailwindcss`, `@tailwindcss/postcss` e o PostCSS ficam em `devDependencies` do admin, com versões exatas, e a CI instala pelo lockfile (`pnpm install --frozen-lockfile`), como no web (NFR4.9).
- **Variáveis públicas:** as `NEXT_PUBLIC_*` usadas em `apps/admin/src` continuam só a origem da API (NFR4.10). A revisão do código da Unit confere que nenhuma nova entrou; o Gitleaks roda no pré-commit e na CI.

## 3. Diálogos das ações administrativas

- **Radix:** o `Dialog.tsx` e o `AdminActionDialog` usam o Radix por dentro, sem fechar com clique fora e com o título como nome acessível (BR4.9).
- **Sem nonce:** o Radix injeta a trava de rolagem como `<style>` sem nonce. No admin isso é permitido, porque a CSP aceita estilo inline, e o spec novo confirma que não há violação.

## 4. Acessibilidade e cobertura

- **Contraste:** o teste do admin lê o `theme.css` e confere 4,5:1 nos pares de texto e 3:1 em `--input` e `--ring`. A paridade com o web fica ligada nos dois apps (NFR5.2).
- **Teclado e rótulos:** testes Jest da moldura (Tab e `Sheet`), dos diálogos (foco) e dos formulários (`Label` com `htmlFor`).
- **Cobertura:** Jest do admin com 80% de linhas, contando `src/components/ui`, sem exclusão nova (NFR2.2).

## 5. Qualidade do código

- **Job `admin`:** roda o TypeScript em modo `strict`, o ESLint, o Prettier, o Jest com o piso de cobertura e o `check:api` (NFR10.4).
