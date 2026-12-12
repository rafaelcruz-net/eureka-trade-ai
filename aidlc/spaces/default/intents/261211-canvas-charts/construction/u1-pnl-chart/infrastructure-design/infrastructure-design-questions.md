# Desenho de infraestrutura — U1 `u1-pnl-chart` — Perguntas

Base:
- `construction/u1-pnl-chart/nfr-design/` (`reliability-design.md`, `observability-design.md` e `logical-components.md`);
- `team.md` (Deployment e Way of Working);
- no código: `infra/terraform/main.tf` (variáveis do `worker`: `SCHEDULER_POOL_SIZE = "31"` e `DB_POOL_MAX_SIZE = "39"`), `infra/terraform/tests/`, `docker-compose.yml` (`worker` com 31 e 39), `infra/docker-compose.real.yml` (32 e 40) e a `RuntimeSettingsGuard`.

Não há pergunta aberta para o fundador nesta etapa. O que muda na infraestrutura é consequência direta do que já foi decidido:
- **os pools do `worker` precisam subir junto com a trava:** se a `RuntimeSettingsGuard` passar a exigir 32 e 40 e o Terraform ou o Compose continuarem em 31 e 39, o `worker` não sobe. Por isso, os três arquivos e os testes do Terraform mudam no mesmo commit;
- **sem publicação:** os alarmes ficam descritos, a implantação segue o fluxo de `## Deployment`, e o `apply` fica fora deste intent (practices Q4);
- **CI:** nenhum workflow muda; só o fundador altera a linha do spec no `verify.sh` e o trecho do `load-test.yml`.

## Consolidated Summary Confirmation

- Os pools do `worker` sobem uma unidade no mesmo commit da trava:
  - Terraform: de 31 e 39 para 32 e 40, com os testes do Terraform ajustados;
  - `docker-compose.yml`: de 31 e 39 para 32 e 40;
  - `infra/docker-compose.real.yml`: de 32 e 40 para 33 e 41.
- Nenhum recurso AWS novo e nenhum `apply` neste intent. O banco e o RDS de hoje recebem a tabela nova pela migração, e os alarmes ficam só descritos para a etapa de observabilidade.
- Nenhum workflow muda. As ações do fundador são a linha do spec da fatia no `verify.sh` e o trecho do cenário novo no `load-test.yml`, com o texto pronto.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
