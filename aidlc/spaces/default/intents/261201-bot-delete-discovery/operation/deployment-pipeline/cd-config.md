# Configuração da entrega — intent `261201-bot-delete-discovery`

Base: `construction/ci-pipeline/ci-config.md` e `quality-gates.md`, os `infrastructure-design/infrastructure-specification.md` e `cicd-pipeline.md` das cinco Units (`u1-discovery-paper` a `u5-admin-filter`), team.md (Deployment) e `deployment-pipeline-questions.md` (Q1, Q2).

## Fluxo

O fluxo é o do team.md, sem mudança neste intent:

1. Commit de `main` com `ci` e `security` verdes.
2. Run verde do `load-test` do mesmo SHA, nos cenários `u5`, `pnl-by-mode` e `real`, porque o intent toca o REAL e leituras pesadas.
3. Passo do fundador com MFA: publicar a imagem do TxSigner, rodar a migração do TxSigner, trocar a revisão em serviço e conferir a prontidão. Este intent não muda o TxSigner, então o passo só confirma a revisão atual.
4. `deploy.yml` (`workflow_dispatch`) no Environment `mainnet`, com a aprovação do fundador e credencial AWS por OIDC.
5. Migrações da API antes da troca das tarefas.
6. Rolling no ECS, com circuit breaker e volta automática.
7. Smoke da implantação e 10 minutos de observação.

O `deploy.yml` ainda não existe; ele é pendência do responsável, antes da primeira implantação (team.md, Pendências da CI).

## Migrações deste intent

Todas só acrescentam (expand), e nenhuma remove coluna:

| Changeset | O que acrescenta | Unit |
|---|---|---|
| `0028-discovery-default-filter.sql` | `default_filter_version` com a versão 1 | U1 |
| `0029-bot-selection.sql` | `bot.active_since`, `bot_creation_fact` | U1 |
| `0030-cycle-selection.sql` | registro de seleção do ciclo | U1 |
| `0031-market-resolved.sql` | leitura resolvida dos campos de mercado | U1 |
| `0032-bot-deletion.sql` | marca de exclusão do bot | U2 |
| `0033-real-discovery-acceptance.sql` | aceite do REAL em descoberta | U3 |
| `0034-real-close-request.sql` | pedidos e itens de encerramento REAL, origem `CLOSE_REQUEST` | U4 |

A U5 não tem migração.

## Flags

| Flag | Valor na primeira implantação | Quando muda |
|---|---|---|
| `memetrade.real.enabled` e `txsigner.real.enabled` | como estão na mainnet (desligadas até o rollout do REAL) | sem mudança neste intent |
| `memetrade.real.close-requests.enabled` (U4) | desligada | numa implantação separada e auditada, só da flag, enquanto o REAL vale só para a carteira do fundador (Q1) |

As flags são variáveis de ambiente das definições de tarefa, versionadas no Terraform. Mudar uma flag nunca vai junto com uma mudança de código.

## Artefatos

Imagens da API, do worker, do web e do admin, marcadas com o SHA do commit. O TxSigner não muda.
