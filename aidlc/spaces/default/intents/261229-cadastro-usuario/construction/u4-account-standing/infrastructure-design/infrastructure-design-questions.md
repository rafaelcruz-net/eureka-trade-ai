# Desenho da infraestrutura da U4: perguntas

Fontes: os arquivos de `nfr-design/`, `contract-summary.md`, `components.md`, as composições, o Terraform e o `ci.yml` de hoje.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Alarme na AWS] O alarme das falhas de leitura da situação entra no Terraform nesta parte?

A. Sim, escrito e testado sem aplicar, junto com a regra local (Recomendado)
B. Numa parte posterior
X. Other (please specify)

[Answer]: A

## Q2. [CI] Esta parte entrega textos prontos para o `ci.yml` ou o `verify.sh`?

A. Não. As telas são da U5, que traz os specs; aqui os testes da API e os specs de hoje bastam (Recomendado)
B. Sim, com uma pasta nova de specs sem tela
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. Nada é publicado, e nenhuma variável nem segredo novo aparece.
