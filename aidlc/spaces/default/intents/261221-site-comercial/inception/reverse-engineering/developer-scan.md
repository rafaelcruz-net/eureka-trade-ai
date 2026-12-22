# Varredura de código do desenvolvedor — intent `261221-site-comercial`

Varredura focada, profundidade Standard, feita só por leitura de arquivos em 2026-12-21, no commit
`cbb6f9906137a471295258ad4455a58832247c8c`. Nenhum teste, build ou programa do projeto foi executado. A base de
conhecimento existente (`aidlc/spaces/default/codekb/eureka-trader-ai/`, intent `261221-textos-legais`) estava STALE;
esta varredura cobre só as peças que o site comercial vai tocar ou reaproveitar.

## Developer Code Scan Results

### Scan Coverage
- **Analyzed deeply** (todos dentro dos caminhos do snapshot; o bloco Scope of Analysis do
  `reverse-engineering-timestamp.md` lista os arquivos exatos lidos dentro destas pastas):
  - apps/web/src/middleware.ts (CSP com nonce, cabeçalhos, `isPrivatePage`, matcher)
  - apps/web/next.config.ts
  - apps/web/src/app/ (layout com fontes locais e `ThemeScript`, `globals.css`, `theme.css`, rotas do app)
  - apps/web/src/lib/theme/ (script do tema de texto fixo, runtime do tema, guarda do script)
  - apps/admin/src/middleware.ts
  - apps/admin/src/features/invites/ (lista, emissão com código mostrado uma vez, revogação)
  - apps/admin/src/features/layout/ (menu `ADMIN_NAV_ITEMS`)
  - apps/admin/src/lib/api/ (cliente com `Idempotency-Key`, tipos de `openapi-admin.yaml`)
  - apps/admin/src/lib/theme/ (teste de paridade com o `apps/web`)
  - apps/admin/src/app/ (rotas `/convites`, `/pedidos`, guardas de rotas e títulos)
  - apps/api/src/main/java/com/memetrade/identity/web/ (CORS, `AuthenticationFilter`, `AdminRouteFilter`, `AdminAuthorization`, `TermsReacceptanceFilter`, `IdempotencyKeyFilter`, `ClientIpResolver`, `LegalDocumentsRateLimitFilter`, `AdminInviteController` e DTOs)
  - apps/api/src/main/java/com/memetrade/identity/domain/invite/ (códigos, validade, estados)
  - apps/api/src/main/java/com/memetrade/identity/domain/ratelimit/ (limitadores por IP)
  - apps/api/src/main/java/com/memetrade/privacy/domain/ (catálogo de retenção, `Enforcer`, conformidade, origem dos pedidos de titular)
  - apps/api/src/main/resources/application.yml (CORS, limites, reaceite, documentos legais)
  - apps/api/src/main/resources/tenancy/route-registry.yml
  - apps/api/src/main/resources/terms/v4/ (`privacy.txt`, `retention.tsv`, `version.properties`)
  - apps/api/src/main/resources/db/changelog/ (layout, numeração, último `0037`, `0014` dos pedidos de titular)
  - infra/terraform/modules/services/alb.tf (ALB, regras por host, 404 para host desconhecido)
  - infra/terraform/modules/services/web-admin.tf (serviços ECS do web e do admin)
  - infra/terraform/modules/delivery/main.tf (ECR, OIDC do GitHub, papel de implantação)
  - docs/design/site-comercial/ (README, `canvas.json`, `Main.dc.html`, `SiteEscuro.dc.html`)
  - docs/privacy/ (`u2-retencao-e-auditoria.md`)
- **Skimmed only**:
  - apps/web/src/ (restante: features, kit, shell, cliente da API; só nomes e grep)
  - apps/admin/src/ (restante: features `data-requests`, `auth`, kit)
  - apps/api/src/main/java/com/memetrade/identity/ (restante: login, sessões, expurgos, infra)
  - apps/api/src/main/java/com/memetrade/privacy/ (restante: `infra/`, `web/`)
  - apps/api/src/main/java/com/memetrade/administration/ (só a lista de pacotes e controladores; nenhum convite mora aqui)
  - infra/terraform/modules/services/ (restante: `main.tf`, `api-worker.tf`, `iam.tf`, `outputs.tf`)
  - apps/api/src/main/java/com/memetrade/shared/ (`FilterOrder`, `SecurityHeadersFilter`, `ErrorCode`, `retention/`)
  - apps/api/src/main/java/com/memetrade/scanner/web/ (`ScannerRateLimitFilter`)
  - apps/api/src/test/ (nomes e asserções de lista fechada: `RouteRegistryTest`, `U7ContractsTest`, `RetentionConformanceTest`, `RetentionEnforcerDeclarationTest`, `Migration0037IT`, `WorkflowsTest`, `GuestCorsPolicyTest`, `AdminInviteRouteIT`, ArchUnit)
  - apps/web/package.json, apps/web/eslint.config.mjs, apps/admin/package.json
  - infra/terraform/ (raiz `main.tf`, `environments/*.tfvars.example`, `tests/`, `modules/observability`, `modules/network`)
  - .github/workflows/ (lista e jobs do `ci.yml`), .github/dependabot.yml
  - docs/adr/ (lista)
