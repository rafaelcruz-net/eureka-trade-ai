# Desenho da infraestrutura da U5: perguntas

Fontes: os arquivos de `nfr-design/`, `contract-summary.md`, `components.md`, `scripts/verify.sh`, as composições e o `ci.yml` de hoje.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Spec novo] Como a conta do spec novo nasce sem cadastro e com saldo?

A. O spec cria a conta com cadastro direto no banco de teste, ativa a carteira do bot e deposita pelo app, e só então apaga o cadastro (Recomendado)
B. Um semeador novo na API de teste
X. Other (please specify)

[Answer]: A

## Q2. [Texto pronto] O que o fundador aplica no `verify.sh`?

A. O spec novo na lista e um CPF inventado a mais, também na busca dos logs (Recomendado)
B. Só o spec na lista; o CPF do spec ficaria fora da busca
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. A Q1 não cria código de produção para o teste. A Q2 fecha o NFR2.1.
