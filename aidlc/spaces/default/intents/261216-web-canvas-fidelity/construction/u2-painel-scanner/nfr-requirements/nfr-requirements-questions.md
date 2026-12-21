# Perguntas dos Requisitos Não Funcionais da U2 (u2-painel-scanner)

Contexto: a U2 muda a API (a última ordem na lista de bots e a leitura nova do patrimônio PAPER), acrescenta um índice por migração aditiva e refaz o painel e o scanner. A pergunta abaixo confirma as metas que viram teste.

## Q1. [Qualidade] Estas são as metas não funcionais da U2?

- Carga: a lista de bots com a última ordem, a rota do patrimônio PAPER e o P&L por modo no período escolhido entram no cenário `u5` do painel, com 20 pessoas, p95 de até 1 s por rota e o contêiner da API abaixo de 900 MB; o relatório registra as pausas do GC e o heap, sem portão; a publicação exige o run verde no mesmo SHA.
- Consultas: a lista de bots faz no máximo duas consultas a mais por página (uma por modo), qualquer que seja o tamanho da página; o patrimônio PAPER é uma única consulta.
- Isolamento: a rota nova entra no registro de rotas com o seu teste negativo (outra conta recebe 404 e nunca o dado); `lastOrder` e o patrimônio nunca trazem dado de outra conta.
- Modos: os tipos novos do patrimônio entram nas listas fechadas do PAPER; nenhum código soma PAPER e REAL.
- `unknown`: leitura com falha ou sem preço vira "desconhecido", nunca zero; a falha vai para o log com o `correlationId`, sem segredo.
- Interface: CSP sem mudança e sem estilo inline; contraste de 4,5:1 no texto e 3:1 no foco nas duas paletas; 360 px sem rolagem lateral (tabelas com rolagem própria); textos só no catálogo.
- O run do `captures` da parte fica para o fim do intent, por sua decisão.

A. Sim, são essas
B. Não: ajustar alguma meta
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: as metas não funcionais da U2 são as listadas: carga no cenário `u5` (20 pessoas, p95 ≤ 1 s por rota, contêiner abaixo de 900 MB, GC e heap no relatório, run verde no mesmo SHA antes da publicação); no máximo duas consultas a mais por página da lista de bots e uma única consulta no patrimônio PAPER; rota nova no registro com teste negativo; tipos novos nas listas fechadas do PAPER e nada soma os modos; "desconhecido" em falha ou sem preço, com o erro no log sem segredo; CSP, contraste, 360 px e textos como hoje; `captures` da parte no fim do intent.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