- **Left out**:
  - node_modules/
  - .next/
  - coverage/
  - target/
  - playwright-report/
  - test-results/
  - tsconfig.tsbuildinfo
  - apps/web/aidlc/ e apps/admin/aidlc/
  - apps/web/src/lib/api/schema.d.ts e apps/admin/src/lib/api/schema.d.ts (tipos gerados; só a existência)
  - a instalação do AI-DLC (`.claude/`, `.agents/`, `aidlc/` e afins)

### Packages Found
- `apps/web` — app Next.js 15.5 (App Router, `output: 'standalone'`) — TypeScript — app do convidado
- `apps/admin` — app Next.js 15.5 — TypeScript — app do administrador (inclui `/convites` e `/pedidos` de titular)
- `apps/api` — Spring Boot (Maven) — Java — monólito modular; módulos `identity`, `privacy`, `administration` analisados
- `infra/terraform` — Terraform — HCL — conta `mainnet`; módulos `services` (ALB + ECS) e `delivery` (ECR + OIDC + papel de implantação)
- `docs/design/site-comercial` — canvas do Claude Design — HTML — referência visual do site comercial

### Build System
- **Type**: Maven wrapper (API), pnpm por app (sem workspace), Terraform aplicado à mão pelo fundador
- **Config Files**: `apps/api/pom.xml`, `apps/web/package.json`, `apps/admin/package.json`, `apps/web/next.config.ts`, `infra/terraform/main.tf`
- **Build Dependencies**: `apps/admin` → `apps/api/openapi/openapi-admin.yaml` (`gen:api`, `check:api`); `apps/web` → `openapi-guest.yaml`; `apps/admin/src/lib/theme/parity.test.ts` → arquivos de `apps/web/src`

### APIs Discovered
- REST público sem sessão — `identity/web` — `GET /api/v1/legal/current`, `/legal/versions`, `/legal/versions/{version}`, `GET /api/v1/invites/{code}`, `POST /api/v1/auth/{challenge,verify,refresh}`, `POST /api/v1/admin/auth/{challenge,verify,refresh}`
- REST administrativo de convites — `identity/web/AdminInviteController.java` — `GET /api/v1/admin/invites`, `POST /api/v1/admin/invites`, `POST /api/v1/admin/invites/{inviteId}/revoke`
- REST administrativo de pedidos de titular — `privacy/web/AdminDataRequestController.java` — 8 operações em `/api/v1/admin/privacy/requests/**`
- Nenhuma rota de pedido de convite, de lista de espera ou de contagem de visitas existe hoje.

### Frameworks & Libraries
- Next.js — 15.5.28 — apps web (middleware de CSP com nonce)
- React — 19.2.9
- Tailwind CSS v4 (`@tailwindcss/postcss` 4.3.5) — estilo; tema em `src/app/theme.css`
- lucide-react — 1.84.0 — ícones (menu do admin)
- Radix UI (dialog, alert-dialog, label, separator, slot) — kit `src/components/ui`
- Spring Boot + springdoc — API, OpenAPI gerado das anotações
- Liquibase — migrações SQL formatadas (`0001` a `0037`)
- Terraform AWS provider — sem CloudFront, sem bucket de site, sem ACM nem Route 53 gerenciados

### Test Coverage
- **Test Directories**: `apps/api/src/test/java/com/memetrade/**`, testes Jest ao lado do código em `apps/web/src` e `apps/admin/src`, `apps/web/e2e/`, `infra/terraform/tests/`
- **Test Frameworks**: JUnit 5, Testcontainers, ArchUnit, Jest + Testing Library, Playwright, `terraform test`
- **Coverage Config**: presente (JaCoCo 80% na API; `coverageThreshold.global.lines = 80` nos dois apps)

