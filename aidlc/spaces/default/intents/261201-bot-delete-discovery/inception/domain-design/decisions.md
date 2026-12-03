# Decisões de Arquitetura — Excluir bot e descoberta automática

Base: `components.md`, `domain-design-questions.md` (Q1 a Q4), `requirements.md`, `codekb/eureka-trader-ai/component-inventory.md` e o código em `apps/api` (dependências reais entre módulos).

## ADR-001: Filtro padrão num módulo novo `discovery`

- **Context** — O filtro padrão é versionado, tem mínimos, conflito de versão e auditoria, e é lido pelo ciclo, pelo app web e pela administração. A seleção vive no `decision`, que é lógica pura.
- **Decision** — Criar o módulo `discovery`, dono de `DefaultFilterVersion`, com interface pública para ler a versão vigente e criar versão nova; ganha a sua regra ArchUnit. A rota de administração fica no `administration` (ADR-005) (Q1).
- **Consequences** — O `decision` continua puro; as regras do filtro ficam isoladas e testáveis. Custo: um módulo e uma regra ArchUnit a mais.
- **Alternatives Rejected** — Dentro do `decision`: misturaria persistência com lógica pura. Dentro do `administration`: o dado e as regras do filtro têm dono e ritmo próprios.

## ADR-002: Exclusão por marcação numa tabela própria, com atualização condicional

- **Context** — O bot excluído precisa sumir da lista, continuar no P&L, poder voltar ao estado anterior e nunca alterar o ledger. Excluir não pode disputar com ativar, editar ou iniciar ciclo.
- **Decision** — A marca de exclusão vive só em `BotDeletion` (chave `botId`), sem repetir atributos em `Bot` e sem estado novo na máquina. Excluir, ativar, editar e iniciar ciclo gravam com atualização condicional na versão do bot: a primeira gravação vence, a API devolve 409 a quem perde, e o ciclo que perde é pulado e registrado. Só o `DRAFT` sem versão de limites e sem ordem é apagado de verdade (Q2).
- **Consequences** — A máquina de estados não muda; toda leitura de lista e contagem junta `BotDeletion`. Risco de esquecer o filtro numa consulta, coberto pelos testes obrigatórios por risco.
- **Alternatives Rejected** — Estado `DELETED`: transições de volta para vários estados. Marca repetida em `Bot` e numa tabela: duas fontes de verdade.

## ADR-003: Registro de seleção do ciclo no `decision`

- **Context** — O FR2.7 pede registrar filtro, versão, tokens e horário de cada ciclo por 30 dias. O `decision` já grava a decisão explicada na transação do ciclo e já expurga decisões antigas.
- **Decision** — `CycleSelectionRecord` no `decision`, gravado na mesma transação da decisão, com o número do limite de risco usado e expurgo de 30 dias (Q3).
- **Consequences** — Um só lugar para "por que o bot escolheu isto"; o expurgo reaproveita o existente; o `bots` lê o registro pela interface pública para a tela do bot.
- **Alternatives Rejected** — Tabela própria no `bots`: duplicaria o momento da gravação e o expurgo.

## ADR-004: Encerrar posições com vendas do próprio bot, sem mudar o TxSigner

- **Context** — Um bot parado com posição não pode ser excluído. A liquidação existente vende a carteira inteira. A regra do projeto diz que, com a configuração padrão (REAL desligado), nenhum caminho assina, e que cada ordem REAL gera uma única transação.
- **Decision** —
  - PAPER: fechamento existente do `ledger`.
  - REAL: o `realexecution` cria uma ordem de venda por posição (mint) do bot, com origem `CLOSE_REQUEST`, o `requestId` do pedido e a chave de idempotência derivada de `requestId` e mint. A situação do `PositionCloseRequest` é calculada das ordens, nunca guardada em dois lugares.
  - Portões: a venda é permitida com o kill switch acionado e sem a liberação vigente, mas exige as flags do REAL ligadas (`memetrade.real.enabled` e `txsigner.real.enabled`). Com o REAL desligado, nenhum caminho assina, e a saída do usuário é o saque.
  - TxSigner: nenhuma mudança. A venda é uma troca de token por SOL que fica na carteira do bot, dentro da política atual (programas, destinos, saída mínima e teto).
  - O dono do bot é conferido pelo `bots.api.RealBotOwnership` (ciclo deliberado só por interfaces, ver `components.md`) (Q4).
