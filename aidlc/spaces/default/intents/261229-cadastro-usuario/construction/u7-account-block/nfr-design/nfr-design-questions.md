# Desenho não funcional da U7: perguntas

Fontes: os requisitos não funcionais desta Unit, `functional-spec.md`, `contract-summary.md` (C6, C9, C10, C12) e o código da API e dos apps.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Quem guia] Quem abre a transação do bloqueio e do desbloqueio?

A. O módulo `administration`, como na correção da U6; `identity` e `bots` gravam o que é deles na transação recebida (Recomendado)
B. O módulo `identity`, que teria de conhecer os bots e os motivos
X. Other (please specify)

[Answer]: A

## Q2. [Cadastro desligado] Como a situação é lida com o cadastro desligado?

A. Com uma consulta própria, que lê só a conta e o bloqueio, sem tocar nas tabelas do cadastro (Recomendado)
B. Com a mesma consulta, ignorando o cadastro depois
X. Other (please specify)

[Answer]: A

## Q3. [Enviar o cadastro] Como a rota de enviar o cadastro fica fechada só para quem está bloqueado?

A. Um terceiro tipo de acesso na lista de rotas, "aberta, menos para bloqueada", que lê a situação (Recomendado)
B. Uma conferência só dentro do serviço do cadastro
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. A Q1 mantém cada dado com o seu dono. A Q2 mantém a promessa de que nada do cadastro é lido com ele desligado. Na Q3, o serviço também confere, com a conta travada.
