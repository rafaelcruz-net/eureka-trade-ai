# Varredura do código: cadastro do usuário na entrada por convite

- Data: 2026-12-29
- Commit: `c468efa062f08609c47e28d707fe2576ec8a66d6` (mais as edições não commitadas de `apps/web` e `apps/site`, lidas como estão)
- Intent: `261229-cadastro-usuario`
- Tipo: varredura focada, só leitura; nenhum teste, build ou programa do projeto foi executado

Nos caminhos abaixo, `J/` é `apps/api/src/main/java/com/memetrade/` e `R/` é `apps/api/src/main/resources/`.

## Developer Code Scan Results

### Scan Coverage

- **Analyzed deeply**:
  - Entrada, login e sessão da API: `J/identity/domain/login/` (`InviteAccountCreation`, `LoginVerificationService`, `ChallengeService`, `RejectionReason`), `J/identity/domain/invite/`, `J/identity/domain/account/`, `J/identity/domain/person/`, `J/identity/domain/session/`, `J/identity/domain/terms/` (serviço e estado do aceite), `J/identity/domain/legal/` (`LegalActivation`, `LegalVersion`), `J/identity/domain/realterms/RealTermsRoutes.java`
  - Controladores e filtros de `J/identity/web/` ligados à entrada, à conta, ao convite e ao novo aceite; repositórios e semeadores de `J/identity/infra/`; `J/identity/api/`
  - `J/waitlist/` (domínio, porta e repositório), `J/privacy/domain/` (catálogo, anonimização, resumo de acesso) e `J/privacy/infra/` (montagem do resumo)
  - `J/shared/error/`, `J/shared/logging/`, `J/shared/web/FilterOrder.java`, `J/audit/` (`WalletHasher`, `AuditEventValidator`, `AuditActions`)
  - `R/application.yml`, `R/tenancy/route-registry.yml`, `R/terms/v5/`, e as migrações `0001`, `0007`, `0013`, `0015` e `0038`
  - Suporte de teste: `AuthFlow`, `TestAccounts`, `TestInvites`, `SensitiveValueScanner`, `RequiredTermsVersionTest`
  - `apps/web`: `features/auth/`, `features/reacceptance/`, `features/account/AccountScreen.tsx`, `middleware.ts`, `lib/api/client.ts`, campos do kit; specs `u3-identity-access`, `anonymization` e `reacceptance`
  - `apps/admin`: convites, lista de espera, pedidos de titular (resumo e anonimização), `AccountState`, `AdminNav`
  - `infra/terraform`: `modules/services/secrets.tf`, `modules/services/iam.tf`, `modules/kms/main.tf`, `modules/data/main.tf`, `tests/services_secrets.tftest.hcl`
  - `docs/privacy/` e as pranchetas `WebConvite`, `WebConta`, `WebNovoAceite`, `AdminConvites`, `AdminNav`, `AdminRealUsuarios` e `AdminRealUsuario`
- **Skimmed only**:
  - Testes de lista fechada da API (nomes dos casos), os demais specs de `apps/web/e2e/`, `apps/web/e2e-captures/`, `scripts/load/`
  - `apps/api/openapi/` (75 operações no contrato do convidado, 46 no do admin), `J/administration/`, `J/sitevisits/`, `J/shared/config/RuntimeSettingsGuard.java`, a migração `0039`, `infra/terraform/modules/services/api-worker.tf`
  - Telas do REAL no admin (`/real`, `/real/usuarios/[id]`)
- **Left out**:
  - `node_modules/`, `.next/`, `target/`, `coverage/`, `out/`, relatórios do Playwright, `.git/`
  - `.claude/` e `aidlc/` (instalação do próprio AI-DLC)
  - `apps/site/`, `apps/txsigner/` e os módulos de mercado, bots, ledger e P&L: fora do foco

### Packages Found

