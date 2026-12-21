# Perguntas dos Requisitos Não Funcionais da U4 (u4-real)

Contexto: a U4 refaz as cinco telas do REAL e fecha o intent com o run completo do `captures`. A API, o TxSigner, o banco e o contrato não mudam. A revisão do desenho funcional (READY) deixou dois pontos maiores, que entram nas metas abaixo:
- o layout do cartão de opção do modo;
- a base da contagem de casos.

A pergunta abaixo confirma as metas que viram teste.

## Q1. [Qualidade] Estas são as metas não funcionais da U4?

- Carga: nenhuma rota do servidor muda. Pela regra do time, uma mudança só de visual nas telas do REAL não aciona o portão do `load-test`, e nenhum cenário novo entra. Cada tela continua com as leituras de hoje: a tela de saque lê a carteira, mais a sonda de termos e o P&L só durante a venda total; as condicionais só são lidas ao abrir a aba.
- Dinheiro e saque:
  - o saque continua disponível nos mesmos casos de hoje e só para a carteira principal (BR4.1);
  - os três botões nunca ficam desabilitados por estado do REAL;
  - o pedido não leva destino;
  - os valores continuam com 9 casas, só por `money.ts`, sem arredondar;
  - um teste novo confere "Sacar" habilitado e na cor principal com o kill switch acionado.
- CSP: sem mudança e sem estilo inline. O diálogo `alertdialog` com as classes do canvas mantém o `<style>` com o nonce. Os specs `u3-real-csp` e `canvas-fidelity-slice` continuam sem violação.
- Admin: o visual não muda. Nenhum arquivo do kit compartilhado muda, e nenhuma variável do tema que o admin usa muda de valor. Se entrar um arquivo só do web no kit, ele entra na lista fechada do `parity.test.ts`.
- Acessibilidade:
  - os avisos de estado mantêm o papel de hoje (`role="status"`) e os seus testids (`real-kill-switch`, `real-terms-pending`, `real-pause-banner`, `real-release-status`) dentro do aviso do canvas;
  - o cartão de opção do modo mantém o rótulo só com o nome e a descrição por `aria-describedby`, com a descrição abaixo do nome, ao lado do rádio, como na prancheta: as classes de borda, fundo, raio e padding vêm de `optionCardClasses`, e a grade de duas colunas de hoje fica;
  - contraste de 4,5:1 no texto e 3:1 no foco nas duas paletas;
  - um h1 por tela;
  - 360 px sem rolagem lateral nas cinco telas;
  - textos só no catálogo.
- Botões com medidas fora dos tamanhos do kit (48 px na ativação, padding 22 e 24): vêm de classes passadas por `className` ao `canvasButtonVariants`. Cada uma tem teste Jest que confere a classe final depois do `cn()`, porque o `twMerge` pode apagar uma delas. O mesmo vale para as classes do canvas aplicadas ao `AlertDialogContent` sobre `shadow-lg`, `grid` e `p-6` do kit compartilhado.
- Testes, com duas contagens:
  - (a) no fim da U4, os casos do `verify.sh` são contados contra o commit de partida da U4, sem nenhuma perda (BR4.15);
  - (b) no fim do intent, contra a referência da B1, com os casos apagados nas U2 e U3 por sua decisão listados caso a caso (D4-12);
  - os testes obrigatórios por risco do REAL continuam verdes (saque, REAL desligado por padrão, novo aceite com as rotas da exceção).
- O run do `captures` desta parte vai junto com o run completo do fim do intent, por sua decisão.

A. Sim, são essas (Recomendado)
B. Mudar alguma meta
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Carga: nenhuma rota muda e não há portão de carga. As telas mantêm as leituras de hoje.
- Saque e dinheiro: disponível nos mesmos casos e só para a principal, com 9 casas por `money.ts`. Um teste novo confere "Sacar" na cor principal com o kill switch acionado.
- CSP sem mudança. O diálogo continua `alertdialog`, com o nonce.
- Admin sem mudança de visual, e o kit compartilhado fica igual.
- Acessibilidade:
  - os avisos mantêm o papel e os testids;
  - o cartão de opção do modo mantém a grade de hoje, com as classes do canvas e a descrição abaixo do nome;
  - contraste, um h1 por tela e 360 px sem rolagem lateral.
- As medidas fora do kit (48 px, padding 22 e 24) e as classes do diálogo têm teste que confere a classe final depois do `cn()`.
- Duas contagens de casos: no fim da U4, nenhuma perda contra o commit de partida da U4; no fim do intent, contra a referência da B1, com os casos apagados nas U2 e U3 listados.
- O `captures` da parte vai junto com o run completo do fim.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
