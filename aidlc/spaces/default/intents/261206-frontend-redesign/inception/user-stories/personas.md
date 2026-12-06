# Personas — Novo visual do frontend

Base: `user-stories-questions.md` (Q1), `ideation/intent-capture/stakeholder-map.md`, `ideation/rough-mockups/user-flow.md` e `aidlc/spaces/default/codekb/eureka-trader-ai/business-overview.md`.

## P1 — Convidado do beta

| Campo | Descrição |
|---|---|
| Quem | uma das até 20 pessoas convidadas para a primeira leva do beta, só no modo PAPER (simulado) |
| App | `apps/web` |
| Objetivos | entrar com a carteira, entender o scanner, criar um bot PAPER e acompanhar o resultado |
| Dores | telas com cara de protótipo passam insegurança num produto que mexe com dinheiro; dados `unknown` sem explicação confundem |
| Contexto | usa o computador na maior parte do tempo; às vezes abre no celular, onde o app avisa que é melhor no computador e continua usável |

## P2 — Fundador como usuário

| Campo | Descrição |
|---|---|
| Quem | o fundador, usando o `apps/web` como qualquer pessoa, também no REAL, com a carteira dele |
| App | `apps/web`, inclusive as telas do REAL |
| Objetivos | operar bots PAPER e REAL lado a lado, com P&L separado por modo, e sacar a qualquer momento |
| Dores | as telas do REAL precisam deixar claro o que é dinheiro real, o que cada ação faz e o estado do kill switch |
| Contexto | é quem testa o REAL primeiro; o REAL chega aos convidados mais tarde, já com o visual final |

## P3 — Fundador como administrador

| Campo | Descrição |
|---|---|
| Quem | o fundador, no `apps/admin`, com a carteira de administrador |
| App | `apps/admin` |
| Objetivos | gerar convites, ajustar o filtro padrão, ver as metas do beta, cuidar dos pedidos de dados e do kill switch, e acompanhar o REAL |
| Dores | o admin tem o mesmo visual de protótipo e é usado em momentos críticos (kill switch, divergências) |
| Contexto | só ele usa; vem por último na ordem das partes |

## Relações e prioridade

1. **P1** é a prioridade: o motivo do trabalho é a confiança dos convidados (intent-statement, Problem Statement).
2. **P2** usa as mesmas telas do P1 e mais as do REAL.
3. **P3** usa um app separado, com o mesmo tema e os mesmos componentes.

O fundador é uma pessoa com dois papéis. As personas P2 e P3 só separam os contextos de uso.
