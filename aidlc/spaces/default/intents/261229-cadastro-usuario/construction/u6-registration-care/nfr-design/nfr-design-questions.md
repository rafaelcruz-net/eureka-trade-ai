# Desenho não funcional da U6: perguntas

Fontes: os requisitos não funcionais desta Unit, `functional-spec.md`, `contract-summary.md` (C3, C6, C8, C12) e o código da API e dos apps.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Situação na lista] Onde a situação de cada conta é calculada?

A. A consulta traz os fatos da conta, e a regra da U4 em código decide; só o filtro fica na consulta, com um teste que compara os dois (Recomendado)
B. Tudo na consulta, com uma segunda cópia da regra
X. Other (please specify)

[Answer]: A

## Q2. [CPF com o cadastro desligado] De onde sai a máscara do CPF na cópia dos dados?

A. De uma peça só de máscara, que existe se a chave da cifra estiver configurada; sem ela, a máscara é inteira (Recomendado)
B. A API exige as chaves do CPF mesmo desligada
X. Other (please specify)

[Answer]: A

## Q3. [Correção] Quem guia as transações da correção?

A. O módulo `administration`, porque o motivo é dele; o módulo de identidade grava o cadastro e o evento na transação recebida (Recomendado)
B. O módulo de identidade, que teria de conhecer o motivo
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. A Q1 mantém a regra da situação num lugar só. A Q2 cumpre a BR5.1 sem novo motivo para a API não subir. A Q3 segue o ADR sobre dono de dado: cada módulo grava o que é seu.
