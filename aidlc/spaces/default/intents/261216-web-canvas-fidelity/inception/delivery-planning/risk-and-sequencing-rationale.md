# Justificativa da ordem

Entradas: `inception/units-generation/unit-of-work-dependency.md`, `inception/requirements-analysis/requirements.md`, `inception/user-stories/stories.md` e `bolt-plan.md`.

Um Bolt é uma passada de construção sobre uma Unit, que termina em algo que roda. A fatia fina é a primeira versão mínima que atravessa o sistema de ponta a ponta.

## Heurística

Fatia fina primeiro (Cockburn) e, depois, valor primeiro pelo que o convidado do beta vê primeiro (Q1). Não foi usada pontuação formal: com uma pessoa decidindo e quatro Units, a ordem por área é clara.

## Ordem e motivo

1. **U1 base**: é a fatia fina e ataca o maior risco (Q5): tirar as regras de base e mexer no kit compartilhado podem mudar telas ou o admin sem ninguém notar; o run completo do `captures` (app e admin) e a comparação de todas as telas mostram isso logo. Também entrega o filtro de telas que as partes seguintes usam.
2. **U2 painel e scanner**: as primeiras telas que o convidado vê depois de entrar; traz a primeira leitura nova da API.
3. **U3 resto do PAPER**: a maior Unit; traz a comparação do P&L, no núcleo financeiro, com testes antes do código.
4. **U4 REAL**: só o fundador usa nesta fase; fecha o intent com o run completo final.

## Conformidade com o grafo

A ordem respeita o grafo (U2, U3 e U4 dependem só da U1). Entre U2, U3 e U4 não há dependência; a ordem escolhida é de valor, não de topologia.

## Riscos acompanhados

| Risco | Onde é atacado |
|---|---|
| Base e kit mudam telas ou o admin | U1, com o run completo e a comparação |
| Leitura da última ordem pesa no painel | U2, com o cenário de carga |
| Comparação do P&L mostra valor errado | U3, com testes de resultado conhecido antes do código |
| Campo `screens` atrasa | U2 roda o `captures` completo |
