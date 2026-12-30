# Desenho da infraestrutura da U3: perguntas

Fontes: `security-design.md`, `contract-summary.md`, `components.md`, o Terraform, as composições e o `ci.yml` de hoje.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [CI] Esta parte entrega textos prontos para o `ci.yml` ou o `verify.sh`?

A. Não: a regra entra num arquivo que a CI já confere, e nenhum spec muda (Recomendado)
B. Sim
X. Other (please specify)

[Answer]: A

## Q2. [Alarme] Quanto tempo o alarme da AWS olha?

A. 15 minutos, a mesma janela da regra local (Recomendado)
B. 1 hora
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. Nada é publicado, sem `plan` na conta real e sem `apply`.
