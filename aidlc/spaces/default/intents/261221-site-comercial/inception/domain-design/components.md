# Componentes: site comercial e lista de espera

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `requirements.md` (estágio `requirements-analysis/`), `stories.md` (estágio `user-stories/`), `architecture.md` e `component-inventory.md` em `aidlc/spaces/default/codekb/eureka-trader-ai/`, `team-practices.md` (estágio `practices-discovery/`).
- Telas: `mockups.md` e `interaction-spec.md` (estágio `refined-mockups/`).
- Respostas: `domain-design-questions.md` Q1 a Q4; decisões em `decisions.md` deste estágio (ADR-001 a ADR-008).

## Catálogo

```yaml
components:
  - name: CommercialSite
    summary: Página pública estática do MemeTrade no domínio raiz, nos dois temas, com o formulário de pedido de convite.
    behaviour: >
      Gera só arquivos estáticos a partir do catálogo de textos em português. Aplica o tema guardado antes da
      primeira pintura com o script do tema copiado do app (mesma chave memetrade.theme). O formulário confere o
      e-mail (um @, texto antes e depois, domínio com ponto, sem espaço nem controle, até 254 caracteres), gera uma
      Idempotency-Key por envio, manda o pedido à API e mostra os estados enviando, recebido, erro de campo e falha
      com o foco e o anúncio definidos nas telas. O acordeão abre uma pergunta por vez, por um script da mesma
      origem; sem JavaScript, mostra todo o conteúdo e a frase no lugar do formulário. A cada abertura, manda uma
      chamada de contagem de visita com Idempotency-Key, sem repetir em caso de falha. Nunca carrega nada de
      terceiro, nunca grava cookie e nunca usa o atributo style.
    responsibilities:
      - Página única do canvas, larguras de 320 px a 1440 px, nos dois temas
      - Formulário de pedido de convite e os estados dele
      - Chamada da contagem de visitas
      - Catálogo de textos do site e cópias de tema, fontes, kit e script do tema conferidas por paridade
    depends_on:
      - component: SiteSecurityPolicy
        interaction: gera a CSP por hash e confere a saída do build
        style: sync
      - component: Waitlist
        interaction: envia o pedido de convite pela rota pública
        style: sync
      - component: SiteVisits
        interaction: conta a abertura da página pela rota pública
        style: sync
    dependents: []
    external_dependencies:
      - name: Amazon S3 e CloudFront
        kind: object-store
        purpose: servir os arquivos estáticos com a CSP no cabeçalho
    entities: []

  - name: SiteSecurityPolicy
    summary: Passo do build do site que calcula a CSP por hash e confere a saída gerada.
    behaviour: >
      Lê a saída do build, calcula o SHA-256 de cada script inline e escreve um único arquivo de CSP, lido pelo
      servidor local da fatia e pelo Terraform do CloudFront. A CSP só tem a própria origem, os hashes e, em
      connect-src, a origem da API; nunca 'unsafe-inline', 'unsafe-eval' nem origem de terceiro. A guarda falha se
      um script inline não tiver hash, se houver atributo style ou <style> sem hash, se a página apontar para
      recurso de outra origem ou se o texto do script do tema divergir do aprovado.
    responsibilities:
      - Gerar o arquivo único de CSP a partir da saída do build
      - Guarda da CSP sobre a saída do build
    depends_on: []
    dependents:
      - component: CommercialSite
        interaction: gera a CSP por hash e confere a saída do build
    external_dependencies: []
    entities:
      - name: ContentSecurityPolicy
        identifier: buildSha
        attributes: [scriptHashes, apiOrigin, directives]

  - name: Waitlist
    summary: Módulo novo da API que recebe, guarda, lista, converte em convite e apaga os pedidos de convite.
    behaviour: >
      A rota pública do pedido só existe com a configuração da trava ligada; desligada, responde como rota
      inexistente e não guarda nada. Normaliza o e-mail (pontas sem espaço, minúsculas) e guarda um pedido por
      e-mail, inclusive com envios simultâneos, sempre com a mesma resposta para não revelar quem já pediu. Exige
      Idempotency-Key pelo mecanismo comum do identity. Limita 5 pedidos por minuto por IP (contador só em memória),
      com 429 RATE_LIMITED e Retry-After; não há limite por e-mail, para não revelar quem já pediu. Soma no total
      diário só o pedido novo. Apaga em lotes, de hora em hora, os pedidos que completaram 90 dias. Para o ADMIN, lista os pedidos mais antigos primeiro, apaga um pedido à mão e emite o
      convite: numa transação própria, chama a emissão do identity e apaga o pedido; se a emissão falha, o pedido
      fica. Audita emissão e apagamento só com o identificador do pedido. Nenhum log, métrica ou erro leva e-mail,
      IP ou corpo do pedido.
    responsibilities:
      - Rota pública do pedido de convite, com CORS só da origem do site e trava por configuração
      - Pedido único por e-mail e limite por IP
      - Guarda de 90 dias e apagamento ao virar convite
      - Rotas do admin para listar, apagar e emitir convite
      - Total diário de pedidos novos e métricas do módulo
    depends_on:
      - component: Identity
        interaction: emite o convite na mesma transação e usa a idempotência comum
        style: sync
      - component: Audit
        interaction: registra a emissão e o apagamento com o identificador do pedido
        style: sync
      - component: Shared
        interaction: relógio injetável, erros ProblemDetail, limitador por IP, CORS e ordem dos filtros
        style: sync
    dependents:
      - component: CommercialSite
        interaction: envia o pedido de convite pela rota pública
      - component: AdminWaitlistScreen
        interaction: lista, apaga e emite convite pelas rotas do admin
      - component: Administration
        interaction: lê o total diário de pedidos novos
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: tabelas do pedido e do total diário, pela migração 0038
    entities:
      - name: InviteRequest
        identifier: requestId
        attributes: [requestId, normalizedEmail, requestedAt]
      - name: InviteRequestDailyTotal
        identifier: day
        attributes: [day, newRequests]

  - name: SiteVisits
    summary: Módulo novo da API que conta as aberturas da página por dia, sem dado pessoal.
    behaviour: >
      A rota pública soma uma visita no dia em UTC a cada chamada aceita, sem cookie e sem guardar IP, navegador ou
      identificador. Uma chamada cujo cabeçalho de navegador se declara robô não conta, e o cabeçalho não é
      guardado. Exige Idempotency-Key, como as demais escritas, e nunca a guarda; o site não repete a chamada. Limita 60
      chamadas por minuto por IP. Não depende da trava do pedido de convite.
    responsibilities:
      - Rota pública da contagem, com CORS só da origem do site
      - Total diário de visitas
    depends_on:
      - component: Identity
        interaction: a conferência comum da chave de repetição, sem guardá-la
        style: sync
      - component: Shared
        interaction: relógio injetável, limitador por IP, CORS e ordem dos filtros
        style: sync
    dependents:
      - component: CommercialSite
        interaction: conta a abertura da página pela rota pública
      - component: Administration
        interaction: lê o total diário de visitas
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: tabela do total diário de visitas
    entities:
      - name: SiteVisitDay
        identifier: day
        attributes: [day, visits]

  - name: Administration
    summary: Módulo existente da API para as leituras administrativas; ganha o resumo de conversão do site.
    behaviour: >
      Para o ADMIN, monta o resumo de hoje, dos últimos 7 dias e dos últimos 28 dias, em dias UTC, a partir do
      total diário de visitas e do total diário de pedidos novos. Conversão é pedidos ÷ visitas em decimal exato;
      com zero visitas, "sem dados"; acima de 100%, o valor real.
    responsibilities:
      - Resumo de visitas, pedidos e conversão por período
    depends_on:
      - component: Waitlist
        interaction: lê o total diário de pedidos novos pela interface pública
        style: sync
      - component: SiteVisits
        interaction: lê o total diário de visitas pela interface pública
        style: sync
    dependents:
      - component: AdminWaitlistScreen
        interaction: mostra o resumo no topo da lista de espera
    external_dependencies: []
    entities: []

  - name: AdminWaitlistScreen
    summary: Tela nova "Lista de espera" no apps/admin, com o resumo, a tabela e os diálogos.
    behaviour: >
      Só para o ADMIN, num item novo do menu. Mostra o resumo e a tabela de pedidos (e-mail, data, "até" a data de
      apagamento, no fuso do navegador), com carregando, vazio e erro com "Tentar de novo". "Emitir convite" usa o
      diálogo de convite de hoje com o e-mail do pedido, "Copiar e-mail" e o aviso de que o pedido sai da lista;
      depois de emitir, mostra o link uma vez e de novo o e-mail. "Apagar" pede confirmação. Mostra o e-mail como
      texto. Usa o kit do admin como está.
    responsibilities:
      - Tela, resumo, tabela e diálogos da lista de espera
      - Tipos gerados do openapi-admin.yaml
    depends_on:
      - component: Waitlist
        interaction: lista, apaga e emite convite pelas rotas do admin
        style: sync
      - component: Administration
        interaction: mostra o resumo no topo da lista de espera
        style: sync
      - component: Identity
        interaction: lista as contas ativas para o diálogo de convite
        style: sync
    dependents: []
    external_dependencies: []
    entities: []

  - name: Identity
    summary: Módulo existente da API; dono dos convites, da idempotência comum e dos textos legais versionados.
    behaviour: >
      A emissão de convite passa a poder participar da transação de quem chama, com as mesmas regras de hoje
      (conta ativa, validade de 1 hora a 30 dias, código mostrado uma vez, sem e-mail). Os textos legais ganham a
      finalidade "pedido de convite" e a frase da contagem de visitas na v4, se o advogado aprovar antes de
      2027-01-01, ou numa v5 com novo aceite. O identity não conhece a lista de espera.
    responsibilities:
      - Emissão de convite pela interface pública
      - Idempotência comum das escritas
      - Textos legais versionados com a tabela de retenção de cada versão
    depends_on:
      - component: Audit
        interaction: audita a emissão de convite
        style: sync
      - component: Shared
        interaction: relógio, erros e filtros comuns
        style: sync
    dependents:
      - component: Waitlist
        interaction: emite o convite na mesma transação e usa a idempotência comum
      - component: SiteVisits
        interaction: usa a idempotência comum
      - component: AdminWaitlistScreen
        interaction: lista as contas ativas para o diálogo de convite
      - component: Privacy
        interaction: lê a tabela de retenção de cada versão dos textos
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: convites e chaves de idempotência
    entities:
      - name: Invite
        identifier: inviteId
        attributes: [inviteId, tenantId, expiresAt, status]
      - name: LegalTextVersion
        identifier: version
        attributes: [version, privacyPolicy, retentionTable, effectiveAt]

  - name: Privacy
    summary: Módulo existente da API; dono do catálogo de retenção e da conformidade com os textos.
    behaviour: >
      O catálogo ganha a linha do pedido de convite (90 dias, aplicada pela limpeza da lista de espera). Cada linha
      passa a dizer a partir de qual versão dos textos vale, e a conformidade compara cada versão não legacy só com
      as linhas que valem para ela, sem mudar as pastas v2 e v3.
    responsibilities:
      - Catálogo de retenção com a versão a partir da qual cada linha vale
      - Conformidade entre o catálogo e a tabela de retenção de cada versão
    depends_on:
      - component: Identity
        interaction: lê a tabela de retenção de cada versão dos textos
        style: sync
    dependents: []
    external_dependencies: []
    entities:
      - name: RetentionRule
        identifier: ruleKey
        attributes: [ruleKey, retentionPeriod, enforcer, sinceTermsVersion]
        references:
          - entity: InviteRequest
            owned_by: Waitlist
            relationship: a regra do pedido de convite fixa o prazo de 90 dias dos pedidos
          - entity: LegalTextVersion
            owned_by: Identity
            relationship: cada regra vale a partir de uma versão dos textos

  - name: Audit
    summary: Módulo existente da API; trilha de auditoria validada.
    behaviour: >
      Recebe os eventos de emissão de convite a partir de pedido e de apagamento de pedido, só com o identificador
      do pedido; o validador continua recusando dados sensíveis.
    responsibilities:
      - Trilha de auditoria dos eventos da lista de espera
    depends_on:
      - component: Shared
        interaction: relógio e erros comuns
        style: sync
    dependents:
      - component: Waitlist
        interaction: registra a emissão e o apagamento com o identificador do pedido
      - component: Identity
        interaction: audita a emissão de convite
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: saída e trilha de auditoria
    entities:
      - name: AuditEvent
        identifier: eventId
        attributes: [eventId, action, subjectRef, occurredAt]

  - name: Shared
    summary: Base comum existente da API; ganha a política de CORS das rotas do site e o limitador por IP delas.
    behaviour: >
      Registra a política de CORS das duas rotas do site antes de /api/v1/**, só com a origem do site, só os métodos
      das rotas, os cabeçalhos necessários (inclusive Idempotency-Key) e sem credenciais; nenhuma outra rota passa a
      aceitar a origem do site. Oferece o limitador por IP com contador próprio por rota, sem gravar o IP em disco,
      e as posições dos filtros antes da autenticação.
    responsibilities:
      - CORS das rotas públicas do site
      - Limitador por IP e ordem dos filtros
      - Relógio injetável e erros ProblemDetail
    depends_on: []
    dependents:
      - component: Waitlist
        interaction: relógio injetável, erros ProblemDetail, limitador por IP, CORS e ordem dos filtros
      - component: SiteVisits
        interaction: relógio injetável, limitador por IP, CORS e ordem dos filtros
      - component: Identity
        interaction: relógio, erros e filtros comuns
      - component: Audit
        interaction: relógio e erros comuns
    external_dependencies: []
    entities: []
```

