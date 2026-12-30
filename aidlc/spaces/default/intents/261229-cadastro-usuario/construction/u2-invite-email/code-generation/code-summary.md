# Resumo do código: U2 `u2-invite-email`

## O que foi construído

O convite passa a levar o e-mail da pessoa convidada:

- na emissão direta, o admin digita o e-mail;
- na lista de espera, o e-mail vem do pedido, e o pedido some na mesma transação;
- o e-mail só aparece enquanto o convite está aberto;
- ele é apagado no uso, na revogação e, num convite vencido, por uma limpeza que roda a cada hora.

Com o cadastro desligado, nenhum convite guarda e-mail e a lista fica como antes.

Commit de partida: `a0e7e18e14222934cebe0f0d287ae264c26d268a`. Nada foi commitado nem publicado.

## O que você precisa fazer

1. **Pedir o commit e o push.** Os specs de navegador só são provados pela CI.
2. **Se o seu `.env` tiver `SCHEDULER_POOL_SIZE=25`, trocar para 26.** Com 25, a API não sobe. Sem essa linha, nada a fazer. Não abri o seu `.env`.

Não há texto para aplicar no `ci.yml` nem no `verify.sh`.

## Arquivos

A lista completa está em `source-manifest.json`.

| Parte | O que mudou |
|---|---|
| `identity` | regra do e-mail na emissão, na revogação e na repetição; limpeza, métricas e prazo novos |
| `waitlist` | o convite nasce com o e-mail do pedido |
| Contrato | `openapi-admin.yaml`: `email` e `registrationRequired`; o contrato do convidado não mudou |
| `apps/admin` | coluna "E-mail", campo no diálogo "Emitir convite", resposta perdida e texto do diálogo da lista de espera |
| Configuração | agendador da API de 25 para 26 na API, na composição e no Terraform |
| `infra` | regra `InviteEmailPurgeStale` e alarme `invite-email-purge-stale`, sem aplicar |
| `docs` | `site-publication.md`: alarme novo, ordem da primeira implantação, a primeira hora com o alarme disparado e a volta de imagem; `cadastro-local.md`: o valor 26 |
| `apps/web` | só testes: três specs e a suíte de capturas |

Sem migração, sem pacote novo e sem mudança em workflows, `verify.sh` ou Dockerfiles.

## Passos

| Step | Situação |
|---|---|
| 1 | feito: referência do `verify.sh` medida |
| 2 a 6 | feitos, com os testes escritos antes do código |
| 7 a 9 | feitos: rotas, contrato, listas fechadas e agendador |
| 10 a 12 | feitos: lista e os dois diálogos |
| 13 | feito: alerta e alarme conferidos em contêiner; nada aplicado |
| 14 e 15 | escritos; formatação, lint, tipos e listagem conferidos; **não rodados aqui** |
| 16 | feito: resultados abaixo |

## Testes antes do código

| Step | Falha vista antes | Causa |
|---|---|---|
| 2 e 3 | 30 rodados, 7 falhas | e-mail não era exigido, a ordem era outra e a revogação o mantinha |
| 4 e 5 | `WaitlistAdministrationIT`: 18 rodados, 4 falhas e 10 erros; `AdminInviteRouteIT`: 13 rodados, 7 falhas e 1 erro; `InviteEmailOffIT`: 1 falha | o convite nascia sem o e-mail do pedido, e o campo `email` era recusado com 400 |
| 6 | 32 rodados, 12 falhas e 2 erros | a limpeza não existia; os 2 erros eram SQL errado no meu próprio teste, corrigido |

Depois do código, todos passam.

## Resultados

| Suíte | Resultado |
|---|---|
| API, `mvnw verify` | verde: 3.425 testes de unidade e 2.312 de integração; 92,95% das linhas; formatação e piso de 80% conferidos |
| Admin, Jest com cobertura | 57 suítes e 969 testes verdes; 93,81% das linhas |
| Admin, lint, tipos e `check:api` | verdes |
| Admin, `format:check` | os arquivos do app passam; ver "Não provado" |
| Web, formatação, lint e tipos | verdes; Jest da suíte de capturas: 12 testes |
| `scripts/load`, `node --test` | 183 testes verdes |
| `promtool` | 5 regras válidas; todos os casos passam, 4 deles novos |
| Terraform `fmt`, `validate` e `test` | verdes; 51 testes |
| Checkov | 580 passam, 0 falham, 90 ignorados (antes: 577, 0 e 90) |
| Casos do `verify.sh` | 137 em 35 arquivos, igual ao commit de partida |

