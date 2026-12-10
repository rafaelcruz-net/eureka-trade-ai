# Requisitos não funcionais — U1 `u1-theme-base` — Perguntas

Base: `construction/u1-theme-base/functional-design/functional-spec.md`, `rules.md` e a revisão do desenho funcional, `inception/requirements-analysis/requirements.md` (NFR1 a NFR13), `inception/contract-design/contract-summary.md` (C1 a C3), `technology-stack.md` da base de conhecimento do código e `team.md` (Testing Posture: sem portão de desempenho até haver meta numérica).

A U1 roda só no navegador e no `apps/web`, sem dado novo nem servidor novo. As perguntas tratam do que o desenho funcional deixou em aberto.

## Q1. [Contraste] A borda de campo e de botão do canvas (`--input`: `#D5D9E2` no claro, `#33363D` no escuro) dá de 1,3:1 a 1,6:1 contra o fundo e a superfície, abaixo dos 3:1 que a regra pede para a borda de um campo. O que fazer?

A. Escurecer só a borda de campo e de botão (`--input`) para `#868C9C` no claro e `#666C7A` no escuro, que passam de 3:1 contra o fundo, a superfície e o chip nas duas paletas; a borda decorativa dos cartões (`--border`, `#E6E8EE` e `#26282E`) fica como no canvas, porque um cartão não é controle; a troca vai para a lista do fundador (Recomendada: mantém o critério de acessibilidade do beta e muda só um papel de cor; o visual dos cartões continua o do canvas)
B. Manter o valor do canvas e baixar o limite da borda de campo no teste
C. Manter o valor do canvas e dar o contorno de 3:1 só no foco
X. Other (please specify)

[Answer]: A

## Q2. [Desempenho] Quais limites valem para a U1?

A. O script do tema tem até 1 KB de texto e não pede nada à rede; as fontes são servidas pelo app com `next/font` (sem pedido a outro site) e `display: swap`; nenhum portão novo de tempo de carga, como o `team.md` pede até haver meta numérica (Recomendada: os limites são conferíveis no Jest e não criam portão sem meta)
B. Definir agora uma meta de tempo de carga
X. Other (please specify)

[Answer]: A

## Q3. [Segurança] O que o script do tema pode fazer?

A. Só ler a chave `memetrade.theme` e pôr ou tirar a classe `dark`; nenhuma outra leitura do armazenamento, nenhum dado da pessoa, nenhum valor montado na hora, sempre com o nonce, e o valor lido só é usado depois de comparado com `'dark'` (Recomendada: um script com permissão de CSP fica o menor possível, e o teste de guarda prende o texto)
B. Deixar o script ler outras preferências no futuro
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: a borda de campo e de botão (`--input`) passa a `#868C9C` no claro e `#666C7A` no escuro (3:1 ou mais contra fundo, superfície e chip); a borda dos cartões (`--border`) fica como no canvas; a troca entra na lista do fundador.
- Q2: o script do tema tem até 1 KB e não pede nada à rede; as fontes vêm do próprio app por `next/font` com `display: swap`; nenhum portão novo de tempo de carga.
- Q3: o script só lê `memetrade.theme` e põe ou tira a classe `dark`, sempre com o nonce, sem valor montado na hora, comparando o valor com `'dark'` antes de usar.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
