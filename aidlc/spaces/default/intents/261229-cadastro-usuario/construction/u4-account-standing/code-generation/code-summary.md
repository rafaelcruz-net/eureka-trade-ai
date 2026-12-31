# Resumo do código: U4 `u4-account-standing`

## O que foi construído

Com o cadastro ligado, quem já tem conta precisa completá-lo:

- **Completar o cadastro** com a conta que já existe. Quem é aceito volta a usar tudo; menor de 18 anos ou CPF já usado fica recusado, e pode tentar de novo.
- **A trava de rotas.** Conta pendente ou recusada só vê o que tem, para, vende, saca e completa o cadastro. Rota nova sem classificação nasce fechada.
- **A trava de compras.** Conta recusada não compra, no PAPER nem no REAL, até o momento do envio. Conta pendente não assina compra; os bots dela continuam.
- **Vender e sacar nunca dependem do cadastro**, nem quando a situação da conta não pode ser lida.
- **Duas leituras de posições**, por bot e da carteira do REAL, para a pessoa ver o que tem para vender.
- **A exclusão da conta** apaga também a recusa.
- **Alerta e alarme** de situação ilegível, contagem de contas e a volta em dois passos no roteiro.

Com o cadastro desligado, tudo funciona como hoje. Não há tela nova: as telas são da U5.

Commit de partida: `c75b999076a256faf1e042533346e679de2b0c8e`. Nada foi commitado, publicado nem aplicado.

## O que você precisa fazer

1. **Pedir o commit e o push.** Não há texto para aplicar no `ci.yml` nem no `verify.sh`.
2. **Se o seu `.env` tem `SCHEDULER_POOL_SIZE`**, trocar para 27 antes de subir o ambiente com esta versão. Sem essa linha, nada a fazer.
3. **Não ligar o cadastro antes da U5.** Sem as telas dela, quem já tem conta não tem onde completá-lo.

## Arquivos

A lista completa está em `source-manifest.json`.

| Parte | O que mudou |
|---|---|
| Banco | migração `0041`: tabela da recusa e listas de motivos mais largas; só acrescenta |
| `identity` | a situação da conta, o envio do cadastro, o limite por conta, a trava de rotas e a contagem |
| `riskcontrol`, `bots`, `realexecution` | a pergunta antes de cada compra, o motivo `ACCOUNT_RESTRICTED`, o painel ao vivo e as posições |
| `privacy` | a ordem das travas na exclusão |
| Contrato | quatro rotas novas; tipos do `apps/web` gerados de novo e um texto |
| Operação | agendador da API de 26 para 27, um alerta, um alarme, uma métrica e três roteiros |
| Carga | o cenário `charts` cria contas com cadastro |

## Passos

| Step | Situação |
|---|---|
| 1 | feito: 48 testes verdes; 137 casos em 35 arquivos no `verify.sh` |
| 2 | feito |
| 3 a 11 | feitos, com os testes escritos antes |
| 12 a 17 | feitos, com os testes logo depois |
| 18 | feito: resultados abaixo |

## Testes antes do código

| Step | Falha vista antes | Causa |
|---|---|---|
| 3 | não compilava: `AccountStandingRuleTest` e `AccountStandingsIT` | a situação da conta não existia |
| 4 | não compilava: `RegistrationCompletionIT` | o pacote do envio não existia |
| 5 | não compilava: `AccountAttemptWindowsTest`, `RegistrationLimitsTest` e `RegistrationCompletionIT` | o limite por conta não existia |
| 6 | 89 rodados, 2 falhas e 2 erros | um ciclo e a exclusão se travavam um ao outro; a recusa sobrava depois da exclusão. Um dos erros era dado de teste meu, corrigido |
| 7 | não compilava: `AccountStandingFilterTest` | o filtro não existia |
| 8 | 11 rodados, 10 falhas e 1 erro | as rotas respondiam 404 |
| 9 | 15 rodados, 7 falhas e 1 erro | a conta recusada comprava, e uma compra sem resposta passava. O erro era de um teste meu com 4 bots, corrigido |
| 10 | 12 rodados, 9 falhas | a ordem de uma conta recusada era assinada e enviada |
| 11 | 9 rodados, 5 falhas | a assinatura da compra era aceita |

## Testes ajustados

Nenhum caso foi apagado. O cadastro nunca foi desligado para um teste passar.