- `identity`: módulo Spring, Java. Convite, desafio e login por assinatura, sessão, aceite, conta, documentos legais, idempotência.
- `privacy`: módulo Spring, Java. Catálogo de retenção, pedidos do titular, resumo de acesso, anonimização.
- `waitlist`: módulo Spring, Java. Pedido de convite do site e a "Lista de espera" do admin.
- `administration`: módulo Spring, Java. Estado do sistema e lista de tenants para o formulário de convite.
- `audit` e `shared`: módulos Spring, Java. Trilha de auditoria, HMAC da carteira, erros, filtros, máscara de log.
- `apps/web`: aplicativo Next.js, TypeScript. Convite, login, conta, novo aceite, pedidos do titular.
- `apps/admin`: aplicativo Next.js, TypeScript. Convites, lista de espera, pedidos, REAL.
- `infra/terraform`: IaC. Segredos, papéis, KMS, RDS.

### Build System

- **Type**: Maven (wrapper) na API; pnpm nos apps web, cada um com o próprio lockfile; Terraform na infraestrutura.
- **Config Files**: `apps/api/pom.xml`, `apps/web/package.json`, `apps/admin/package.json`, `infra/terraform/`.
- **Build Dependencies**: os tipos de `apps/web` e `apps/admin` saem de `apps/api/openapi/*.yaml`. Entre módulos da API, `waitlist` depende de `identity.api`, `audit.api` e `shared`; `privacy` lê os dados da pessoa por `identity.api.PersonDataPort` e `AccountAnonymizationPort`.

### APIs Discovered

- REST do convidado, entrada:
  - `GET /api/v1/invites/{code}`: pública, 10 por minuto por IP, `no-store`; devolve estado, validade, versão e textos. Nada pessoal.
  - `POST /api/v1/auth/challenge` e `POST /api/v1/auth/verify`. O `VerifyRequest` é fechado: `walletAddress`, `message`, `signature`, `provider`, `inviteCode`, `acceptedTermsVersion`. Um campo desconhecido responde 400 com o nome do campo.
  - `POST /api/v1/auth/refresh` e `POST /api/v1/auth/logout`.
  - `GET /api/v1/account`: carteira mascarada, provedor, sessão, aceite e data de criação. Não tem nome nem e-mail.
  - `POST /api/v1/terms/acceptances`: novo aceite.
- REST do admin:
  - Convites: `GET` e `POST /api/v1/admin/invites`, mais a revogação. O corpo da emissão é só `{tenantId, expiresAt}`.
  - Lista de espera: `GET /api/v1/admin/waitlist/requests`, `GET .../summary`, `POST .../requests/{requestId}/invite` e `POST .../requests/{requestId}/delete`.
  - `GET /api/v1/admin/tenants` e `GET /api/v1/admin/real/users` (só quem tem carteira do bot).
- **Não existem**: rota que grave ou leia um cadastro; rota que liste todas as contas; rota que bloqueie ou desbloqueie uma conta; e-mail na resposta ou no pedido do convite; código de erro para e-mail divergente, CPF inválido, CPF repetido, menor de idade, cadastro pendente ou conta bloqueada.

### Frameworks & Libraries

- Java 21, Spring Boot, `JdbcClient`, Liquibase (SQL formatado), PostgreSQL: já em uso na área.
- Next.js, React, Tailwind CSS v4, kit copiado do shadcn/ui e kit do canvas: já em uso.
- Criptografia na API: só HMAC-SHA-256 e SHA-256 do JDK. Não há cifra de campo, nem biblioteca para isso, nem chamada à AWS a partir da API ou do worker.
- A lista fechada de dependências (`features/real/real-lint.test.ts`) impede pacote novo de CPF, máscara ou países sem decisão registrada do fundador.

### Test Coverage

