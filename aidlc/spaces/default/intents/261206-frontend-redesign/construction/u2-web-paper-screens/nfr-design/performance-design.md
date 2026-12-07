# Desenho de desempenho — U2 `u2-web-paper-screens`

Base: `construction/u2-web-paper-screens/nfr-requirements/performance-requirements.md` (NFR6.2, NFR7.3, NFR8.2, NFR9.5 a NFR9.7) e `construction/u2-web-paper-screens/functional-design/`.

## 1. Tamanho do JavaScript por rota

- **Antes:** a tabela "depois" da U1 (seção 5 do `code-summary.md` da U1) é o "antes" das 11 rotas da U2 (NFR9.5).
- **Depois:** o `next build` do estágio `build` do `apps/web/Dockerfile` (`docker build --target build`), no commit final da U2. O resumo da Unit traz as duas colunas e explica toda rota que subir mais de 20% (NFR9.6).
- **Sem pacote novo:** o aumento só pode vir dos componentes da U1 que passam a ser importados pelas telas e das classes do Tailwind (NFR9.7).

## 2. Movimento

- **Transições:** as telas da U2 não criam animação própria. Diálogos e menu usam as animações da U1, de até 200 ms, e os componentes usam transições de cor de 150 ms (NFR7.3).
- **Atalhos do detalhe:** rolam com `scrollIntoView({ behavior })`, que é `smooth` sem preferência e `auto` com `prefers-reduced-motion: reduce`, lido por `matchMedia`. O teste Jest do `DetailShortcuts` cobre os dois casos.
- **Movimento reduzido:** a regra global do `theme.css` zera transições e animações, como já confere o `theme.test.ts`.
- **Teste das durações:** um teste Jest varre os arquivos `.tsx` de `src/features` e `src/components` e falha em qualquer classe `duration-` acima de 200, inclusive a forma arbitrária (`duration-[300ms]`). Assim, o limite de 200 ms vira portão na CI.

## 3. Largura em telas estreitas

- **Tabelas:** a lista de bots, a tabela por bot do P&L, as linhas do bot e a tabela de retenção ficam dentro do `TableScroll`. A página nunca rola para o lado.
- **Termos e privacidade:** a coluna de 70ch tem `max-w` e `min-w-0`, e o índice lateral só existe a partir de `xl` (1280 px).
- **Verificação:** os specs de hoje e o spec novo `zz-u2-screen-width` (NFR6.2).

## 4. Navegadores

Os specs rodam no Chromium. A conferência à mão no Firefox, no Safari, no Chrome do Android e no Safari do iPhone fica registrada no resumo da Unit, junto com as capturas em 1280 px e 360 px (NFR8.2).
