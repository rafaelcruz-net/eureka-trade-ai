# Especificação Funcional — U5 u5-admin-filter

Histórias desta Unit (de `inception/user-stories/stories.md`): **US5.1** (ver o filtro padrão e o histórico), **US5.2** (mudar o filtro padrão com segurança), **US5.3** (saber que a fonte real alimenta o filtro) e **US5.4** (medir as metas do beta), atribuídas à U5 em `inception/units-generation/unit-of-work-story-map.md`.

Base: `inception/units-generation/unit-of-work.md` (U5), `inception/requirements-analysis/requirements.md` (FR3, FR10, NFR2, NFR3, NFR5, NFR6, NFR9, NFR11), `inception/domain-design/components.md` (Discovery, Administration, Identity, Ledger) e `decisions.md` (ADR-005, ADR-007), `inception/contract-design/contract-summary.md` (C5, C6, C8, C10), `entities.md`, `rules.md` e `functional-design-questions.md` (Q1 a Q5).

## 1. O que muda em relação a hoje

### Antes

- O filtro padrão tem só a versão 1, gravada pela migração da U1. Nenhuma rota cria versão nova; o app web só lê a vigente (`GET /api/v1/discovery/default-filter`).
- O modo de seleção na criação já é gravado (`bot_creation_fact`, U1), mas nenhuma consulta o usa.
- O alerta de 24 horas sem token (`DiscoveryBotStarved`, U1) e as métricas de exclusão, desfazer e recusa (U2) já existem.
- O primeiro login de uma conta não tem leitura própria; a primeira ordem PAPER de um bot também não.

### Depois

- O admin ganha a tela M9 (filtro padrão e histórico) e a tela das metas do beta.
- O `administration` ganha as rotas `/api/v1/admin/discovery/**` e `/api/v1/admin/beta-goals` (contrato C5).
- O `discovery` ganha a criação de versão e a leitura do histórico (C6, `DefaultFilterCommands`).
- O `bots` ganha a contagem de bots afetados e a leitura dos fatos de criação (C8, `DiscoveryUsage`).
- `identity`, `ledger` e `riskassessment` ganham uma leitura cada (C10 e a leitura nova `RiskBandLimits`).
- Um comando grava a amostra da CoinGecko, e um teste da CI a passa pelo filtro v1 (FR3.5).
- Nenhuma tabela, coluna ou migração nova. A observabilidade não muda (ver seção 8).

## 2. Dependências entre módulos

```mermaid
flowchart LR
  AdminApp["app admin (M9 e metas)"] -->|REST C5| Administration
  Administration -->|createVersion, history| Discovery
  Administration -->|countUsingDefaultFilter, creationFacts| Bots
  Administration -->|firstLogins| Identity
  Administration -->|firstOrderAt| Ledger
  Discovery -->|activeLimit| RiskAssessment
  Discovery -->|versão criada| Audit
  Administration -->|recusas| Audit
```

<!-- Text fallback: o app admin chama o Administration por REST. O Administration chama o Discovery (criar versão, histórico), o Bots (contagem de afetados e fatos de criação), o Identity (primeiros logins) e o Ledger (primeira ordem PAPER). O Discovery lê o limite da faixa MÉDIA no RiskAssessment e audita a versão criada; o Administration audita as recusas. -->

- O `discovery` continua sem depender do `bots` (ADR-005): quem conta os afetados é o `administration`.
- O `bots` não depende de `identity` nem de `ledger` (ADR-007): as metas são montadas no `administration`.
- As regras ArchUnit ganham as arestas novas do `administration` e a do `discovery` para `riskassessment.api`; nenhuma outra aresta.

## 3. Fluxos

### F1 — Abrir a tela do filtro (M9)

1. O app admin chama `GET /api/v1/admin/discovery/default-filter/versions` (BR1.1).
2. A API devolve todas as versões, da mais nova para a mais antiga, com a vigente marcada, e o `RiskBandLimit` ativo (versão de pesos e `mediumMax`) para a validação da tela (BR1.7, BR6.2).
3. A tela mostra a versão vigente com as cinco regras, o formulário preenchido com os valores vigentes, o aviso fixo do próximo ciclo e o histórico (BR6.1).
4. Falha de leitura: estado de erro com "Tentar de novo"; nada é inventado (BR6.5).

### F2 — Salvar uma mudança que só aperta