- **Test Directories**: `apps/api/src/test/`, testes ao lado do código em `apps/web/src/` e `apps/admin/src/`, `apps/web/e2e/`, `infra/terraform/tests/`.
- **Test Frameworks**: JUnit 5, Testcontainers, ArchUnit, Jest com Testing Library, Playwright, testes nativos do Terraform.
- **Coverage Config**: presente (JaCoCo e Jest com piso de 80% de linhas).
- A área é bem coberta: há testes de verificação com convite, concorrência do convite, consulta do convite, sessão, novo aceite por rota, anonimização sem carteira restante e conformidade da retenção.
- Listas fechadas que uma rota, tabela, versão ou categoria nova quebra de propósito: `RouteRegistryTest`, `U7ContractsTest`, `GuestOpenApiContractTest`, `AdminOpenApiContractTest`, `RetentionCatalogTest` (exatamente 23 linhas), `RetentionConformanceTest`, `PrivacyRetentionConformanceTest`, `RetentionEnforcerDeclarationTest`, `TermsV5ContentTest`, `TermsV5ActivationTest`, `RequiredTermsVersionTest`, `U3ArchitectureTest`, `PrivacyArchitectureTest`, `WaitlistArchitectureTest`, `AnonymizationMigrationIT`, `MigrationsBackwardCompatIT`, os `Migration00NNIT`, `prohibited-terms.test.ts` (lista de 11 catálogos) e `services_secrets.tftest.hcl` (conjunto exato de segredos por contêiner).

### Code Quality Indicators

- **Linting**: ESLint e Prettier nos apps; Spotless na API; ArchUnit nas fronteiras.
- **CI/CD**: `.github/workflows/` (fora do foco; do responsável do projeto).
- **Documentation**: comentários de classe detalhados, com a regra de origem; `docs/privacy/` e `docs/api/` acompanham o código.

### Technical Debt Signals

- **Bloqueio de conta pela metade**: `app_user.status` aceita `DISABLED` (`changes/0001-identity.sql`), e o login e cada requisição autenticada o respeitam, mas nenhum código de produção grava esse valor. Os dados da pessoa tratam `DISABLED` como ativo.
- **Texto da anonimização em dois lugares**: a resposta fixa de exclusão está em `AnonymizationService` e repetida em `apps/admin/src/lib/i18n/messages.ts:481`.
- **Normalizador de e-mail dentro da `waitlist`**: `J/waitlist/domain/EmailAddress.java`. O módulo `identity` não pode usá-lo sem quebrar a fronteira.
- **O validador da auditoria e a máscara de log só conhecem carteiras e segredos** (`J/audit/domain/AuditEventValidator.java`, `J/shared/logging/`): CPF, e-mail e nome passam.

## Handoff Summary

- **Intent-relevant finding**: a conta nasce numa única transação, em `J/identity/domain/login/InviteAccountCreation.java`, depois da assinatura: trava o convite, cria a conta e a carteira, marca o convite como usado, grava o aceite, audita e abre a sessão. É o lugar natural para gravar o cadastro junto. O dado que a regra "mesmo e-mail do convite" exige não existe: a tabela `invite` (`changes/0007-identity-access.sql`) não tem e-mail, a emissão direta não o pede, e a emissão pela lista de espera apaga o pedido, e com ele o e-mail, antes de criar o convite (`J/waitlist/domain/WaitlistAdministration.java`).

### O que existe e serve de base

1. A trava do novo aceite (`J/identity/web/TermsReacceptanceFilter.java`) e as rotas do REAL que ela libera (`RealTermsRoutes`: leitura da carteira do bot e saques). É o modelo pronto para uma trava de "cadastro pendente". No app, `ReacceptanceRedirect` e `/novo-aceite` fazem o mesmo papel.
2. O padrão para duas pessoas concorrendo pelo mesmo valor único: `LoginVerificationService.rejectAfterRollback`, usado hoje para a carteira. Serve para o CPF repetido.
3. O HMAC com chave por variável de ambiente (`WalletHasher`), com verificação na subida. Serve de modelo para o índice do CPF, não para a cifra.
4. O catálogo legal por versão: um texto novo é uma pasta `R/terms/v6/`, que passa a valer pela data e só com a revisão jurídica registrada.
5. No kit do app: `CanvasField` com rótulo, ajuda e erro, `CanvasInput`, `StepPills` e as classes do `<select>` nativo.

### O que não existe hoje

