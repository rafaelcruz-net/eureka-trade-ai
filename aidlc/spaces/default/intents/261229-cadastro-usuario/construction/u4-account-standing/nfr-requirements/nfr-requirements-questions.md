# Requisitos não funcionais da U4: perguntas

Fontes: `functional-spec.md`, `rules.md` e a revisão deles, `requirements.md` (NFR1 a NFR11), `contract-summary.md` (C2, C4, C8, C9, C11, C12), `technology-stack.md` e o código da API.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Leitura da situação] Guardar a situação na memória para pesar menos no banco?

A. Não. Uma leitura curta pela chave da conta em cada requisição. Assim a recusa vale na hora, em todos os processos (Recomendado)
B. Sim, por alguns segundos. Uma conta recusada ainda compraria nesse tempo
X. Other (please specify)

[Answer]: A

## Q2. [Limite] Onde guardar o contador de tentativas da conta?

A. Na memória da API, como o do convite na U1. Reiniciar a API zera o contador (Recomendado)
B. No banco, com tabela e limpeza próprias
X. Other (please specify)

[Answer]: A

## Q3. [Alerta] Esta parte precisa de um alerta novo?

A. Não. O erro 503 nas rotas já tem alerta, mas uma falha só no worker, que para os bots, não avisaria ninguém
B. Sim, um alerta local e um alarme na AWS sobre a contagem de falhas, da API e do worker (Recomendado)
X. Other (please specify)

[Answer]: B

## Q4. [Carga] Precisa de um cenário de carga novo?

A. Não. `charts` e `real` já medem as rotas que ganham a leitura (Recomendado)
B. Sim, um cenário de completar o cadastro
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. A Q3 mudou na revisão: a falha de ciclo não tinha o alerta que a primeira resposta supunha. A Q1 sustenta a BR3.1 e a BR5.8. A Q2 repete a decisão já aceita na U1. A Q4 segue `team-practices.md`, que pede só os cenários de hoje.