| Teste | Ajuste |
|---|---|
| `AnonymizationMigrationIT` e nove `Migration00xxIT` (0026, 0032 a 0034, 0036 a 0040) | três mudanças de banco a mais na contagem; um caso da 0040 mudou de nome |
| `RegistrationLimitsTest` | um caso mudou de nome: a limpeza agora alcança três janelas |
| `RegistrationMetricsTest` | separa quem já tinha conta |
| `RegistrationStartupTest`, `TermsV6ActivationTest` | o ambiente de teste ganha as peças que o envio do cadastro usa |
| `AnonymizationRollbackIT`, `AnonymizationServiceTest`, `RiskGateFixtures` | a peça nova no lugar certo |
| `RouteRegistryTest`, `GuestOpenApiContractTest`, `GuestOpenApiSlice`, `AdminOpenApiSlice` | as quatro rotas novas |
| `RiskControlContractsTest` | o motivo novo, no fim da lista |
| `RealRiskArchitectureTest` | a barreira do REAL passa a poder perguntar a situação da conta, e só isso |
| `RealExecutionArchitectureTest` | duas regras a mais |
| `ProcessRoleContextIT`, `WorkerProcessRoleContextIT` | a tarefa nova; o worker também lê a situação |
| `U4SettingsTest` a `U8SettingsTest`, `U4ContextIT`, `U6ContextIT`, `U7ContextIT`, `AuditPropertiesTest`, `ComposeFilesTest`, três `RuntimeSettingsGuard*Test` | agendador em 27 |
| `WaitlistAlarmParityTest`, `waitlist_api.tftest.hcl` | de seis para sete pares, e a métrica nova |
| `AbstractU6IT`, `AbstractU7IT`, `U5People`, `U5AdminRows`, `BotRoutesIT`, `BotDirectoryAccountsWithPaperBotsIT`, `PaperEquityQueryIT` | as contas criadas por SQL ganham cadastro |
| `BootstrapMaintenanceIT` | procura no roteiro a consulta certa, porque agora há duas |
| `load-test-charts.test.mjs` | cinco gravações em vez de quatro |

As listas fechadas que separam PAPER e REAL não mudaram.

Ficam sem cadastro, de propósito, as contas que os testes da trava criam e as contas de massa de `BotDeletionPlanIT`, `AccountStandingsIT` e `JdbcRegistrationStoreIT`, que só medem consultas do banco. Nos specs de navegador e nos cenários de carga, toda conta tem cadastro.

## Resultados

| Suíte | Resultado |
|---|---|
| API, `mvnw verify` | depois das correções da revisão: 3.532 testes de unidade e 2.455 de integração, verdes; 93,05% das linhas; formatação verde. Antes da revisão foram três rodadas completas; as duas primeiras falharam, veja abaixo |
| `apps/web`, Jest | 2.182 testes em 168 arquivos, verdes; 95,04% das linhas |
| `apps/web`, formatação, tipos, lint e `check:api` | verdes |
| `apps/web`, build do convidado e `check:bundle` | verdes num contêiner Linux, como na CI. No Windows desta máquina a última etapa do build falha, porque o sistema não deixa criar links simbólicos; já era assim |
| `node:test` de `scripts/load` e `scripts/site` | 200 verdes |
| `promtool check` e `test` | 7 regras válidas; todos os casos passam, 4 deles novos |
| Terraform `fmt`, `validate` e `test` | verdes; 59 testes |
| Checkov | 582 passam, 0 falham, 96 ignorados (na U3: 581, 0 e 96) |
| Detector de segredos, sobre os arquivos mudados | nenhum achado |
| Casos do `verify.sh` | 137 em 35 arquivos, igual ao commit de partida |

A primeira rodada completa da API falhou em 4 de 3.520 testes de unidade. Um deles achou um erro meu: a regra da situação citava o papel de administrador, o que só a parte administrativa pode fazer; ela passou a citar o de convidado, com o mesmo efeito. Os outros três montam a API sem as peças novas e foram ajustados, como na tabela acima.

A segunda rodada passou nos 3.520 de unidade e falhou em 2 de 2.454 de integração:

- `RealPositionsIT`, um teste novo desta Unit, passou de 1 s. Os dados dele tinham lançamentos até três dias no futuro do relógio do teste, o que não acontece no produto e obrigava a reler quase todo o histórico. Acertei o relógio; os volumes e o limite de 1 s são os mesmos. O que ele mostrou está em "Achados".
- `OwnQuantityPaperUnchangedIT`, um teste antigo, teve uma consulta cortada pelo limite de tempo do banco, logo depois dos dois testes de medição mais pesados e com outros trabalhos meus rodando na máquina. Sozinho, passou. Passou também na terceira rodada completa. A causa provável é a carga da máquina; não a provei.

## Achados

