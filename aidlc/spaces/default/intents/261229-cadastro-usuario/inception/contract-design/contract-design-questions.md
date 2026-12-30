# Perguntas do desenho dos contratos

As respostas aplicam a opção recomendada, por instrução permanente do fundador para as perguntas comuns das etapas. Os contratos inteiros vão à aprovação dele no fim da etapa.

## Q1. Onde ficam as rotas do próprio cadastro?

A. (Recomendado) Em `/api/v1/registration`, fora de `/api/v1/account`.
B. Em `/api/v1/account/registration`.
X. Other (please specify)

[Answer]: A

Tudo o que fica sob `/api/v1/account` já passa antes do novo aceite. O cadastro só pode vir depois dele (FR4.2).

## Q2. Como a pessoa vê as próprias posições no modo só saídas?

A. (Recomendado) Uma leitura nova por bot, só com token e quantidade.
B. Liberar as rotas de P&L.
X. Other (please specify)

[Answer]: A

FR4.8 libera ver posições, não resultados. Uma leitura pequena também não depende de preço.

## Q3. Como o admin lista e busca?

A. (Recomendado) Uma rota só, por `POST`, com o termo no corpo.
B. `GET` com o termo no endereço.
X. Other (please specify)

[Answer]: A

O endereço vai para logs, e o termo pode ser nome, e-mail ou carteira.

## Q4. O que a pessoa recebe quando o CPF já está em outra conta?

A. (Recomendado) Um código neutro, igual em todos os caminhos.
B. Um código que diz "CPF repetido".
X. Other (please specify)

[Answer]: A

## Q5. O que fazer quando a situação da conta não pode ser lida?

A. (Recomendado) Recusar compras e rotas comuns, sem repetir sozinho; saque, leitura da carteira do bot e saídas automáticas não dependem dessa leitura.
B. Deixar passar.
X. Other (please specify)

[Answer]: A

## Q6. Como os contratos mudam depois?

A. (Recomendado) Só com acréscimos dentro do `v1`; os apps geram os tipos do contrato, e a CI falha se divergirem.
B. Rotas `v2`.
X. Other (please specify)

[Answer]: A

## Análise de ambiguidades

As respostas não se contradizem. O R-03, o R-04, o R-05 e o R-06 das histórias mudam uma validação ou um prazo, não a forma dos contratos; o ponto exato de cada um está em "Open questions" do resumo.
