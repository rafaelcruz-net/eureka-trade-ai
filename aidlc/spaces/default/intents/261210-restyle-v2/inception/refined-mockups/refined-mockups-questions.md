# Esboços refinados — Perguntas

Base: `ideation/rough-mockups/wireframes.md` e `user-flow.md`, `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md`, `inception/practices-discovery/team-practices.md` e as decisões do canvas (`aidlc/spaces/default/knowledge/documents/reestilizacao-v2-canvas.md`, pranchetas em `docs/design/reestilizacao-v2/canvas/`).

O canvas já fixa as cores, a tipografia, os selos e os componentes, e as etapas anteriores fixaram os estados e a acessibilidade. Estas perguntas tratam só dos detalhes de interação que o canvas não mostra.

## Q1. [Interação] O botão "Tema escuro" muda o próprio texto quando o tema escuro está ligado?

A. Não: o texto fica sempre "Tema escuro", com o ícone da lua ao lado (`aria-hidden`), e o estado ligado aparece no visual de botão pressionado e em `aria-pressed="true"` (Recomendada: é o que o canvas mostra e o leitor de tela anuncia "Tema escuro, pressionado"; um texto que troca confunde o botão de alternância)
B. Sim: o texto vira "Tema claro" quando o escuro está ligado
X. Other (please specify)

[Answer]: A

## Q2. [Interação] A troca de tema tem animação?

A. Não: a troca é imediata, sem transição de cor, nos dois sentidos (Recomendada: evita um meio-termo de cores com contraste ruim, respeita quem pede menos movimento e não pesa nas capturas)
B. Uma transição curta de cor (até 200 ms), desligada com `prefers-reduced-motion`
X. Other (please specify)

[Answer]: A

## Q3. [Responsivo] Entre 360 e 1279 px (tablet e janelas estreitas), como fica a moldura?

A. Como hoje: abaixo de 1280 px o menu vira painel lateral aberto por um botão, o aviso "feita para computador" aparece e o conteúdo ocupa a largura toda; a partir de 1280 px, o menu lateral de 232 px fica fixo (Recomendada: mantém os specs de 320 e 360 px e o aviso atual, sem layout novo)
B. Um ponto intermediário em 768 px com o menu recolhido só em ícones
X. Other (please specify)

[Answer]: A

## Q4. [Acessibilidade] Como fica o anel de foco nos dois temas?

A. Um anel de 2 px na cor primária do tema (`#3B5BFD` no claro, `#6F86FF` no escuro), com 2 px de afastamento, conferido a 3:1 contra o fundo e a superfície no teste de contraste; no admin, a cor grafite da marca (Recomendada: um só sinal de foco em todo o site, e o teste já confere o anel a 3:1)
B. O anel padrão do navegador
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: o botão diz sempre "Tema escuro", com o ícone da lua (`aria-hidden`); o estado ligado aparece no visual pressionado e em `aria-pressed="true"`.
- Q2: a troca de tema é imediata, sem animação de cor.
- Q3: abaixo de 1280 px a moldura fica como hoje (menu em painel, aviso "feita para computador", conteúdo na largura toda); a partir de 1280 px, menu lateral fixo de 232 px.
- Q4: o anel de foco tem 2 px na cor primária do tema (grafite no admin), com 2 px de afastamento, conferido a 3:1 no teste de contraste.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
