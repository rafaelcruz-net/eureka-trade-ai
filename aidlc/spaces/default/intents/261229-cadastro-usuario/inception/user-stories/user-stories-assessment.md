# Avaliação: histórias de usuário são necessárias?

## Decisão

Executar.

## Motivo

O cadastro muda a entrada, a conta e o admin para três tipos de pessoa, com regras que protegem dados pessoais e dinheiro. Só a lista de requisitos não mostra a jornada nem o que cada pessoa vê quando é recusada.

## Fatores considerados

- **Tipo de projeto**: produto existente, com entrada por convite e login por carteira (`business-overview.md`).
- **Alcance para o usuário**: formulário novo, trava de cadastro pendente, tela Conta, tela de conta bloqueada e tela "Usuários" no admin.
- **Complexidade**: `requirements.md` tem 56 requisitos funcionais, e as mudanças passam por `identity`, `waitlist`, `privacy` e `audit` (`component-inventory.md`).
- **Práticas**: a primeira entrega é uma fatia fina de ponta a ponta (`team-practices.md`), e as histórias dizem quais fazem parte dela.

## Onde as histórias ajudam mais

- As recusas: idade, e-mail diferente do convite, CPF inválido e CPF repetido.
- Quem já tem conta, que não pode perder o saque.
- O bloqueio, que impede compras sem prender dinheiro.
