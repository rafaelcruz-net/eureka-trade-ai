# Infrastructure Design U4 (u4-real-close-delete) — Perguntas

Contexto conferido no Terraform (`infra/terraform/main.tf`):

- **Tarefa.** Os contêineres da API e do worker rodam na mesma tarefa ECS, com uma tarefa por serviço no piloto (`service_desired_count`).
- **Flags do REAL.** São variáveis de ambiente de cada contêiner, desligadas por padrão. Uma flag de quantidade própria tem uma variável para a API e outra para o worker, com ordem de liga e desliga.
- **Valores fixados hoje:**

  | Contêiner | `DB_POOL_MAX_SIZE` | `SCHEDULER_POOL_SIZE` |
  |---|---|---|
  | Worker | 38 | 30 |
  | API | 20 | 23 |

  O NFR Design sobe o worker para 39 e 31.

## Q1. [Implantação] Como a flag do encerramento (`memetrade.real.close-requests.enabled`) entra no Terraform?

A. Uma variável só, `real_close_requests_enabled`, com padrão `false`. Ela vale para os dois contêineres, porque o pedido nasce na API e as vendas saem no worker, e os dois estão na mesma tarefa. Ligar é uma implantação separada, que muda só o `tfvars` da `mainnet` depois que a imagem da U4 está em serviço. Desligar é a primeira ação do rollback, junto com o REAL.
B. Duas variáveis, uma por contêiner, com ordem de liga e desliga como a quantidade própria: a do worker primeiro ao ligar, e a da API primeiro ao desligar.
X. Other (please specify)

[Answer]: A

## Q2. [CI/CD] Como a U4 entra na verificação e na carga?

A. Um spec novo, `e2e/zz-real-close-delete`, roda no validador local:
- um bot REAL compra, é parado e pede o encerramento;
- o spec espera "Vendida" e exclui o bot;
- confere o P&L REAL com a marca "Excluído", em SOL;
- confere a largura de 360 px.

O responsável acrescenta o spec ao `verify.sh` depois de `zz-real-discovery`. O cenário `real` ganha o bot 3 parado, encerrado e excluído. O run verde do `load-test` `real` do mesmo SHA continua exigido para implantar.
B. Sem spec de ponta a ponta novo; só os testes de integração e o cenário de carga.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Resumo:

- **Q1.**
  - Uma variável `real_close_requests_enabled`, com padrão `false`, vale para a API e para o worker.
  - Ligar é uma implantação separada, feita só no `tfvars` da `mainnet`.
  - Desligar é a primeira ação do rollback.
- **Q2.**
  - O spec `e2e/zz-real-close-delete` roda no validador local e o responsável o acrescenta ao `verify.sh` depois de `zz-real-discovery`.
  - O cenário `real` passa a encerrar e excluir o bot 3.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
