# Declaração da Intenção — Excluir bot e descoberta automática pelo scanner

## Problem Statement

O problema que mais pesa hoje é que criar um bot exige conhecer um mint ou montar uma regra do scanner, o que trava quem está começando. [Q1]

Hoje a seleção de tokens do bot exige pelo menos um token ou uma regra (BR1.3); a mudança faz uma seleção vazia aplicar um filtro padrão automático, para o bot descobrir operações pelos sinais do scanner a cada ciclo. [desc]

O segundo pedido é que o usuário possa excluir um bot próprio: o bot sai da lista, mas o histórico fica guardado, com o ledger append-only e o P&L reconciliável. [desc] [memory:M1]

## Target Customer

A mudança é para os convidados do beta e para o fundador, com o mesmo peso. [Q2]

Os convidados ganham a criação de bot sem precisar entender mint nem regras do scanner, e a possibilidade de tirar da lista os bots que não usam mais. [Q1] [desc]

## Success Metrics

- A maioria dos bots novos é criada sem informar mint nem regra. [Q3]
- Um convidado cria o primeiro bot em poucos minutos, sem ajuda. [Q3]
- Um bot criado em descoberta automática faz a primeira operação PAPER no mesmo dia. [Q3]

## Initiative Trigger

A necessidade apareceu no teste local do fundador, e a mudança entra antes dos convites do beta. [Q4] [desc]

## Initial Scope Signal

**Escopo do fluxo (workflow-selected):** `feature`. [scope]

**Limite do produto confirmado pelo fundador:** a primeira versão não deixa nada de fora. [Q8] Tudo fica pronto antes dos convites, inclusive as partes do REAL, o ajuste do filtro padrão pelo administrador e desfazer uma exclusão. [Q9]

O que entra, a partir do pedido:

- Excluir bot próprio, com o histórico mantido; bot REAL só quando estiver parado (STOPPED) e sem posição aberta; exclusão auditada; o id de um bot de outro tenant responde 404. [desc] [memory:M4]
- Talvez apagar de verdade um rascunho que nunca operou. [desc]
- Descoberta automática: seleção vazia aplica o filtro padrão; a tela mostra os filtros em uso; o usuário pode trocar pelos próprios filtros; no máximo 10 tokens por ciclo; token com dado `unknown` fica de fora. [desc] [memory:M3]

Decisões que o pedido deixa para as próximas etapas: os valores do filtro padrão, se a descoberta vale para o REAL ou só para o PAPER no começo, e o que o P&L mostra de um bot excluído. [desc]

A separação entre REAL e PAPER continua valendo em fundos, ordens, ledger, posições e P&L. [memory:M2] A primeira leva de convites continua só PAPER, e o REAL chega aos convidados só depois, pelas etapas do rollout do REAL. [memory:M5]

## Assumptions & Open Questions

None.