1. Nome, e-mail, país, data de nascimento ou CPF da conta, em tabela, rota ou tela.
2. E-mail no convite, nos dois caminhos de emissão, e quem usou o convite na lista do admin.
3. Cifra de campo na API e a chave para isso; a API não tem permissão no KMS, que é só do TxSigner.
4. Trava de "cadastro pendente", e um código de erro para ela.
5. Lista de usuários no admin (rota, tela, item de menu) e a ação de bloquear.
6. Campo de data, lista de países e campo com máscara no kit do app.
7. Prancheta do canvas para o formulário "Seus dados", para o "completar cadastro" e para a tela de usuários do admin. Já existe um título "Seus dados" na tela Conta, com outro conteúdo.

- **Risks / follow-up**:
  1. **Bloqueio contra saque**: bloquear por `status = 'DISABLED'` corta também a sessão, a leitura da carteira do bot e o saque do REAL. Isso contraria a regra do projeto de que o saque fica disponível a qualquer momento. O bloqueio precisa de um estado próprio ou de uma exceção decidida pelo fundador.
  2. **E-mail do pedido e política**: a política v5 e a regra do projeto mandam apagar o pedido quando ele vira convite. Guardar o e-mail no convite é um dado novo, com prazo próprio no catálogo de retenção e no texto da v6.
  3. **Convites já emitidos** não têm e-mail. Falta decidir se são revogados ou se valem sem a conferência.
  4. **CPF único com CPF cifrado**: a cifra com valor aleatório não permite índice único. Será preciso também um HMAC do CPF com chave própria; sem chave, um CPF se descobre por tentativa. São segredos novos em `secrets.tf`, `iam.tf`, `api-worker.tf`, no teste de conjunto exato, no `application.yml` e nas composições locais. A troca de 90 dias dos segredos de hoje não serve para essas chaves sem um plano de recifragem.
  5. **Cópias do dado**: a resposta de `ADMIN_INVITE_ISSUE` fica em `idempotency_record` por 24 horas; o resumo de acesso fica em JSON puro no pedido do titular por 12 meses; os backups do RDS guardam até 30 dias (a cópia contínua, 7; a diária, 30). CPF e nome entrariam nesses três lugares se forem postos nas respostas de hoje.
  6. **Anonimização**: a ordem de `AnonymizationService`, a resposta fixa de exclusão e os testes `NoWalletAddressAfterAnonymizationIT` e `AnonymizationNoWalletLeftIT` precisam conhecer o cadastro, inclusive o CPF e o e-mail do convite usado.
  7. **Resposta que revela**: "este CPF já tem conta" confirma que uma pessoa usa o produto. O texto e o código da recusa pedem decisão. A recusa por menor de idade também não deve guardar os dados enviados.
  8. **Política v6**: a versão nova obriga o novo aceite de todos, exige mover `memetrade.real.required-terms-version` junto (`RequiredTermsVersionTest`) e pede nova aprovação do advogado. A versão é escolhida na subida da API; uma API no ar não troca sozinha.
  9. **Testes e semeadores**: 106 arquivos de teste da API usam `AuthFlow`, `TestAccounts` ou `TestInvites`. `SmokeAccountSeeder` e `SmokeInviteSeeder` criam conta e convites sem cadastro nem e-mail. Com o cadastro obrigatório, os specs que entram com a conta do smoke param na trava se o semeador não gravar o cadastro. Os specs `u3-identity-access` e `anonymization` criam conta por convite, e o `reacceptance` insere uma conta por SQL. Os cenários de `scripts/load/` que criam conta por SQL ou por convite também mudam.
  10. **Formulário no navegador**: as marcas do aceite ficam no `sessionStorage`; os dados do formulário só podem ficar na memória da tela. Recarregar a página, ou sair para instalar a carteira, apaga o que foi digitado.
  11. **Rota nova no app** precisa entrar em `isPrivatePage` (`apps/web/src/middleware.ts`), que põe o `no-store`.
  12. **Próxima migração livre**: `0040`. As linhas são aditivas, com `--rollback` e um `Migration0040IT`.
