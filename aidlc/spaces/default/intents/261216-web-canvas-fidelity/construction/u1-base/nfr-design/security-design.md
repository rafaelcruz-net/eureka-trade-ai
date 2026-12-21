# Design de segurança da U1 (u1-base)

Entradas: `construction/u1-base/nfr-requirements/security-requirements.md` (NFR1.1 a NFR10.2), `construction/u1-base/functional-design/frontend-components.md` e `rules.md`, mais a resposta de `nfr-design-questions.md`.

## CSP e estilo (NFR1.1, NFR1.2, NFR1.3)

- Nenhum componente usa `style={...}` nem gera o atributo `style`; o ESLint (`react/forbid-dom-props`, `react/forbid-component-props`) vale também em `src/components/ui/canvas/`.
- Sombras, raios, cores e medidas do canvas só entram como variáveis do tema (`--shadow-card-lg`, `--shadow-dialog`, `--btn-border`, `--link-hover`, `--radius-inner`, `--radius-option` e as medidas), usadas por classes como `shadow-(--shadow-card-lg)`.
- A guarda de cor solta do `theme.test.ts` passa a barrar, além das cores soltas de hoje, qualquer `shadow-[...]` e o `shadow-lg` nos arquivos de `src` do app (Q1 desta etapa).
- O script do tema continua o único arquivo com `dangerouslySetInnerHTML`; o `react/no-danger` vale em `src/components/ui/canvas/`.
- O spec `canvas-fidelity-slice` coleta as violações de CSP (`securitypolicyviolation`) na entrada e numa tela com a moldura, nos dois temas, e falha em qualquer uma (NFR7).

## Admin sem mudança (NFR2.1, NFR2.2)

- O kit compartilhado de `src/components/ui` não muda; o teste de paridade do admin continua comparando os arquivos de lá byte a byte.
- O kit no visual do canvas fica em `src/components/ui/canvas/`, só do app; a paridade do admin ganha a lista fechada desses arquivos (pelo nome de cada um, não pela pasta inteira), e o teste percorre a subpasta.
- As variáveis novas entram com a mesma linha no `theme.css` do admin; o teste de paridade do tema confere; nenhuma variável usada pelo admin muda de valor.

## Contraste (NFR3.1, NFR3.2)

- O teste de contraste confere, nas duas paletas: texto e apoio sobre fundo e superfície (4,5:1), `--link` e `--link-hover` sobre fundo e superfície (4,5:1), anel de foco (3:1).
- `--btn-border` fica fora da exigência de 3:1, com a decisão do fundador citada no teste; `--input` mantém 3:1.

## Fontes e textos (NFR9.1, NFR10.1, NFR10.2)

- A Plus Jakarta Sans 500 entra como WOFF2 local, na lista fechada do `font-guard.test.ts` (sete arquivos, teto de 122.880 bytes), copiada no admin e listada no `OFL.txt` dos dois apps; só o `layout.tsx` do app a carrega.
- A frase de aceite e "MemeTrade Analytics" vêm do catálogo; a varredura de termos proibidos lê o catálogo.
- A frase de aceite é texto: nenhuma chamada de aceite é feita no login.

## Cobertura e lint do kit do canvas

- `src/components/ui/canvas/` conta no piso de 80% do Jest (sem exclusão nova), cada componente com teste, e fica sob o ESLint do app.

## Assumptions & Open Questions

None.
