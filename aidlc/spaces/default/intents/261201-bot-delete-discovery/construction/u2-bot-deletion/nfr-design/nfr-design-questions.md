# NFR Design U2 (u2-bot-deletion) — Perguntas

A revisão dos requisitos deixou dois pontos para este estágio:

- **Tempo dos dois 404.** A auditoria síncrona do `TENANT_MISMATCH` (NFR3.7) faz o 404 de bot de outra conta demorar mais que o de id inexistente. Isso contraria a NFR3.4.
- **Pool compartilhado.** As escritas de auditoria de excluir e desfazer usariam o pool `pnl-mismatch-audit`, que tem 2 conexões, espera 250 ms e já serve a divergência do P&L REAL.

O orçamento de conexões do PostgreSQL está em 69 de 100 (80 com o REAL).

## Q1. [Segurança] Como o 404 de bot de outra conta fica com o mesmo tempo do 404 de id inexistente?

A. A escrita do `TENANT_MISMATCH` sai da thread do pedido: o 404 só faz a consulta de dono nos dois casos e, quando a resposta é "outra conta", entrega a escrita a um executor próprio do `bots`, o que leva microssegundos. A resposta não espera pela escrita. O teste compara o p95 dos dois casos, com tolerância de 20 ms.
B. Manter a escrita síncrona e fazer uma operação de mesmo custo também no id inexistente.
X. Other (please specify)

[Answer]: A

## Q2. [Confiabilidade] Como as escritas de auditoria da exclusão convivem com o pool de 2 conexões da auditoria do P&L?

A. Todas as escritas de auditoria limitadas da exclusão (`TENANT_MISMATCH`, `BOT_DELETE_REFUSED` e `BOT_UNDO_REFUSED`) passam pelo mesmo executor do `bots`, com 1 thread e fila de 64. Assim, a exclusão usa no máximo 1 das 2 conexões, e a divergência do P&L sempre tem a outra. Com a fila cheia, o evento se perde, mas conta em `bot_deletion_audit_failures{cause="QUEUE_FULL"}`. Isso muda a NFR3.8, que previa escrita síncrona. O pool não cresce, e o orçamento do PostgreSQL fica igual.
B. Subir o pool de 2 para 3 conexões e manter as recusas síncronas (o orçamento do PostgreSQL vai a 70 de 100, ou 81 com o REAL).
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
