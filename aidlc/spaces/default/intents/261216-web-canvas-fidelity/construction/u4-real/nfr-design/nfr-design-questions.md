# Perguntas do Design NFR da U4 (u4-real)

Contexto: a U4 é só visual. Não há rota, tabela, job nem recurso de nuvem novo, então resiliência, escala e observabilidade do servidor não mudam. A revisão dos requisitos (READY) deixou seis pontos menores, e este desenho os resolve. A pergunta abaixo confirma como.

## Q1. [Qualidade] É assim que a U4 resolve os pontos da revisão?

- Saque, bordas que faltavam:
  - sem saldo lido, o cliente não limita o valor e quem decide é o servidor;
  - "Sacar tudo" e "Vender tudo e sacar" não pedem valor;
  - as duas bordas entram na descrição, e um caso Jest confere "Sacar" habilitado sem `balance`.
- Leituras de cada tela: cada tela passa a ter uma lista fechada de leituras, e um teste Jest compara as chamadas da API simulada com essa lista, para uma leitura nova falhar. A lista inclui:
  - na tela de saque, `withdrawals()` antes da venda total;
  - também na tela de saque, o acompanhamento por `withdrawal(id)` e `withdrawals()`;
  - na visão geral, o P&L além da liberação e da carteira.
- Nonce dos diálogos:
  - o `ConditionalDialog` e o diálogo de assinatura também têm o visual do canvas sobre o mesmo primitivo do Radix;
  - um teste Jest confere que cada um renderiza com o papel certo e sem o atributo `style`;
  - o spec `u3-real-csp` já confere o `<style>` com nonce no diálogo do modo;
  - o dos outros vem do mesmo `AlertDialogContent` e do mesmo provedor de nonce, e isso fica registrado.
- Cartão de opção:
  - a origem é `optionCardClasses` de `apps/web/src/components/ui/canvas/option-card.tsx`;
  - `realOptionCardClasses` (em `features/real/components/real-classes.ts`) passa a ser composta com ela, mantendo a grade de duas colunas;
  - o componente `OptionCard` não é usado.
- Classes sobre o kit: os testes conferem a presença das classes do canvas e a ausência das que elas substituem (`shadow-lg`, `grid`, `p-6` e `rounded-lg` no `AlertDialogContent`). No botão, conferem `h-12` e `px-6` sem esperar que `min-h-11` saia.
- Contagem de casos:
  - o resumo da Unit registra o SHA de partida da U4 e a lista de títulos de `playwright test --list` nesse commit;
  - no fim, a lista é comparada por diferença, não só por número;
  - no fim do intent, a mesma comparação é feita contra a referência da B1.

A. Sim, assim (Recomendado)
B. Mudar algum ponto
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Saque: as duas bordas (sem saldo lido, quem limita é o servidor; "Sacar tudo" e "Vender tudo" sem valor) entram na descrição, com um teste de "Sacar" habilitado sem saldo.
- Cada tela do REAL ganha uma lista fechada de leituras, conferida por teste. A lista inclui o acompanhamento do saque.
- Os diálogos de condicional e de assinatura ganham o visual do canvas sobre o mesmo primitivo, com teste de papel e sem `style`. O nonce vem do mesmo provedor que o spec já confere no diálogo do modo.
- Cartão de opção: `realOptionCardClasses` é composta com `optionCardClasses` (de `canvas/option-card.tsx`) e mantém a grade.
- Testes de classes: as classes do canvas presentes e as substituídas ausentes; no botão, `h-12` e `px-6`.
- Contagem de casos por lista de títulos e por diferença, com o SHA de partida da U4 no resumo e a referência da B1 no fim do intent.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
