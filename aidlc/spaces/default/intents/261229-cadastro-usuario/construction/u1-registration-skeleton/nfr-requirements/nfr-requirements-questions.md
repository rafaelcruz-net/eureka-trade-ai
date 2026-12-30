# Requisitos não funcionais da U1: perguntas

Fontes: `functional-spec.md`, `rules.md` e a revisão deles, `requirements.md` (NFR1 a NFR11), `contract-summary.md` (C1, C8, C11, C12), `technology-stack.md` e o código da API.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Cifra] Como cifrar o CPF?

A. AES-256 em modo GCM, que já vem no Java, com valor aleatório novo a cada cifra e a conta presa na autenticação (Recomendado)
B. Um pacote novo de criptografia
C. Cifra feita pelo banco, que levaria a chave até ele
X. Other (please specify)

[Answer]: A

## Q2. [Falha ao conferir limites] O que fazer se a contagem de tentativas estiver cheia?

A. Descartar a janela mais antiga e continuar, como os limites de hoje (Recomendado)
B. Recusar toda chamada nova
X. Other (please specify)

[Answer]: A

## Q3. [Disponibilidade] A conferência precisa de meta própria?

A. Não: acompanha a API, 99,5% das chamadas sem 5xx em 30 dias, como a rota do pedido de convite (Recomendado)
B. Sim, uma meta maior
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. O tempo de resposta já veio decidido: 500 ms no p95 com 20 pessoas (NFR7).
