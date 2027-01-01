# Requisitos não funcionais da U6: perguntas

Fontes: `functional-spec.md`, `rules.md` e a revisão deles, `requirements.md` (NFR1 a NFR11), `contract-summary.md` (C3, C6, C8, C11, C12), `technology-stack.md` e o código da API e dos dois apps.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Busca] A busca por parte do nome precisa de índice próprio?

A. Não. Uma leitura das contas atende o beta de até 20 pessoas, e um teste mede com 1.000 (Recomendado)
B. Sim, com uma extensão nova no banco
X. Other (please specify)

[Answer]: A

## Q2. [Limite do admin] As rotas de usuários e de correção têm limite de tentativas?

A. Não. Só o administrador as usa, e cada CPF repetido fica na auditoria (Recomendado)
B. Sim, um limite por administrador
X. Other (please specify)

[Answer]: A

## Q3. [Alerta] Esta parte precisa de um alerta novo?

A. Não. O erro nas rotas e o CPF ilegível já têm alerta (Recomendado)
B. Sim
X. Other (please specify)

[Answer]: A

## Q4. [Carga] Precisa de um cenário de carga novo?

A. Não. Os três de hoje rodam no commit final, e testes com banco real medem as rotas novas (Recomendado)
B. Sim, um cenário da tela Usuários
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. A Q1 segue o lançamento de até 20 pessoas. A Q2 aceita que um administrador possa descobrir se um CPF tem conta, porque ele já vê a lista. A Q3 e a Q4 usam o que já existe.
