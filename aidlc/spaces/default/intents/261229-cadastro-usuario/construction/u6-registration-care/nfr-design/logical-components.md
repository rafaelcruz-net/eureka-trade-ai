# Componentes lógicos: U6 `u6-registration-care`

Fontes: `security-design.md`, `performance-design.md`, `scalability-design.md`, `reliability-design.md`, `observability-design.md`, `tech-stack-decisions.md`, `functional-spec.md` e `contract-summary.md` C3, C4, C6, C8, C12 e C13.

## Inventário

| Componente | Onde | O que muda | Desenho |
|---|---|---|---|
| Regras da mudança | `identity.domain.registration` | conferência sobre o que está guardado; gravação com versão | SD-1, RD-1 |
| `RegistrationChange` | `identity.domain` | novo; guia a mudança da pessoa | RD-1 |
| Rotas do convidado | `identity.web` | `GET` e `PUT registration` | SD-1 |
| `RegistrationCorrections` e `UserDirectory` | `identity.api`, `identity.infra` | novos | SD-2, SD-3, SD-5 |
| `CpfMasker` | `identity.domain`, `identity.infra` | novo | SD-4 |
| Usuários e correção | `administration.web`, `administration.application` | novos | SD-3, SD-5, RD-2 |
| Motivos | `administration.api`, `administration.infra` | novos | SD-5, SD-7, RD-4 |
| Cópia dos dados | `privacy`, `identity.api` | cadastro na cópia | SD-6 |
| Exclusão | `privacy` | cópias e motivos | SD-7, RD-3 |
| Auditoria | `audit` | quatro ações | SD-8 |
| Contratos | `openapi-guest.yaml`, `openapi-admin.yaml`, `route-registry.yml` e tipos dos dois apps | rotas, códigos e campos novos | SD-1 a SD-6 |
| Conta | `apps/web`, `features/account` e `features/registration` | seção e formulário | SD-9, PD-5 |
| Cópia, na tela | `apps/web` e `apps/admin`, `features/data-requests` | parte "Cadastro" | SD-6 |
| Usuários | `apps/admin`, `features/users` | tela e diálogo novos, item no menu | SD-9 |

## Fronteiras

- `administration` conhece só `identity.api`; nunca lê a tabela do cadastro.
- `privacy` passa a conhecer `administration.api`, só para apagar os motivos. `administration` não conhece `privacy`. O teste de arquitetura fixa os dois lados.
- Só `identity` decifra ou mascara um CPF.

## O que cai junto

| Falha | Alcance |
|---|---|
| Leitura do cadastro | a seção da Conta, a lista e a cópia; o resto da Conta segue |
| Gravação do motivo | a correção inteira |
| Apagar motivos ou cópias | a exclusão inteira, que o admin repete |

## Onde cada requisito é atendido

| Requisito | Desenho |
|---|---|
| NFR1.1 | SD-1, SD-5 cofre da U1 |
| NFR1.2 | SD-3 e SD-4 tipos sem o CPF |
| NFR1.3 | SD-1 texto neutro |
| NFR2.1 | RD-1, SD-3, SD-5 |
| NFR2.2 | SD-3, SD-8, OD-2 |
| NFR2.3 | SD-9 |
| NFR2.4 | SD-5 ActionReasonText |
| NFR2.5 | SD-7, RD-3 |
| NFR3.1 | cabeçalho de hoje em todas as rotas novas |
| NFR4.1 | SD-2 |
| NFR4.2 | SD-1 trava da U4 |
| NFR4.3 | SD-1, SD-5 |
| NFR4.4 | SD-9 |
| NFR4.5 | SD-5 mesmo corpo de 404 |
| NFR4.6 | SD-8, OD-2 |
| NFR5.1 | RD-1, RD-3 |
| NFR6.1 | SD-1 janela da U4 |
| NFR6.2 | SD-1 contador comum |
| NFR6.3 | SD-1, SD-5 filtros de entrada |
| NFR7.1 | PD-1, PD-2 |
| NFR7.2 | PD-1 |
| NFR7.3 | PD-3 |
| NFR7.4 | PD-4 |
| NFR7.5 | PD-5 |
| NFR7.6 | PD-6 |
| NFR7.7 | ED-1 |
| NFR7.8 | ED-2 |
| NFR7.9 | ED-3 |
| NFR8.1 | RD-1, RD-2 |
| NFR8.2 | RD-1 versão |
| NFR8.3 | RD-1 índice único |
| NFR8.4 | RD-3 |
| NFR8.5 | RD-1 espera de 2 s |
| NFR8.6 | RD-3 |
| NFR8.7 | RD-4 |
| NFR8.8 | SD-3, SD-4, SD-7 |
| NFR8.9 | RD-1 |
| NFR8.10 | SD-4 |
| NFR8.11 | RD-5, SD-7 |
| NFR9.1 | SD-9 |
| NFR9.2 | SD-9 |
| NFR9.3 | SD-9 |
| NFR9.4 | SD-9 |
| NFR10.1 | OD-1 |
| NFR10.2 | OD-2 |
| NFR10.3 | OD-3, SD-4 |
| NFR10.4 | OD-3 |
| NFR11.1 | ordem do plano de código |
| NFR11.2 | JaCoCo e Jest de hoje |
| NFR11.3 | specs de hoje mantidos |
| NFR11.4 | TestCpf e example.test |
| NFR11.5 | lista de testes do plano de código |