1. O administrador muda um ou mais campos; a tela confere número e mínimos (BR6.2) e vê que nenhum campo afrouxa (BR2.1).
2. A tela envia `POST .../versions` com `baseVersion`, as cinco regras e uma `Idempotency-Key` nova por intenção de salvar.
3. A API confere: papel ADMIN (BR1.1), forma (BR1.2), mínimos (BR1.3, lendo o `RiskBandLimit` ativo, BR1.4), versão base (BR1.5) e valores iguais (BR1.6).
4. Sem afrouxamento, cria a versão vigente + 1 (BR2.4) e audita `DEFAULT_FILTER_VERSION_CREATED` na mesma transação (BR3.1).
5. Responde 201 com a versão nova; a tela atualiza a vigente e o histórico e mostra "Versão N criada. Vale a partir do próximo ciclo".

### F3 — Salvar uma mudança que afrouxa

1. A tela vê que pelo menos um campo afrouxa (BR2.1) e chama `GET /api/v1/admin/discovery/affected-bots`.
2. A API conta os bots com seleção DISCOVERY, sem excluídos, separados em PAPER e REAL (BR2.2).
3. A tela mostra o diálogo com as duas contagens em linhas separadas, o aviso do próximo ciclo e a frase de que o aceite do REAL não é refeito (BR6.3).
4. Cancelar fecha o diálogo sem gravar nada.
5. Confirmar envia o `POST` com `confirmedAffected` igual ao que foi mostrado.
6. A API faz as conferências da F2 e recalcula a contagem (BR2.3):
   - igual: cria a versão e audita com a contagem confirmada (BR3.1); 201;
   - diferente ou ausente: 409 `AFFECTED_COUNT_CHANGED` com `{ paper, real }` recalculados e auditoria da recusa (BR3.2); a tela mostra o diálogo de novo com os números novos.
7. Contagem ilegível: 503 `AFFECTED_COUNT_UNAVAILABLE`, sem versão (BR2.2).

### F4 — Recusas e conflitos ao salvar

| Situação | Resposta | Tela |
|---|---|---|
| Papel diferente de ADMIN | 403 `FORBIDDEN_ROLE` (BR1.1) | a rota do admin já não abre para outro papel |
| Campo faltando, operador trocado, valor não numérico ou com casas onde não pode | 422 `FILTER_INVALID` (BR1.2) | mensagem abaixo do campo |
| Abaixo dos mínimos | 422 `FILTER_BELOW_MINIMUM` com campos e mínimos (BR1.3) | mensagem abaixo de cada campo |
| Versão base diferente da vigente | 409 `FILTER_VERSION_CONFLICT` com a vigente (BR1.5) | recarrega a vigente, mantém o que foi digitado e avisa que outra pessoa salvou antes |
| Valores iguais aos vigentes | 422 `FILTER_UNCHANGED` (BR1.6) | "Nada mudou em relação à versão vigente" |
| Pesos de risco ilegíveis | 503 `RISK_WEIGHTS_UNAVAILABLE` (BR1.4) | erro com "Tentar de novo" |
| Repetição com a mesma chave e o mesmo corpo | a mesma resposta 201, sem segunda versão (BR1.8) | nenhuma diferença |

Todas as recusas 4xx de domínio são auditadas (BR3.2). As respostas seguem RFC 7807 com `code` e `correlationId`.

### F5 — Próximo ciclo depois da versão nova

1. Nada é enviado aos bots. O ciclo de cada bot em descoberta lê a versão vigente no seu início (BR3.2 da U1) e passa a usar a nova (BR2.5).
2. Um ciclo já começado termina com a versão que leu; o registro de seleção do ciclo cita essa versão.
3. Bots com filtros próprios ou tokens não mudam; nenhum aceite do REAL é alterado.

### F6 — Consultar as metas do beta

1. O app admin chama `GET /api/v1/admin/beta-goals` (BR1.1).
2. O `administration` lê os primeiros logins dos convidados (`identity.api.FirstLogin`) e define a janela (BR4.1). Sem convidado, devolve os três indicadores `NO_DATA`.
3. Lê os fatos de criação dos bots das contas de convidado (`bots.api.DiscoveryUsage.creationFacts`, com o modo do bot) e calcula a parcela em descoberta (BR4.2).
4. Para cada convidado da janela, calcula o primeiro bot e os minutos até ele (BR4.3).
5. Para cada bot PAPER criado em descoberta na janela, lê a primeira ordem (`ledger.api.PaperFirstOrder`) e classifica YES, NO ou PENDING (BR4.4).
6. Monta a resposta com os indicadores, a tabela por convidado com o identificador curto (BR4.5), a nota sobre excluídos (BR4.6) e o horário do cálculo, tudo em UTC.
7. A tela mostra os indicadores com status em texto, os pendentes, a nota e a tabela (BR6.4); a conversão para o fuso do navegador acontece só na tela.

### F7 — Amostra gravada da fonte real (antes dos convites)

