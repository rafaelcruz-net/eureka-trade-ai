# Personas — Reestilização v2

Base: `ideation/intent-capture/intent-statement.md` (Q1, Q2), `ideation/intent-capture/stakeholder-map.md`, `inception/requirements-analysis/requirements.md` e `business-overview.md` da base de conhecimento do código.

## P1 — Clara, a convidada do beta

| Campo | Descrição |
|---|---|
| Papel | convidada do beta fechado; usa o `apps/web` (scanner, bots PAPER, P&L e, depois, o REAL) |
| Objetivos | entender rápido o que o scanner mostra; criar e acompanhar bots PAPER; confiar no produto antes de pôr dinheiro real |
| Dores | o tema escuro de hoje parece pesado e técnico, com cara de ferramenta e não de produto financeiro (`intent-statement.md`, Q1); selos com símbolos que nem sempre dizem o estado por escrito |
| Familiaridade com tecnologia | média: usa carteira Phantom e conhece memecoins, mas não é desenvolvedora |
| Frequência | algumas vezes por semana, quase sempre no computador |
| Contexto | entra por convite; pode preferir o tema escuro à noite |

## P2 — Rafael, o fundador

| Campo | Descrição |
|---|---|
| Papel | fundador e responsável único do projeto; usa o `apps/admin` e revisa as capturas de cada parte |
| Objetivos | ter os dois apps com o visual aprovado no canvas antes da publicação na AWS e dos convites; operar o admin (convites, kill switch, REAL, pedidos LGPD) com o mesmo visual |
| Dores | revisar visual tela por tela é lento; uma tela fora do canvas pode sair quebrada e ninguém mais olha |
| Familiaridade com tecnologia | alta |
| Frequência | todo dia no admin; no fim de cada parte, revisa as capturas dos dois temas |
| Contexto | trabalha sozinho; altera os workflows e o `verify.sh` |

## Relação e prioridade

1. **Clara (P1)** é a persona principal: a mudança existe para passar confiança aos convidados (`intent-statement.md`, Q1).
2. **Rafael (P2)** é a segunda: usa o admin e é quem aprova cada parte pelas capturas.

O fundador vê também o `apps/web` como convidado de teste, mas as histórias do web são escritas para a Clara.

## Assumptions & Open Questions

None.
