## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-12T03:00:45Z
**Iteration:** 1
**Verdict Dictated:** no

Os requisitos de segurança são coerentes com as regras funcionais, com a ADR-004 e com a Q1 (30 leituras por minuto por pessoa). A segunda consulta fora do tenant (`accountsWithPaperBots`) está limitada a um único chamador e conferida por ArchUnit, como no `ownedByAnotherTenant` que existe no código. Não achei referência quebrada nem requisito sem conferência. Restam duas lacunas menores no limitador e no job.

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/construction/u1-pnl-chart/nfr-requirements/security-requirements.md > NFR4.4 | O limitador é um mapa em memória por pessoa. Os limitadores de hoje (por exemplo `LoginRateLimiter`) têm um job que remove entradas antigas (`LoginLimiterEvictionJob`). O NFR4.4 não pede remoção das entradas, nem diz que a contagem é por instância (com várias instâncias da API o teto real passa de 30), nem que o limite é checado antes da leitura no banco. | Acrescentar ao NFR4.4 a remoção de entradas ociosas, a nota de que o limite é por instância e a ordem: o limite é checado antes de qualquer acesso ao banco. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/construction/u1-pnl-chart/nfr-requirements/security-requirements.md > Dados pessoais (NFR13.x) e NFR4.3 | A passada lê contas pela consulta fora do tenant e grava em seguida por conta. Nenhum requisito diz que cada gravação por conta valida e fixa o tenant da conta (o que a prática do time exige para tarefas em segundo plano). Também não há requisito de teste de que a lista de contas não inclui conta anonimizada. | Acrescentar um requisito de que o tenant é fixado e validado em cada conta da passada, com teste, e que contas anonimizadas ficam fora da lista da passada (liga o NFR13.2 ao NFR4.3). | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| (nenhuma ferramenta de validação listada para o estágio) | n/a | Verifiquei à mão a existência de `ownedByAnotherTenant` e o padrão dos limitadores em `apps/api`, e o ADR-004 e o contrato C1 nos artefatos de inception. |

### Summary

Os requisitos de segurança são implementáveis sem perguntas ao arquiteto. As duas lacunas são Minor (limpeza e escopo do limitador, validação de tenant por conta na passada) e não bloqueiam.
