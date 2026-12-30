# Pilha de tecnologia — eureka-trader-ai

Versões lidas no commit de referência. As bibliotecas com seu uso e as dependências entre pacotes estão em
[dependencies.md](dependencies.md).

## Linguagens e runtimes

| Item | Versão | Onde está fixada |
|---|---|---|
| Java | 21 | `apps/api/pom.xml` (`java.version`), enforcer exige JDK `[21,)` e Maven `[3.9,)` |
| JRE/JDK das imagens | Eclipse Temurin 21 Alpine (JDK no build, JRE no runtime), por digest | `apps/api/Dockerfile` |
| TypeScript | 5.9.3, modo `strict` | `apps/*/package.json`, `apps/*/tsconfig.json` |
| Node.js | 24 (LTS) | `.nvmrc`, `engines` `>=24 <25`, imagem `node:24-alpine` por digest |
| SQL | PostgreSQL 17 | `postgres:17-alpine` por digest em `docker-compose.yml` |
| Shell | Bash e POSIX sh | `scripts/*.sh`, `.githooks/pre-commit`, `infra/postgres/bootstrap/bootstrap.sh` |

## Backend

| Tecnologia | Versão | Uso |
|---|---|---|
| Spring Boot | 3.5.16 (parent) | Web MVC em Tomcat, validação, JDBC (`JdbcClient`), actuator |
| Tomcat | 10.1.61 (sobreposição por CVE) | Servidor HTTP |
| Liquibase | gerenciado pelo Boot | Migrações SQL formatadas, aplicadas só pelo processo `db-migrate` |
| PostgreSQL JDBC | 42.7.14 (sobreposição por CVE) | Driver |
| HikariCP | gerenciado pelo Boot | Pool fixo de 20 no `api`, 14 no `worker`, pools de 1 conexão para expurgos e para a trava do kill switch |
| springdoc-openapi (webmvc-api) | 2.8.17 | OpenAPI 3.1 por grupo (`guest`, `admin`) |
| nimbus-jose-jwt | 10.10 | Utilidades JOSE |
| ShedLock (spring, jdbc-template) | 6.10.0 | Execução única dos jobs entre instâncias |
| Resilience4j (retry, timelimiter) | 2.3.0 | Limite de tempo e novas tentativas das fontes de mercado, configurados em código |
| Micrometer + Prometheus | gerenciado pelo Boot | Métricas em `/actuator/prometheus` |
| logstash-logback-encoder | 8.1 | Logs JSON com máscara de carteira |
| Log4j API | 2.25.5 (sobreposição por CVE) | Só a ponte `log4j-to-slf4j` |
| Criptografia | JDK (`Signature.getInstance("Ed25519")`, HMAC) | Assinatura de login, token de acesso, HMAC da carteira na trilha |

Sem ORM, sem Spring Security (filtros próprios), sem fila, sem cache, sem cliente HTTP de saída, sem SDK Solana em
produção, sem KMS.

## Frontend

| Tecnologia | Versão | Uso |
|---|---|---|
| Next.js | 15.5.28 | App Router nos dois apps; `middleware.ts` com CSP por nonce |
| React / React DOM | 19.2.9 | UI |
| Wallet Standard | `@wallet-standard/app` 1.1.0, `base` 1.1.0, `features` 1.1.0, `@solana/wallet-standard-features` 1.3.0 | Descoberta de Phantom e Solflare, `connect` e `solana:signMessage` |
| openapi-typescript | 7.9.1 | Tipos gerados dos contratos |
| pnpm | 10.18.3 (`packageManager`) | Instalação a partir dos lockfiles (`--frozen-lockfile`) |
| postcss | 8.5.28 (override do pnpm) | Correção de segurança transitiva |

## Testes

