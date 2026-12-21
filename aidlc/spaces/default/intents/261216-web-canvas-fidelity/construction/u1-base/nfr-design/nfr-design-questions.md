# Perguntas do Design Não Funcional da U1 (u1-base)

Contexto: a revisão dos requisitos não funcionais da U1 apontou dois pontos: a guarda de cor solta do `theme.test.ts` não barra sombra com valor solto (`shadow-[... rgb(...)]`), justamente o tipo de valor novo do canvas; e o caso "link com aparência de botão sem sublinhado" no navegador ficou sem requisito. Também pediu dizer que o kit do canvas entra na cobertura e no ESLint.

## Q1. [Qualidade] Como o design fecha esses pontos?

A. (1) A guarda de cor solta passa a barrar também qualquer valor arbitrário de sombra (`shadow-[...]`) e o `shadow-lg` nas telas e no kit do app; as sombras do canvas só entram pelas variáveis do tema. (2) O spec `canvas-fidelity-slice` ganha os casos de link com aparência de botão sem sublinhado e de nenhuma violação de CSP, nos dois temas. (3) A pasta `src/components/ui/canvas/` entra no piso de 80% do Jest, no ESLint (sem estilo inline, sem `dangerouslySetInnerHTML`) e na regra de texto só no catálogo; nenhuma guarda é enfraquecida
B. Deixar a guarda como está e conferir as sombras só na comparação visual
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: a guarda de cor solta passa a barrar sombra com valor solto e `shadow-lg` no app (sombras só pelas variáveis do tema); o spec `canvas-fidelity-slice` ganha os casos de link com aparência de botão sem sublinhado e de nenhuma violação de CSP, nos dois temas; `src/components/ui/canvas/` entra no piso de 80%, no ESLint e na regra de texto só no catálogo; nenhuma guarda é enfraquecida.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