## Diagrama de componentes

```mermaid
graph LR
  CommercialSite -->|gera a CSP| SiteSecurityPolicy
  CommercialSite -->|pedido de convite| Waitlist
  CommercialSite -->|conta a visita| SiteVisits
  AdminWaitlistScreen -->|lista, apaga, emite| Waitlist
  AdminWaitlistScreen -->|resumo| Administration
  AdminWaitlistScreen -->|contas ativas| Identity
  Administration -->|total de pedidos| Waitlist
  Administration -->|total de visitas| SiteVisits
  Waitlist -->|emite convite, idempotência| Identity
  Waitlist -->|auditoria| Audit
  Waitlist -->|relógio, limites, CORS| Shared
  SiteVisits -->|idempotência| Identity
  SiteVisits -->|relógio, limites, CORS| Shared
  Privacy -->|tabela de retenção por versão| Identity
  Identity -->|auditoria| Audit
  Identity -->|relógio, erros| Shared
  Audit -->|relógio, erros| Shared
```

Texto do diagrama: o site estático usa a CSP gerada no build e chama duas rotas públicas, a do pedido de convite (lista de espera) e a da contagem de visitas. A tela do admin usa a lista de espera, o resumo da administração e as contas do identity. A lista de espera emite o convite pelo identity na mesma transação e audita. A privacidade confere o catálogo de retenção com a tabela de cada versão dos textos. Não há ciclos.

