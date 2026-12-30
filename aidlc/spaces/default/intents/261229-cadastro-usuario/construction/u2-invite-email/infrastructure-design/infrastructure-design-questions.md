# Desenho da infraestrutura da U2: perguntas

Fontes: os arquivos de `nfr-design/`, `contract-summary.md`, `components.md`, as composições, o Terraform e o `ci.yml` de hoje.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Alarme na AWS] O alarme da limpeza entra no Terraform nesta parte ou na U3?

A. Nesta parte, escrito e testado sem aplicar, para a regra local e o alarme nascerem iguais (Recomendado)
B. Na U3, junto com os segredos
X. Other (please specify)

[Answer]: A

## Q2. [CI] Esta parte entrega textos prontos para o `ci.yml` ou o `verify.sh`?

A. Não: os casos novos entram em specs e arquivos que a CI já roda (Recomendado)
B. Sim, com uma pasta nova de specs
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. Nada é publicado, e nenhuma variável nova aparece.
