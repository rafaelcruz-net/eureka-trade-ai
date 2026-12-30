## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** não informada no pedido de revisão
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | docs/api/u1-legal-documents.md > "Pôr a v6 em vigor", condição 2; docs/runbooks/cadastro-publicacao.md > seção 2, passo 5, e seção 3 | As condições para pôr a v6 em vigor e ligar o cadastro citam só U4, U6 e U7. Falta a U5 (`u5-exits-only-screens`), que entrega as telas de completar o cadastro e as telas só de saída. A U4 fecha as rotas para quem não tem cadastro e deixa as telas para a U5. Seguindo o roteiro sem a U5, quem já tem conta fica travado sem formulário no app, e a frase da v6 "Você ainda pode parar os bots, encerrar posições e vender ... e sacar" não tem tela que a cumpra. O SD-2 do desenho tem a mesma omissão. | Incluir a U5 na condição 2 da receita e no passo 5 do roteiro, e dizer na seção 3 que ligar exige U4, U5, U6 e U7 entregues. | New |
| R-02 | Major | docs/runbooks/cadastro-publicacao.md > seção 5, passos 1 e 5, e o parágrafo "O saque continua disponível" | A restauração para o serviço `web` para "deixar o app fechado". Isso tira de todos a única tela de saque até o administrador concluir as exclusões. A regra do projeto pede o saque disponível a qualquer momento, e o plano de incidentes (6.3, D) volta com o saque primeiro e o usa como marco do RTO. O passo também não fecha o acesso: a API tem o próprio host no balanceador (`alb.tf`, regra `api`) e continua respondendo com a `api-worker` no ar, e o worker roda os bots das contas que voltaram. | Decidir com o fundador e escrever no roteiro. Uma opção é manter o `web` no ar e concluir as exclusões logo na subida. Se o acesso tiver mesmo de ficar fechado, fechar também a API (regra do balanceador), dizer por quanto tempo o saque fica indisponível e registrar essa exceção à regra, com o passo D.2 do plano de incidentes ajustado. | New |
| R-03 | Minor | docs/runbooks/cadastro-publicacao.md > seção 5, passos 3 e 4; infra/postgres/bootstrap/bootstrap.sh > passo `BOOTSTRAP_REOPEN_DELETIONS` | Um pedido de exclusão recebido antes da cópia e concluído depois volta como `RECEIVED` ou `AWAITING_VERIFICATION`. O script o pula (há pedido aberto) e a saída só diz a contagem. O passo 4 manda concluir "cada exclusão em andamento", então esse pedido pode ficar para trás, com os dados da pessoa de volta. O teste cobre só o caso `IN_PROGRESS`. | No passo 4, mandar iniciar e concluir toda exclusão aberta, em qualquer situação, das contas da lista, e conferir no fim que nenhuma conta da lista continua sem `ANONYMIZED`. | New |
| R-04 | Minor | docs/runbooks/cadastro-publicacao.md > "A lista de exclusões" (consulta SQL e comando do log) | As duas listas incluem contas criadas depois do instante da cópia e excluídas depois. Elas não existem no banco restaurado, e um identificador desconhecido faz o passo inteiro falhar sem gravar nada, mostrando só as posições. O teste da consulta não cobre esse caso. | Filtrar na consulta por `u.created_at < '<instante da cópia>'` e, para a lista do log, dizer que uma recusa pode ser uma conta criada depois da cópia e deve sair da lista pela posição. | New |
| R-05 | Minor | docs/runbooks/cadastro-publicacao.md > seção 2, passo 3, e seção 4, "Apagar os e-mails" | O passo manda publicar a imagem `db-bootstrap` e atualizar `db_bootstrap_image_tag` depois do `apply` do passo 2, sem pedir outro `apply`. A revisão da tarefa continua com a imagem antiga, e "refaça o passo 3" não resolve. Além disso, `filter-log-events` logo após a tarefa parar pode vir vazio por atraso do log, o que seria lido como imagem antiga. | Acrescentar o `terraform apply` depois de atualizar a variável e dizer para repetir a leitura do log antes de concluir que a imagem é antiga. | New |
| R-06 | Minor | apps/api/src/main/resources/terms/v6/privacy.txt > "Menores de idade"; docs/api/u1-legal-documents.md > condição 1 | A v6 mantém "Se soubermos de uma conta de menor de idade, ela é encerrada", mas com o cadastro a conta que informa idade de menor fica recusada e ainda vende e saca. A pergunta 9 ao advogado cobre isso, mas a condição 1 ("o advogado respondeu") não exige a resposta a ela. | Na condição 1, exigir a resposta à pergunta 9 e que a frase e o comportamento fiquem iguais antes de marcar a v6. | New |
| R-07 | Minor | apps/api/src/main/resources/terms/v6/privacy.txt > "Retenção", cópias de segurança; docs/runbooks/cadastro-publicacao.md > seção 5 | A v6 diz que o dado apagado fica nas cópias por até 30 dias. As cópias diárias cumprem isso. O banco original guardado depois de uma restauração ("até o fim da revisão") e o snapshot final criado ao apagar uma instância não vencem sozinhos. | Pôr no roteiro um prazo para apagar o banco original e os snapshots manuais ou finais, dentro dos 30 dias. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `mvnw test` com `RetentionCatalogTest,RetentionTableSourceTest,RetentionConformanceTest,TermsV*Test,BootstrapMaintenanceIT,AnonymizationObservabilityIT,RegistrationTerraformTest,WaitlistAlarmParityTest` | PASS: 0 falhas e 0 erros nos relatórios (entre eles TermsV6Content 9, TermsV6Activation 7, BootstrapMaintenance 9, AnonymizationObservability 3, RegistrationTerraform 3) | Parte do comando da Unit; os testes exercitam o script real com o login da aplicação |
| `promtool test rules waitlist-alerts.test.yml` | SUCCESS | A regra nova e os quatro casos passam |
| Suíte completa, cobertura, `terraform fmt/validate/test`, Checkov, demais classes do comando da Unit (entre elas `LogScanIT`, `RolesBootstrapIT`, `ComposeFilesTest`, `RegistrationStartupTest`) | não rodados nesta revisão | Os números do resumo da Unit não foram conferidos aqui |

### Summary

O código faz o que o plano diz, e não achei problema de injeção no `bootstrap.sh` nem leitor a mais das três chaves. Os dois pontos a pesar antes de aprovar estão nos roteiros: a U5 fora das condições para ligar e a restauração que tira a tela de saque sem fechar a API.
