## Developer Code Scan Results

Varredura focada para o intent `261221-textos-legais` (escopo `express`, profundidade Minimal), feita em 2026-12-20
sobre o commit `77299966dde47461ff2b0c1556632c3d72d739db`, só por leitura de arquivos. Nenhum teste, build ou programa do
projeto foi executado. O foco é onde os textos legais vivem hoje, como são servidos, versionados, aceitos e reaceitos, e
quais fatos do produto os textos novos precisam descrever com verdade.

### Scan Coverage
- **Analyzed deeply**:
  - apps/api/src/main/resources/terms/ (v1, v2 e v3: `version.properties`, `terms.txt`, `privacy.txt`, `risk-notice.txt`, resumos e `retention.tsv`)
  - apps/api/src/main/java/com/memetrade/identity/domain/legal/ (ativação, versões, parser do texto, campos de implantação)
  - apps/api/src/main/java/com/memetrade/identity/domain/terms/ (aceite, origem do aceite, situação dos termos)
  - apps/api/src/main/java/com/memetrade/identity/domain/realterms/ (exceção do reaceite para a carteira do bot e o saque)
  - apps/api/src/main/java/com/memetrade/identity/infra/LegalCatalogReader.java
  - apps/api/src/main/java/com/memetrade/identity/infra/LegalProperties.java
  - apps/api/src/main/java/com/memetrade/identity/infra/TermsProperties.java
  - apps/api/src/main/java/com/memetrade/identity/infra/ReacceptanceProperties.java
  - apps/api/src/main/java/com/memetrade/identity/web/LegalDocumentsController.java
  - apps/api/src/main/java/com/memetrade/identity/web/TermsAcceptanceController.java
  - apps/api/src/main/java/com/memetrade/identity/web/TermsReacceptanceFilter.java
  - apps/api/src/main/java/com/memetrade/identity/web/RefreshCookie.java
  - apps/api/src/main/java/com/memetrade/privacy/domain/ (catálogo de retenção, anonimização, pedidos de titular, verificação por assinatura, prazos)
  - apps/api/src/main/resources/db/changelog/changes/0001-identity.sql
  - apps/api/src/main/resources/db/changelog/changes/0004-audit.sql
  - apps/api/src/main/resources/db/changelog/changes/0007-identity-access.sql
  - apps/api/src/main/resources/db/changelog/changes/0014-data-requests.sql
  - apps/api/src/main/resources/db/changelog/changes/0015-anonymization.sql
  - apps/web/src/features/legal/
  - apps/web/src/features/reacceptance/
  - apps/web/src/features/auth/acceptance-store.ts
  - apps/web/src/app/termos/
  - apps/web/src/app/privacidade/
  - docs/privacy/
  - docs/adr/
- **Skimmed only**:
  - apps/api/src/main/java/com/memetrade/identity/ (demais classes de login, sessão, convite, idempotência, expurgos, por nome e javadoc)
  - apps/api/src/main/java/com/memetrade/privacy/web/ e apps/api/src/main/java/com/memetrade/privacy/infra/ (rotas e propriedades)
  - apps/api/src/main/resources/db/changelog/ (demais migrações, por nome e colunas de dado pessoal)
  - apps/api/src/main/resources/application.yml (blocos `memetrade.terms`, `memetrade.legal`, `memetrade.privacy`, sessão)
  - apps/api/src/main/java/com/memetrade/marketdata/infra/coingecko/ (só a existência do adaptador real)
  - apps/api/src/test/ (nomes dos testes que fixam a v3 e o catálogo)
  - apps/web/src/features/auth/ (InviteScreen, LoginScreen: links e caixas de aceite)
  - apps/web/src/lib/theme/ e apps/web/src/lib/auth/token-store.ts (armazenamento no navegador)
  - apps/web/src/app/ (lista de rotas)
  - apps/admin/src/ (features `legal`, `data-requests`, `accounts`; rotas `/termos`, `/privacidade`, `/pedidos`)
  - docs/api/u1-legal-documents.md (checklist de abertura do beta)
  - infra/terraform/ (variáveis dos campos de implantação, região, retenção de logs)
  - .env.example (provedores de RPC e chave da Jupiter)
- **Left out**:
  - node_modules/, .next/, coverage/, target/, playwright-report/, test-results/ (saída de build, dependências e caches)
  - apps/web/src/lib/api/schema.d.ts e o equivalente do admin (tipos gerados)
  - instalação do AI-DLC (`.claude/`, `aidlc/`)