### Code Quality Indicators
- **Linting**: ESLint por app (`eslint.config.mjs`: `react/forbid-dom-props` proíbe `style`, `react/no-danger` com exceção única para `src/lib/theme/ThemeScript.tsx`), Prettier, Spotless na API
- **CI/CD**: `.github/workflows/{ci,security,load-test,captures}.yml`; jobs do `ci`: `backend`, `frontend`, `contract`, `smoke`, `admin`, `txsigner` (+ `e2e` no push); Dependabot para `/apps/api`, `/apps/web`, `/apps/admin`, `/` (Docker/Actions); não há job nem diretório do Dependabot para um terceiro app web
- **Documentation**: Javadoc/TSDoc denso, citando BR/NFR/intent; `docs/privacy/u2-retencao-e-auditoria.md` descreve como mudar o catálogo de retenção

### Technical Debt Signals
- `infra/terraform/environments/devnet.tfvars.example` ainda existe, embora não exista devnet (team.md, Deployment).
- `apps/admin/src/middleware.ts` mantém `style-src 'self' 'unsafe-inline'` (R-07 aceito), ao contrário do `apps/web`, que usa nonce.
- `IdempotencyKeyFilter` compara `request.getRequestURI()` cru com a lista de isentos, enquanto os demais filtros usam `RequestPaths.normalized`.
- O `retention.tsv` de toda versão não legacy (v2, v3 e v4) precisa ser igual ao `RetentionCatalog` linha a linha, mas cada pasta de versão se declara imutável ("A new text is a NEW folder").
- Os limitadores por IP guardam os contadores na memória de cada instância da API (não compartilhados entre tarefas ECS).

## Handoff Summary
- **Intent-relevant finding**: o caminho de uma rota pública nova já tem padrão no código: CORS registrado antes de `/api/v1/**` em `GuestCorsPolicy.registerLegal`/`AdminCorsPolicy.combined` (`apps/api/src/main/java/com/memetrade/identity/web/GuestCorsPolicy.java:34-45`), limite por IP com contador próprio e isenção só pelo par direto (`LegalDocumentsRateLimiter.java:47-61`, `ClientIpResolver.java:48-75`), filtro numa posição de `FilterOrder` antes da autenticação (`shared/web/FilterOrder.java`), isenção na `AuthenticationFilter.shouldNotFilter` (`AuthenticationFilter.java:63-73`) e entrada `GLOBAL` no `tenancy/route-registry.yml` (linhas 83-87). Um POST público, porém, cai no `IdempotencyKeyFilter` (exige `Idempotency-Key` UUID em todo POST sob `/api/v1/`, `IdempotencyKeyFilter.java:24-31`), o que pede preflight de CORS e impede um beacon por `navigator.sendBeacon`.
- **Risks / follow-up**:
  - A emissão de convite exige um `tenantId` ACTIVE escolhido pelo administrador e não guarda e-mail (`AdminInviteDtos.java`, `InviteService.java:61`, `Invite.java`); o código completo sai uma vez na resposta 201 e o admin monta o link `${GUEST_APP_ORIGIN}/convite/<código>` para copiar (`IssueInviteDialog.tsx:97`). Não há serviço de e-mail no projeto: o fundador envia o link à mão.
  - A política v4 (`terms/v4/privacy.txt`) tem a seção "Não usamos rastreamento" e não tem finalidade de pedido de convite nem de contagem de visitas; o `version.properties` diz que um texto novo é uma pasta nova, e a memória registra o v4 aprovado na íntegra pelo advogado em 2026-12-21. Acrescentar a finalidade e a linha de retenção de 90 dias exige decidir entre editar o v4 (e reabrir a aprovação) ou criar o v5, e mexe no `retention.tsv` de v2, v3 e v4 e no `RetentionCatalog` juntos (`RetentionConformanceTest`).
  - O canvas não tem aviso de privacidade nem caixa de aceite junto do campo de e-mail (só o aviso de maiores de 18 anos), e os links "Entrar", "Termos de uso" e "Política de privacidade" são `href="#"`.
  - A escolha de tema do app fica no `localStorage` com a chave `memetrade.theme` por origem; o site no domínio raiz não enxerga a escolha feita em `app.<domínio>`.
  - O Terraform não tem CloudFront, bucket de site, ACM nem Route 53; o certificado é a variável `certificate_arn` (região `us-east-1`) cobrindo só `api`, `app` e `admin`.
  - `/pedidos` no admin já são os pedidos de titular (LGPD); a "Lista de espera" precisa de rota e rótulo próprios para não confundir.
