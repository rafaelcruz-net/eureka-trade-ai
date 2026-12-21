# Perguntas dos Requisitos Não Funcionais da U3 (u3-resto-paper)

Contexto: a U3 muda a API com a comparação com o período anterior no P&L (C2), a contagem de ordens PAPER do período, o símbolo do token no ledger e a data de criação da conta, e refaz as telas restantes do PAPER e as telas sem login. A pergunta abaixo confirma as metas que viram teste.

## Q1. [Qualidade] Estas são as metas não funcionais da U3?

- Carga: `GET /api/v1/pnl` com a comparação, `GET /api/v1/pnl/by-mode` com a contagem e `GET /api/v1/ledger` com o símbolo entram no cenário `u5`, com 20 pessoas, p95 de até 1 s por rota e o contêiner da API abaixo de 900 MB. O relatório registra as pausas do GC e o heap, sem portão, e a publicação exige o run verde no mesmo SHA.
- Consultas:
  - a comparação lê os retratos das duas janelas em no máximo duas consultas;
  - a contagem é uma consulta agregada;
  - o símbolo do ledger é uma leitura em lote por página, sem uma consulta por lançamento.
- Isolamento: as leituras novas usam a conta do contexto de autenticação e trazem testes com duas contas. A janela inválida responde 400 em `ProblemDetail`, e a lista fechada de parâmetros ganha os dois nomes novos.
- Modos: os três tipos da Q14 do desenho entram nas listas PAPER, e nada soma PAPER e REAL.
- `unknown`: falta de retrato, de símbolo ou falha de leitura vira "desconhecido", nunca zero. A falha vai para o log com o `correlationId`, sem segredo.
- Admin: o visual não muda. O diálogo do canvas é uma variante só do app, na lista fechada do teste de paridade, e a sombra nova entra com a mesma linha no tema do admin, sem uso nele.
- Interface:
  - CSP sem mudança e sem estilo inline;
  - contraste de 4,5:1 no texto e 3:1 no foco nas duas paletas;
  - um h1 por tela;
  - 360 px sem rolagem lateral em todas as telas da U3, com as tabelas rolando na própria região;
  - textos só no catálogo.
- Texto jurídico: o texto dos termos, da privacidade e do aviso de risco e o registro do aceite não mudam; só o visual muda.
- Testes: os casos apagados são listados caso a caso no resumo. Os testes obrigatórios por risco continuam verdes, entre eles o novo aceite com as rotas de exceção, a exclusão do bot e o isolamento.
- O run do `captures` da parte fica para o fim do intent, por sua decisão.

A. Sim, são essas (Recomendado)
B. Não: ajustar alguma meta
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: as metas não funcionais da U3 são as listadas:
  - carga no cenário `u5` das três rotas que mudam (20 pessoas, p95 ≤ 1 s por rota, contêiner abaixo de 900 MB, GC e heap no relatório, run verde no mesmo SHA antes da publicação);
  - consultas limitadas: no máximo duas na comparação, uma agregada na contagem e uma em lote por página no símbolo do ledger;
  - isolamento por conta com testes de duas contas, e janela inválida com 400 em `ProblemDetail`;
  - os três tipos novos nas listas PAPER, sem somar os modos;
  - "desconhecido" em vez de zero, com o erro no log sem segredo;
  - admin sem mudança de visual (diálogo só do app, sombra nova sem uso no admin);
  - CSP, contraste, um h1 por tela, 360 px e textos no catálogo como hoje;
  - texto jurídico e registro do aceite sem mudança;
  - casos apagados listados e testes obrigatórios por risco verdes;
  - `captures` da parte no fim do intent.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