| Tecnologia | Versão | Uso |
|---|---|---|
| JUnit 5 + Spring Boot Test | gerenciado pelo Boot | Unitários (`*Test`, Surefire) e integração (`*IT`, Failsafe) |
| Testcontainers (junit-jupiter, postgresql) | gerenciado pelo Boot | PostgreSQL real com as migrações da aplicação |
| ArchUnit | 1.5.1 | Fronteiras de módulo, pureza do domínio, proibições de rede, chave e ponto flutuante |
| solanaj | 1.28.0, escopo `test` | Carteira e assinatura de teste (banido em produção pelo enforcer) |
| JaCoCo | 0.8.15 | Cobertura mesclada com piso de 80% de linhas |
| Jest + jsdom | 30.2.0 | Testes dos dois apps com piso de 80% de linhas |
| Testing Library | react 16.3.0, user-event 14.6.1, jest-dom 6.10.0 | Testes de componentes |
| Playwright | 1.56.1 | Smokes e ponta a ponta |
| `node:test` | do Node 24 | Testes dos cenários de carga em `scripts/load/` |

## Qualidade e segurança

| Ferramenta | Versão | Uso |
|---|---|---|
| Spotless + palantir-java-format | 2.46.1 / 2.80.0 | Formatação Java, `format-check` no `verify` |
| maven-enforcer-plugin | gerenciado pelo Boot | Versões mínimas e dependências banidas |
| ESLint + eslint-config-next | 9.39.5 / 15.5.28 | Lint dos apps |
| Prettier | 3.6.2 | Formatação dos apps |
| Gitleaks | 8.30.1 (`.gitleaks-version`) | Pré-commit e CI |
| CodeQL | ação `github/codeql-action` v3.29.5 por SHA | SAST do Java |
| OWASP Dependency-Check | no workflow `security.yml` | Dependências Maven |
| `pnpm audit` | do pnpm | Dependências npm dos dois apps, nível `high` |
| Dependabot | — | Maven, npm (espera de 5 dias), Docker, Compose, Actions |

## Infraestrutura e entrega

| Tecnologia | Uso |
|---|---|
| Docker Compose | Ambiente local completo, só em `127.0.0.1`; sobreposição `infra/docker-compose.test.yml` |
| GitHub Actions | `ci.yml`, `security.yml`, `load-test.yml`; ações fixadas por SHA; `permissions: contents: read` |
| Ambiente | Só local (Windows); sem nuvem, região, staging nem IaC (AWS prevista no PRD) |

## Ausências relevantes para o Trading REAL

Estado de 2026-11-13: nenhuma destas peças existia no repositório: cliente Solana RPC/WebSocket, cliente da API da
Jupiter (cotação, swap, ordens condicionais), assinatura de transação, gerenciador de segredos ou KMS/HSM, fila durável,
configuração de cluster (devnet/mainnet) além da cadeia fixa `solana:mainnet` da mensagem de login.

## Tecnologia REAL nas áreas analisadas (2026-11-21)

As versões das bibliotecas acima não foram relidas nesta varredura focada. Nas áreas analisadas, o REAL usa:

| Peça | Onde | Observação |
|---|---|---|
| Cliente HTTP da Jupiter (cotação e swap) | `realexecution/infra/jupiter/JupiterClient.java`, `JupiterConfig.java` | Próprio, sem SDK |
| Montagem de transação Solana | `realexecution/domain/solana/` (`MessageBuilder`, `MessagePlan`, `WireTransaction`, `ShortVec`, `ComputeBudget`, `Ed25519Check`) | Sem SDK Solana em produção, alinhado ao `project.md` |
| Porta da API Trigger da Jupiter | `realexits/domain/TriggerPort.java`, `infra/SimulatedTriggerAdapter.java` | Só o adaptador simulado no perfil de teste até a gravação real da API |
| Fila de decisões REAL | Tabela `real_decision_request` e `DecisionConsumer` no worker | Fila durável no PostgreSQL, não um broker |
| Aritmética REAL | `long` em lamports e unidades base, `BigInteger` nas frações, `BigDecimal` de 18 casas nos preços; `bigint` no app web (`features/real/money.ts`) | Nunca ponto flutuante |
| Assinatura no navegador (modo Assinada) | `apps/web/src/features/real/sign-transaction.ts` | O navegador só assina; montagem e envio ficam no servidor |