## Resumo dos componentes

| Component | Purpose | Depends On | Dependents | Entities Owned |
|---|---|---|---|---|
| CommercialSite | Página pública estática com o formulário | SiteSecurityPolicy, Waitlist, SiteVisits | — | — |
| SiteSecurityPolicy | CSP por hash e guarda do build | — | CommercialSite | ContentSecurityPolicy |
| Waitlist (novo) | Pedidos de convite, limites, guarda, emissão | Identity, Audit, Shared | CommercialSite, AdminWaitlistScreen, Administration | InviteRequest, InviteRequestDailyTotal |
| SiteVisits (novo) | Contagem diária de visitas | Identity, Shared | CommercialSite, Administration | SiteVisitDay |
| Administration (existente) | Resumo de conversão | Waitlist, SiteVisits | AdminWaitlistScreen | — |
| AdminWaitlistScreen | Tela "Lista de espera" | Waitlist, Administration, Identity | — | — |
| Identity (existente) | Convites, idempotência, textos legais | Audit, Shared | Waitlist, SiteVisits, AdminWaitlistScreen, Privacy | Invite, LegalTextVersion |
| Privacy (existente) | Catálogo de retenção e conformidade | Identity | — | RetentionRule |
| Audit (existente) | Trilha de auditoria | Shared | Waitlist, Identity | AuditEvent |
| Shared (existente) | CORS, limitador por IP, relógio, erros | — | Waitlist, SiteVisits, Identity, Audit | — |