1. O fundador roda `scripts/record-coingecko-sample.sh` com a chave da CoinGecko no `.env` dele (BR5.2).
2. O comando faz as mesmas chamadas de listagem do coletor e grava as respostas em `apps/api/src/test/resources/discovery/coingecko-sample.json`, com o horário da gravação.
3. Um teste da CI passa a amostra pelo leitor da CoinGecko e pela seleção da descoberta com a versão 1 (BR5.1): falha se nenhum token passa e registra a cobertura de cada campo.
4. Se um campo não tem cobertura, o fundador decide o ajuste antes dos convites.
5. Até a amostra existir, a pendência fica no relatório de validação deste intent e bloqueia os convites; o teste entra no repositório junto com a amostra, para a CI nunca ficar vermelha nem pular um teste em silêncio.

## 4. Estados

A U5 não cria entidade com ciclo de vida. Duas situações calculadas:

### Versão do filtro

```mermaid
stateDiagram-v2
  [*] --> Vigente: criada (versão maior)
  Vigente --> Historica: outra versão criada
  Historica --> Historica: nunca muda
```

<!-- Text fallback: uma versão nasce vigente por ser a maior; quando outra versão é criada, ela passa a histórica e nunca mais muda. Nada volta a vigente. -->

### Primeira ordem de um bot em descoberta (indicador de 24 horas)

| Situação | Condição | Status |
|---|---|---|
| Operou a tempo | primeira ordem até 24 h depois da criação | YES |
| Não operou a tempo | sem ordem e já passaram 24 h, ou primeira ordem depois | NO |
| Ainda no prazo | sem ordem e menos de 24 h desde a criação | PENDING |
| Sem bot PAPER em descoberta | (linha do convidado) | NOT_APPLICABLE |

## 5. Diagrama de entidades (derivado de `entities.md`)

```mermaid
erDiagram
  RiskWeightSet ||--o{ DefaultFilterVersion : "limite de risco copiado de"
  Bot ||--|| BotCreationFact : "modo na criação"
  Bot ||--o{ PaperOrder : "primeira ordem PAPER"
  Tenant ||--|| GuestFirstLogin : "primeiro login do convidado"
  Tenant ||--o{ Bot : "possui"
```

<!-- Text fallback: cada versão do filtro cita a versão de pesos de risco de onde veio o limite. Cada bot tem um fato de criação com o modo de seleção e pode ter ordens PAPER, das quais a primeira é lida. Cada conta de convidado tem um primeiro login e possui bots. As entidades de cálculo (AffectedBotCount, BetaGoalsReport, GoalIndicator, GuestGoalRow) não são guardadas. -->

## 6. Resumo das regras (derivado de `rules.md`)

### Filtro

- Só ADMIN (BR1.1); cinco campos exatos com operador fixo (BR1.2); mínimos 10.000 / 10.000 / 50 / 10 min / risco até a faixa MÉDIA ativa (BR1.3).
- Risco guardado como número com a versão de pesos (BR1.4); só a partir da vigente (BR1.5); valores iguais recusados (BR1.6).
- Versões imutáveis e histórico completo (BR1.7); criação idempotente (BR1.8).

### Afrouxar

- Afrouxa se qualquer campo fica menos exigente (BR2.1); contagem por modo sem excluídos e sem total (BR2.2).
- Contagem conferida no servidor, 409 com a nova (BR2.3); apertar não pede confirmação (BR2.4); vale no próximo ciclo, sem refazer o aceite do REAL (BR2.5).

### Auditoria

- Versão criada com anterior, nova e autor (BR3.1); recusas auditadas (BR3.2).

### Metas

- Janela de 30 dias a partir do primeiro convidado (BR4.1); parcela em descoberta com meta de 50% (BR4.2).
- Até 5 minutos por convidado (BR4.3); primeira ordem PAPER em até 24 horas por bot em descoberta (BR4.4).
- Identificador curto, nunca carteira (BR4.5); excluídos contam, rascunhos apagados não (BR4.6).

### Fonte e telas

- Amostra da CoinGecko pelo filtro v1 com pelo menos 1 token (BR5.1), só dados públicos (BR5.2).
- Telas: conteúdo da M9 (BR6.1), validação (BR6.2), confirmação ao afrouxar (BR6.3), metas (BR6.4), acessibilidade (BR6.5).

## 7. Mudanças de contrato

### REST (`openapi-admin.yaml`, C5)