KMS, TxSigner, RPC Solana e a configuração de cluster ficam no `botwallet` e no `apps/txsigner`, não relidos.

## Atualização de 2026-12-01 (intent `261201-bot-delete-discovery`)

As versões das bibliotecas não foram relidas nesta varredura focada (`pom.xml` e `package.json` ficaram fora). Nas
áreas relidas:

| Peça | Onde | Observação |
|---|---|---|
| Fonte de mercado real | `marketdata/infra/coingecko/` (`CoinGeckoAdapter`, `CoinGeckoHttp`, `CallBudget`) | Cliente HTTP próprio, orçamento de chamadas, circuito Resilience4j, só no worker |
| Migrações | Liquibase, `0001` a `0027` | Expand-contract; a tabela `bot` é de `0010` com `market` em `0019` |
| Configuração por flag | `memetrade.real.own-quantity-sell` (`OwnQuantitySellProperties`) | Lida uma vez na subida; mudar é uma implantação |
| Persistência | `JdbcClient` com SQL explícito, JSONB para `token_selection`, `parameters` e `draft_limits` | Sem ORM |
| Testes de arquitetura | 21 classes ArchUnit em `apps/api/src/test/java/com/memetrade/architecture/` | Inclusive `NeverSumModesArchitectureTest`, `PnlViewsArchitectureTest`, `OwnQuantityArchitectureTest` |

## Atualização de 2026-12-06 (intent `261206-frontend-redesign`)

Versões relidas em `apps/web/package.json` e `apps/admin/package.json` (commit `182af9b`). Os dois apps têm as mesmas
versões; o admin não tem as dependências de desenvolvimento do Playwright e do `pg`. As versões do backend não foram
relidas.

### Dependências de produção (lista fechada, igual nos dois apps)

| Pacote | Versão |
|---|---|
| `next` | 15.5.28 |
| `react`, `react-dom` | 19.2.9 |
| `@wallet-standard/app`, `@wallet-standard/base`, `@wallet-standard/features` | 1.1.0 |
| `@solana/wallet-standard-features` | 1.3.0 |

### Dependências de desenvolvimento

| Pacote | Versão | Apps |
|---|---|---|
| `typescript` | 5.9.3 | web, admin |
| `eslint` / `eslint-config-next` / `@eslint/eslintrc` | 9.39.5 / 15.5.28 / 3.3.1 | web, admin |
| `prettier` | 3.6.2 | web, admin |
| `jest` / `jest-environment-jsdom` | 30.2.0 | web, admin |
| `@testing-library/react` / `user-event` / `jest-dom` | 16.3.0 / 14.6.1 / 6.10.0 | web, admin |
| `@types/jest`, `@types/node`, `@types/react`, `@types/react-dom` | 30.0.0, 24.19.2, 19.2.18, 19.2.7 | web, admin |
| `openapi-typescript` | 7.9.1 | web, admin |
| `ts-node` | 10.9.2 | web, admin |
| `@playwright/test` | 1.56.1 | web |
| `pg` / `@types/pg` | 8.16.3 / 8.15.5 | web |

Sobreposições do pnpm nos dois apps: `cross-spawn` 7.1.2, `postcss` 8.5.28, `ws` 8.23.1. `packageManager`
`pnpm@10.18.3`; `engines.node` `>=24 <25`.

### Configuração de build e estilo

