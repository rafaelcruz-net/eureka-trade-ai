# Units de Trabalho — Excluir bot e descoberta automática

Base: `inception/domain-design/components.md` e `decisions.md` (ADR-001 a ADR-007), `inception/requirements-analysis/requirements.md`, `inception/user-stories/stories.md` e `units-generation-questions.md` (Q1 a Q3).

Todas as Units rodam nos executáveis que já existem (API, worker, app web e app admin), sem serviço novo (Q2). Cada Unit entra no tronco quando fica pronta; a implantação na mainnet segue o portão de sempre.

| Unit ID | Directory | Nome | Kind | Complexidade |
|---|---|---|---|---|
| U1 | u1-discovery-paper | Descoberta automática no PAPER (esqueleto) | service | L |
| U2 | u2-bot-deletion | Exclusão de bot com desfazer | service | L |
| U3 | u3-real-discovery | Descoberta automática no REAL | service | M |
| U4 | u4-real-close-delete | Encerrar posições e excluir bot REAL | service | L |
| U5 | u5-admin-filter | Administração do filtro padrão e metas | service | M |

## U1 — u1-discovery-paper (esqueleto)

- **Descrição:** a menor fatia integrada que funciona de ponta a ponta: assistente com "Descoberta automática" → API → bot PAPER → ciclo do worker com o filtro padrão → decisão e ordem PAPER → tela do bot com filtros e tokens do último ciclo.
- **Responsabilidades:**
  - módulo novo `discovery` com a versão 1 do filtro padrão e a leitura da versão vigente (ADR-001);
  - `decision`: seleção com seleção vazia, `unknown` fora nos cinco campos, até 10 por liquidez, posições abertas para saída, registro de seleção do ciclo com expurgo de 30 dias (ADR-003);
  - `bots`: criação com seleção vazia só para bot PAPER (fim do BR1.3 nesse caso), modo de seleção gravado, editar seleção (padrão, próprio ou tokens) de bot PAPER, ciclo passando a versão do filtro ao `decision` (ADR-005); a U1 é dona do trecho do ciclo e das migrações do `bots` que as Units seguintes alteram;
  - regra ArchUnit do módulo novo `discovery` (ADR-001) e as migrações do `discovery` e do registro de seleção do ciclo;
  - métricas da descoberta (AC1.3.6: tokens selecionados e ciclos com zero tokens);
  - app web: M1, M2, M4 (filtros e tokens do último ciclo) e M10 para PAPER;
  - spec de ponta a ponta `zz-` no `verify.sh`, depois de `zz-paper-real-unico`.
- **Implantação:** dentro de API, worker e app web.
- **Notas:** testes antes do código na seleção (team-practices); adaptador de mercado simulado. **Fronteira com a U3:** criar ou editar um bot REAL com seleção vazia continua recusado (BR1.3 atual para o REAL) até a U3 entregar o aceite; um teste da U1 prova essa recusa.

## U2 — u2-bot-deletion

- **Descrição:** excluir bot próprio com desfazer, apagar o rascunho que nunca operou, 404 auditado, leituras e P&L do bot excluído, e encerrar posições de um bot PAPER parado.
- **Responsabilidades:**
  - `bots`: `BotDeletion` como única fonte da marca, atualização condicional com a versão do bot (exclusão mútua com ativar, editar e ciclo), desfazer na janela, contagens e listas sem excluídos, 404 do excluído (ADR-002);
  - consulta de dono em `bots.api` usada pelo `pnl` e pelos 404 de excluir e desfazer, com a regra ArchUnit ampliada (ADR-006);
  - `pnl`: linha "Excluído" com data, sem link; bot excluído sem ordem não aparece;
  - `ledger`: encerrar posições de bot PAPER parado (`PositionCloseRequest` PAPER);
  - métricas da exclusão (exclusões, desfazeres e recusas, AC5.3.3) e as migrações da marca de exclusão e do pedido de encerramento;
  - app web: M5, M6 (PAPER), M7, M8 e M11.
- **Implantação:** dentro de API, worker e app web.
- **Notas:** testes antes do código nas regras de exclusão; ledger nunca muda. Entra no tronco depois da U1 e reaproveita o trecho do ciclo que a U1 alterou (acrescenta a atualização condicional e o "ciclo que perde é pulado"). **Fronteira com a U4:** excluir um bot REAL é recusado com erro de domínio até a U4 entregar a leitura das posições REAL e a regra de exclusão REAL; um teste da U2 prova essa recusa.

## U3 — u3-real-discovery

- **Descrição:** a descoberta automática no REAL com o aceite e a lista de bloqueio.
- **Responsabilidades:**
  - `bots`: `RealDiscoveryAcceptance` na criação e em toda edição que deixe um bot REAL em descoberta; ciclo REAL passando a lista de bloqueio ao `decision`;
  - `decision`: tirar tokens bloqueados na seleção de bot REAL;
  - app web: M3 e M10 com o aceite.
- **Implantação:** dentro de API, worker e app web.
- **Notas:** REAL continua desligado por padrão; primeiro uso na mainnet só com a carteira do fundador. É a U3 que remove a recusa de bot REAL com seleção vazia deixada pela U1, junto com o aceite.

## U4 — u4-real-close-delete

- **Descrição:** encerrar as posições de um bot REAL parado e excluir o bot REAL.
- **Responsabilidades:**
  - `realexecution`: origem `CLOSE_REQUEST`, uma ordem por mint com chave derivada de `requestId` e mint, no máximo um pedido aberto por bot, situação do pedido calculada das ordens, barreira de saída e política atual do TxSigner, permitida com kill switch e sem liberação, exigindo as flags do REAL (ADR-004);
  - `bots`: regra "REAL só exclui parado e sem posição", lendo as posições REAL atribuídas ao bot (a fonte exata, no `ledger` REAL por carteira e atribuição por custo, é fixada no Functional Design); remove a recusa de exclusão REAL deixada pela U2;
  - app web: M6 REAL e M5 para bot REAL.
- **Implantação:** dentro de API e worker; o TxSigner não muda.
- **Notas:** testes antes do código (estados e idempotência das ordens REAL); exceção ao kill switch registrada nas regras pela via de aprendizado.

## U5 — u5-admin-filter

- **Descrição:** a administração do filtro padrão, as metas do beta e o alerta de cobertura.
- **Responsabilidades:**
  - `administration`: rota do filtro padrão com mínimos, recontagem no servidor e 409 com a contagem nova ao afrouxar (ADR-005); consulta das metas do beta (ADR-007);
  - `discovery`: criação de versão nova com conflito e limite de risco como número;
  - leituras novas no `ledger` (primeira ordem PAPER de um bot) e no `identity` (primeiro login da conta) para as metas;
  - observabilidade: só o alerta de 24 horas sem token (as métricas são publicadas pela U1 e pela U2);
  - a contagem de bots afetados usa a leitura do `bots` que não conta bots excluídos (U2);
  - verificação da amostra gravada da fonte real (FR3.5);
  - app admin: M9 e a consulta das metas.
- **Implantação:** dentro de API e app admin; regra de alerta em `infra/observability/`.

## Assumptions & Open Questions

- A complexidade é relativa entre estas cinco Units, não uma estimativa de prazo. [assumption]
- Desvio registrado em relação à Q1: "editar seleção" ficou na U1, e não na U3, porque a US1.4 (trocar entre filtro padrão e filtros próprios) exige essa tela no PAPER. A U3 só acrescenta o aceite do REAL nesse caminho. [assumption]
- Cada migração do banco fica na Unit que cria a tabela ou a coluna, seguindo o padrão expand-contract (NFR10). [assumption]
