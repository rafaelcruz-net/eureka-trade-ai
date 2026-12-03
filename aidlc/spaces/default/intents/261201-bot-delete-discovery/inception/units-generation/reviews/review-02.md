## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-02T14:29:31Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261201-bot-delete-discovery/inception/units-generation/unit-of-work.md > U2 (u2-bot-deletion) e U4 (u4-real-close-delete), Responsabilidades | A U2 entrega a exclusão no `bots` para qualquer bot (US2.1 não distingue modo), mas a leitura das posições REAL e a regra "REAL só exclui parado e sem posição" ficam só na U4. Entre o fim da U2 e o fim da U4, um bot REAL `STOPPED` com posição aberta pode ser marcado como excluído, o que contraria a AC4.3.2 e o `components.md` (o `Bots` lê as posições REAL no `RealExecution`). O `unit-of-work-dependency.md` diz que a U4 depende da U2, mas não diz o que a U2 faz com bot REAL. | Dizer na U2 que a exclusão de bot REAL é recusada até a U4 entregar a regra (ou mover a leitura das posições REAL e a recusa para a U2), e registrar essa fronteira como ponto de integração U2 e U4 no `unit-of-work-dependency.md`. | Resolved (reviewer) |
| R-02 | Major | aidlc/spaces/default/intents/261201-bot-delete-discovery/inception/units-generation/unit-of-work.md > U1 (Responsabilidades, `bots`: criação com seleção vazia) e U3 (`RealDiscoveryAcceptance`) | A U1 encerra o BR1.3 para a criação com seleção vazia e inclui "editar seleção", mas o aceite do REAL só chega na U3. A nota "nada de REAL nesta Unit" é uma intenção, não uma fronteira: nada diz que a API recusa criar ou editar bot REAL em descoberta até a U3. Entre as duas, a API aceitaria um bot REAL que escolhe sozinho o que compra, sem aceite e sem lista de bloqueio (risco R1, AC4.1.2 e AC4.1.4). A flag do REAL desligada reduz o risco, mas não substitui a regra. | Fixar na U1 que bot REAL com seleção vazia continua recusado (comportamento atual do BR1.3 para REAL) até a U3 e que a U3 é quem remove essa recusa junto com o aceite. Refletir isso nas Notas da U1 e da U3 e no ponto de integração U3 e U1. | Resolved (reviewer) |
| R-03 | Major | aidlc/spaces/default/intents/261201-bot-delete-discovery/inception/units-generation/unit-of-work-dependency.md > bloco yaml (u5-admin-filter depends_on) e Pontos de integração | A U5 depende só da U1, mas entrega a contagem de bots afetados (que, segundo US3.2 e FR6.11, não pode contar bot excluído) e as "métricas da exclusão" (AC5.3.3: exclusões, desfazeres e recusas), que só existem depois da U2. O grafo permite construir a U5 antes da U2, uma ordem que não consegue entregar parte da U5. O grafo é a entrada do Planejamento de Entrega, então a aresta faltante leva a um plano errado. | Acrescentar a aresta u5-admin-filter para u2-bot-deletion (ou mover as métricas da exclusão para a U2 e a contagem sem excluídos para uma regra explícita da interface de leitura do `bots`), atualizar o grafo, a tabela de integração e a seção Paralelismo. | Resolved (reviewer) |
| R-04 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/inception/units-generation/unit-of-work.md > U1 (editar seleção) versus units-generation-questions.md > Q1 opção A | A resposta aprovada em Q1 colocava "editar seleção" na U3; o `unit-of-work.md` a colocou na U1 (e o `unit-of-work-dependency.md` repete isso). A escolha parece melhor tecnicamente (a U1 já cobre US1.4), mas é um desvio do que o fundador aprovou, sem registro. | Registrar o desvio em Assumptions & Open Questions do `unit-of-work.md`, explicando que US1.4 exige editar seleção na U1 e que a U3 só acrescenta o aceite. | Resolved (reviewer) |
| R-05 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/inception/units-generation/unit-of-work.md > U1 e U2 (ciclo do `bots`) e unit-of-work-dependency.md > Pontos de integração | U1 e U2 são declaradas independentes e paralelizáveis, mas as duas mudam o mesmo ciclo do `bots`: a U1 faz o ciclo passar a versão do filtro, e a U2 acrescenta a atualização condicional por versão do bot e o "ciclo que perde é pulado" (ADR-002, US2.6). O texto cita "interface pública do `bots`" como contrato, mas isso não protege a classe do ciclo nem as migrações do mesmo módulo. | Dizer qual Unit é dona do trecho do ciclo e da migração de `bots` que a outra altera, ou aceitar explicitamente que a segunda Unit a entrar no tronco refaz a parte comum. | Resolved (reviewer) |
| R-06 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/inception/units-generation/unit-of-work.md > U1, U5 | Trabalho previsto pelos componentes e pelos ADRs não aparece em nenhuma Unit: a regra ArchUnit do módulo `discovery` (ADR-001), as extensões de interface do `Ledger` (primeira ordem PAPER) e do `Identity` (primeiro login) para as metas, e as migrações do banco (NFR10). Além disso, as métricas da descoberta (AC1.3.6) estão na US1.3 (U1) e também em "observabilidade" da U5. | Atribuir cada item a uma Unit nas Responsabilidades (ArchUnit do `discovery` na U1; leituras de `Ledger` e `Identity` na U5; migrações na Unit que cria a tabela) e dizer que a U1 publica as métricas da descoberta e a U5 só o alerta de 24 horas. | Resolved (reviewer) |
| R-07 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/inception/units-generation/unit-of-work-story-map.md > tabela de histórias, linha US2.3 e traceability.json > coverage US2.3 | O mapa de histórias atribui a US2.3 a U2 e U4, mas o traceability.json registra um único alvo, U2. A parte REAL do diálogo e do encerramento (US2.3 com bot REAL) só é entregue na U4, então o rastreio fica incompleto. | Registrar a U4 como segundo alvo da US2.3 no traceability.json, ou acrescentar uma nota que explique por que só a U2 conta. | New |
| R-08 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/inception/units-generation/unit-of-work.md > U2, linha "encerrar posições de um bot PAPER parado" | A U2 entrega o `PositionCloseRequest` só para PAPER, mas o componente é descrito como comum a PAPER e REAL e é dono do `bots`. A U4 o reutiliza para o REAL sem que a U2 diga que o formato já deve comportar o REAL (o campo `market` existe, mas isso não está escrito). | Registrar na U2 que a migração do pedido de encerramento já cobre os dois mercados, para que a U4 não precise de migração nova no `bots`. | New |

