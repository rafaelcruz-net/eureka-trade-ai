## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Iteration:** 1
**Date:** 2026-12-31T21:30:28Z
**Verdict Dictated:** no

Os requisitos são mensuráveis em quase tudo e compatíveis com o código. Conferi que a leitura atual da cópia dos dados ignora campo desconhecido e que a nova dependência de `privacy` para `administration.api` passa nas regras ArchUnit, sem criar ciclo. Há um ponto maior para pesar antes do plano de código (não há rastro de quem consultou os dados pessoais) e quatro menores.

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/nfr-requirements/security-requirements.md > Dados e ameaças | Falta a ameaça de um administrador, ou de uma sessão de administrador roubada, ler os dados de todos. A lista entrega nome, e-mail, país, idade, CPF mascarado e carteira de todas as pessoas. Só mudança e correção geram evento (NFR10.1). O log das rotas novas (NFR10.2) não diz quem consultou. Depois de um vazamento, não dá para saber quem leu o quê. | Decidir e registrar: ou guardar quem consultou (id do administrador no log ou na auditoria em listar, buscar e abrir um cadastro, sem o termo nem valores), ou anotar como risco aceito em Conformidade. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/nfr-requirements/observability-requirements.md > Alertas | "O erro nas rotas entra no alerta de erros 5xx de hoje" promete mais do que existe. O que há é o alarme de consumo do orçamento de disponibilidade da API inteira (`infra/terraform/modules/observability/slo.tf`): só dispara com 10 ou mais pedidos na janela e mais de 3% a 7,2% de 5xx. Uma tela de admin que falha sempre, com pouco uso, quase nunca dispara. | Reescrever o texto para dizer o que o alarme cobre e que falhas isoladas dessas rotas só aparecem no log ou na tela. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/nfr-requirements/reliability-requirements.md > NFR8.8 | Com o cadastro desligado, a cópia dos dados precisa da chave da cifra para mascarar o CPF (BR5.1). Hoje o `CpfVault` só existe com o cadastro ligado (`RegistrationConfig`, condição `WhenEnabled`), e as chaves do CPF só são conferidas na subida com ele ligado. Nenhum requisito diz o que acontece com chave curta ou errada com o cadastro desligado: a API sobe, a cópia falha, ou a máscara sai inteira e o alarme dispara. | Acrescentar o caso ao NFR8.8 ou ao NFR10.3, com o teste de chave ausente, inválida e errada no estado desligado. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/nfr-requirements/performance-requirements.md > NFR7.6 e scalability-requirements.md > NFR7.9 | NFR7.6 ("nenhuma leitura nova") é conferido por testes de carga, que medem tempo e não provam que não há leitura nova. O NFR7.9 pede teste do plano da consulta: com tabela pequena o PostgreSQL costuma ler a tabela inteira mesmo com índice, e o teste fica instável. NFR7.1, NFR7.3 e NFR7.4 não dizem quantas medidas formam o p95. | No plano de código: conferir o NFR7.6 contando consultas ou por revisão do diff; no NFR7.9, exigir o índice por conta e conferir o plano de um jeito estável; fixar o número de medidas dos p95. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/nfr-requirements/reliability-requirements.md > Volta e recuperação | A repetição das exclusões feitas durante a volta não tem ID nem forma de conferir, e o texto não diz como achar quais contas foram excluídas no período. Sem isso, motivos e cópias com dados do cadastro podem ficar para trás. | Criar um requisito com ID: o runbook diz como listar as exclusões do período (por exemplo, pelos eventos de auditoria de exclusão) e como repeti-las, com um teste da repetição sobre dados deixados pela versão anterior. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| aidlc engine sensor-traceability --stage nfr-requirements | `{"pass":true,"gaps":[],"orphans":[],"missing_from_table":[],"missing_from_upstream_ids":[],"invalid_entries":[],"invalid_targets":[],"findings_count":0}` | NFR1 a NFR11 estão cobertos e os alvos existem |

### Summary

Dá para planejar o código a partir destes requisitos. Antes disso, vale decidir se a consulta de dados pessoais pelo administrador deixa rastro.