- **Consequences** — O usuário sempre consegue sair das posições de um bot enquanto o REAL está ligado. Sem implantação nova do TxSigner. A exceção ao kill switch precisa ser registrada nas regras do projeto pela via de aprendizado, como a do saque. Testes obrigatórios: com a configuração padrão nada assina; a venda de encerramento só vende posição do próprio bot; repetir o pedido não gera segunda transação. O texto da M6 dos mockups ("com o REAL desligado, encerrar continua permitido") passa a ser: com o REAL desligado, use o saque.
- **Alternatives Rejected** — Liquidação da carteira: venderia posições de outros bots. Permitir com o REAL desligado: furaria a regra "REAL desligado por padrão".

## ADR-005: O ciclo passa dados ao `decision`; o `administration` orquestra o filtro

- **Context** — O `decision` é puro e hoje depende só de `marketdata.api` e `riskassessment.api`. A confirmação ao afrouxar precisa da contagem de bots afetados, que só o `bots` conhece; o `discovery` chamar o `bots` criaria ciclo.
- **Decision** — O ciclo do `bots` lê a versão vigente no `discovery` e a lista de bloqueio no `riskcontrol` e passa as duas ao `decision`. A rota do filtro padrão fica no `administration`, que chama o `bots` para recontar os bots afetados e o `discovery` para criar a versão; se a mudança afrouxa e a contagem confirmada difere da recalculada, responde 409 com a contagem nova.
- **Consequences** — `decision` e `discovery` sem dependência do `bots`; a confirmação vale no servidor. Custo: o `administration` ganha duas dependências.
- **Alternatives Rejected** — `decision` chamando o `riskcontrol`: tiraria a pureza. Contagem só no cliente: o servidor não recusaria uma confirmação velha.

## ADR-006: 404 auditado com a consulta de dono em `bots.api`

- **Context** — Hoje a consulta fora da conta (`BotDirectory.ownedByAnotherTenant`, interface do `pnl`) só pode ser chamada pelo `PnlController`. A Q10 dos requisitos estendeu a auditoria do 404 a excluir e desfazer; chamá-la do `bots.web` faria o `bots` depender do `pnl`.
- **Decision** — Mover a consulta de dono (só sim ou não) para `bots.api`; o `PnlController` e os controllers de excluir e desfazer do `bots.web` a usam. A regra ArchUnit passa a permitir só esses três chamadores.
- **Consequences** — Sem dependência nova do `bots` para o `pnl`; tentativas contra bots de outra conta ficam auditadas sem vazar dado. A exceção registrada no `team.md` precisa ser atualizada pela via de aprendizado.
- **Alternatives Rejected** — `bots` chamando `pnl.api`: inverteria a dependência existente. 404 sem auditoria: perderia o sinal.

## ADR-007: Metas do beta e contagem de afetados no `administration`

- **Context** — A consulta das metas junta o modo de seleção na criação (`bots`), o primeiro login (`identity`) e a primeira ordem PAPER (`ledger`). Colocá-la no `bots` acumularia responsabilidades e dependências.
- **Decision** — A consulta das metas e a orquestração da contagem ficam no `administration`; o `bots` só expõe interfaces de leitura (bots por seleção, dados de criação).
- **Consequences** — O `bots` não ganha dependência de `identity`; o que é do administrador fica num só módulo.
- **Alternatives Rejected** — Metas no `bots`: concentraria responsabilidades e leituras de outros módulos.

## Assumptions & Open Questions

None.
