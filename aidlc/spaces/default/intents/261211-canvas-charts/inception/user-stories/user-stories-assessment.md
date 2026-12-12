# Avaliação das histórias de usuário — Gráficos do canvas

Base:
- `inception/requirements-analysis/requirements.md` (FR1 a FR5 e NFR1 a NFR13);
- `ideation/rough-mockups/wireframes.md`;
- a base de conhecimento do código (`business-overview.md`, `component-inventory.md`).

## Decision

Executar.

## Rationale

Os três gráficos mudam o que o convidado vê no painel e no scanner. Cada um tem estados próprios: sem histórico, histórico parcial, ponto `unknown`, carregando e erro. Esses estados só ficam claros quando escritos do ponto de vista de quem usa. As regras do servidor, como o retrato horário, o fechamento da hora, a referência das 24 h e a direção da tendência, precisam de critérios de aceite que o teste escrito antes do código possa seguir (`team-practices.md`, Testing Posture).

## Factors Considered

- **Tipo do projeto:** melhoria de um produto que já existe, com trabalho no servidor e na interface.
- **Escopo visível ao usuário:** o painel (P&L PAPER), a tabela do scanner (24h e Tendência) e o painel de detalhe do token (preço).
- **Sinais de complexidade:** regras de dado ausente, a separação PAPER e REAL, o isolamento entre contas, a acessibilidade e a tela de 360 px.
- **Pessoas:** o convidado do beta e o fundador, que usa o mesmo app. O fundador também opera os jobs e a carga.

## Where Stories Add the Most Value

- Os estados de cada gráfico, com critérios Given/When/Then que os testes Jest e o spec da fatia conferem.
- As regras do retrato e da tendência, que o teste escrito antes do código toma como ponto de partida.
- A operação dos jobs e do cenário de carga, do ponto de vista do fundador.