| Item | Estado | Observação |
|---|---|---|
| CSS | Um `globals.css` por app, importado pelo `app/layout.tsx`, com variáveis CSS e classes escritas à mão | Sem pré-processador, sem CSS Modules, sem CSS-in-JS |
| PostCSS | Sem `postcss.config.*` | O Next.js usa a sua configuração padrão |
| Tailwind CSS | Ausente | Sem `tailwind.config.*` nem diretiva `@import "tailwindcss"` |
| shadcn/ui, Radix UI, lucide-react | Ausentes | Sem `components.json`, sem `src/components/ui`, sem `cn()` |
| `clsx`, `tailwind-merge`, `class-variance-authority` | Ausentes | `className` é sempre texto literal ou montado à mão |
| Fontes | Pilha do sistema (`system-ui`, `-apple-system`, `Segoe UI`, `Roboto`, `sans-serif`) | Sem `next/font`; a CSP do web permite só `font-src 'self'` |
| Ícones | Caracteres Unicode com `aria-hidden` | Sem biblioteca de ícones nem SVG próprio |
| Next.js | `output: 'standalone'`, `poweredByHeader: false`, `reactStrictMode: true` | Imagem Docker só com o servidor mínimo |
| TypeScript | `strict`, `noUncheckedIndexedAccess`, `noImplicitOverride`, `moduleResolution: bundler`, `paths` `@/*` | Igual nos dois apps |
| Jest | `next/jest`, jsdom, `moduleNameMapper` `^@/(.*)$`, piso de 80% de linhas | O web roda também `e2e/support/*.test.ts` |
| Prettier | aspas simples, vírgula final, 100 colunas, LF | Igual nos dois apps |

## Atualização de 2026-12-10 (intent `261210-restyle-v2`)

Versões relidas em `apps/web/package.json` e `apps/admin/package.json` (commit `6dab7e7`). A tabela "Configuração de
build e estilo" de 2026-12-06 acima descreve o estado anterior ao redesenho; o atual é este. As versões do backend não
foram relidas.

### Dependências de produção (lista fechada)

| Pacote | Versão | Apps |
|---|---|---|
| `next` | 15.5.28 | web, admin |
| `react`, `react-dom` | 19.2.9 | web, admin |
| `@wallet-standard/app`, `base`, `features` | 1.1.0 | web, admin |
| `@solana/wallet-standard-features` | 1.3.0 | web, admin |
| `@radix-ui/react-dialog` | 1.3.1 | web, admin |
| `@radix-ui/react-alert-dialog` | 1.2.1 | web, admin |
| `@radix-ui/react-label` | 2.1.17 | web, admin |
| `@radix-ui/react-separator` | 1.2.0 | web, admin |
| `@radix-ui/react-slot` | 1.5.0 | web, admin |
| `class-variance-authority` | 0.7.1 | web, admin |
| `clsx` | 2.1.1 | web, admin |
| `tailwind-merge` | 3.7.2 | web, admin |
| `lucide-react` | 1.84.0 | web, admin |
| `get-nonce` | 1.0.1 | web |

### Dependências de desenvolvimento novas

| Pacote | Versão | Apps |
|---|---|---|
| `tailwindcss` | 4.3.5 | web, admin |
| `@tailwindcss/postcss` | 4.3.5 | web, admin |

As demais dependências de desenvolvimento e as sobreposições do pnpm (`cross-spawn` 7.1.2, `postcss` 8.5.28, `ws`
8.23.1) são as de 2026-12-06.

### Configuração de build e estilo

| Item | Estado | Observação |
|---|---|---|
| CSS | `src/app/globals.css` (entrada do Tailwind e camada `base` em `@apply`) e `src/app/theme.css` (tema) | Sem pré-processador, CSS Modules nem CSS-in-JS; o guard de estilos recusa declaração escrita à mão |
| PostCSS | `postcss.config.mjs` com `@tailwindcss/postcss` | Sem `tailwind.config.*`: a configuração fica no CSS |
| Tailwind CSS | v4.3.5 por `@import 'tailwindcss'` | Camadas `theme, base, components, utilities` |
| Tema | Um `:root` escuro com `color-scheme: dark` | Sem variante `dark:` nem seletor de tema; nenhuma classe `dark:` no código |
| Kit | shadcn/ui copiado em `src/components/ui` | Igual nos dois apps |
| Fontes | Inter (400, 500, 600) e JetBrains Mono (400) por `next/font/google` | Baixadas no build; `display: swap`; mock no `jest.setup.ts` |
| Ícones | `lucide-react` e símbolos Unicode nos selos | Sempre `aria-hidden` |
| Animações | 6 animações de 150 a 200 ms no `@theme` | Zeradas com `prefers-reduced-motion` |