## Donos das entidades

| Entity | Owning Component | Identifier | Attributes | References |
|---|---|---|---|---|
| InviteRequest | Waitlist | requestId | requestId, normalizedEmail, requestedAt | — |
| InviteRequestDailyTotal | Waitlist | day | day, newRequests | — |
| SiteVisitDay | SiteVisits | day | day, visits | — |
| ContentSecurityPolicy | SiteSecurityPolicy | buildSha | scriptHashes, apiOrigin, directives | — |
| Invite | Identity | inviteId | inviteId, tenantId, expiresAt, status | — |
| LegalTextVersion | Identity | version | version, privacyPolicy, retentionTable, effectiveAt | — |
| RetentionRule | Privacy | ruleKey | ruleKey, retentionPeriod, enforcer, sinceTermsVersion | InviteRequest (Waitlist), LegalTextVersion (Identity) |
| AuditEvent | Audit | eventId | eventId, action, subjectRef, occurredAt | — |

O contador por IP fica só na memória da API e não é entidade.

## Dependências externas

| Component | Dependency | Kind | Purpose |
|---|---|---|---|
| CommercialSite | Amazon S3 e CloudFront | object-store | Servir os arquivos estáticos com a CSP no cabeçalho |
| Waitlist | PostgreSQL | database | Pedidos e total diário, migração 0038 |
| SiteVisits | PostgreSQL | database | Total diário de visitas |
| Identity | PostgreSQL | database | Convites e chaves de idempotência |
| Audit | PostgreSQL | database | Saída e trilha de auditoria |