- **Posições por bot ficam lentas quando um token é segurado por muito tempo.** O ledger do REAL só relê o que veio depois da última vez que cada token zerou. Com os volumes pedidos (10.000 lançamentos, 50 tokens, 20 leituras juntas), 95% das leituras levam até 0,21 s. Mas, pelo desenho dessa leitura, um único token comprado há muito tempo e nunca zerado faz reler tudo desde a compra dele. Relendo os 10.000 lançamentos, as medidas foram de 0,62 a 0,89 s com a máquina livre e 1,1 s na rodada completa, com parte das respostas em `503`. O número nunca sai errado, e a pessoa pode tentar de novo. A leitura é a mesma que o fechamento já usa; eu não a mudei. O teste cobre o primeiro caso, não este.
- **Nenhuma tela mostra hoje o motivo de uma recusa nem o de uma ordem REAL que falhou.** O texto "conta com restrição" está no catálogo, com um teste que exige um texto para cada motivo do contrato, mas ainda não aparece. Mostrar o motivo é decisão da U5.
- **Compra REAL já assinada, com a situação ilegível.** Ela espera a leitura voltar e segura as outras ordens do mesmo bot, inclusive uma venda, como hoje numa falha do banco. Está no desenho e no roteiro.

## Diferenças para os documentos

| Onde | O que ficou | Por quê |
|---|---|---|
| NFR7.6, idas ao banco no REAL | até 7 com assinatura automática e 9 com a da pessoa, e não 5 e 6 | é o que o `performance-design.md` da Unit fixa depois |
| Contrato C9, trava da conta | uma trava mais fraca, tomada antes das outras | é o que o `reliability-design.md` pede; evita espera cruzada |
| PD-7 e SD-6, posições do REAL | soma feita no banco, por outra leitura do mesmo ledger | a leitura citada levava 1,2 s; a usada leva menos de 0,1 s |
| Barreira do REAL | a carteira do bot é lida antes da situação | sem carteira não há compra; a recusa sai com o motivo de hoje |
| Exclusão da conta | o desafio de login é travado antes da conta | é a ordem que o login já usa |

## Avaliação de risco

| Mudança | Risco | Controle |
|---|---|---|
| Trava de rotas | fechar uma saída de dinheiro | saque e carteira ficam fora da leitura da situação; matriz testada com o kill switch, o REAL desligado e o banco em falha |
| Trava da conta nas compras | espera cruzada ou lentidão | ordem única das travas, espera de até 2 s e testes de concorrência |
| Lista de motivos mais larga | a imagem antiga não entende o motivo novo | desligar o cadastro antes de voltar a imagem; o roteiro avisa |
| Um alarme e uma métrica a mais | custo pequeno no CloudWatch | nenhuma permissão nova |

## Não provado

- **`smoke` e `e2e`** só a CI roda.
- **Os runs `u3`, `charts` e `real`** do `load-test` ficam para o commit final do intent, antes de publicar.
- **Nada rodou na AWS**, nem os comandos do roteiro que usam `aws`.

## Pontos da revisão

A revisão deu o código como pronto, com um ponto maior e cinco menores.

| Ponto | O que foi feito |
|---|---|
| Parar, vender e ver posições respondiam `503` quando a situação da conta não podia ser lida (maior) | corrigido. Essas rotas respondem igual em qualquer situação, então a trava não a lê mais. A BR4.5 passou a valer só para as rotas fechadas, e o desenho e o roteiro mudaram junto |
| Compra REAL assinada e não enviada segura as vendas do bot enquanto a situação está ilegível | fica como o desenho aprovado: ela nunca sai sem a conferência, e o alarme avisa. Rever se acontecer |
| Posições por bot no REAL lentas com um token segurado há muito tempo | fica como está, declarado em "Achados". Conferir no run de carga `real` do commit final |
| O roteiro não dizia como saber quem é atingido pela volta da imagem | corrigido: a consulta está na seção 4, e um teste a roda como está escrita |
| As duas rotas de posições respondem com o cadastro desligado | fica assim: elas só leem o que a própria pessoa já tem, não pedem nem gravam dado do cadastro |
| A revisão não rodou os testes | a suíte completa da API rodou de novo depois das correções, em "Resultados"; a CI confirma no commit |

## Desvios do plano

Um no comportamento, depois da revisão: a BR4.5, acima. O pedido queria todas as edições feitas pela ferramenta de edição. Parte foi feita por scripts curtos no terminal: arquivos dos Steps 3 a 6, dois testes e um método de apoio dos Steps 10 e 11, trechos pequenos dos Steps 13, 14 e 17. O contrato e os tipos vieram dos geradores do projeto. O resultado foi conferido com o formatador, os testes e o `git status`.
