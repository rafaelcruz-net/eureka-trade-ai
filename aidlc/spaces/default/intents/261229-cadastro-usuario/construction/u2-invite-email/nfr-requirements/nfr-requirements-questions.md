# Requisitos não funcionais da U2: perguntas

Fontes: `functional-spec.md`, `rules.md` e a revisão deles, `requirements.md` (NFR1 a NFR11), `contract-summary.md` (C5, C7, C12), `technology-stack.md` e o código da API e do admin.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Proteção do e-mail] O e-mail do convite precisa de cifra própria no banco, como o CPF?

A. Não: fica legível, como o e-mail da lista de espera, e a proteção é o tempo curto, o acesso só do ADMIN e a cifra do disco (Recomendado)
B. Sim, com a cifra do CPF, e a comparação com o e-mail do cadastro passa a decifrar
X. Other (please specify)

[Answer]: A

## Q2. [Limpeza] Que tipo de limpeza usar?

A. Uma tarefa própria, no modelo da limpeza da lista de espera: só métricas e log, sem mudar o banco (Recomendado)
B. A execução comum das limpezas de login e sessão, que exige uma migração e grava um evento de auditoria por hora
X. Other (please specify)

[Answer]: A

## Q3. [Carga] Esta parte precisa de um cenário de carga?

A. Não: só o fundador usa essas telas, e a entrada por convite já é medida no `u3` (Recomendado)
B. Sim, um cenário das rotas de convite do admin
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. A Q2 segue a BR4.3, que não quer evento de auditoria da limpeza.
