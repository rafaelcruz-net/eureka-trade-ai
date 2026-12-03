# Histórias de Usuário — Perguntas

Plano: histórias no formato "Como [persona], quero [objetivo], para [benefício]", seguindo INVEST, com critérios de aceite em Given/When/Then, prioridade MoSCoW e IDs `USx.y` e `ACx.y.z`. As perguntas abaixo fecham o plano e três pontos menores que a revisão dos requisitos deixou (R-09, R-10 e R-11).

## Q1. [Produto] Quais personas as histórias usam?

A. Quatro: convidado iniciante (PAPER, quer começar rápido), convidado experiente (PAPER, usa filtros próprios), fundador (PAPER e REAL com a própria carteira) e administrador (ajusta o filtro padrão)
B. Três: convidado (iniciante e experiente juntos), fundador e administrador
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Como dividir as histórias?

A. Por capacidade, na ordem "valor primeiro": descoberta no PAPER, exclusão e desfazer, P&L e leituras do bot excluído, partes do REAL e filtro padrão no admin
B. Por persona
C. Por fluxo do usuário (criar, acompanhar, excluir)
X. Other (please specify)

[Answer]: A

## Q3. [Produto] Qual o tamanho das histórias?

A. Uma história por comportamento que o usuário vê, cerca de 15 a 20 histórias. Regras técnicas (idempotência, auditoria, ArchUnit, métricas) entram como critérios de aceite das histórias
B. Histórias maiores, cerca de 8
C. Histórias bem finas, cerca de 30
X. Other (please specify)

[Answer]: A

## Q4. [Produto] Que prioridade as histórias recebem?

O backlog da Ideação marcou tudo como Must, porque nada fica de fora e tudo entra antes dos convites.

A. Todas Must, seguindo o backlog. A ordem de entrega fica para o Planejamento de Entrega
B. Must para descoberta no PAPER e exclusão; Should para as partes do REAL e o admin
X. Other (please specify)

[Answer]: A

## Q5. [Produto] A regra do `unknown` nos cinco campos vale para quais bots? (R-09)

A. Para todo bot em descoberta, com filtro padrão ou com filtros próprios. O bot com tokens informados segue a regra atual da seleção
B. Só para o bot com filtro padrão
X. Other (please specify)

[Answer]: A

## Q6. [Desenvolvimento] O que acontece quando duas ações disputam o mesmo bot? (R-10)

Por exemplo, excluir ao mesmo tempo que ativar, editar ou o ciclo do worker começar.

A. Excluir e ativar, editar ou rodar o ciclo são mutuamente exclusivos: a primeira ação gravada vence e a outra recebe erro de domínio (409). Um nome de bot repetido não bloqueia o desfazer
B. Excluir sempre vence e cancela a outra ação
X. Other (please specify)

[Answer]: A

## Q7. [Produto] O aceite do REAL vale também para a edição pela API? (R-11)

A. Sim: a API recusa qualquer edição que deixe um bot REAL com seleção vazia (descoberta) sem o aceite registrado
B. Não: o aceite só é pedido na criação e na troca pelo assistente
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Quatro personas: convidado iniciante, convidado experiente, fundador (PAPER e REAL) e administrador (Q1)
- Histórias divididas por capacidade, na ordem valor primeiro: descoberta no PAPER, exclusão e desfazer, P&L e leituras do bot excluído, partes do REAL e filtro padrão no admin (Q2)
- Cerca de 15 a 20 histórias, uma por comportamento visível; regras técnicas como critérios de aceite (Q3)
- Todas as histórias Must; a ordem fica para o Planejamento de Entrega (Q4)
- A regra do `unknown` nos cinco campos vale para todo bot em descoberta, com filtro padrão ou próprio; o bot com tokens informados segue a regra atual (Q5)
- Excluir e ativar, editar ou rodar o ciclo são mutuamente exclusivos: a primeira ação gravada vence e a outra recebe 409; nome repetido não bloqueia o desfazer (Q6)
- A API recusa edição que deixe um bot REAL em descoberta sem o aceite registrado (Q7)

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