### Packages Found
- `com.memetrade.identity` — módulo do backend — Java 21 — documentos legais versionados, aceite e reaceite dos termos, login por assinatura, sessões, convites, portas de dados pessoais e de anonimização (188 arquivos).
- `com.memetrade.privacy` — módulo do backend — Java 21 — catálogo de retenção (22 linhas), pedidos de titular, verificação por assinatura, anonimização, expurgos (72 arquivos).
- `apps/web/src/features/legal` — feature do app do convidado — TypeScript/React — páginas públicas `/termos` e `/privacidade`.
- `apps/web/src/features/reacceptance` — feature do app do convidado — TypeScript/React — tela `/novo-aceite`, caixas de aceite compartilhadas com o convite, painel da situação dos termos na Conta.
- `apps/admin/src/features/legal` e `data-requests` — features do app do administrador — TypeScript/React — mesmas páginas legais e o atendimento dos pedidos de titular.

### Build System
- **Type**: Maven (wrapper) na API; pnpm nos apps web (sem mudança desde a base anterior).
- **Config Files**: `apps/api/pom.xml`, `apps/web/package.json`, `apps/admin/package.json`.
- **Build Dependencies**: os textos legais são recursos de classpath da API (`classpath:terms/`), lidos uma vez na subida; os apps web leem a API pela origem interna `API_INTERNAL_ORIGIN` no servidor do Next.js.

### APIs Discovered
- REST público — `LegalDocumentsController` — 3 rotas sem sessão: `GET /api/v1/legal/current`, `GET /api/v1/legal/versions`, `GET /api/v1/legal/versions/{version}` (cache público de 300 s com ETag, limite de 60 pedidos por IP e minuto).
- REST do convidado — `TermsAcceptanceController` — `POST /api/v1/terms/acceptances` (corpo só com `version`, `Idempotency-Key`).
- REST do convidado — `DataRequestController` — `GET/POST /api/v1/privacy/requests`, `GET /api/v1/privacy/requests/{requestId}`.
- REST do administrador — `AdminDataRequestController` e `AdminAnonymizationController` — 8 rotas sob `/api/v1/admin/privacy/requests` (lista, registro por e-mail, detalhe, transições, verificação, confirmação, resposta enviada, anonimização).
- Filtro — `TermsReacceptanceFilter` — `403 TERMS_REACCEPTANCE_REQUIRED` para o convidado sem aceite da versão vigente efetiva, fora dos prefixos permitidos e da exceção do REAL.

### Frameworks & Libraries
- Spring Boot 3 (web, JDBC, Liquibase) — base da API, sem mudança.
- Next.js App Router com renderização no servidor — páginas legais montadas no servidor.
- Nenhuma biblioteca nova é necessária para trocar os textos: eles são arquivos `.txt` e `.tsv` em UTF-8.

### Test Coverage
- **Test Directories**: `apps/api/src/test/java/com/memetrade/identity/` (inclui `TermsV3ContentTest`, `TermsCatalogActivationTest`, `CurrentTermsActivationTest`, `TermsV3ReacceptanceTest`, `TermsV3RealRoutesTest`, `LegalDocumentsControllerViewTest`), `apps/api/src/test/java/com/memetrade/privacy/` (inclui `RetentionConformanceTest`, anonimização e pedidos), `apps/web/src/features/legal/*.test.tsx`, `apps/web/src/features/reacceptance/*.test.tsx`.
- **Test Frameworks**: JUnit 5, Testcontainers, Jest com Testing Library, Playwright.
- **Coverage Config**: presente (JaCoCo 80% e Jest 80%), sem mudança.

### Code Quality Indicators
- **Linting**: Spotless (palantir) na API; ESLint e Prettier nos apps.
- **CI/CD**: workflows `ci` e `security` (sem mudança; só o responsável os altera).
- **Documentation**: javadoc farto nas classes legais e de privacidade, com as regras (BR/NFR) citadas; `docs/api/u1-legal-documents.md` traz o checklist de abertura do beta; `docs/privacy/u2-retencao-e-auditoria.md` descreve a auditoria sem carteira completa.

### Technical Debt Signals
- `apps/web/src/features/legal/LegalDocument.tsx` (linha 97 a 100) mostra sempre a faixa `legalMessages.paperNotice` ("Ambiente de testes PAPER: todas as operações do beta são simuladas e nenhuma usa dinheiro real"), mesmo com a v3, que descreve o REAL; o `apps/admin/src/features/legal/messages.ts` tem a mesma faixa.
- As mensagens das páginas legais usam a marca "MemeTrade Analytics" (`legalMessages.brand`) e os textos v3 também, enquanto a moldura do app usa "MemeTrade" desde o intent `261213-canvas-fidelity`.
- A v3 registra `legalReviewedBy=Assessoria jurídica do projeto` (genérico, por escolha do responsável) e a v1 começa com "Versão provisória, pendente de revisão jurídica".
- `TermsV3ContentTest` fixa trechos do texto da v3; uma v4 pede um teste equivalente. `LegalTextContentTest` e `TermsProhibitedTermsTest` (`apps/api/src/test/java/com/memetrade/identity/infra/`) conferem toda versão do catálogo.

