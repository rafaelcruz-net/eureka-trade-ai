# Requirements Analysis — Perguntas

Base: `ideation/intent-capture/intent-statement.md`, `ideation/scope-definition/scope-document.md`, `ideation/rough-mockups/wireframes.md`, `inception/practices-discovery/team-practices.md` e a base de conhecimento do código.

Quase tudo já foi decidido nas etapas anteriores:

- **Escopo:** as 37 telas.
- **Restrições:** tema, CSP estrita, testes e componentes nativos onde os specs dirigem.
- **Ordem:** as partes B1 a B4.

Estas perguntas cobrem só o que ainda falta para escrever requisitos com critério de passa ou falha.

## Q1. [Produto] Como você aprova o visual de cada parte?

Na revisão da declaração do objetivo, faltou um critério para a sua aprovação visual.

A. No fim de cada parte (B1 a B4) eu gero capturas de tela de cada tela migrada, em 1280 px e em 360 px, e você aprova o visual no ponto de controle da parte. A captura é feita à mão com o Playwright, sem comparação automática de pixels (Recommended)
B. Teste automático de regressão visual (as capturas são comparadas a cada mudança)
C. Só a aprovação nos gates, sem capturas
X. Other (please specify)

[Answer]: A

## Q2. [Qualidade] Quais navegadores atender?

A. As duas versões mais recentes de Chrome, Edge, Firefox e Safari no computador, e Chrome e Safari no celular. Os specs automáticos continuam no Chromium, como hoje, e os outros navegadores são conferidos à mão no fim de cada parte (Recommended)
B. Só Chrome e Edge
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q3. [Design] Como tratar animações e transições?

A. Transições curtas (até 200 ms) em menus, diálogos e mudanças de estado, e nenhuma animação quando o sistema da pessoa pede movimento reduzido (`prefers-reduced-motion`) (Recommended)
B. Sem animação nenhuma
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Qualidade] Precisa de meta de tamanho ou de velocidade das telas?

A. Sem portão de desempenho, como manda a regra do time. O tamanho do JavaScript de cada rota (medido no `next build`) é registrado antes e depois de cada parte, e um aumento acima de 20% é explicado no resumo da parte (Recommended)
B. Portão: nenhuma rota pode passar de um tamanho fixo
C. Sem meta e sem registro
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Aprovação visual: capturas de cada tela migrada em 1280 px e 360 px no fim de cada parte, aprovadas por você no ponto de controle da parte; sem comparação automática de pixels.
- Navegadores: as duas versões mais recentes de Chrome, Edge, Firefox e Safari no computador e Chrome e Safari no celular; specs automáticos no Chromium e os demais conferidos à mão por parte.
- Movimento: transições de até 200 ms e nenhuma animação com `prefers-reduced-motion`.
- Desempenho: sem portão; tamanho do JS de cada rota registrado antes e depois de cada parte, com aumento acima de 20% explicado no resumo.

Does this all look correct before I generate the requirements artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
