# Componentes lógicos: U7 `u7-account-block`

Fontes: `security-design.md`, `performance-design.md`, `scalability-design.md`, `reliability-design.md`, `observability-design.md`, `tech-stack-decisions.md`, `functional-spec.md` e `contract-summary.md` C2, C4, C6, C9, C10, C12 e C13.

## Inventário

| Componente | Onde | O que muda | Desenho |
|---|---|---|---|
| `AccountBlocks` e o seu armazenamento | `identity.api`, `identity.domain`, `identity.infra` | novos | SD-2, RD-1, RD-2 |
| Situação | `identity.domain.standing`, `identity.infra` | bloqueio; leitura e trava também com o cadastro desligado | SD-3, RD-3 |
| Trava de rotas | `identity.web` | terceiro tipo de acesso e código novo | SD-4 |
| Completar e mudar o cadastro | `identity.domain` | conferem o bloqueio com a conta travada | SD-4 |
| Lista de usuários | `identity.infra` | bloqueadas na linha e no filtro | SD-3, PD-5 |
| Exclusão | `identity.infra` | apaga o bloqueio | SD-6 |
| Contagem de contas | `identity.infra` | bloqueadas | OD-3 |
| `ChangeAccountBlock` e rotas | `administration.application`, `administration.web` | novos | SD-1, SD-2 |
| `AccountBotRelease` | `bots.api`, `bots.application`, `bots.domain` | novo; transição nova | RD-2 |
| Auditoria | `audit` | duas ações | OD-1 |
| Contratos | `openapi-guest.yaml`, `openapi-admin.yaml`, `route-registry.yml` e tipos dos dois apps | rotas e códigos | SD-1, SD-4 |
| Página da conta bloqueada | `apps/web`, `features/standing` e a moldura de saídas | nova | SD-7 |
| Usuários | `apps/admin`, `features/users` | dois diálogos, botão e filtro | SD-7 |

## Fronteiras

- `administration` conhece `identity.api` e `bots.api`; nenhum dos dois a conhece.
- `identity` não conhece os bots, e `bots` não conhece o bloqueio: só a situação, como desde a U4.
- Só `identity` lê `account_block`.

## O que cai junto

| Falha | Alcance |
|---|---|
| Leitura da situação | rotas fechadas e compras; saídas e saque seguem |
| Pausar os bots | o desbloqueio inteiro |
| Gravar o motivo ou o evento | a mudança inteira |
| Apagar o bloqueio na exclusão | a exclusão inteira, que o admin repete |

## Onde cada requisito é atendido

| Requisito | Desenho |
|---|---|
| NFR2.1 | SD-3, SD-5 |
| NFR2.2 | SD-5, OD-1, OD-2 |
| NFR2.3 | SD-5 |
| NFR2.4 | SD-6 |
| NFR2.5 | SD-6, testes de retenção de hoje |
| NFR3.1 | SD-1, SD-7 cabeçalho de hoje |
| NFR4.1 | SD-1 |
| NFR4.2 | SD-4 |
| NFR4.3 | SD-3, ED-2 |
| NFR4.4 | SD-2, RD-1 |
| NFR4.5 | SD-1 filtros de hoje |
| NFR4.6 | SD-1 |
| NFR4.7 | SD-1 |
| NFR5.1 | SD-4 |
| NFR5.2 | SD-4, RD-3 |
| NFR5.3 | RD-5 |
| NFR5.4 | RD-3 |
| NFR6.1 | SD-1 |
| NFR6.2 | SD-4 |
| NFR7.1 | PD-1, ED-3 |
| NFR7.2 | PD-1, PD-2 |
| NFR7.3 | PD-3 |
| NFR7.4 | PD-4 |
| NFR7.5 | PD-5 |
| NFR7.6 | PD-6 |
| NFR7.7 | ED-3 |
| NFR7.8 | ED-1 |
| NFR7.9 | ED-2 |
| NFR8.1 | RD-1, RD-2 |
| NFR8.2 | RD-3 |
| NFR8.3 | RD-2, RD-3 |
| NFR8.4 | RD-3, SD-4 |
| NFR8.5 | RD-1 trava exclusiva |
| NFR8.6 | RD-1, RD-3 |
| NFR8.7 | RD-4 |
| NFR8.8 | SD-3 |
| NFR8.9 | RD-1 |
| NFR8.10 | RD-5, SD-6 |
| NFR8.11 | RD-2 |
| NFR9.1 | SD-7, kit de hoje |
| NFR9.2 | SD-7 |
| NFR9.3 | SD-7 |
| NFR9.4 | SD-7 |
| NFR10.1 | OD-1 |
| NFR10.2 | OD-1 |
| NFR10.3 | OD-2 |
| NFR10.4 | OD-3 |
| NFR10.5 | OD-3 |
| NFR11.1 | ordem do plano de código |
| NFR11.2 | JaCoCo e Jest de hoje |
| NFR11.3 | specs de hoje mantidos |
| NFR11.4 | TestCpf e example.test |
| NFR11.5 | lista de testes do plano de código |
