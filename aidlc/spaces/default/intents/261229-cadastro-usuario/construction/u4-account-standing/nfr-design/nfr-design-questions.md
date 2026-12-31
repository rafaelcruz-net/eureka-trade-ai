# Desenho não funcional da U4: perguntas

Fontes: os requisitos não funcionais desta Unit e a revisão deles, `functional-spec.md`, `contract-summary.md` (C2, C4, C8, C9, C12) e o código da API.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Trava da conta] Que trava o cadastro e a exclusão pedem na linha da conta?

A. Uma trava que barra compras, mas deixa outra operação gravar uma linha que só aponta para a conta, como um saque. Evita espera cruzada (Recomendado)
B. A trava total usada hoje na exclusão
X. Other (please specify)

[Answer]: A

## Q2. [Assinatura] Segurar a trava da conta enquanto o serviço de assinatura responde?

A. Não. Conferir antes de pedir e conferir de novo ao marcar o envio (Recomendado)
B. Sim. Uma demora do serviço prenderia o cadastro e a exclusão da pessoa
X. Other (please specify)

[Answer]: A

## Q3. [Rotas] Onde fica a lista de rotas liberadas?

A. No código, ao lado do filtro, com um teste que a compara com o registro de rotas (Recomendado)
B. Num arquivo de configuração, que poderia mudar sem teste
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. A Q1 e a Q2 aplicam a BR5.8 corrigida. A Q3 segue o ADR-005.