## Atualização de 2026-12-11 (intent `261211-canvas-charts`)

- **Gráficos no web**: nenhuma biblioteca de gráfico nas dependências do `apps/web` (Next.js 15.5.28, React 19.2.9,
  Radix, `lucide-react` 1.84.0, `clsx`, `tailwind-merge`, `class-variance-authority`, wallet-standard). A lista de
  produção é fechada pelo `real-lint.test.ts`; um pacote novo exige decisão registrada do fundador. Bibliotecas comuns
  de gráfico escrevem o atributo `style`, que a CSP estrita do `apps/web` bloqueia e o ESLint proíbe.
- **Agendamento e travas**: Spring `@Scheduled` com pool contado por método (API 23, worker 31) e ShedLock
  (`JdbcTemplateLockProvider`, tabela `shedlock`).
- **Persistência**: PostgreSQL 17 com Liquibase em SQL formatado (34 changesets); séries guardariam `numeric` e
  `timestamptz`.
- **Fonte de mercado real**: CoinGecko Pro (`pro-api.coingecko.com`), só no worker, com orçamento de 250 chamadas por
  minuto e 450 000 por mês.

## Atualização de 2026-12-13 (intent `261213-canvas-fidelity`)

Conferido no commit `200ed21`; nenhuma dependência mudou desde a atualização de 2026-12-11.

- **Fontes**: arquivos WOFF2 versionados em `apps/{web,admin}/src/app/fonts/` (subconjunto latino, licença SIL OFL
  1.1 em `OFL.txt`), carregados por `next/font/local` com `display: 'swap'`: Plus Jakarta Sans 400, 600 e 700
  (`--font-plus-jakarta-sans`) e JetBrains Mono 400 e 600 (`--font-jetbrains-mono`). O `theme.css` liga as duas
  variáveis a `--font-sans` e `--font-mono` pelo `@theme`. Desde o defeito D-U1-1 do `261210-restyle-v2` nenhum módulo
  importa `next/font/google` (o build da imagem não precisa de rede para as fontes); o `font-guard.test.ts` dos dois
  apps confere isso, a lista fechada dos 5 arquivos e a igualdade byte a byte entre os apps; o `layout.test.tsx` confere
  os pesos declarados. O canvas usa também o peso 500 da Plus Jakarta Sans e da JetBrains Mono, que os apps não têm;
  sem o arquivo, o navegador usa o peso mais próximo.
- **Ícones**: `lucide-react` (na lista fechada de dependências de produção dos dois apps); o admin já usa um ícone por
  item de menu.
- **Tema**: Tailwind CSS v4 com `@custom-variant dark` ligado à classe `dark` no `<html>`; duas paletas no
  `src/app/theme.css` de cada app; raios fixos de 6, 12, 20 e 24 px; nenhum token de tamanho de fonte nem de
  espaçamento de letras no tema (o h1 e o corpo usam as classes padrão do Tailwind).
- **Backend da lista do scanner**: Spring Boot com `JdbcClient` e SQL em bloco de texto (PostgreSQL), springdoc gerando
  o `openapi-guest.yaml` das anotações `@Parameter`/`@Schema`; Micrometer (`scanner_excluded_by_unknown` e as métricas
  de variação de 24 h).
- **Carga**: Node `node:test` para os cenários de `scripts/load/`; o cenário `charts` mede a lista do scanner.