## Justificativa

| Component | Por que é separado |
|---|---|
| CommercialSite | Outro app e outro ciclo de publicação (estático, S3 e CloudFront); não compartilha código de execução com o `apps/web` |
| SiteSecurityPolicy | Responsabilidade própria (segurança do build) com saída lida também pela infraestrutura; testável sozinho sobre a saída gerada |
| Waitlist | Guarda dado pessoal com prazo próprio, tem trava própria e regras de pedido único e limites; muda por motivo jurídico, não pelo resto da identidade (ADR-001) |
| SiteVisits | Sem dado pessoal e sem trava; muda por motivo de medição, não de privacidade (ADR-001) |
| Administration | Junta leituras de dois módulos sem fazer um depender do outro (ADR-008) |
| AdminWaitlistScreen | Tela do admin no padrão das features do admin |
| Identity, Privacy, Audit, Shared | Já existem; mudam só no que está descrito acima |

**Alternatives Rejected**: um módulo só do site com pedidos e visitas (Q1 B); emissão coordenada pelo identity ou por evento (Q2 B e C); detalhes em `decisions.md`.

## Assumptions & Open Questions

- [assumption] O Terraform do site e os textos prontos dos workflows não são componentes (são infraestrutura e configuração); as histórias US7.1, US7.2 e US8.1 a US8.3 ficam para o desenho da infraestrutura, a geração de código e o pipeline de CI.
- O gerador do site estático (R-01) fica para o desenho dos requisitos não funcionais; ele não muda as fronteiras acima.
- As marcas de robô do cabeçalho e o valor do alerta de recusas ficam para o desenho funcional e o dos requisitos não funcionais.
