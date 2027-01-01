# Desenho da infraestrutura da U6: perguntas

Fontes: os arquivos de `nfr-design/`, `contract-summary.md`, `components.md`, as composições, o Terraform, o `ci.yml` e o `verify.sh` de hoje.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Specs] Onde entram os testes no navegador das telas desta parte?

A. Numa pasta nova, `e2e/registration-care`, com o texto pronto para o fundador acrescentar no `verify.sh` (Recomendado)
B. Dentro de pastas de hoje, sem mudar o `verify.sh`
X. Other (please specify)

[Answer]: A

## Q2. [Terraform] Alguma coisa muda na infraestrutura da AWS?

A. Não. Nenhum segredo, variável, alarme ou recurso novo (Recomendado)
B. Sim
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. A pasta nova usa contas próprias, então não muda a conta de teste dos outros specs.
