# Desenho não funcional da U5: perguntas

Fontes: os requisitos não funcionais desta Unit e a revisão deles, `functional-spec.md`, `frontend-components.md`, `contract-summary.md` (C2, C4) e o código do `apps/web`.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Rotas liberadas] Como o app sabe que uma tela de saída não chama rota fechada?

A. Um teste lê a lista da própria API e a compara com as chamadas de cada tela. Nada disso vai para o navegador (Recomendado)
B. Uma cópia da lista dentro do app
X. Other (please specify)

[Answer]: A

## Q2. [Páginas] Onde se decide o que cada página faz no modo só saídas?

A. Em cada página, com uma peça comum. Quem não diz nada vai para `/cadastro`, e um teste percorre todas as páginas (Recomendado)
B. Num lugar só, com a lista de endereços
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. A Q2 deixa a tela de saída ao lado da tela de hoje, e o teste garante a tabela de endereços do desenho funcional.