## Atualização de 2026-12-16 (intent `261216-web-canvas-fidelity`)

Relido no `apps/web/package.json` do commit `6d0ecfc`. Nenhuma dependência nova é exigida pelo intent; a fonte 500 entra
como arquivo, não como pacote.

### Dependências de produção do `apps/web` (lista fechada de 17 pacotes)

| Pacote | Versão | Uso |
|---|---|---|
| `next` | 15.5.28 | Framework (App Router, saída `standalone`, `next/font/local`, middleware) |
| `react`, `react-dom` | 19.2.9 | Interface |
| `@radix-ui/react-alert-dialog` | 1.2.1 | `AlertDialog` do kit |
| `@radix-ui/react-dialog` | 1.3.1 | `Dialog` e `Sheet` do kit |
| `@radix-ui/react-label` | 2.1.17 | `Label` do kit |
| `@radix-ui/react-separator` | 1.2.0 | `Separator` do kit |
| `@radix-ui/react-slot` | 1.5.0 | `Button asChild` |
| `class-variance-authority` | 0.7.1 | Variantes (`cva`) |
| `clsx` | 2.1.1 | `cn()` |
| `tailwind-merge` | 3.7.2 | `cn()` (desempate de classes) |
| `lucide-react` | 1.84.0 | Ícones (menu, entrada, avisos) |
| `get-nonce` | 1.0.1 | Nonce do `<style>` da trava de rolagem do Radix |
| `@wallet-standard/app`, `/base`, `/features` | 1.1.0 | Descoberta das carteiras |
| `@solana/wallet-standard-features` | 1.3.0 | Recurso de assinatura de mensagem |

### Desenvolvimento e estilo

- Tailwind CSS 4.3.5 com `@tailwindcss/postcss` 4.3.5 (`postcss.config.mjs`); `postcss` fixado em 8.5.28 pelo
  `pnpm.overrides`; sem `tailwind.config.js`.
- TypeScript 5.9.3 (`strict`), ESLint 9.39.5 com `eslint-config-next` 15.5.28, Prettier 3.6.2, Jest 30.2.0 com jsdom,
  Testing Library (`react` 16.3.0, `jest-dom` 6.10.0, `user-event` 14.6.1), Playwright 1.56.1, `openapi-typescript`
  7.9.1.
- pnpm 10.18.3, Node `>=24 <25`; imagem `node:24-alpine` fixada por digest.

### Tema e fontes de hoje

| Item | Valor |
|---|---|
| Paleta clara | `:root` com `color-scheme: light`; fundo `#f6f7f9`, texto `#0b0d12`, cartão `#ffffff`, `--primary` `#3b5bfd`, `--link` `#3047d9`, `--input` `#868c9c`, `--border` `#e6e8ee`, `--divider` `#eef0f4` |
| Paleta escura | `:root.dark` com `color-scheme: dark`; fundo `#0a0b0d`, texto `#f2f3f5`, cartão `#141519`, `--primary` `#6f86ff`, `--link` `#a9b8ff`, `--input` `#666c7a`, `--border` `#26282e` |
| Raios | `--radius-sm` 6 px, `--radius-md` 12 px, `--radius-lg` 20 px, `--radius-xl` 24 px |
| Tipografia | `--font-sans` Plus Jakarta Sans; `--font-mono` JetBrains Mono; `--text-base` 15 px com altura 1,5; `--tracking-title` −0,02em |
| Sombras | nenhuma variável; `shadow-lg` padrão do Tailwind no `Dialog` e no `Sheet` |
| Arquivos de fonte | Plus Jakarta Sans 400 (11.816 bytes), 600 (12.188), 700 (12.244); JetBrains Mono 400 (21.168), 500 (21.832), 600 (21.860); total 101.108 bytes, teto do teste 107.520 |

## Atualização de 2026-12-20 (intent `261221-textos-legais`)