A limpeza de 10.000 convites, com 1.000 vencidos, cabe no limite de 5 segundos, com PostgreSQL real.

## Falhas encontradas na conferência final

A suíte completa da API rodou quatro vezes; a quarta passou inteira.

Desta Unit, corrigidas:

- **10 falhas em três testes de `RuntimeSettingsGuard`**, que ainda usavam 25 no agendador. Passaram para 26, sem mudar o que conferem.
- **1 falha em `ProcessRoleContextIT`**, a lista fechada das tarefas da API. A limpeza nova entrou na lista.

De código que esta Unit não toca, sem correção. Cada uma falhou uma vez e passou nas rodadas seguintes, sem mudança nenhuma. São testes que dependem de tempo e podem falhar de novo na CI:

- **`CoinGeckoHttpTest.aBodyThatTricklesInPastTheDeadlineIsATimeout`**: esperava "tempo esgotado" e recebeu "erro de rede", com outra suíte rodando junto.
- **`ModePnlLatencyIT`**: uma leitura de P&L respondeu "indisponível" depois de 2,2 s. A causa provável é a máquina, que tinha menos de 1 GB de memória livre.

## Não provado

- **Specs de navegador**: `u8-admin-feedback`, `site-waitlist` e `u4-admin-width` ganharam conferências dentro dos casos que já existiam. Só a CI os roda.
- **Capturas**: a foto nova `A02-convites-emitir` e a lista com o e-mail saem no run do fim do intent.
- **Regra e alarme na AWS**: escritos e testados, sem `plan` nem `apply`.
- **`format:check` do admin** sai com erro nesta máquina por um único arquivo local de sessão do AI-DLC (`apps/admin/aidlc/.aidlc-sessions/`), que o git ignora e que é de 11/12. Na CI ele não existe.

## Decisões de implementação

- **O reenvio automático do cliente do admin continua na emissão.** O mesmo corpo com a mesma chave devolve o mesmo convite; se o código já saiu, a tela avisa que o link se perdeu.
- **A tela decide se mostra o campo quando o diálogo abre.** Se a lista ainda não respondeu, o diálogo abre sem ele, e a recusa da API o faz aparecer.
- **O admin confere o formato do e-mail com a mesma tabela de casos da API.**
- **A coluna "Emitido em" fica**, como o plano pede; a prancheta 17 não a mostra.
- **Aparece um erro por vez**, com o foco no campo dele.

## Pontos da revisão

A revisão deu o código como pronto, com três pontos menores:

- **Validade antiga no reenvio**: corrigido nos dois diálogos de emissão. Depois de uma recusa certa, a validade conta a partir da nova tentativa. Depois de uma resposta perdida, o mesmo pedido continua sendo repetido. Três testes novos.
- **Limpeza agendada disputando com o teste**: não acontece. Os testes de integração rodam com as tarefas agendadas desligadas (`memetrade.scheduling.enabled=false`), conferido na subida do contexto. Nada mudou.
- **Specs de navegador ainda não rodados**: a parte só fecha com o `ci` verde do commit.

## Desvios do plano

Nenhum no comportamento.

## Observações para as próximas partes

- **Prazo no catálogo de retenção**: a limpeza já está declarada no código, mas a linha do catálogo é da U3. Nenhum teste falha pela falta dela, então a U3 precisa lembrar de incluí-la.
- **Erro do banco escondido**: quando uma gravação falha no meio de uma chamada com repetição, `IdempotencyService` tenta liberar a chave na transação já desfeita, e esse segundo erro cobre o original no log. O resultado é seguro (resposta 500, nenhum dado pessoal), mas dificulta achar a causa. Já era assim antes desta Unit.