| Rota | Resposta | Erros |
|---|---|---|
| `GET /api/v1/admin/discovery/default-filter/versions` | `{ current, riskBandLimit: { weightSetVersion, mediumMax }, versions: [ { version, rules, riskWeightSetVersion, createdBy, createdAt } ] }` | 401, 403 `FORBIDDEN_ROLE` |
| `POST /api/v1/admin/discovery/default-filter/versions` | 201 com a versão nova | 403 `FORBIDDEN_ROLE`; 409 `FILTER_VERSION_CONFLICT`, `AFFECTED_COUNT_CHANGED` (corpo com `{ paper, real }`); 422 `FILTER_INVALID`, `FILTER_BELOW_MINIMUM`, `FILTER_UNCHANGED`; 503 `RISK_WEIGHTS_UNAVAILABLE`, `AFFECTED_COUNT_UNAVAILABLE` |
| `GET /api/v1/admin/discovery/affected-bots` | `{ paper, real }` | 403; 503 `AFFECTED_COUNT_UNAVAILABLE` |
| `GET /api/v1/admin/beta-goals` | `BetaGoalsReport` (seção 3, F6), instantes em UTC e parcelas em decimal exato como texto | 403 |

`FILTER_INVALID`, `FILTER_UNCHANGED`, `RISK_WEIGHTS_UNAVAILABLE` e `AFFECTED_COUNT_UNAVAILABLE` são códigos novos em relação ao resumo de contratos, permitidos pela regra de mudanças aditivas. Os tipos do app admin são gerados do contrato, e o `check:api` do admin protege a rota.

### Interfaces Java

| Interface | Método | Dono |
|---|---|---|
| `discovery.api.DefaultFilterCommands` (C6) | `createVersion(baseVersion, rules, actor, confirmedChange)` e `history()` | U5 acrescenta ao módulo da U1 |
| `bots.api.DiscoveryUsage` (C8) | `countUsingDefaultFilter(): { paper, real }` e `creationFacts(tenants, window): [ { botId, tenantId, market, selectionKind, createdAt } ]` | U5 implementa no `bots` |
| `identity.api.FirstLogin` (C10) | `guestFirstLogins(): [ { tenantId, firstLoginAt } ]` | U5 |
| `ledger.api.PaperFirstOrder` (C10) | `firstOrderAt(botIds): { botId: instant }` | U5 |
| `riskassessment.api.RiskBandLimits` (nova) | `active(): { weightSetVersion, mediumMax }` | U5 |

Diferenças em relação ao resumo de contratos, todas aditivas: `creationFacts` recebe também as contas e devolve o modo do bot (para a BR4.4); `FirstLogin` devolve a lista dos convidados em vez de uma conta por vez (para a janela da BR4.1); `PaperFirstOrder` lê vários bots de uma vez; `RiskBandLimits` é nova, porque a leitura de pesos existente (`RiskWeightAdministration`) exige uma requisição HTTP do admin e não serve ao `discovery`.

## 8. Observabilidade

- O alerta de 24 horas sem token (AC5.3.2) já foi entregue pela U1 (`DiscoveryBotStarved` em `infra/observability/discovery-alerts.yml`).
- As contagens de exclusão, desfazer e recusa (AC5.3.3) já foram entregues pela U2.
- A U5 não acrescenta métrica nem alerta; a criação de versão fica registrada na auditoria (BR3.1).

## Sources

- `inception/units-generation/unit-of-work.md` (U5) e `unit-of-work-story-map.md` (US5.1 a US5.4).
- `inception/user-stories/stories.md` (AC5.1.1 a AC5.4.2).
- `inception/requirements-analysis/requirements.md` (FR3.2 a FR3.5, FR10.1 a FR10.6, NFR2, NFR3, NFR5, NFR6, NFR9, NFR11).
- `inception/domain-design/components.md` e `decisions.md` (ADR-005, ADR-007).
- `inception/contract-design/contract-summary.md` (C5, C6, C8, C10).
- `functional-design-questions.md` (Q1 a Q5).
- Código atual: `discovery/` (U1), `db/changelog/changes/0028-discovery-default-filter.sql` e `0029-bot-selection.sql`, `identity/infra/JdbcGuestAccountRepository.java`, `identity/domain/login/InviteAccountCreation.java`, `infra/observability/discovery-alerts.yml`.

## Assumptions & Open Questions

- Os requisitos só fixam parcela mínima para a meta de bots em descoberta (50%). As metas de 5 minutos e de primeira ordem no mesmo dia são por convidado e por bot; a parcela agregada aparece sem limite ("Sem limite definido") até o fundador fixar um. [assumption]
- A conta do convidado é criada no primeiro login assinado, no resgate do convite (`InviteAccountCreation`), então `app_user.created_at` é o primeiro login (Q1). [assumption]
- A conta do smoke só existe no perfil de teste; na mainnet, só as contas de convidado entram nas metas (Q2). [assumption]
