# Estratégia de implantação — intent `261201-bot-delete-discovery`

Base: `construction/ci-pipeline/quality-gates.md` e `ci-config.md`, os `infrastructure-design/infrastructure-specification.md` e `cicd-pipeline.md` das Units U1 a U5, team.md (Deployment) e `deployment-pipeline-questions.md` (Q1, Q2).

## Estratégia

Rolling no ECS, a mesma de todas as implantações (team.md): uma tarefa nova saudável antes de a antiga sair, circuit breaker com volta automática, smoke e 10 minutos de observação. Só existe o ambiente `mainnet`; a pré-produção é o ambiente local, a CI e o `load-test`.

## Sequência (Q1)

| Passo | O que entra | Portão | Efeito para os usuários |
|---|---|---|---|
| 1. Implantação de código | U1 a U5, com `memetrade.real.close-requests.enabled` desligada | `ci`, `security` e `load-test` verdes no SHA; aprovação do fundador | PAPER: descoberta automática, exclusão com desfazer e filtro padrão no admin. REAL: descoberta e exclusão só para quem tem o REAL liberado, e o encerramento fica desligado |
| 2. Implantação só da flag | `memetrade.real.close-requests.enabled` ligada | aprovação do fundador; o REAL vale só para a carteira dele | o fundador encerra posições REAL de um bot parado; primeiro uso real do encerramento, com o teto baixo |
| 3. Convites | nada de código | amostra da CoinGecko gravada com o teste verde; fatia na mainnet verde; SP-09, SP-10, SP-16, SP-17 e SP-18 fechadas | até 20 convidados, só PAPER |

## Critérios para abortar a implantação

- O circuit breaker do ECS volta a tarefa sozinho quando a nova não fica saudável.
- O smoke falha, ou os 5xx da API sobem na janela de 10 minutos: a implantação volta pelo runbook.
- O alerta `DiscoveryUnavailable` dispara na janela: o ciclo não lê o filtro nem o scanner, e a implantação volta.

## Quando implantar

Só quando o fundador pode acompanhar a janela de observação e os 30 minutos seguintes (team.md).
