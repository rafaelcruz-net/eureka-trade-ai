# Componentes lógicos: U4 `u4-account-standing`

Fontes: `security-design.md`, `performance-design.md`, `scalability-design.md`, `reliability-design.md`, `observability-design.md`, `tech-stack-decisions.md`, `functional-spec.md` e `contract-summary.md` C2, C4, C8, C9, C11 e C12.

## Inventário

| Componente | Onde | O que muda | Desenho |
|---|---|---|---|
| `AccountStandings` | `identity.api`, `identity.infra` | novo, na API e no worker | SD-1 |
| Trava de rotas e lista | `identity.web` | novos | SD-2 |
| Rotas do cadastro e da situação | `identity.web` | novas | SD-3 |
| `RegistrationCompletion` | `identity` | novo; guia as duas transações | SD-3, RD-1 |
| Recusa | `identity.infra` | armazenamento novo e exclusão | SD-8, RD-4 |
| Janela de tentativas | `identity.domain.ratelimit` | generalizada | SD-3 |
| Barreira do PAPER | `riskcontrol.domain` | pergunta antes de comprar | SD-4 |
| Barreira do REAL | `riskcontrol.real` | pergunta na avaliação e na reserva | SD-5 |
| Fila, assinatura e envio | `realexecution.infra` | pergunta em cada passo | SD-5 |
| Ciclo e ordem de travas | `bots.worker`, `bots.infra` | trava a conta no começo | RD-2 |
| Painel ao vivo | `bots.web` | fecha o canal | SD-7 |
| Posições por bot | `bots.web`, `bots.application` | rota nova | SD-6 |
| Posições REAL | `realexecution.web` | rota nova | SD-6 |
| Exclusão | `privacy`, `identity.infra` | ordem das travas | RD-2 |
| Contagem | `identity.infra` | tarefa nova | OD-1 |
| Contrato do convidado | `openapi-guest.yaml`, `route-registry.yml` e tipos do `apps/web` | rotas, códigos e motivo novos | SD-2, SD-3, SD-6 |
| Texto do motivo | `apps/web`, catálogos | "conta com restrição" onde as listas de motivos são fechadas | SD-4 |
| Carga | `scripts/load` | cadastro nas contas do `charts` | PD-8 |

## Fronteiras

- `riskcontrol`, `realexecution` e `bots` conhecem só `identity.api.AccountStandings`. Nenhum deles lê o cadastro nem a recusa.
- Só `identity` grava a recusa e trava a linha da conta; `LockOrder` pede a trava por essa porta.
- A regra da situação existe num lugar só. O filtro, as compras e o painel obedecem a ela.

## O que cai junto

| Falha | Alcance |
|---|---|
| Leitura da situação | rotas do convidado e compras param; carteira do bot, saque, vendas e saídas automáticas seguem |
| Contagem | só o número fica velho |
| Contador de tentativas | zera ao reiniciar |

## Onde cada requisito é atendido

| Requisito | Desenho |
|---|---|
| NFR1.1 | SD-3 CpfVault da U1 |
| NFR1.2 | SD-3 respostas neutras |
| NFR2.1 | SD-3 marca com chave, RD-1 resposta vazia |
| NFR2.2 | SD-8, OD-2 |
| NFR2.3 | SD-8 colunas da recusa |
| NFR2.4 | SD-8 RegistrationErasure |
| NFR3.1 | SD-2 e cabeçalho de hoje |
| NFR4.1 | SD-2 teste do registro de rotas |
| NFR4.2 | SD-2 caminho normalizado |
| NFR4.3 | SD-4, SD-5 |
| NFR4.4 | SD-5 seis passos |
| NFR4.5 | SD-3, SD-6 tenant da sessão |
| NFR4.6 | SD-1 AccountStandingUnavailable |
| NFR5.1 | SD-2 grupo sem leitura |
| NFR5.2 | SD-2 grupo de saídas |
| NFR5.3 | SD-4, SD-5 só compra pergunta |
| NFR6.1 | SD-3 janela por conta |
| NFR6.2 | SD-3 contador comum |
| NFR6.3 | SD-3 filtro de entrada |
| NFR6.4 | SD-3 só a rota do cadastro |
| NFR7.1 | PD-2 |
| NFR7.2 | PD-1 |
| NFR7.3 | PD-2, PD-8 |
| NFR7.4 | PD-6 |
| NFR7.5 | PD-7 |
| NFR7.6 | PD-3, PD-4 |
| NFR7.7 | ED-1 |
| NFR7.8 | ED-2 |
| NFR7.9 | ED-3 |
| NFR7.10 | ED-4 |
| NFR7.11 | PD-5 |
| NFR8.1 | RD-1 |
| NFR8.2 | RD-1 |
| NFR8.3 | RD-1 índice único |
| NFR8.4 | RD-2, SD-5 |
| NFR8.5 | RD-2 ordem da exclusão |
| NFR8.6 | RD-2 lock_timeout |
| NFR8.7 | RD-4 |
| NFR8.8 | RD-5 |
| NFR8.9 | SD-7 |
| NFR8.10 | RD-2 FOR NO KEY UPDATE |
| NFR8.11 | RD-1, SD-2 antes da chave de repetição |
| NFR10.1 | OD-1 |
| NFR10.2 | OD-1 |
| NFR10.3 | OD-1 AccountCountsRefresher |
| NFR10.4 | OD-1 |
| NFR10.5 | OD-2 |
| NFR10.6 | OD-3 |
| NFR10.7 | OD-4 |
| NFR11.1 | ordem do plano de código |
| NFR11.2 | JaCoCo e Jest de hoje |
| NFR11.3 | specs de hoje sem mudança |
| NFR11.4 | TestCpf e example.test |
| NFR11.5 | lista de testes do plano de código |
