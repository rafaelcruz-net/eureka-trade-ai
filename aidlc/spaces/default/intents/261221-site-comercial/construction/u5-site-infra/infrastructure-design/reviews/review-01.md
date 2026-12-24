## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-24T03:13:36Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261221-site-comercial/construction/u5-site-infra/infrastructure-design/infrastructure-specification.md > Mudanças no que já existe (coluna "Quando vale") | O `apply` sozinho não põe no ar o que a tabela diz. O serviço `api-worker` tem `ignore_changes = [task_definition]` (`infra/terraform/modules/services/api-worker.tf`, linhas 155 a 157): o `apply` só registra uma revisão nova, e ela só entra em serviço por uma execução do `deploy.yml` (`cd-config.md` de 261113, seção 7). Isso vale para `TRUSTED_PROXIES`, `SITE_ORIGIN`, `MEMETRADE_WAITLIST_ENABLED` e também para a lista de métricas, que vai na definição de tarefa como `CW_CONFIG_CONTENT` do agente (`metrics-agent.tf`). Os alarmes, ao contrário, nascem na hora do `apply`: até a implantação, `waitlist-purge-stale`, que dispara com falta de dado, fica em alarme, e os outros três ficam cegos. A primeira publicação só menciona uma implantação própria para ligar o pedido (condição 4). | Dizer na tabela que os itens da API e do agente só valem depois de um `deploy.yml` (com o SHA em serviço) feito após o `apply`. Pôr esse passo no runbook e nas condições da primeira publicação, na ordem certa, e avisar que o alarme da limpeza dispara nesse intervalo. | New |
| R-02 | Major | aidlc/spaces/default/intents/261221-site-comercial/construction/u5-site-infra/infrastructure-design/infrastructure-specification.md > Desligar o site | O passo 1, `waitlist_enabled = false` e `apply`, não desliga a rota, pelo mesmo `ignore_changes`. Quem seguir o procedimento tira o DNS no passo 2 achando que o pedido está fechado, mas a API continua aceitando `POST` direto e guardando e-mails. A recusa do plano (pedido ligado sem site) olha só as variáveis, não a tarefa em serviço. | Acrescentar depois do passo 1 a execução do `deploy.yml` com o SHA em serviço e uma conferência de que a rota responde `404`, antes do passo 2. Fazer o mesmo no passo 3 e no runbook. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u5-site-infra/infrastructure-design/traceability.json > upstream_ids | A rastreabilidade lista 4 dos 27 `NFRx.y` do desenho de segurança da Unit. Ficam de fora requisitos que pedem configuração concreta, como NFR1.2, NFR1.4, NFR1.5, NFR4.1, NFR5.1, NFR5.2, NFR8.1, NFR8.2 e NFR11.2. O conferidor passa porque não cobra os ausentes. | Listar os 27, cada um com o recurso ou a configuração que o atende, ou `N/A` com o motivo. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u5-site-infra/infrastructure-design/cicd-pipeline.md > Passos do `publish` | Os passos 7 e 8 não dizem o `Cache-Control` (1 ano e `immutable` em `assets/`, `no-cache` na página), o `Content-Type` de cada arquivo nem os caminhos invalidados. Estão em SD-4 e NFR10.8, mas o texto pronto será escrito a partir desta lista, e o envio sem esses parâmetros deixa a página sem `no-cache`. | Repetir nos passos o `Cache-Control`, o `Content-Type` e os caminhos `/` e `/index.html`. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u5-site-infra/infrastructure-design/monitoring-design.md > Alerts, `site-5xx` | O alarme não traz o espaço de nomes nem as dimensões. As métricas do CloudFront só existem com `DistributionId` e `Region = Global`, em `AWS/CloudFront`. Sem as duas, o alarme nunca recebe dado e, como falta de dado não dispara, fica calado para sempre. O teste de métricas de hoje só olha o módulo `observability`, não o módulo do site. | Fixar `AWS/CloudFront`, `5xxErrorRate`, `DistributionId` e `Region = Global`, e um teste do módulo do site que confira os quatro e o tópico. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `aidlc engine sensor-traceability --stage infrastructure-design` | `pass: true`, `findings_count: 0` (sem lacunas, órfãos, ausentes nem alvos inválidos) | Confere só os 4 identificadores declarados; ver R-03. |
| `terraform test`, `validate`, Checkov | não executados | Ainda não há código do módulo do site nesta etapa. A falha do `close_requests_flag` foi conferida por leitura: o teste lê `local.api_environment`, e a raiz só tem `api_environment` como argumento de `module "services"`. A do `observability_metrics` não foi conferida. |

Conferido à mão, sem achado: os cinco apontamentos da revisão do desenho de NFR estão respondidos (origem de cada valor, metadado `build-sha`, permissões dos jobs, origem do app, `index.html`, `site_dns_enabled`, chaves fixas dos registros de validação e nomes dos arquivos); os períodos dos alarmes respeitam as regras de 240 s e 180 s; os nomes e rótulos das métricas existem no código; a SCP libera CloudFront e Route 53; e a soma do custo está certa.

### Summary

O desenho dá para implementar e não achei falha crítica. O fundador precisa acertar antes da aprovação, ou no runbook, que mudanças na API e no agente não entram em serviço só com o `apply` (R-01 e R-02), porque o procedimento de desligar o site, como está, deixa o pedido de convite aberto.
