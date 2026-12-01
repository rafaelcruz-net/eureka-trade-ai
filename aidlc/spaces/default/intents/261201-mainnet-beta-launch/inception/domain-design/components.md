# Componentes — intent `261201-mainnet-beta-launch`

Conversa: português (Brasil). Estágio: Domain Design. Decisões: `domain-design-questions.md`, Q1 a Q3, com o resumo confirmado. Data: 2026-12-01.

## Sources

- `inception/requirements-analysis/requirements.md`: FR1 a FR7 (FR3.1 SP-07 e FR3.2 SP-17 são o único código novo).
- CodeKB: `architecture.md` e `component-inventory.md` em `aidlc/spaces/default/codekb/eureka-trader-ai/`.
- `inception/practices-discovery/team-practices.md`: monólito modular, fronteiras por ArchUnit, Dockerfile e workflows com regras próprias.
- Código: `identity/web/ClientIpResolver.java`, `identity/domain/ratelimit/InternalNetworks.java`, `identity/domain/invite/`, `shared/config/RuntimeSettingsGuard.java`, `apps/txsigner/.../infra/aws/ProductionChecks.java`, `application.yml` da API e do TxSigner.

O lançamento é quase todo infraestrutura (FR1, FR2, FR4, FR5): isso não é componente, é dependência dos componentes, e fica com o Infrastructure Design. Este catálogo lista só os componentes que **já existem** e que este intent toca. Nenhum componente nem entidade novo.

```yaml
components:
  - name: IdentityAccess
    summary: Login por carteira, convites e limites por IP da API (módulo identity)
    behaviour: >
      Resolve o IP real do cliente para todo limite por IP (login, consulta de convite, documentos legais).
      X-Forwarded-For só vale quando o par direto está em TRUSTED_PROXIES; a partir deste intent, TRUSTED_PROXIES
      aceita IP ou faixa CIDR (só literais de IP, sem DNS), reaproveitando InternalNetworks; uma entrada inválida
      impede a partida da API. Emite e revoga códigos de convite pela administração (já existe; sem envio automático).
    responsibilities:
      - Resolver o IP real do cliente atrás do balanceador (SP-07)
      - Aplicar os limites por IP com esse IP
      - Emitir, consultar e revogar convites
    depends_on: []
    dependents: []
    external_dependencies:
      - name: Application Load Balancer
        kind: other
        purpose: par direto das requisições na nuvem; suas subredes públicas entram em TRUSTED_PROXIES
      - name: PostgreSQL (RDS)
        kind: database
        purpose: contas, convites e contadores
    entities:
      - name: Invite
        identifier: inviteId
        attributes: [codeDigest, codeSuffix, status, issuedBy, createdAt, expiresAt, usedAt, usedByUserId, revokedAt]
  - name: ApiRuntimeSettingsGuard
    summary: Conferência das configurações da API e do worker na partida (shared.config)
    behaviour: >
      No perfil production, recusa subir quando a URL do banco não traz sslmode=verify-full com sslrootcert apontando
      para o pacote de CAs do RDS da imagem (SP-17). Nos perfis locais e de teste não exige TLS.
    responsibilities:
      - Recusar a partida de produção sem TLS verificado com o banco
    depends_on: []
    dependents: []
    external_dependencies:
      - name: PostgreSQL (RDS)
        kind: database
        purpose: conexão com TLS verify-full em produção
    entities: []
  - name: TxSignerProductionChecks
    summary: Conferências de partida do TxSigner em produção (apps/txsigner, infra.aws)
    behaviour: >
      Além das conferências que já existem, recusa subir em produção sem sslmode=verify-full e sslrootcert no banco
      do TxSigner (SP-17).
    responsibilities:
      - Recusar a partida de produção do TxSigner sem TLS verificado com o banco
    depends_on: []
    dependents: []
    external_dependencies:
      - name: PostgreSQL (RDS)
        kind: database
        purpose: esquema txsigner com TLS verify-full em produção
    entities: []
  - name: LegalDocuments
    summary: Catálogo e publicação dos documentos legais (configuração `memetrade.legal` da API)
    behaviour: >
      Em produção (MEMETRADE_LEGAL_REQUIRE_PUBLISHABLE=true) só publica com os campos de implantação preenchidos:
      armazenamento, transferência internacional e e-mail do encarregado (FR6). Sem mudança de código neste intent:
      os valores chegam por variáveis da tarefa.
    responsibilities:
      - Publicar a versão vigente dos termos e da privacidade com os campos de implantação
    depends_on: []
    dependents: []
    external_dependencies: []
    entities: []
```

## Component Diagram

```mermaid
graph LR
  IdentityAccess["IdentityAccess (IP real, limites, convites)"]
  ApiRuntimeSettingsGuard["ApiRuntimeSettingsGuard (TLS do banco, API)"]
  TxSignerProductionChecks["TxSignerProductionChecks (TLS do banco, TxSigner)"]
  LegalDocuments["LegalDocuments (campos de publicação)"]
```

Texto: quatro componentes que já existem, sem chamadas novas entre eles; cada um muda só por dentro (o diagrama não tem arestas).

## Component Summary

| Component | Purpose | Depends On | Dependents | Entities Owned |
|---|---|---|---|---|
| IdentityAccess | IP real atrás do balanceador, limites por IP, convites | — | — | Invite |
| ApiRuntimeSettingsGuard | recusa produção sem `verify-full` (API e worker) | — | — | — |
| TxSignerProductionChecks | recusa produção sem `verify-full` (TxSigner) | — | — | — |
| LegalDocuments | publicação com os campos de implantação | — | — | — |

## Entity Ownership

| Entity | Owning Component | Identifier | Attributes | References |
|---|---|---|---|---|
| Invite (já existe) | IdentityAccess | inviteId | codeDigest, codeSuffix, status, issuedBy, createdAt, expiresAt, usedAt, usedByUserId, revokedAt | — |

## External Dependencies

| Component | Dependency | Kind | Purpose |
|---|---|---|---|
| IdentityAccess | Application Load Balancer | other | par direto; subredes públicas em `TRUSTED_PROXIES` |
| IdentityAccess | PostgreSQL (RDS) | database | contas, convites e contadores |
| ApiRuntimeSettingsGuard | PostgreSQL (RDS) | database | TLS `verify-full` em produção |
| TxSignerProductionChecks | PostgreSQL (RDS) | database | TLS `verify-full` em produção |

## Rationale

| Component | Por que é um bloco próprio |
|---|---|
| IdentityAccess | dono do IP do cliente e dos limites; a regra de CIDR já mora nele (`InternalNetworks`), por isso o SP-07 fica aqui [Q1] |
| ApiRuntimeSettingsGuard | conferência de partida do processo da API e do worker; muda junto com a configuração de produção [Q3] |
| TxSignerProductionChecks | o TxSigner é outro processo, com credencial e banco próprios; a conferência dele não pode depender da API |
| LegalDocuments | a regra de publicação já existe; só recebe valores novos |

**Alternatives Rejected:** uma classe nova de CIDR no pacote compartilhado (Q1, opção B) duplicaria `InternalNetworks` e abriria dependência de outro módulo à identidade; o pacote de CAs dentro do JAR (Q2, opção B) aceitaria um certificado só e quebraria na troca de CA da AWS; TLS também no Postgres local (Q3, opção B) mudaria o Compose e a CI sem ganho para o lançamento.