> R-01 Reviewer note: A U2 agora recusa a exclusão de bot REAL com erro de domínio até a U4 entregar a leitura das posições REAL e a regra de exclusão REAL, com um teste da U2 que prova a recusa. A U4 declara que remove essa recusa e depende da U2.

> R-02 Reviewer note: A U1 mantém a recusa de criar ou editar bot REAL com seleção vazia (BR1.3 atual), com um teste da U1. A U3 declara que remove a recusa junto com o aceite, e depende da U1.

> R-03 Reviewer note: A aresta u5-admin-filter para u2-bot-deletion existe no YAML, no grafo mermaid e na tabela de pontos de integração (contagem de bots afetados sem excluídos).

> R-04 Reviewer note: O desvio em relação à Q1 está registrado em Assumptions & Open Questions do unit-of-work.md, com a justificativa da US1.4.

> R-05 Reviewer note: A U1 é dona do trecho do ciclo e das migrações do `bots`, e a U2 declara que entra depois e acrescenta a atualização condicional. A ordem está também na tabela de integração.

> R-06 Reviewer note: Cada item tem dono: regra ArchUnit do `discovery` e migrações na U1; leituras novas do `ledger` e do `identity` na U5; migrações seguem a Unit que cria a tabela ou a coluna. As métricas têm um dono por assunto (descoberta na U1, exclusão na U2) e a U5 fica só com o alerta.

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Verificação manual do grafo de depends_on (u1 a u5) | Sem ciclo; U1 é a única raiz | O grafo é acíclico e coerente com a tabela de pontos de integração. |
| Verificação manual de cobertura US1.1 a US5.4 | 20 de 20 histórias atribuídas | Nenhuma história órfã; só a divergência da US2.3 acima. |

### Summary

As seis questões do primeiro passe estão resolvidas: as fronteiras REAL entre U1/U3 e U2/U4 têm recusa explícita e teste, a aresta U5 para U2 existe e as responsabilidades soltas têm dono. Restam só duas inconsistências menores de rastreio e de migração, que não bloqueiam.