Nenhuma tecnologia nova na área relida. Os textos legais são arquivos de texto puro em UTF-8 e `.properties` no
classpath da API (Spring Boot, `PathMatchingResourcePatternResolver`), lidos uma vez na subida; as páginas são
renderizadas no servidor do Next.js (App Router) dos dois apps. A assinatura de login e a verificação de identidade dos
pedidos usam Ed25519 nativo do Java com Base58 próprio. O cookie de renovação usa `ResponseCookie` do Spring
(HttpOnly, Secure, SameSite=Strict). Versões das bibliotecas: ver as seções anteriores.

## Atualização de 2026-12-21 (intent `261221-site-comercial`)

Nenhuma tecnologia nova no código; o que importa para o site comercial:

| Área | Tecnologia de hoje | Onde |
|---|---|---|
| Apps web | Next.js 15.5.28, React 19.2.9, Node 24 (`engines` `>=24 <25`), pnpm por app, `output: 'standalone'` (servidor Node, renderização por requisição por causa do nonce) | `apps/web/package.json`, `apps/web/next.config.ts`, `apps/web/src/app/layout.tsx` |
| Estilo | Tailwind CSS v4 (`@tailwindcss/postcss` 4.3.5), tema em `theme.css` ligado pelo `@theme`, `cn()` com `clsx` e `tailwind-merge` 3.7.2, `class-variance-authority` 0.7.1 | `src/app/theme.css`, `src/lib/utils.ts` |
| Fontes | WOFF2 locais por `next/font/local`: Plus Jakarta Sans 400/500/600/700 e JetBrains Mono 400/500/600, licença `OFL.txt` | `src/app/fonts/` |
| Ícones | `lucide-react` 1.84.0 | menu do admin e do web |
| CSP | nonce por requisição no middleware do Next.js; nenhuma CSP por hash existe hoje | `src/middleware.ts` dos dois apps |
| API | Spring Boot com filtros servlet (sem Spring Security), springdoc para o OpenAPI, Liquibase, PostgreSQL | `apps/api` |
| Borda na AWS | ALB com certificado ACM recebido por variável; nenhum CloudFront, S3 de site, ACM ou Route 53 gerenciado pelo Terraform | `infra/terraform/modules/services/alb.tf` |
| E-mail | nenhum (sem SES, sem JavaMail) | — |

O canvas do site comercial carrega as fontes do Google Fonts e usa estilo inline, o que o `README.md` dele diz valer
só no canvas: no código, as fontes são servidas pelo próprio site e não há `style`.

## Atualização de 2026-12-29 (intent `261229-cadastro-usuario`)

Nenhuma tecnologia nova na área do cadastro. O que importa para ele:

| Área | Tecnologia de hoje | Onde |
|---|---|---|
| Criptografia na API | HMAC-SHA-256 e SHA-256 do JDK, Ed25519 nativo; nenhuma cifra de campo e nenhuma biblioteca para isso | `J/audit/infra/WalletHasher.java`, `J/identity/domain/invite/` |
| Segredos | AWS Secrets Manager, entregues como variável de ambiente pelo ECS; 11 segredos declarados, sem valor no Terraform | `infra/terraform/modules/services/secrets.tf` |
| KMS | só para o TxSigner; a API e o worker não chamam a AWS | `infra/terraform/modules/kms/main.tf` |
| Banco | RDS PostgreSQL cifrado em repouso, 7 dias de backup | `infra/terraform/modules/data/main.tf` |
| Formulários no app | React com estado local, campos do kit do canvas e `<select>` nativo; sem biblioteca de formulário, de data, de máscara ou de países | `apps/web/src/components/ui/` |
| Validação na API | Bean Validation nos DTOs, com erro por campo sem o valor | `J/shared/error/ProblemDetailsHandler.java` |
| E-mail | nenhum (sem SES, sem JavaMail) | — |

`J/` é `apps/api/src/main/java/com/memetrade/`.
