# Desenho da infraestrutura da U1: perguntas

Fontes: os arquivos de `nfr-design/`, `contract-summary.md` C11, `components.md`, as composições, os scripts e o `ci.yml` de hoje.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Chaves nas composições] Quais chaves o ambiente local exige?

A. A da marca do corpo, sempre; as duas do CPF, só na composição de teste, que liga o cadastro (Recomendado)
B. As três, sempre
X. Other (please specify)

[Answer]: A

## Q2. [Pessoas de teste] De onde vêm os dados do cadastro de teste?

A. O CPF, da ferramenta Java de teste que já gera carteira e convite; nome e e-mail, de variáveis do script; nada no código de produção (Recomendado)
B. Valores fixos escritos em cada spec
X. Other (please specify)

[Answer]: A

## Q3. [Terraform] As chaves entram na AWS nesta parte?

A. Não: a parte 3 cria os segredos; até lá nada é publicado (Recomendado)
B. Sim, já nesta parte
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. Uma consequência da Q1: quem usa o ambiente local precisa acrescentar uma linha no `.env`, senão a API não sobe.
