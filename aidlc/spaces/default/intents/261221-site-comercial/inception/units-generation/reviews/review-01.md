## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-21T23:23:00Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261221-site-comercial/inception/units-generation/unit-of-work.md > U1 Responsabilidades ("declaração do expurgo") e U2 Responsabilidades (versão por linha do catálogo) | A U1 declara o expurgo do pedido de convite, e o `RetentionEnforcerDeclarationTest` e o `RetentionConformanceTest` exigem uma linha no `RetentionCatalog` para esse expurgo. Mas só a U2 muda o catálogo para ter "versão a partir da qual a linha vale" (ADR-004). Nenhuma Unit diz que cria a linha `RetentionRule` do pedido: a U2 só dá versão às linhas. Sem o mecanismo da U2, uma linha nova na U1 quebra a conformidade das versões v2, v3 e v4. Sem a linha, a declaração do expurgo da U1 não passa. A U1 não fecha sozinha, e o motivo da aresta U2 depende de U1 aponta ao contrário. | Dizer em qual Unit entra a linha `RetentionRule` do pedido de convite. Ou levar para a U1 o mecanismo mínimo de versão por linha e a linha, deixando na U2 só o texto da política. Ou provar que o expurgo da U1 não precisa de linha no catálogo, e então tirar "declaração do expurgo" da U1. Ajustar o motivo da aresta U2 depende de U1 em `unit-of-work-dependency.md`. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261221-site-comercial/inception/units-generation/traceability.json > coverage | As histórias que atravessam Units (US1.1, US1.3 a US1.6, US2.4, US8.3) aparecem só com a U1 como alvo, enquanto o mapa de histórias lista U1 e outra Unit. A U4 e a U6 não têm linha própria para esses critérios. | Registrar também a segunda Unit dessas histórias, ou anotar a divisão por critério. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261221-site-comercial/inception/units-generation/unit-of-work.md > U1 (complexidade L) | A U1 junta o `apps/site` inteiro, o módulo da API, a migração, a CSP por hash, o spec de ponta a ponta, a suíte de capturas e 5 textos prontos de workflow. É a fatia certa para o esqueleto, mas é pesada e concentra 14 das 24 histórias. | Se o planejamento da entrega achar grande demais, separar o trabalho em Bolts dentro da U1, sem mudar o grafo. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Leitura do grafo (`unit-of-work-dependency.md`, bloco yaml) | Sem ciclo: U2, U3, U4 e U5 dependem só de U1; U6 depende de U1 e U3 | Grafo acíclico; as arestas têm motivo de código ou de teste, com a ressalva do achado Major |
| Cobertura das histórias (`unit-of-work-story-map.md`) | 24 de 24 histórias com Unit; cada Unit tem história (U1 14, U2 1, U3 3, U4 5, U5 2, U6 4) | Sem história órfã nem Unit vazia |
| Telas e controles T1 a T7 | Todos com Unit dona (T1 a T5 na U1 e U4, T6 na U3 e U6, T7 na U3) | Sem tela sem dono |
| Executados | Nenhuma ferramenta de validação executada | A análise foi feita só por leitura dos artefatos |

### Summary

O plano está bem dividido: o grafo é acíclico, a U1 cobre a fatia do esqueleto, as telas e as histórias têm dono, e os tipos fazem sentido. O ponto a corrigir é a linha de retenção do pedido de convite, que fica sem Unit dona e faz a U1 depender, na prática, do mecanismo de versão da U2. É um Major só, então o veredito é READY, e o ajuste vale ser feito antes de aprovar.
