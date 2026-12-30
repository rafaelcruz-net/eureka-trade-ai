# Personas

Base: `requirements.md`, `business-overview.md` e a resposta Q1 de `user-stories-questions.md`. São personagens inventados, sem dados de pessoas reais.

## P-01 Convidado novo

- **Papel**: recebeu um convite por e-mail e ainda não tem conta.
- **Objetivos**: entrar rápido; entender por que pedem CPF e data de nascimento; testar o modo simulado.
- **Dificuldades**: desconfia de entregar CPF a um produto de memecoins; pode não ter a Phantom ou a Solflare instalada; pode morar fora do Brasil e não ter CPF.
- **Conforto com tecnologia**: médio a alto. **Uso**: uma vez, muitas vezes pelo celular.

## P-02 Pessoa com conta

- **Papel**: já usa o MemeTrade pela carteira, com bots simulados e, se liberada, com dinheiro real.
- **Objetivos**: continuar usando sem perder nada; ver e corrigir os próprios dados; sacar quando quiser.
- **Dificuldades**: encontra uma exigência nova ao entrar; pode ter posições abertas nesse momento.
- **Situações**: ativa, com cadastro pendente ou bloqueada.
- **Conforto com tecnologia**: alto. **Uso**: diário.

## P-03 Fundador (administrador)

- **Papel**: convida, acompanha e responde pelo produto, sozinho.
- **Objetivos**: saber quem usa; decidir quem entra e quem fica; cumprir a LGPD sem trabalho manual.
- **Dificuldades**: hoje vê só carteiras; não tem como bloquear ninguém.
- **Conforto com tecnologia**: alto. **Uso**: algumas vezes por semana.

## Relação e prioridade

1. **P-01** vem primeiro: a fatia inicial é a entrada dela.
2. **P-02** vem em seguida: a trava alcança todas as contas.
3. **P-03** emite o convite que P-01 usa e decide sobre a conta de P-02.

**Parte interessada, sem histórias próprias**: o advogado, que aprova a política v6.

**Quem o produto recusa**: menores de 18 anos e quem tenta abrir uma segunda conta com o mesmo CPF.