## Handoff Summary
- **Intent-relevant finding**: os textos legais vivem no catálogo `apps/api/src/main/resources/terms/vN/` (uma pasta imutável por versão) e não no frontend. Hoje há três versões: v1 (legacy, só PAPER, marcada "Versão provisória, pendente de revisão jurídica"), v2 (rascunho nunca publicado, sem revisão registrada) e v3 (`current=true`, vigente desde 2026-11-20, com termos, aviso de risco, política de privacidade, dois resumos e a tabela de retenção de 22 linhas; `terms/v3/version.properties`). A v3 já é um texto completo, escrito pelo projeto e aprovado pelo responsável, e não um espaço reservado. Faltam nela, porém, peças que um texto pronto para o lançamento costuma ter: identificação do controlador (nome, CNPJ, endereço), lei e foro, idade mínima explícita, limitação de responsabilidade, suspensão e encerramento de conta, propriedade intelectual, a lista completa dos direitos do titular (inclusive portabilidade e reclamação à ANPD) e os operadores nomeados (AWS, CoinGecko, Jupiter, provedores de RPC). A API ativa um texto novo só quando ele é uma pasta nova (`terms/v4/`) com `legalReviewedAt` e `legalReviewedBy`, `effectiveAt` já vencido e, em produção, os três campos de implantação preenchidos (`LegalActivation.java`, `DeploymentFields.java`).
- **Risks / follow-up**: (1) Em produção, `MEMETRADE_LEGAL_REQUIRE_PUBLISHABLE=true` (`infra/terraform/main.tf:466`). Com algum dos três campos de implantação vazio (`MEMETRADE_LEGAL_STORAGE_LOCATION`, `MEMETRADE_LEGAL_INTERNATIONAL_TRANSFER`, `MEMETRADE_LEGAL_DPO_EMAIL`), a v3 ou a v4 deixa de ser publicável e a API volta para a v1 legacy, só PAPER e provisória. (2) O `retention.tsv` de toda versão não legacy precisa ser igual, linha por linha, ao `RetentionCatalog` (`RetentionConformanceTest`). Mudar um prazo é mudar o código e o texto juntos. (3) Os resumos precisam de 5 a 7 tópicos; cada texto não legacy começa com um título `## `, tem no máximo 200 KB e a versão inteira no máximo 100 seções (`LegalTextParser`, `LegalCatalogReader`). (4) Publicar a v4 liga a trava de novo aceite para todo convidado (403 `TERMS_REACCEPTANCE_REQUIRED`), menos as rotas permitidas (`/api/v1/legal/`, `/api/v1/terms/acceptances`, `/api/v1/account`, `/api/v1/auth/logout`, `/api/v1/auth/refresh`, `/api/v1/privacy/`) e a exceção do REAL (`GET /api/v1/real/bot-wallet` e as rotas de saque). (5) Os textos precisam descrever com verdade: o único cookie é o `mt_refresh` (HttpOnly, Secure, SameSite=Strict, renovação de 8 h, sessão de no máximo 12 h); há também o `localStorage` `memetrade.theme` e o `sessionStorage` `memetrade.invite.acceptance`, que a v3 não cita; a anonimização apaga o feedback da pessoa na hora (função `erase_feedback_of_user`, migração 0015); a trilha de auditoria guarda a carteira só mascarada (4+4 caracteres) e com HMAC; o pedido de titular tem prazo de 15 dias e quatro tipos (`ACCESS`, `CORRECTION`, `DELETION`, `OTHER`), sem tipo próprio de portabilidade; os retratos horários do P&L PAPER são apagados em 31 dias, dentro da linha "Bots e histórico de operações PAPER". (6) A faixa fixa "todas as operações do beta são simuladas" nas páginas legais dos dois apps contradiz o texto do REAL. (7) Os testes da API já valem para toda versão nova do catálogo: `TermsProhibitedTermsTest` e `LegalTextContentTest` passam a lista `apps/web/src/content/prohibited-terms.json` em todos os textos (a memória proíbe prometer lucro ou garantia de detecção de fraude); `LegalTextContentTest` exige na política de toda versão não legacy as âncoras `dados-que-tratamos-e-finalidade`, `base-legal`, `retencao`, `compartilhamento`, `seus-direitos-e-como-pedir`, `encarregado-de-dados`, `local-de-armazenamento-e-transferencia-internacional` e `nao-usamos-rastreamento`, as palavras "paper" e "simulad" na política e "paper" no resumo dela, e os prazos "12 meses", "180 dias", "30 dias" e "24 horas" na tabela. Renomear um desses títulos quebra o teste.
