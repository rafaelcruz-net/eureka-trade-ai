# Functional Design U3 (u3-real-discovery) — Perguntas

Estas perguntas fecham os pontos que o código atual deixa em aberto para a descoberta no REAL:

- **A barreira do REAL já recusa a compra de token bloqueado.** `RealRiskPolicy` responde `TOKEN_NOT_ELIGIBLE` com o detalhe `BLOCKED`, e a venda de um token bloqueado continua passando (BR2.2 do intent `261113-trading-real-bot`). A lista é global, não por conta.
- **A leitura dos candidatos já limita no banco.** O `DiscoverySelectionReader` lê, antes da transação do ciclo, no máximo 11 candidatos já filtrados e ordenados por liquidez (BR2.9 da U1). Uma falha ou o prazo de 1 s deixam o ciclo só com as saídas (`FILTER_UNAVAILABLE`, `LISTING_UNAVAILABLE`).
- **A recusa da U1 está no `SelectionValidator`.** Um bot REAL com `kind: DISCOVERY` é recusado com `VALIDATION_FAILED` e o texto "A descoberta automática ainda não está disponível no modo real.". O contrato pede trocar essa recusa por `422 REAL_DISCOVERY_ACCEPTANCE_REQUIRED` quando falta `realDiscoveryAccepted: true`.
- **As posições abertas continuam na seleção.** O ciclo acrescenta os tokens com posição aberta para avaliar a saída, sem compra nova, também quando o token está bloqueado.

## Q1. [Desenvolvimento] Em que ponto a lista de bloqueio tira os tokens da seleção de um bot REAL?

A. Na própria leitura dos candidatos, no banco: os mints bloqueados saem antes da ordenação por liquidez e do limite de 11. Assim um token bloqueado nunca ocupa uma das 10 vagas. A barreira do REAL continua recusando como segunda defesa.
B. Depois da leitura, no `decision`: os bloqueados saem dos 11 candidatos já lidos, e o ciclo pode ficar com menos de 10 tokens mesmo havendo outros que passam no filtro.
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Quando o aceite do REAL em descoberta é pedido e registrado?

A. Em toda gravação que deixa um bot REAL em descoberta: a criação e cada "Salvar" da edição da seleção com o filtro padrão, mesmo que o bot já estivesse em descoberta. Cada aceite vira um registro novo com o horário e quem aceitou, e os registros anteriores ficam guardados.
B. Só na criação e quando o bot passa de filtros próprios ou tokens para o filtro padrão. Salvar de novo um bot que já está em descoberta não pede o aceite.
X. Other (please specify)

[Answer]: A

## Q3. [Desenvolvimento] O que o ciclo de um bot REAL em descoberta faz quando não consegue ler a lista de bloqueio?

A. Avalia só as saídas, como nas outras falhas de leitura, com um motivo novo `BLOCKLIST_UNAVAILABLE` no registro do ciclo. Nenhuma compra sai sem a lista lida.
B. Segue com a compra e confia só na barreira do REAL para recusar o token bloqueado.
X. Other (please specify)

[Answer]: A

## Q4. [Produto] Os tokens tirados pela lista de bloqueio aparecem em "Tokens do último ciclo" na tela do bot?

A. Não. A tela mostra só os tokens selecionados. O registro do ciclo guarda quantos foram tirados pela lista de bloqueio, para o log e para o suporte.
B. Sim, numa linha à parte com o texto "Bloqueado".
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
