# Especificação da infraestrutura: U1 `u1-site-skeleton`

Fontes: `security-design.md` SD-2, SD-3, SD-8, SD-9 e SD-15, `scalability-design.md`, `reliability-design.md`, `performance-design.md` PD-6, `logical-components.md`, `components.md`, `functional-spec.md`, `contract-summary.md` C1 e C8 e `infrastructure-design-questions.md`.

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Computação | contêineres do Docker Compose; o `site` é o oitavo serviço do arquivo base | mesmo padrão do `web` e do `admin` |
| Rede | `site` só em `127.0.0.1:3002`; o navegador fala com a API em `localhost:8080` pelo CORS da rota | nenhuma porta nova fora da máquina |
| Armazenamento | duas tabelas novas no PostgreSQL de hoje, pela migração `0038` | sem banco novo |
| Ambientes | local, CI e carga; nada na mainnet | a publicação é da U5 |
| IaC | um valor muda em `infra/terraform/main.tf`: `SCHEDULER_POOL_SIZE` da API, de 23 para 25; sem `plan` contra a conta real nem `apply` | a API confere esse mínimo na partida |
| Tamanho | `site` com 128 MB; API continua com 1 GB e 20 conexões | servidor de arquivos sem pacote |

### Serviço `site`

| Item | Valor |
|---|---|
| Imagem | `memetrade-site`, de `apps/site/Dockerfile`, em três etapas: dependências pelo lockfile, build e execução |
| Base | `node:24-alpine`, no mesmo digest do `admin` |
| Conteúdo final | saída do build e o servidor; sem `node_modules`, sem código-fonte |
| Usuário | sem privilégio; raiz só de leitura |
| Argumentos do build | origem da API, endereço do app, SHA do commit |
| Porta | 3000 dentro, 3002 na máquina |
| Saúde | `GET /healthz` do servidor, a cada 10 s |
| Depende de | nada; a página abre sem a API |

### Configuração da API

| Variável | Arquivo base | Composição de teste | Mainnet |
|---|---|---|---|
| `MEMETRADE_WAITLIST_ENABLED` | ausente: desligada | `true` | ausente: desligada |
| `SITE_ORIGIN` | `http://localhost:3002` | a mesma | ausente nesta Unit |
| `SCHEDULER_POOL_SIZE` | 25 | a mesma | 25 |
| `LOADTEST_WAITLIST_SEED` | ausente | 0, e 100.000 só no cenário `waitlist` | nunca |

Nenhuma delas é segredo. Prazo, limite e intervalo da limpeza ficam no `application.yml`. O perfil de carga muda dois valores: limite por IP de 100.000 e limpeza a cada minuto. Os 1.200 pedidos a vencer são semeados com datas que completam 90 dias ao longo dos 5 minutos de envio, então a limpeza trabalha durante a carga, e não antes. O cenário só começa a enviar quando a semeadura termina, e o relatório reprova se nenhum pedido tiver sido apagado durante os envios.

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| PostgreSQL de hoje | database | tabelas de pedidos e de totais por dia, com os índices de PD-2 | aditivo; entra nas cópias de hoje |
| ShedLock de hoje | trava | `waitlistRequestPurge`, 10 minutos | uma linha na tabela existente |
| `site` | servidor de arquivos | seção acima | só local e CI; na AWS o papel é do S3 e do CloudFront (U5) |

## Shared Infrastructure

| Shared Resource | Owner Unit | Consumer Units | Access Boundary |
|---|---|---|---|
| Serviço `site` e `apps/site` | U1 | U4, U6 | as duas só mudam a página e o script; a montagem fica |
| `csp.json` | U1 | U5 | a U5 lê o arquivo e não o altera |
| Tabelas do `waitlist` | U1 | U3, U6 | só pela interface C5 |
| Trava e origem do site | U1 | U5 | a U5 define os valores da mainnet |
| Suíte de capturas do site | U1 | U4 | a U4 acrescenta telas |

## Condições que a U5 recebe

A trava só pode ser ligada na mainnet depois de todas:

| Condição | Por quê |
|---|---|
| `SITE_ORIGIN` com o domínio do site em `https` | sem ela a API recusa a partida com a trava ligada |
| `TRUSTED_PROXIES` com as sub-redes do balanceador | hoje está vazia, e todos os visitantes dividiriam um limite de 5 por minuto |
| Alarmes de `monitoring-design.md` no CloudWatch | hoje só existem como regras do Prometheus |
| Cabeçalhos de SD-9 e a CSP de `csp.json` no CloudFront | mesma proteção do ambiente local |
| Política aprovada pelo advogado, inclusive com o prazo das cópias | regra do projeto e BR6.7 |

A documentação do site leva esta lista.

## Segurança da mudança

O serviço novo não recebe segredo nem acesso ao banco. A única porta nova fica na própria máquina. O valor do Terraform não muda permissão, rede nem criptografia.
