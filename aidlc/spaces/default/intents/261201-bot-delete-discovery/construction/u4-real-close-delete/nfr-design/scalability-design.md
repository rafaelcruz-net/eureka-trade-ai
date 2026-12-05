# Desenho de escalabilidade — U4 `u4-real-close-delete`

- **SC-1 — Teto do beta.** O cenário `real` tem 21 carteiras, cada uma com um pedido de encerramento e a exclusão do bot 3. Ele mede o pior caso do beta, com todos os pedidos ao mesmo tempo. Mais de 20 pessoas no REAL exige uma nova medida de capacidade, como a regra do beta manda. (NFR4.9)
- **SC-2 — Agendador e banco do worker.** O job novo é o 31º método agendado do worker. O agendador sobe 1 em todos os lugares onde o valor está fixado, no mesmo commit da Unit:

  | Onde | Hoje | Depois |
  |---|---|---|
  | `RuntimeSettingsGuard.MIN_WORKER_SCHEDULER_POOL` | 30 | 31 |
  | `RuntimeSettingsGuard.MAX_WORKER_SCHEDULER_POOL` | 32 | 33 |
  | `RuntimeSettingsGuard.MIN_WORKER_POOL` ("4 ciclos + 4 reserva + jobs") | 38 | 39 |
  | `SCHEDULER_POOL_SIZE` em `infra/terraform/main.tf` e em `docker-compose.yml` | 30 | 31 |
  | `SCHEDULER_POOL_SIZE` em `infra/docker-compose.real.yml` (já tinha +1 pela troca gravada) | 31 | 32 |
  | `application-worker.yml` | — | a mesma conta |

  O `RuntimeSettingsGuardWorkerCountTest` muda junto. O `DB_POOL_MAX_SIZE` do worker vale hoje 38 em `infra/terraform/main.tf`, em `docker-compose.yml` e no teste `infra/terraform/tests/services_secrets.tftest.hcl`. Ele sobe para 39 nos três, no mesmo commit, para acompanhar o `MIN_WORKER_POOL`. O orçamento de conexões do PostgreSQL ganha uma conexão por instância do worker, e o Infrastructure Design confere que a conta continua dentro do limite.

  **Implantação.** Os valores do Terraform entram na mesma implantação da imagem da U4. A imagem nova recusa agendador 30, e a anterior aceita até 32, então a troca convive com o rolling. O job usa uma conexão por passo curto, e nenhuma enquanto espera a ordem.
- **SC-3 — Volume e crescimento.**
  - Um pedido tem um item por mint do bot.
  - As tabelas do pedido, dos itens e dos recibos crescem uma linha por pedido ou por mint, sem expurgo.
  - No teto do beta, ficam abaixo de 1 MB por ano.

  (NFR4.10, NFR4.11)
- **SC-4 — Concorrência com outras vendas.** Uma venda de outro bot do mesmo token, ou uma ordem do próprio bot, faz o item esperar sem segurar conexão. Na passagem seguinte o job tenta de novo, até o limite de 10 minutos. (NFR4.12)

## Sources

- `nfr-requirements/scalability-requirements.md` (NFR4.9 a NFR4.12) e `performance-requirements.md` (NFR4.6).
- Código atual: `application-worker.yml` (agendador com 30) e `RuntimeSettingsGuard` (faixa de 30 a 32).

## Assumptions & Open Questions

None.
