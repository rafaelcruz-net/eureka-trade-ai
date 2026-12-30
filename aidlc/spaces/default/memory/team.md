# Team-Level Rules

> This team's affirmed practices and corrections. Loaded after `org.md` as
> strict-additive guidance; contradictions with broader policy are rejected.
> Populated by the practices-discovery affirmation gate. Edit at the gate,
> not directly.

## Way of Working

- **Integration branch**: main
- **Changes reach main**: by direct push
- **Estratégia de branches**: desenvolvimento baseado em tronco (trunk-based).
  O tronco é `main`: base `main`, destino `main`. As mudanças entram direto em
  `main`, em um commit que o responsável do projeto pede. Não criamos uma
  worktree nem uma branch por Bolt. **Squash-merge** em `main` só acontece
  quando existe uma branch, ou seja, quando o responsável pediu uma. O histórico
  de `main` fica linear. `main` não tem proteção de branch.
- **CI vermelha em `main`**: como os commits entram direto, a CI roda depois do
  push e `main` pode ficar vermelha por pouco tempo. A correção vem no commit
  seguinte, antes de qualquer outra mudança. Os pontos de controle do AI-DLC e as
  implantações só usam um commit com a CI verde [Q2].
- **Nome do tronco**: renomeamos `master` para `main` antes do primeiro commit.
  Não existe ramo `master` depois disso.
- **Commits fora de Bolts**: um commit pedido fora de um Bolt vai para a branch
  atual. Só criamos branch quando pedimos.
- **Mensagens de commit**: em inglês, com prefixo do tipo (`feat:`, `fix:`,
  `test:`, `chore:`, `ci:`, `docs:`), citando a Unit ou o intent quando houver
  [Q6].
- **Cobertura da CI**: o workflow `ci` roda em todo PR, em todo push para `main`
  e à mão (`workflow_dispatch`) [Q5]:
  - `backend`: `docker compose config` das composições, `mvnw verify` da API
    (Spotless, testes de unidade e de integração, JaCoCo com piso de 80%,
    enforcer, ArchUnit) e `promtool check rules` nas regras de alerta de
    `infra/observability/`;
  - `frontend` e `admin`: lint, formatação, verificação de tipos e Jest com o
    piso de 80% de `apps/web` e `apps/admin`; o `admin` roda também `check:api`;
    o `frontend` roda também os testes `node:test` de `scripts/load/` e de
    `scripts/site/` e o build do convidado com `check:bundle` (sem código
    administrativo) [commits `e601f2e` e `af86ab7`;
    Q1, 261216-web-canvas-fidelity];
  - `site`: lint, formatação, verificação de tipos, Jest com o piso de 80% e o
    build estático de `apps/site`, com a guarda da CSP e o limite de peso da
    página [commit `2fda3ed`; Q1, 261221-site-comercial];
  - `contract`: testes de contrato do OpenAPI e `check:api` do `apps/web`;
  - `smoke`: `bash scripts/verify.sh`;
  - `txsigner`: `mvnw verify` do `apps/txsigner` (testes, JaCoCo 80%, Spotless);
  - `e2e`: só no push para `main`, depois dos sete jobs acima, roda o
    `scripts/verify.sh` de novo.
  Os workflows `load-test`, `captures` e `site-captures` são só manuais. Só o
  responsável do projeto altera os arquivos de `.github/workflows/`.
- **Workflow `captures`** [C-18, C-19; 261210-restyle-v2]: manual
  (`workflow_dispatch`), fora do `verify.sh`; tira as capturas de todas as
  telas dos dois apps em 1280 px e 360 px no Chromium, no Firefox e no WebKit
  (`apps/web/e2e-captures/`) e é a prova visual de cada ponto de controle de uma
  troca de visual. Desde o intent `261210-restyle-v2`, a suíte fotografa cada
  tela nos dois temas num só run [Q5, 261210-restyle-v2]; com os dois temas o
  run foi estimado na viabilidade em 1,5 a 2 h, e por isso o job tem
  `timeout-minutes: 180` (aplicado pelo responsável, no commit `9c55737`)
  [Q1, 261216-web-canvas-fidelity]; os runs completos de 2026-12-25 levaram de
  35 a 45 minutos. Um run por parte e um antes da publicação
  na AWS (Q7 da viabilidade). Desde o intent `261213-canvas-fidelity`, o
  `apps/admin` também é fotografado nos dois temas, num só run com o web, e a
  suíte ganha a captura do detalhe do token e a da entrada do admin; o tempo do
  primeiro run nos dois temas (fim da parte B1) fica registrado no resumo da
  Unit, e se ele passar de 180 minutos a forma de dividir o run volta ao
  responsável com o tempo medido [Q5, 261213-canvas-fidelity].
  Desde o intent `261216-web-canvas-fidelity`, a suíte aceita um filtro de
  telas (uma lista de pranchetas; sem filtro, todas as telas dos dois apps),
  que chega ao run pela entrada `screens` do disparo manual do `captures.yml`,
  para que cada parte de uma troca de visual fotografe só as próprias telas, nos
  dois temas, gravando no registro do intent em andamento [Q2,
  261216-web-canvas-fidelity]. O run da primeira parte (B1), que muda a base
  (regras de base, tema, kit e fontes), é completo: todas as telas do app e o
  `apps/admin`, para provar que o admin não mudou; da B2 em diante, só as telas
  da parte; o run do fim do intent também é completo, com o `apps/admin`
  [Q3, 261216-web-canvas-fidelity; Q4 da viabilidade; C-12, R-01, R-02, R-05].
- **Pendências da CI, com o responsável** [Q5]: melhorias decididas e ainda não
  aplicadas: as ações em Node 24 e o CodeQL v4 (texto pronto no `ci-config.md`
  do intent `261113-trading-real-bot`), `terraform fmt`, `validate` e `test` e o
  Checkov na CI. A proteção do download do Maven já foi aplicada (cache do
  wrapper, dependências baixadas antes com até três tentativas e cópia usada no
  build das imagens; commits `7a64d44`, `b810e8a` e `6d0ecfc`). O
  `WorkflowsTest` já aceita `id-token: write` só no job `deploy` do `deploy.yml`
  e no job `publish` do `site-publish.yml`; nenhum dos dois workflows existe
  ainda no repositório. O responsável acrescenta o `deploy.yml` antes da primeira implantação,
  a partir do texto pronto ajustado neste intent: só o Environment `mainnet`,
  sem a conferência do run `deploy devnet <sha>` do texto antigo
  (`cd-config.md` do intent `261113-trading-real-bot`, seção 4.4), e com o
  portão de implantação descrito em `## Deployment` [Q4, Q5, 261201].
- **Revisão**: como trabalhamos sozinhos, não há revisão por outra pessoa no dia
  a dia. Cada mudança é revisada pelo responsável do projeto nos gates de
  aprovação do AI-DLC e pelos portões automáticos da CI.
- **Hospedagem**: repositório **privado** no GitHub
  (`rafaelcruz-net/eureka-trade-ai`) desde 2026-11-21, com CI no GitHub Actions.
  Os minutos do Actions contam na cota do plano; se a cota apertar, a frequência
  dos jobs é revista com dados de consumo [Q1].
- **Repositório**: um único repositório (monorepo). Layout: `apps/web/`
  (Next.js do usuário), `apps/admin/` (Next.js da administração), `apps/site/`
  (site comercial estático), `apps/api/` (Spring Boot, módulos por pacote), `apps/txsigner/` (serviço de assinatura
  isolado), `infra/` (composições Docker de teste e do REAL,
  `infra/observability/` com as regras de alerta, `infra/terraform/` com a IaC
  da AWS), `docs/` (ADRs, anexos de contrato, privacidade, `docs/runbooks/`,
  desempenho), `scripts/` (`verify.sh`, `verify-checkpoint.sh`, carga em
  `scripts/load/`, publicação do site em `scripts/site/`),
  `security/exceptions.yml`, com `.editorconfig`, `.gitattributes` e
  `docker-compose.yml` na raiz [Q6].
- **Ferramentas de build**: Maven (wrapper) no backend e no TxSigner; pnpm nos
  três apps web, com o Node 24 LTS fixado em `.nvmrc` e em `engines`. Lockfiles
  são versionados e a CI instala a partir deles.
- **Proteção de segredos**: nenhum segredo entra no repositório. Variáveis ficam
  em `.env` local, ignorado pelo git; o repositório guarda só um `.env.example`
  sem valores. Estado e planos do Terraform e arquivos `*.tfvars` nunca entram no
  repositório. A proteção de segredos é o Gitleaks, no hook
  `.githooks/pre-commit` e no workflow `security`; a varredura de segredos do
  GitHub não existe para um repositório privado pessoal sem GitHub Advanced
  Security [Q1]. Se um segredo vazar, primeiro revogamos e trocamos o segredo,
  depois limpamos o histórico.
- **Segurança na CI**: o workflow `security` roda Gitleaks (histórico e árvore),
  CodeQL (Java e TypeScript), OWASP Dependency-Check e `pnpm audit` nos três
  apps web. Achado Crítico ou Alto bloqueia; achado Médio gera aviso. Exceções ficam
  em `security/exceptions.yml`, cada uma com justificativa, validade de no máximo
  90 dias e aprovação registrada do responsável; exceção vencida volta a
  bloquear.
- **Integridade da CI**: ações de terceiros são fixadas pelo SHA do commit, não
  por tag (o `WorkflowsTest` confere); cada workflow declara `permissions`
  mínimas (por padrão, só leitura do conteúdo); as únicas exceções previstas são
  `id-token: write` no job de implantação do `deploy.yml` e no job de publicação
  do `site-publish.yml`, que rodam num GitHub Environment. Nenhum segredo de produção fica disponível em workflows
  disparados por branch ou fork não confiável.
- **Atualização de dependências**: o Dependabot abre PRs semanais (Maven, npm dos
  três apps web, Docker, Docker Compose e GitHub Actions). Versões novas dos pacotes
  npm esperam 5 dias. Os alertas do Dependabot e as correções automáticas de
  segurança estão ligados, e as correções de segurança entram sem a espera [Q1].
- **Versões e releases**: um único tronco, sem branches de release de longa
  duração. As tags anotadas `vAAAA.MM.DD-N` em `main` marcam versões locais
  (por exemplo, `v2026.11.12-1`) [Q6].
- **Cenários de carga e linhas do `verify.sh`** [C-16, D-13, D-20;
  Q2, 261211-canvas-charts; Q5 do escopo, 261213-canvas-fidelity]: um cenário
  de carga novo entra no `load-test.yml` pelas mãos do responsável, a partir de
  um texto pronto que a geração de código entrega; o código do cenário fica em
  `scripts/load/` com o seu teste `node:test`, como os cenários de hoje. As
  linhas do `verify.sh` que acrescentam o spec de uma fatia também são do
  responsável. Os minutos do Actions do `load-test` ficam por conta do
  responsável (D-20). Nenhum workflow muda pelas mãos do AI-DLC.
- **Pendência da CI que continua, com o responsável** [C-19, C-20;
  Q1, 261216-web-canvas-fidelity]: o cenário `charts` (com as rotas de série do
  intent `261211-canvas-charts` e a busca de token do intent
  `261213-canvas-fidelity`) já está nas opções do `load-test.yml`, com limite
  de 180 minutos, e o `zz-admin-default-filter` já está no `verify.sh` (commit
  `e601f2e`); falta só o run do `charts` no SHA final, antes da publicação.
- **Pendências da CI do intent `261216-web-canvas-fidelity`, com o
  responsável** [C-12, C-16, C-17; D-01, D-02; Q4 da viabilidade;
  Q2, 261216-web-canvas-fidelity]: antes do primeiro run de parte com filtro (o run
  da parte B2), o responsável aplica no `captures.yml` o texto pronto que a
  parte B1 entrega: uma entrada `screens` no `workflow_dispatch` (lista de
  pranchetas separadas por vírgula; vazia = todas), repassada ao
  `run-captures.sh` como variável de ambiente; a variável
  `CAPTURES_RECORD_DIR` apontando para o registro do intent em andamento; e o
  passo "Collect the screenshots" lendo as capturas desse registro (hoje ele
  só copia as da pasta do intent `261206-frontend-redesign`, onde a suíte grava
  por padrão). A suíte, o `run-captures.sh` e o `README.md` de
  `apps/web/e2e-captures/` mudam pelas mãos do AI-DLC; nenhum workflow muda
  pelas mãos do AI-DLC. Os minutos do Actions dos runs do `captures` ficam por
  conta do responsável.
- **Terceiro app web: o site comercial** [Q1, 261221-site-comercial; C-01,
  C-22; I-02]: o site comercial fica em `apps/site/`, no mesmo
  repositório, com pnpm próprio (sem workspace, como os outros dois apps), o
  Node 24 LTS do `.nvmrc` e de `engines`, o `packageManager` fixado e o
  lockfile versionado. Ele gera só arquivos estáticos. A CI tem um job `site`
  no `ci` (instalação pelo lockfile, lint, formatação, verificação de tipos,
  Jest com o piso de 80%, build estático e a guarda da CSP sobre a saída do
  build); o `security` roda o `pnpm audit` do `apps/site`, e o
  Dependabot tem a entrada npm de `/apps/site`, com a mesma espera de 5 dias
  dos outros apps. O responsável aplicou os três textos prontos no commit
  `2fda3ed`; nenhum workflow muda pelas mãos do AI-DLC.
- **Pendências da CI do intent `261221-site-comercial`, com o responsável**
  [Q1, Q5, Q10, 261221-site-comercial; C-22, D-03, I-02]: já aplicados: o job
  `site` do `ci`, o `pnpm audit` do site, a entrada do Dependabot, o workflow
  manual `site-captures`, que roda a suíte de capturas própria do `apps/site`, e
  o cenário `waitlist` do `load-test` (commit `2fda3ed`), e os testes de
  `scripts/site/` e a conferência do `site-visits-alerts` (commit `af86ab7`).
  Falta só o workflow de publicação do site (`site-publish.yml`: envio ao S3 e
  invalidação do CloudFront, B5), com o texto pronto entregue, que só entra com
  a primeira publicação. O `captures.yml` não muda por
  causa do site: a tela "Lista de espera" do admin sai na suíte de hoje, pelo
  filtro de telas, e a entrada `screens` continua sendo a pendência do intent
  `261216-web-canvas-fidelity`. Nenhum workflow muda pelas mãos do AI-DLC. Os
  minutos do Actions ficam por conta do responsável.
- **Mudanças de CI e de `verify.sh` do intent `261229-cadastro-usuario`, com o
  responsável** [Q1, Q2, Q5, 261229-cadastro-usuario]: a primeira parte entrega
  os textos prontos, e o responsável os aplica no mesmo commit que põe a parte em
  `main`, porque sem eles a CI fica vermelha:
  - no `ci.yml`, passo "Compose config" do job `backend`: um valor de exemplo
    para cada chave nova que o `docker-compose.yml` passar a exigir, como já
    acontece com `MEMETRADE_AUDIT_WALLET_HMAC_KEY`;
  - no `verify.sh`: as chaves novas geradas ao acaso em cada run, a linha do
    spec novo e os valores do cadastro de teste (CPF, e-mail e nome) na busca
    final nos logs, ao lado das carteiras e dos códigos de convite.
  O `captures.yml` não muda por causa deste intent, e a entrada `screens`
  continua sendo a pendência do intent `261216-web-canvas-fidelity`. Os scripts
  `scripts/load-test.sh` e `scripts/perf-audit.sh`, que também geram as chaves do
  ambiente, mudam junto com o código. Nenhum workflow muda pelas mãos do AI-DLC.

## Walking Skeleton

- **Postura**: construímos primeiro uma fatia fina de ponta a ponta. A primeira
  Unit é a menor fatia integrada que funciona de verdade e passa por todos os
  estágios por Unit, inclusive geração de código, antes das demais.
- **Fatia do produto**: navegador → tela web (Next.js) → API (Spring Boot) → banco
  de dados (PostgreSQL), tudo subindo localmente com Docker Compose. Um adaptador
  de dados de mercado simulado alimenta uma lista mínima do scanner que exibe
  fonte, horário e `unknown` para campos ausentes. A fatia não chama fornecedor
  real (C-06) nem usa carteira real.
- **Verificação**: um único script versionado no repositório sobe o ambiente,
  espera os serviços ficarem saudáveis, roda os specs de ponta a ponta que
  atravessam a fatia inteira e devolve código de saída diferente de zero em
  qualquer falha. Esse comando é `bash scripts/verify.sh`, autorizado pelo
  responsável do projeto, e ele roda na CI (jobs `smoke` e `e2e`).
- **Verificação dos pontos de controle** [Q7; `project.md`, 2026-12-13;
  C-21, 261213-canvas-fidelity]: desde 2026-12-12, a prova de cada ponto de
  controle do AI-DLC é só o run verde do `ci` do commit (jobs `smoke` e `e2e`),
  com a árvore sem mudança fora dos registros do AI-DLC e o commit no remoto. O
  `scripts/verify-checkpoint.sh` não roda mais o `verify.sh` na máquina local,
  que não aguenta por falta de memória. Uma falha 429 do Maven Central na CI se
  resolve repetindo só o job que falhou.
- **Fatia do intent `261109-termos-lgpd`**: a página `/privacidade` servida pela
  API a partir do catálogo, com a versão vigente, e mostrada no app sem login,
  coberta por um spec de ponta a ponta. A verificação continua sendo
  `bash scripts/verify.sh`.
- **Fatia do intent `261113-trading-real-bot`**: a carteira do bot no validador
  Solana local (Unit U1 `u1-bot-wallet`, Bolt B1): navegador (tela mínima) → API →
  BotWallet → TxSigner (processo próprio, KMS simulado no ambiente local) →
  ChainWatcher → validador local → ledger REAL. O spec `e2e/real-bot-wallet`
  ativa a carteira do bot, deposita 1 SOL a partir da carteira principal de
  teste, confere o saldo, saca de volta e confirma que um saque para outro
  endereço é recusado. A carteira principal de teste é gerada só no código de
  teste. O spec roda em toda mudança e no push para `main`.
- **Fatia do intent `261121-paper-real-unico`**: a visão única com um bot PAPER e
  um bot REAL no validador Solana local: navegador (telas de Bots e de P&L) → API
  (P&L por bot nos dois modos) → ledger PAPER e ledger REAL → blocos separados
  Simulado (US$) e Real (SOL), sem total geral, com o aviso fixo no simulado. Um
  spec de ponta a ponta novo, que o responsável acrescenta ao `verify.sh`, cria
  os dois bots, faz uma compra em cada modo e confere que cada bloco mostra só o
  próprio modo e que os modos nunca são somados [Q8]. A verificação continua
  sendo `bash scripts/verify.sh`.
- **Fatia do intent `261201-mainnet-beta-launch`** [Q6, 261201]: o primeiro
  `apply` na conta `mainnet` com o REAL desligado e nenhum convidado ainda:
  navegador → hosts públicos (`app`, `api`) → balanceador → web → API → banco na
  AWS, com a fonte de mercado real (CoinGecko) e a conta do fundador entrando por
  assinatura de carteira e criando um bot PAPER. A prova é um smoke versionado
  contra os hosts da mainnet (o smoke da implantação), que devolve código
  diferente de zero em qualquer falha; o `bash scripts/verify.sh` continua sendo a
  verificação do código em toda mudança. Nenhum convite sai antes desta fatia
  verde e aprovada pelo fundador.
- **Fatia do intent `261201-bot-delete-discovery`** [Q1, 261201-bot-delete-discovery]:
  a descoberta automática no PAPER, a primeira capacidade da ordem "valor
  primeiro": navegador (assistente de criação com "Descoberta automática", sem
  mint nem regra) → API → bot PAPER → ciclo do worker com o adaptador de mercado
  simulado aplicando o filtro padrão → decisão e ordem PAPER → ledger PAPER →
  tela do bot com os filtros em uso e os tokens do último ciclo, sem token
  `unknown` e com no máximo 10 por ciclo. Um spec de ponta a ponta novo, que o
  responsável acrescenta ao `verify.sh` depois de `zz-paper-real-unico`, cobre a
  fatia; como ele faz operação PAPER na conta do smoke, a pasta leva o prefixo
  `zz-`. A exclusão, o desfazer, as partes do REAL e a tela do filtro padrão no
  admin entram depois do esqueleto aprovado. A verificação continua sendo
  `bash scripts/verify.sh`, e nenhum ambiente na nuvem participa da fatia.
- **Fatia do intent `261206-frontend-redesign`** [Q8, 261206-frontend-redesign]:
  a parte B1 do backlog no `apps/web`: o tema escuro novo, a moldura com a
  navegação (barra lateral a partir de 1280 px e menu em painel lateral abaixo
  disso), os componentes do shadcn/ui que essas telas usam e as telas entrar,
  painel e scanner com o visual novo: navegador → web (Next.js com Tailwind CSS
  v4 e shadcn/ui, sob a CSP estrita) → API → banco, com o adaptador de mercado
  simulado. A fatia prova a CSP estrita no navegador: um spec de ponta a ponta
  novo abre o Select, a dica do Radix (o ícone de cobertura do scanner) e um
  diálogo, e falha em qualquer violação de CSP. Os componentes do Radix que
  travam a rolagem (Dialog, AlertDialog, Sheet, Select, DropdownMenu) colocam um
  elemento `<style>` na página; sob a CSP estrita ele precisa do nonce da
  requisição (o middleware já o repassa em `x-nonce`), senão o navegador o
  bloqueia em silêncio, e o spec cobre esse caso. O responsável acrescenta o
  spec ao `verify.sh`; como ele só lê o scanner e o painel e não muda a conta do
  smoke, a pasta não leva o prefixo `zz-`. Os specs atuais continuam sem
  mudança. As demais telas do `apps/web`, o REAL e o `apps/admin` entram depois
  do esqueleto aprovado. A verificação continua sendo `bash scripts/verify.sh`,
  e nenhum ambiente na nuvem participa da fatia.
- **Fatia do intent `261210-restyle-v2`** [B1 do backlog; R-01, R-02;
  Q1, 261210-restyle-v2]: a base do tema no `apps/web` e as telas entrar, painel e
  scanner no visual do canvas: navegador → web (as duas paletas no arquivo de
  tema, o script do tema com o nonce da requisição no `<head>`, o botão "Tema
  escuro", Plus Jakarta Sans e JetBrains Mono, o selo de seis variantes,
  botões, campos, cartões, menu e topo) → API → banco, com o adaptador de
  mercado simulado. A fatia prova os dois riscos do intent: o tema escuro
  escolhido fica aplicado já na primeira pintura depois de recarregar, sem
  piscar o claro (R-02), sem nenhuma violação de CSP no navegador, e o
  contraste das duas paletas passa no Jest antes de qualquer tela mudar (R-01).
  Um spec de ponta a ponta novo, só de leitura (sem prefixo `zz-`, porque não
  muda a conta do smoke), troca para o tema escuro, recarrega a página, confere
  o tema escuro já na primeira pintura e falha em qualquer violação de CSP; o
  responsável o acrescenta ao `verify.sh`; os specs atuais continuam sem
  mudança. As telas do PAPER, do REAL e o `apps/admin` entram
  depois do esqueleto aprovado. A verificação continua sendo
  `bash scripts/verify.sh`, mais o run do `captures` da parte nos dois temas
  para a revisão visual do fundador, e nenhum ambiente na nuvem participa da
  fatia.
- **Fatia do intent `261211-canvas-charts`** [B1 do backlog; D-13, D-15;
  Q2, 261211-canvas-charts]: o gráfico do P&L PAPER no painel, abrindo no 1D:
  navegador → painel (`apps/web`, gráfico em SVG desenhado no app, sob a CSP
  estrita) → rota nova de leitura da série (tenant do contexto de autenticação)
  → tabela de retratos horários do P&L PAPER, preenchida pelo job novo a partir
  da marcação do `EquityMarkingJob` → banco, com o adaptador de mercado
  simulado. A fatia prova que um ponto sem preço chega ao gráfico como lacuna
  `unknown`, nunca como zero (R-04), que a série é só PAPER (R-03) e que o
  gráfico não gera violação de CSP (R-07). Para o spec não esperar uma hora, só
  o perfil de teste encurta o intervalo do job de retratos; a produção continua
  com um retrato por hora. Um spec de ponta a ponta novo, que o responsável
  acrescenta ao `verify.sh`, lê o bot PAPER que o `zz-paper-real-unico` já
  criou na conta do smoke; por depender desse estado, a pasta leva o prefixo
  `zz-` e roda depois dele (por exemplo, `zz-pnl-chart`). Os specs atuais
  continuam sem mudança. As colunas do scanner (B2), o gráfico de preço do
  detalhe (B3) e as purgas entram depois do esqueleto aprovado. A verificação
  continua sendo `bash scripts/verify.sh`, mais o run do `captures` da parte
  para a revisão visual do fundador, e nenhum ambiente na nuvem participa da
  fatia.
- **Fatia do intent `261213-canvas-fidelity`** [B1 do backlog; C-05, C-17,
  C-21, C-23; Q2, 261213-canvas-fidelity]: a base comum nos dois apps, no
  visual do canvas: navegador → entrada (painel de apresentação "Sobre o
  MemeTrade" e os links de Termos de uso e de Política de privacidade, sem a
  frase "Ao entrar, você aceita…"; o aceite explícito continua) → moldura do
  `apps/web` (h1 da tela no topo com o selo do modo, ícones do `lucide-react`
  no menu, marca "MemeTrade", h1 com peso 700, texto-base de 15 px e a
  JetBrains Mono 500) → scanner com "desconhecido" no texto da tela → API →
  banco, com o adaptador de mercado simulado. Um spec de ponta a ponta novo, só
  de leitura (sem o prefixo `zz-`, porque não muda a conta do smoke), que o
  responsável acrescenta ao `verify.sh`, abre a entrada, confere o painel e que
  os dois links abrem as páginas públicas, entra, confere o h1 no topo com o
  selo do modo e a marca "MemeTrade", confere "desconhecido" no scanner, nos
  dois temas, e falha em qualquer violação de CSP. A prova do ponto de controle
  é o run verde do `ci` do commit, mais o run do `captures` nos dois temas e a
  comparação lado a lado das pranchetas `Estilo`, `WebNav`, `WebTop` e
  `Entrar`, aprovados pelo fundador. As partes B2 a B5 (scanner e painel, o
  resto do PAPER, as telas do REAL e o `apps/admin`) entram depois do esqueleto
  aprovado, e nenhum ambiente na nuvem participa da fatia.
- **Fatia do intent `261216-web-canvas-fidelity`** [B1 do backlog; C-03,
  C-04, C-06, C-07, C-12, C-14; R-01, R-02; 261216-web-canvas-fidelity]: a
  base do `apps/web` no visual do canvas: navegador → `globals.css` só com a
  entrada do Tailwind, o tema e a base mínima (as regras de base que mudam o
  visual saem, como no admin) → `theme.css` com os valores do canvas (sombras,
  raios, pesos, tamanhos e a cor de link) → kit de `src/components/ui`
  ajustado, com paridade com o `apps/admin` (o visual do admin não muda) → a
  Plus Jakarta Sans 500 → moldura (pranchetas `WebNav` e `WebTop`) → entrada
  (`Entrar`) → API → banco, com o adaptador de mercado simulado; o guia
  `Estilo` é a referência dos valores comuns (fontes, cores, botões, selos,
  campo, cartão), conferida pelas telas da B1, sem captura própria
  [Q6, 261216-web-canvas-fidelity]. A fatia prova o risco principal
  do intent: tirar as regras de base muda todas as telas ao mesmo tempo (R-01).
  Nenhuma pasta nova de specs entra no `verify.sh`: o spec só de leitura
  `canvas-fidelity-slice` ganha casos que conferem no navegador, nos dois
  temas, que um link com aparência de botão não é sublinhado e que a página não
  tem violação de CSP; o `verify.sh` não muda [Q4, 261216-web-canvas-fidelity].
  A prova do ponto de controle é o run verde do `ci` do commit, mais um run
  completo do `captures` nos dois temas (todas as telas do web, porque a base
  alcança todas, e o `apps/admin`, para provar que ele não mudou)
  [Q3, 261216-web-canvas-fidelity], com a comparação lado a lado das capturas
  com as pranchetas entregue numa tabela por tela no resumo da Unit (captura,
  prancheta e desvios) [Q5, 261216-web-canvas-fidelity], aprovada pelo
  fundador. As partes B2 a B4 (painel e scanner, o resto do
  PAPER e as telas do REAL) entram depois do esqueleto aprovado, e nenhum
  ambiente na nuvem participa da fatia.
- **Comparação por parte numa troca de visual** [C-12, C-14, R-03;
  Q10 da captura, 261216-web-canvas-fidelity]: numa troca de visual que segue
  um canvas, cada parte fecha com o run verde do `ci` do commit e com o run do
  `captures` das telas da parte, nos dois temas, comparado lado a lado com as
  pranchetas e aprovado pelo fundador; no fim do intent, um run completo, com o
  `apps/admin`. A comparação chega ao fundador como as capturas do run e as
  pranchetas abertas por ele, com uma tabela por tela no resumo da Unit
  (captura, prancheta e desvios) [Q5, Q12, 261216-web-canvas-fidelity]. A regra de `project.md` que deixou o run do `captures` só para
  o fim valeu apenas para o intent `261213-canvas-fidelity` e não se repete:
  foi uma das causas de o app não seguir o canvas [Q9 da captura,
  261216-web-canvas-fidelity]. Só uma decisão registrada do fundador, intent a
  intent, leva o run para o fim: foi assim no `261221-site-comercial`
  (`project.md`, 2026-12-22) e é assim no `261229-cadastro-usuario`
  [Q4, 261229-cadastro-usuario].
- **Depois do esqueleto**: com o esqueleto verificado e aprovado, o framework
  oferece seguir automaticamente ou revisar cada ponto de controle. Plan
  Approval, confirmação de resumo, escolha do comando de verificação e falhas
  continuam exigindo a pessoa.
- **Fatia do intent `261221-site-comercial`** [Q3, Q4, Q5,
  261221-site-comercial; B1 do backlog; C-01 a C-09, C-13, C-14, C-23; R-01]: a página mínima do site e o
  pedido de convite de ponta a ponta: navegador → página estática do
  `apps/site` (topo e chamada principal do canvas, os dois temas com o claro na
  primeira visita e a escolha aplicada antes da primeira pintura, as fontes
  locais e a CSP por hash, sem `'unsafe-inline'`), servida localmente a partir
  da saída do build → formulário de pedido de convite → rota pública nova da
  API (CORS só para a origem do site, limite por IP, um pedido por
  e-mail) → tabela nova no banco, com a guarda de 90 dias e a limpeza. A fatia
  prova o risco principal do intent: a CSP por hash vale para a página gerada,
  sem piscar o tema e sem violação de CSP no navegador (R-01). Um spec de ponta
  a ponta novo, que o responsável acrescenta ao `verify.sh`, abre a página
  servida pelo ambiente local, confere o tema escuro na primeira pintura depois
  de recarregar e nenhuma violação de CSP, envia um e-mail de teste e confere a
  mensagem de recebido e o segundo pedido do mesmo e-mail; como ele não muda a
  conta do smoke, a pasta não leva o prefixo `zz-`. Os specs atuais continuam
  sem mudança. A prova do ponto de controle é o run verde do `ci` do commit,
  com o job `site` já aplicado pelo responsável, e a aprovação do fundador; o
  run do workflow de capturas do site (a suíte própria do `apps/site`) nos dois
  temas, comparado lado a lado com a prancheta, aconteceu uma vez só, no fim das
  implementações (`project.md`, 2026-12-22). O texto da política (B2), a "Lista
  de espera" no admin (B3), a página completa (B4), a infraestrutura na AWS (B5)
  e a contagem de visitas (B6) entram depois do esqueleto aprovado, e nenhum
  ambiente na nuvem participa da fatia.
- **Fatia do intent `261229-cadastro-usuario`** [Q1, Q2,
  261229-cadastro-usuario]: a entrada de uma pessoa nova com o cadastro, do
  convite ao banco: convite ligado a um e-mail → navegador (`/convite/<código>`)
  → formulário "Seus dados" (nome completo, e-mail, país, data de nascimento e
  CPF) guardado só na memória da tela → aceites → assinatura da carteira → API
  (conferências do cadastro no servidor) → uma única transação que cria conta,
  carteira, aceite e cadastro, com o CPF cifrado → banco → painel. A fatia prova
  os três riscos principais: o CPF nunca fica legível no banco nem nos logs; a
  conta e o cadastro nascem juntos ou não nascem; e os specs de hoje continuam
  passando com o cadastro obrigatório.
  A linha do cadastro já sai na anonimização desde esta fatia, para nenhum
  commit de `main` guardar dado pessoal fora do alcance da exclusão.
  Um spec de ponta a ponta novo (`e2e/user-registration`), que o responsável
  acrescenta ao `verify.sh`, cria o próprio convite, entra com um cadastro
  sintético, confere no banco que a linha existe e que o CPF não está legível,
  confere que um e-mail diferente do convite e uma data de menor de 18 anos são
  recusados sem criar conta nem gravar os dados, e confere a largura de 360 px e
  nenhuma violação de CSP. Como ele cria a própria conta e não muda a do smoke,
  a pasta não leva o prefixo `zz-`.
  Ficam para depois do esqueleto aprovado: a trava de cadastro pendente para
  quem já tem conta, o campo de e-mail na emissão do convite pelo admin (na fatia
  o convite com e-mail vem do semeador de teste), a tela de usuários e o
  bloqueio, a cópia dos dados, a política v6 e os segredos no Terraform. A
  verificação continua sendo `bash scripts/verify.sh`, na CI, e nenhum ambiente na
  nuvem participa da fatia.
- **Contas de teste com o cadastro obrigatório** [Q2, 261229-cadastro-usuario]:
  a trava vale também no ambiente de teste; ela nunca é desligada para um spec
  passar. O `SmokeAccountSeeder` grava um cadastro sintético para a conta do
  smoke, num passo próprio que pode rodar de novo sem duplicar, como já faz com o
  aceite; o `SmokeInviteSeeder` liga um e-mail sintético a cada convite de teste.
  Os specs que entram por convite (`u3-identity-access` e `anonymization`) passam
  a preencher o formulário, e o `reacceptance`, que cria a conta por SQL, grava
  também o cadastro. A conta sem cadastro, para provar a trava, é criada só pelo
  spec que a testa. Nos testes da API, o cadastro entra em `AuthFlow`,
  `TestAccounts` e `TestInvites`, e não em cada um dos 106 arquivos que os usam;
  os cenários de `scripts/load/` que criam conta mudam no mesmo commit.

## Testing Posture

- **Methodology**: custom
- **Ordering**: No núcleo financeiro (limites de risco, ledger, P&L, inclusive a série horária do P&L PAPER, o agrupamento do 30D em 4 h e o ponto `unknown` como lacuna, e deduplicação), na lógica de dados pessoais (anonimização, exclusão, novo aceite dos termos e expurgos, inclusive o alcance da tabela de retratos e, no pedido de convite, o pedido único por e-mail, a guarda de 90 dias e o apagamento do pedido quando ele vira convite, e, no cadastro do usuário, a idade mínima de 18 anos, os dígitos e a unicidade do CPF, a igualdade com o e-mail do convite, a cifra e o HMAC do CPF, a gravação da conta e do cadastro na mesma transação, o alcance da exclusão, da cópia dos dados e dos prazos de guarda, a trava de cadastro pendente com as rotas liberadas e o bloqueio da conta que mantém o saque), na lógica da carteira do bot, do saque e da política de assinatura do TxSigner (inclusive os estados e a idempotência das ordens REAL), na seleção de tokens da descoberta automática, nas regras de exclusão do bot (REAL só parado e sem posição aberta, recusa com fechamento pendente e apagamento de verdade só do rascunho que nunca operou) e na derivação do preço horário, da variação de 24 h e da tendência e nas purgas por retenção das séries novas escrevemos os testes antes do código a partir da regra de negócio, e em todas as demais camadas implementamos cada camada testável e, em seguida, escrevemos e executamos os testes dessa camada, inclusive na busca de token da lista do scanner [Q1, 261211-canvas-charts; Q3, 261213-canvas-fidelity; Q6, 261221-site-comercial; Q3, 261229-cadastro-usuario].
- **Methodology evidence**: decisão do responsável do projeto na entrevista
  (Q10, opção A). TDD no núcleo financeiro porque código gerado com IA tende a
  passar em testes escritos depois sobre o próprio código; com o teste escrito
  antes, ele valida o requisito e não a implementação. Test-after no restante
  (UI, adaptadores, configuração) mantém o ritmo de um desenvolvedor solo. No
  intent `261109-termos-lgpd` (Q5, opção A), a ordem de testes antes do código
  foi estendida à lógica de dados pessoais. No intent `261113-trading-real-bot`,
  o NFR8 estendeu a ordem à lógica de carteira e saque, e o plano de Bolts pediu
  os testes de ataque da política do TxSigner (B1) e os de estados e
  idempotência da execução REAL (B4) antes do código. No intent
  `261121-paper-real-unico`, o P&L REAL por bot (custo médio por bot e rateio
  das vendas sem bot) já está dentro de "P&L" no núcleo financeiro, e os
  cenários são escritos antes do código (CT-15 do registro de restrições). O
  intent `261201-mainnet-beta-launch` (escopo `infra`) não muda a metodologia: a
  decisão de não ter devnet muda onde a implantação é provada, não como os
  testes são escritos. No intent `261201-bot-delete-discovery` (Q2, opção A), a
  ordem de testes antes do código foi estendida à seleção de tokens da descoberta
  automática, porque ela decide sozinha o que um bot REAL compra (risco R1,
  aceito pelo fundador), e às regras de exclusão do bot, que protegem o
  histórico financeiro. O intent
  `261206-frontend-redesign` (escopo `mvp`) não muda a metodologia: é uma
  mudança só de visual, sem regra de negócio nem contrato novo, e fica inteira
  nas "demais camadas" (implementar a camada e, em seguida, escrever e executar
  os testes dela). O intent `261210-restyle-v2` (escopo `mvp`) também não muda
  a metodologia: é outra troca de visual, sem regra de negócio, rota nem
  contrato novo (C-15); o script do tema e o botão "Tema escuro" são camada de
  interface e seguem a mesma ordem (implementar e, em seguida, testar). No
  intent `261211-canvas-charts` (escopo `feature`), a série horária do P&L
  PAPER e o agrupamento do 30D já estão dentro de "P&L" no núcleo financeiro;
  na entrevista (Q1, opção A), o responsável estendeu a ordem de testes antes
  do código à derivação do preço
  horário, à variação de 24 h, à tendência e às purgas por retenção, porque um
  ponto sem preço que vire zero ou uma purga que apague dado dentro do prazo
  mostram ao convidado um resultado falso (R-04); as rotas, o gráfico em SVG e
  o job como encanamento seguem a ordem das demais camadas
  [Q1, 261211-canvas-charts]. O intent `261213-canvas-fidelity` (escopo `mvp`)
  não muda a metodologia: a troca de layout, tipografia e texto fica nas
  "demais camadas", e a busca de token, um filtro de leitura na lista do
  scanner sem regra financeira nem dado de cliente, também segue a ordem das
  demais camadas (implementar e, em seguida, testar), com os testes
  obrigatórios por risco listados abaixo [Q3, 261213-canvas-fidelity].
  O intent `261216-web-canvas-fidelity` (escopo `mvp`) também não muda a
  metodologia: é só visual no `apps/web`, sem regra de negócio, rota, contrato
  nem dado, e fica inteiro nas "demais camadas" (implementar a camada e, em
  seguida, escrever e executar os testes dela); as guardas de estilo, de tema e
  de fontes mudam junto com o código, por decisão registrada do responsável
  [261216-web-canvas-fidelity].
  No intent `261221-site-comercial` (escopo `mvp`; Q6, opção A), o pedido de
  convite guarda um e-mail, que é dado pessoal: o pedido único por e-mail, a
  guarda de 90 dias e o apagamento quando o pedido vira convite entram na
  lógica de dados pessoais (testes antes do código), porque um pedido que fique
  além do prazo ou sobreviva ao convite contradiz a política de privacidade; o
  site estático, a tela "Lista de espera", o CORS, o limite por IP
  e a contagem de visitas seguem a ordem das demais camadas, com os
  testes obrigatórios por risco listados abaixo [Q6, 261221-site-comercial].
  No intent `261229-cadastro-usuario` (escopo `classic`), o cadastro guarda os
  dados pessoais mais sensíveis do produto até hoje. As regras dele entram na
  lógica de dados pessoais (testes antes do código), porque um erro ali expõe um
  CPF, deixa entrar um menor de idade ou prende o dinheiro de alguém, e isso não
  aparece na tela. O formulário, as telas do admin, os controladores, a migração
  e a infraestrutura seguem a ordem das demais camadas, com os testes
  obrigatórios por risco listados abaixo [Q3, 261229-cadastro-usuario].
- **Volume de testes**: o volume do projeto continua `Comprehensive`; cada intent
  segue a Test Strategy que o próprio estado registra (o intent
  `261121-paper-real-unico` registra `Standard`; o `261201-mainnet-beta-launch`
  e o `261201-bot-delete-discovery` também registram `Standard`) [Q8]. O piso
  de cobertura abaixo é somado à estratégia e nunca a substitui. O intent
  `261206-frontend-redesign` também registra `Standard`, e o
  `261210-restyle-v2` também, e o `261211-canvas-charts` também, e o
  `261213-canvas-fidelity` também.
  O `261216-web-canvas-fidelity` também registra `Standard`.
  O `261221-site-comercial` também registra `Standard`.
  O `261229-cadastro-usuario` também registra `Standard`.
- **Piso de cobertura**: 80% de cobertura de linhas, medido separadamente no
  backend (JaCoCo, unitários e integração mesclados), no TxSigner (JaCoCo) e em
  cada app web (Jest, `coverageThreshold.global.lines = 80`). As exclusões ficam
  listadas na configuração da ferramenta, nunca decididas na hora. A ferramenta
  falha o build abaixo do piso. O piso não pode ser reduzido para fazer uma etapa
  passar.
- **Testes obrigatórios por risco**: toda mudança que toque essas áreas inclui ou
  mantém verdes os testes de:
  - isolamento entre contas (tenants), inclusive acesso a recurso de outra conta
    por ID (devolve 403 ou 404 e nunca o dado) e tarefas em segundo plano que
    também validam o tenant;
  - separação entre REAL e PAPER (saldo, ordens, ledger, posições e P&L),
    inclusive na visão única: cada bloco e cada total por modo mostram só o
    próprio modo, e os modos nunca são somados [Q8];
  - deduplicação por chave de idempotência;
  - violação de limites autorizados e controles de risco;
  - dado de mercado ausente vira `unknown`, nunca zero;
  - pausa do bot impede novas operações;
  - ledger sem edição: UPDATE ou DELETE em lançamento falha e a correção só
    acontece por lançamento compensatório;
  - P&L com cenários determinísticos de resultado conhecido, em aritmética
    decimal e unidades de token;
  - REAL desligado por padrão: com a configuração padrão (API, worker e
    TxSigner), nenhuma carteira do bot é criada, nenhum caminho assina ou envia
    transação e nenhuma assinatura é pedida ao KMS;
  - login sem reutilização de assinatura: nonce reutilizado ou assinatura
    expirada são rejeitados, e a assinatura de login não serve para autorizar
    trading;
  - a anonimização não deixa o endereço da carteira em nenhuma tabela nem log
    consultável;
  - a versão nova dos termos exige novo aceite antes de qualquer outra rota,
    **exceto** a leitura da carteira do bot (`GET /api/v1/real/bot-wallet`) e as
    rotas de saque (`/api/v1/real/bot-wallet/withdrawals` e
    `/api/v1/real/bot-wallet/withdrawals/{withdrawalId}`), que continuam
    disponíveis sem o novo aceite para o usuário sempre poder tirar o próprio
    dinheiro; o teste cobre as duas metades: as rotas da exceção respondem sem o
    novo aceite e todas as demais respondem `403 TERMS_REACCEPTANCE_REQUIRED`;
  - saque só para a carteira principal registrada: qualquer outro destino é
    recusado pela API e pelo TxSigner, e o saque continua disponível com o kill
    switch acionado, com o REAL desligado e sem a liberação vigente;
  - a política de conteúdo do TxSigner (ADR-004) recusa toda transação fora da
    lista: programa fora da lista, assinante ou pagador diferente da carteira do
    bot, destino fora da carteira do bot ou da carteira principal, saída mínima
    abaixo da cotação menos a derrapagem, troca de autoridade, fechamento de
    conta para terceiros e valor acima do teto autorizado; cada recusa registra o
    motivo;
  - uma única transação por ordem REAL: repetir a ordem com a mesma
    `Idempotency-Key`, reprocessar a decisão da fila ou repetir depois de uma
    ordem ambígua nunca gera segunda transação;
  - excluir um bot nunca altera nem apaga lançamento do ledger PAPER ou REAL, e o
    bot excluído continua nas linhas de P&L do próprio modo
    [Q3, 261201-bot-delete-discovery];
  - só o rascunho que nunca operou é apagado de verdade; qualquer outro bot é só
    marcado como excluído;
  - bot REAL só é excluído parado e sem posição aberta; nos demais estados a
    exclusão é recusada com erro de domínio auditado;
  - bot excluído não roda ciclo nem gera ordem;
  - excluir, desfazer ou listar um bot de outra conta responde 404 e nunca o
    dado;
  - a descoberta automática nunca escolhe token com campo do filtro `unknown` e
    nunca passa de 10 tokens por ciclo, no PAPER e no REAL;
  - a mudança do filtro padrão é auditada e só o papel ADMIN consegue fazê-la.
- **Defeitos**: todo defeito corrigido ganha um teste de regressão que o
  reproduz.
- **Acessibilidade**: sem portão automático de acessibilidade na CI por enquanto.
  Os critérios básicos de acessibilidade do beta definidos em `project.md`
  continuam valendo.
- **Determinismo**: relógio injetável (sem `now()` direto no domínio), seeds
  fixas e nenhum acesso de rede real nos testes; adaptadores de mercado usam
  fixtures gravadas. Testes de integração usam as mesmas migrações da aplicação
  sobre PostgreSQL real em contêiner (Testcontainers) e não dependem de estado
  compartilhado nem da ordem de execução. Fixtures nunca usam carteira, mint ou
  dados pessoais reais. No REAL, a rede é o validador Solana local (com contas
  clonadas para os swaps), o KMS é simulado no ambiente local e as respostas da
  Jupiter e do RPC usadas em testes de unidade são gravadas; nenhum teste da CI
  usa devnet, mainnet, KMS real ou chave real.
- **Ambientes de teste**: a CI roda em Linux; o desenvolvimento local é no
  Windows. O fim de linha é padronizado em LF por `.gitattributes` e
  `.editorconfig` para que os testes deem o mesmo resultado nos dois ambientes.
  **Sem devnet** [Q3, 261201]: a pré-produção é o ambiente local (Docker Compose
  com o validador Solana local e o KMS simulado), a CI e o workflow `load-test`;
  não existe ambiente de teste na nuvem além da própria mainnet, usada antes dos
  convites como descrito em `## Deployment`.
- **Frequência**: em toda mudança e no push para `main` rodam os testes de
  unidade e de integração de todas as partes (backend, TxSigner, `apps/web` e
  `apps/admin`), com o piso de cobertura, e mais o `scripts/verify.sh`. O
  `verify.sh` com todos os specs de ponta a ponta é a suíte completa; no push
  para `main` o job `e2e` roda a mesma suíte uma segunda vez, depois dos demais
  jobs verdes.
- **Testes da IaC**: os testes do Terraform (`infra/terraform/tests/`), o
  `terraform validate` e o Checkov existem e rodam à mão; levá-los para a CI é
  pendência do responsável [Q5]. Antes do primeiro `apply` da mainnet, os testes
  do Terraform rodam com as raízes já sem a conta devnet e passam
  [Q1, 261201].
- **Testes instáveis**: teste instável é tratado como defeito e nunca é ignorado
  em silêncio.
- **Ferramentas**: JUnit 5, Testcontainers, ArchUnit e JaCoCo no backend e no
  TxSigner; Jest com Testing Library nos dois apps; Playwright para ponta a ponta;
  `node:test` nos cenários de carga.
- **Desempenho**: nenhum portão de desempenho ou carga até que os requisitos não
  funcionais definam metas numéricas; o workflow `load-test` é manual. Sem a
  devnet, uma implantação na mainnet que mude código do REAL, do TxSigner ou de
  uma leitura pesada (P&L, posições) só sai com um run verde do `load-test`
  (cenário `real` ou o cenário da área) do mesmo SHA [Q4, 261201]. O portão
  vale para código do servidor (API, worker, TxSigner e as leituras pesadas);
  uma mudança só de visual nos apps web, mesmo nas telas do REAL, não o aciona
  [Q6, 261210-restyle-v2]. A busca de token do intent `261213-canvas-fidelity`
  muda a rota da lista do scanner, que é leitura pesada do servidor, e por isso
  aciona o portão (ver "Portão de carga da busca de token") [C-20, R-01;
  Q1 da viabilidade, 261213-canvas-fidelity].
- **Troca de visual nos apps web: o que não muda** [C-05, C-06, C-08, C-15;
  Q6, 261206-frontend-redesign; Q4, 261210-restyle-v2;
  Q1, 261213-canvas-fidelity]: uma troca de visual nos apps web que não segue
  um canvas aprovado pelo responsável mantém todos os specs que o `verify.sh`
  roda, sem mudança; a que segue um canvas aprovado segue o item "Troca de
  visual que segue um canvas aprovado", abaixo. A prática não fixa um
  número, porque ele muda a cada intent; cada intent registra o número medido
  no commit de partida como a sua referência [Q4, 261210-restyle-v2]. A
  referência do intent `261210-restyle-v2` é de 125 casos em 29 arquivos (27
  pastas) no `verify.sh`, no commit `6dab7e7`; ela substitui o "79 specs" do
  texto anterior e os "105 casos" da declaração do intent. O
  `zz-admin-default-filter` continua com o responsável, fora do `verify.sh`, e
  não conta nessa referência. A referência do intent `261213-canvas-fidelity`
  é de 110 casos em 31 arquivos (29 pastas) no `verify.sh`, no commit de
  partida `0367a99`, medida com `playwright test --list` sobre as pastas do
  `verify.sh`; a causa da diferença para os 125 do `6dab7e7` é apurada na parte
  B1 e levada ao responsável, e até lá vale a medida de 110 [C-06, I-04;
  Q5 do escopo, 261213-canvas-fidelity].
  Os `data-testid`, os
  atributos `data-status` e `data-deleted`, os `id` que os specs procuram, os
  papéis, os rótulos, os textos e a estrutura que os specs leem (tabelas com
  `tbody`, `tr` e `td`, título h1 por tela, diálogos com nome acessível,
  `columnheader`, `listitem`) continuam iguais. O piso de 80% do Jest continua
  em cada app, os componentes copiados para `src/components/ui` contam na
  cobertura (sem exclusão nova no `collectCoverageFrom`) e cada componente
  copiado que uma tela usa ganha testes. Os testes de contraste continuam e
  passam a ler o tema novo. Os specs que medem a rolagem lateral em 320 px e
  360 px continuam valendo. Os testes de segurança que leem o código
  (`real-lint.test.ts`, `lint-rules.test.ts`, `prohibited-terms.test.ts`,
  `guest-bundle-test.mjs`) continuam verdes, e qualquer mudança neles exige
  decisão registrada do responsável.
- **Testes Jest numa troca de visual** [Q6, 261206-frontend-redesign]: numa
  troca de visual sem canvas aprovado, os specs de ponta a ponta não mudam. Um
  teste Jest só é ajustado quando o componente novo muda a marcação que ele
  lê; o ajuste confere o mesmo comportamento, não baixa a cobertura e é listado
  no resumo da Unit.
- **Troca de visual que segue um canvas aprovado** [C-06, C-14, R-04;
  Q1, 261213-canvas-fidelity]: quando uma troca de visual segue um canvas
  (protótipo) que o responsável aprovou, os textos e os rótulos que os specs e
  os testes Jest leem mudam junto com os testes. O ajuste nunca apaga caso,
  não baixa a cobertura, confere o mesmo comportamento e é listado no resumo da
  Unit; no fim de cada parte, os casos do `verify.sh` são contados contra a
  referência do commit de partida. Continuam iguais os `data-testid`, os
  atributos `data-status`, `data-state` e `data-deleted`, os `id` que os specs
  procuram, os papéis e a estrutura (um h1 por tela, tabelas com `tbody`, `tr`
  e `td`, diálogos com nome acessível, `columnheader`, `listitem`). Os demais
  itens de "o que não muda" (piso de 80%, componentes copiados na cobertura,
  contraste, rolagem lateral em 320 px e 360 px, testes de segurança que leem o
  código) continuam valendo. O primeiro caso é o intent
  `261213-canvas-fidelity`, com o canvas da reestilização v2
  (`docs/design/reestilizacao-v2/canvas/*.dc.html`).
- **Lista fechada de dependências** [Q1, 261206-frontend-redesign]: o teste
  `features/real/real-lint.test.ts` dos dois apps (U6-NFR1.3) continua sendo
  uma lista fechada das `dependencies`. Ela passa a aceitar, pelo nome exato,
  os pacotes de interface que os apps usam (os pacotes do Radix usados,
  `lucide-react`, `clsx`, `tailwind-merge` e `class-variance-authority`); o SDK
  Solana e qualquer biblioteca de transação continuam proibidos. Um pacote novo
  de produção entra na lista só com decisão registrada do responsável.
- **Controles que os testes dirigem** [Q2, Q3, Q4, Q5, 261206-frontend-redesign]:
  - `<select>`, rádio e caixa de seleção que um spec (`selectOption`, `check()`)
    ou um teste Jest (`selectOptions`) dirige continuam elementos nativos, com o
    visual do Tailwind; o `Select`, o `RadioGroup`, o `Checkbox` e o `Switch` do
    Radix só entram onde nenhum teste dirige o campo;
  - a dica própria de `MarketValueCell` e de `RiskCell` (`role="tooltip"` filho
    da célula, escondida por `hidden`) continua, só com o visual novo; o
    `Tooltip` do Radix só entra em dicas que nenhum spec lê, como o ícone de
    cobertura do scanner;
  - o elemento do `SystemStatusPage` do admin que leva
    `data-state="known|unknown"` nunca vira componente do Radix (que escreve o
    próprio `data-state`), e um teste Jest confere esse atributo.
- **Contraste nos dois temas** [C-08, C-16, R-01; Q3, 261210-restyle-v2]:
  com duas paletas, o teste de contraste de cada app lê as duas
  (o helper `lib/theme/contrast.ts` lê hoje só o primeiro bloco `:root`, então
  a paleta escura ficaria fora de todos os testes se ele não mudar). Os mesmos
  pares e os mesmos limites valem nas duas paletas (texto 4,5:1; borda de campo
  e anel de foco 3:1), mais os pares de texto e fundo das seis variantes do
  selo e a cor de marca grafite do admin, nas duas paletas. As duas paletas
  declaram o mesmo conjunto de variáveis, e um teste confere essa igualdade. O ajuste de uma cor
  reprovada é feito no arquivo de tema e vai ao fundador.
- **Paridade do tema e do kit entre os apps** [C-02; 261210-restyle-v2]: o
  `theme.test.ts` do web continua comparando o arquivo de tema dos dois apps; a
  única diferença aceita é a cor de marca grafite do admin, listada no teste.
  O script do tema e a lógica do botão "Tema escuro", iguais nos dois apps,
  ganham a mesma comparação.
- **Script do tema** [C-03, C-10, C-11, R-02; 261210-restyle-v2]: testes Jest
  conferem que o tema claro vale na primeira visita e com valor guardado
  ausente, inválido ou ilegível (armazenamento bloqueado), que o botão troca e
  guarda a escolha e que o script leva o nonce da requisição. Um teste Jest de
  guarda, em cada app, confere que só o arquivo do script do tema usa
  `dangerouslySetInnerHTML` e que o texto do script não mudou
  [Q2, 261210-restyle-v2]. O spec novo da
  fatia confere no navegador o tema escuro aplicado na primeira pintura e
  nenhuma violação de CSP.
- **Fontes nos testes** [C-06; 261210-restyle-v2; C-05,
  261213-canvas-fidelity]: desde o defeito D-U1-1 do intent
  `261210-restyle-v2`, as fontes são arquivos WOFF2 guardados em
  `src/app/fonts/` de cada app, com a licença `OFL.txt`, e carregados por
  `next/font/local`; o `jest.setup.ts` dos dois apps simula `next/font/local`
  (o mock de `next/font/google` do texto anterior não existe mais), e o
  `font-guard.test.ts` dos dois apps falha se algum módulo voltar a importar
  `next/font/google`, se faltar um arquivo da lista fechada ou a licença, ou se
  as cópias do admin divergirem das do web. O `theme.test.ts` espera a variável
  da Plus Jakarta Sans em `--font-sans`. No intent `261213-canvas-fidelity`, a
  JetBrains Mono 500 entra nos dois apps, e a lista fechada do
  `font-guard.test.ts` e os pesos esperados pelo `layout.test.tsx` (hoje 400 e
  600 da JetBrains Mono) mudam junto. Essas são mudanças de comportamento
  decididas no canvas, não ajustes para fazer um teste passar.
- **Capturas nos dois temas** [C-18, C-20; Q5, 261210-restyle-v2]: a suíte
  `apps/web/e2e-captures/` tira cada tela nos dois temas num só run, em 1280 px
  e 360 px, nos três motores, dentro do limite de 180 minutos do job; em 360 px a página não rola para o lado em nenhum
  dos temas. A suíte continua fora do `verify.sh` e é a prova da revisão visual
  do fundador no fim de cada parte. Desde o intent `261213-canvas-fidelity`, o
  `apps/admin` também sai nos dois temas (hoje A01 a A17 saem só no claro), e a
  suíte ganha a captura do detalhe do token, que espera o detalhe pronto pelo
  `data-testid` dele antes da foto, e a da entrada do admin; tudo num só run,
  desde a parte B1. O tempo do primeiro run fica registrado no resumo da Unit,
  e se passar de 180 minutos a escolha de como dividir volta ao responsável com
  o tempo medido [C-17, C-22, R-08; Q5, 261213-canvas-fidelity].
- **Termos proibidos nos dois apps** [C-07, C-12; Q4, 261213-canvas-fidelity]:
  decisão registrada do responsável para mudar o `prohibited-terms.test.ts`: a
  varredura do `apps/web` passa a ler todos os catálogos de texto do app (o
  catálogo principal e todos os `messages.ts` de feature, inclusive os sete que
  hoje ficam fora); o `apps/admin` ganha o mesmo teste, lendo o catálogo do
  admin e a mesma lista de termos do web (`content/prohibited-terms.json`); os
  rótulos escritos direto no código (`aria-label="Paginação"` no scanner e
  `aria-label="Carteiras disponíveis"` na entrada) vão para o catálogo. Nos
  dois apps o teste continua falhando com um termo plantado.
- **Busca de token: testes obrigatórios por risco** [C-08, R-06;
  Q3, 261213-canvas-fidelity]: a busca na lista do scanner (começo do símbolo
  ou mint exato) segue a ordem das demais camadas e inclui ou mantém verdes os
  testes de:
  - a lista fechada de parâmetros aceitos e o contrato (`openapi-guest.yaml`,
    `GuestOpenApiContractTest`, tipos do `apps/web` gerados de novo e
    `check:api`), e as listas de rotas antigas que o parâmetro alcança
    (`U7ContractsTest`, `RouteRegistryTest`);
  - o começo do símbolo e o mint exato, com cenários de resultado conhecido;
  - termo vazio, longo demais ou com caracteres fora do formato recusado com
    400 no formato `ProblemDetail` de hoje;
  - o termo dentro da chave do cursor (`filtersDigest`), para a página seguinte
    não misturar buscas;
  - isolamento entre contas na rota;
  - nenhum token com campo `unknown` tratado como achado só por casar com a
    busca.
- **Portão de carga da busca de token** [C-19, C-20, R-01, I-01;
  Q1 da viabilidade, 261213-canvas-fidelity]: a busca entra no cenário de carga
  do scanner (o cenário `charts` de `scripts/load/`, ampliado com a busca na
  parte B2, com o seu teste `node:test`); o relatório registra as pausas do GC
  e o heap usado, sem portão. Uma implantação com a busca só sai com um run
  verde desse cenário no mesmo SHA, e o responsável põe o cenário no
  `load-test.yml` a partir do texto pronto da B2.
- **Séries do intent `261211-canvas-charts`: testes obrigatórios por risco**
  [C-01, C-03, C-04, C-05, C-07, C-10, C-12, C-19; R-03, R-04;
  Q1, 261211-canvas-charts]: toda mudança nas séries novas inclui ou mantém
  verdes os testes de:
  - a série do P&L é só PAPER: a tabela recusa outro modo e nenhuma rota, tela
    ou relatório soma PAPER e REAL; as listas fechadas do
    `NeverSumModesArchitectureTest` e do `ModeBoundaryArchitectureTest` não
    ganham entrada sem decisão registrada do responsável;
  - um ponto sem preço confiável (patrimônio vazio na marcação) vira lacuna
    `unknown` na série, na rota e no gráfico, nunca zero; no gráfico do P&L uma
    ponte tracejada liga os pontos vizinhos da lacuna e, na tendência do scanner,
    a linha segue contínua entre os pontos conhecidos (decisão do fundador em
    2026-12-20, `project.md`);
  - o agrupamento do 30D em pontos de 4 h, com cenários determinísticos de
    resultado conhecido em decimal exato, inclusive um grupo com hora `unknown`;
  - o preço horário derivado das amostras de 5 min, a variação de 24 h e a
    tendência, com cenários de resultado conhecido e `unknown` quando faltam
    amostras; nenhuma chamada nova à CoinGecko;
  - as purgas por retenção (31 dias dos retratos, 7 dias do preço horário, 24 h
    das amostras de 5 min) apagam só o que passou do limite, em lotes, com o
    relógio injetável;
  - isolamento entre contas nas rotas novas: a série de outra conta nunca
    aparece, e o job de retratos valida o tenant em cada conta;
  - a anonimização e a exclusão de conta alcançam a tabela de retratos (C-19);
  - "histórico desde" e "Ainda não há histórico" quando a conta ainda não tem
    ponto (C-07, D-17).
- **Testes do scanner com as colunas novas** [D-14; 261211-canvas-charts]: as
  colunas "24h" e "Tendência" mudam a tabela que testes e specs leem; os testes
  Jest e os specs de `apps/web/e2e` que contam colunas ou leem a ordem do Tab
  são ajustados, cada ajuste confere o mesmo comportamento e é listado no
  resumo da Unit, e as linhas do `verify.sh` não mudam por isso. Os demais
  specs continuam sem mudança, e a referência de casos do `verify.sh` é medida
  no commit de partida `c4b3d80`.
- **Gráficos em SVG nos testes** [C-09, D-16; 261211-canvas-charts]: o cálculo
  dos pontos do SVG (escala, caminho e lacunas) fica numa função pura testada
  pelo Jest; os testes conferem o nome acessível com o período e a direção, a
  troca 1D/7D/30D e 1h/4h/1D e a ausência do atributo `style`. O spec novo da
  fatia falha em qualquer violação de CSP.
- **Portão de carga das rotas novas** [C-08, R-01, R-02; D-13;
  Q3, 261211-canvas-charts]: as rotas de série do P&L e do preço e a lista do
  scanner com as colunas novas são leituras pesadas do servidor e entram num
  cenário de carga novo (20 pessoas, p95 ≤ 1 s, contêiner abaixo de 900 MB),
  entregue com a parte B1 e ampliado em B2 e B3; o relatório registra as pausas
  do GC e o heap usado, sem portão. Uma implantação com essas rotas só sai com
  um run verde desse cenário no mesmo SHA.
- **Referência de casos do intent `261216-web-canvas-fidelity`** [C-11,
  D-03, R-04; Q13, 261216-web-canvas-fidelity]: medida de novo no commit de
  partida da parte B1 com `playwright test --list` sobre as 31 pastas do
  `verify.sh` (desde o commit `e601f2e` o `zz-admin-default-filter` está no
  `verify.sh` e conta na referência) e registrada no resumo da Unit. No commit
  `6d0ecfc`, a contagem indicativa por busca é de 33 arquivos de spec e cerca
  de 112 chamadas `test(`; vale o número da listagem. Se a diferença entre os
  110 casos do intent `261213-canvas-fidelity` e os 125 do commit `6dab7e7`
  continuar sem causa, ela vai ao fundador junto com o número medido. No fim
  de cada parte, os casos são contados contra essa referência, sem perda.
- **Guardas de estilo, tema e fontes que mudam neste intent** [C-03, C-04,
  C-06, C-07; I-02; 261216-web-canvas-fidelity]: são mudanças de
  comportamento decididas no canvas, não ajustes para fazer um teste passar:
  - o `styles-guard.test.ts` passa a exigir a ausência das regras de base que
    mudam o visual (`a`, `p`, `ul`, `ol`, `dl`, `dd`, `table`, `strong`, `b`,
    `th`, `h2`, `h3`, `fieldset` e `fieldset label`) e a presença da base
    mínima (`html`, `body` e `:focus-visible`), como no admin;
  - o `theme.test.ts` continua comparando o `theme.css` dos dois apps linha a
    linha, com as mesmas 5 diferenças aceitas (`admin_*`); toda variável nova do
    canvas (sombras, pesos, tamanhos) entra com a mesma linha no `theme.css` do
    admin (o arquivo do admin muda, o visual não), nenhuma variável que o admin
    usa muda de valor, e quando o app precisa de outro valor cria-se uma
    variável nova [Q8, 261216-web-canvas-fidelity];
  - o `font-guard.test.ts` passa a uma lista fechada de sete arquivos, com a
    Plus Jakarta Sans 500 (`plus-jakarta-sans-latin-500-normal.woff2`), e o teto
    de bytes sobe de 107.520 para 122.880 bytes (120 KiB) para caber o arquivo
    novo (cerca de 12 KB; hoje os arquivos somam 101.108 bytes)
    [Q7, 261216-web-canvas-fidelity]; o arquivo entra também na pasta de fontes
    do admin, e o `OFL.txt` dos dois apps lista o
    arquivo com a origem, o tamanho e o SHA-256, como a JetBrains Mono 500, e a
    pasta de fontes do admin continua igual à do web; o `layout.tsx` do admin
    não carrega o peso 500 dos textos, para o visual do admin não mudar;
  - o `layout.test.tsx` do web espera os pesos 400, 500, 600 e 700 da Plus
    Jakarta Sans;
  - o `parity.test.ts` do admin continua exigindo o kit do admin igual byte a
    byte ao do web e passa a listar, numa lista fechada, os arquivos do kit que
    existem só no web [Q9, 261216-web-canvas-fidelity].
- **Testes do kit e das telas numa troca de visual com canvas**
  [C-10, C-11; 261216-web-canvas-fidelity]: os testes Jest que conferem
  classes com `toHaveClass` (39 arquivos no commit `6d0ecfc`) mudam junto com o
  kit e com as classes compartilhadas, conferindo o valor da prancheta; cada
  ajuste confere o mesmo comportamento, não apaga caso, não baixa a cobertura e
  é listado no resumo da Unit. Um teste Jest do kit confere que o
  `buttonVariants` nunca deixa um link sublinhado e que o link de texto usa a
  cor de link do tema.
- **Capturas por parte** [C-12, C-13, R-03, R-05; D-01;
  261216-web-canvas-fidelity]: o filtro de telas da suíte
  `apps/web/e2e-captures/` escolhe as telas pelo nome da prancheta; um filtro
  com uma prancheta que não existe falha o run, em vez de rodar sem nenhuma
  tela. As telas do REAL continuam fotografadas com respostas simuladas da
  API. Cada run registra no resumo da Unit o tempo, as telas fotografadas e o
  SHA; a comparação lado a lado de cada tela com a sua prancheta, nos dois
  temas, é uma tabela por tela no resumo da Unit (captura, prancheta e
  desvios), sem fotografar as pranchetas pela suíte, e vai ao fundador
  [Q5, 261216-web-canvas-fidelity]. O run da B1 é completo (todas as telas do
  app e o `apps/admin`); da B2 em diante, só as telas da parte, pela entrada
  `screens` [Q2, Q3, 261216-web-canvas-fidelity].
- **Testes do `apps/site`** [Q1, Q2, 261221-site-comercial; C-03 a C-07]: o site segue as regras dos outros dois apps: Jest com
  Testing Library e o piso de 80% de linhas (`coverageThreshold.global.lines =
  80`, exclusões só na configuração); o teste de contraste lê as duas paletas
  do tema do site, com os mesmos pares e limites; o teste de paridade do tema,
  das fontes e do script do tema compara as cópias do site com as do `apps/web`
  (a lista de diferenças aceitas fica no teste); o `font-guard` do site confere
  a lista fechada de WOFF2 e o `OFL.txt`; o teste de termos proibidos lê o
  catálogo do site com a mesma lista de termos do web
  (`content/prohibited-terms.json`), inclusive as frases de lucro e garantia, e
  falha com um termo plantado; um teste confere que o texto de maiores de 18
  anos e o aviso de risco do canvas continuam na página; a lista fechada de
  `dependencies` do site segue a regra da "Lista fechada de dependências".
- **Guarda da CSP por hash** [Q7, 261221-site-comercial; C-03, C-04; R-01]: um teste roda sobre a saída do build estático e falha
  se: um `<script>` inline não tiver o hash SHA-256 listado na CSP; a CSP tiver
  `'unsafe-inline'`, `'unsafe-eval'` ou uma origem de terceiro; algum elemento
  tiver o atributo `style` ou existir um `<style>` sem hash; alguma página
  apontar para script, fonte, imagem ou folha de estilo de outra origem; o
  texto do script do tema divergir do texto aprovado. A CSP vem de um único
  arquivo gerado no build, lido pelo servidor local da fatia e pelo Terraform
  do CloudFront, para que as duas nunca divirjam.
- **Pedido de convite: testes obrigatórios por risco** [Q6, Q11,
  261221-site-comercial; C-08, C-09, C-12, C-14; R-04]: toda mudança no pedido
  de convite inclui ou mantém verdes os testes de:
  - o mesmo e-mail (depois de normalizado) nunca gera um segundo pedido, e a
    resposta ao segundo pedido não revela se o e-mail já estava na lista;
  - o limite por IP recusa com `429 RATE_LIMITED` e `Retry-After`, no formato
    `ProblemDetail` de hoje; a rota não tem limite por e-mail (decisão do
    fundador, `project.md`, 2026-12-22);
  - o CORS da rota aceita só a origem do site e só os métodos dela, sem
    credenciais, e nenhuma outra rota passa a aceitar a origem do site
    (`GuestCorsPolicyTest`);
  - a guarda de 90 dias apaga só os pedidos que passaram do prazo, em lotes, com
    o relógio injetável, e o pedido é apagado quando vira convite;
  - o catálogo de retenção, a declaração do expurgo e o `retention.tsv` das
    versões não legacy continuam iguais linha a linha
    (`RetentionConformanceTest`, `RetentionEnforcerDeclarationTest`), e a
    migração nova ganha o seu `Migration0038IT`;
  - a rota entra no `openapi-guest.yaml`, no `tenancy/route-registry.yml` e nas
    listas fechadas de rotas (`RouteRegistryTest`, `U7ContractsTest`,
    `GuestOpenApiContractTest`);
  - nenhum log nem resposta de erro leva o e-mail, o IP ou o corpo do pedido;
  - o e-mail fora do formato ou longo demais é recusado com 400;
  - o `POST` sem `Idempotency-Key` é recusado como as demais escritas, e o
    repetido com a mesma chave não gera um segundo pedido [Q11,
    261221-site-comercial].
- **Contagem de visitas: testes obrigatórios por risco** [Q12,
  261221-site-comercial; C-10; R-05]: a chamada da página e a rota da contagem nunca
  gravam cookie nem guardam IP (o teste confere a tabela, a resposta e o log),
  e a contagem é por dia, com cenários de resultado conhecido.
- **Acessibilidade do site** [Q8, 261221-site-comercial; WCAG 2.1 AA]: o
  site segue WCAG 2.1 AA. O spec de ponta a ponta do site roda uma verificação
  automática de acessibilidade (axe) na página, nos dois temas, e falha em
  qualquer violação; a rolagem lateral é conferida em 320 px e 360 px. O axe é
  um pacote só de teste (`devDependencies`), com a decisão registrada do
  responsável nesta entrevista. Os demais apps continuam sem portão automático
  de acessibilidade.
- **Capturas do site** [Q5, 261221-site-comercial; C-23; R-06]: o site tem uma
  suíte de capturas própria dentro do `apps/site`, fora do `verify.sh` e
  separada da `apps/web/e2e-captures/`: fotografa a página do site nos dois
  temas, em 1280 px e 360 px, no Chromium, no Firefox e no WebKit; em 360 px a
  página não rola para o lado em nenhum dos temas. Ela roda no workflow manual
  `site-captures`, aplicado pelo responsável no commit `2fda3ed`. Cada run
  registra no resumo da Unit o tempo, as telas fotografadas e o SHA, e a
  comparação lado a lado com as pranchetas do canvas
  (`docs/design/site-comercial/canvas`) é uma tabela por prancheta no resumo da
  Unit (captura, prancheta e desvios), sem fotografar as pranchetas pela suíte,
  aprovada pelo fundador uma vez só, no fim das implementações do intent
  (`project.md`, 2026-12-22). A tela "Lista de espera" do admin
  continua na suíte `apps/web/e2e-captures/`, escolhida pelo filtro de telas,
  nos dois temas, para provar que o visual do kit do admin não mudou.
- **Referência de casos do intent `261221-site-comercial`** [Q3,
  261221-site-comercial]: medida
  no commit de partida da parte B1 com `playwright test --list` sobre as pastas
  do `verify.sh` e registrada no resumo da Unit; no fim de cada parte, os casos
  são contados contra essa referência, sem perda.
- **Testes da IaC do site** [Q10, 261221-site-comercial; B5]: o
  Terraform novo (S3, CloudFront, certificado, DNS e o redirecionamento do
  `www`) ganha testes em `infra/terraform/tests/`, e os testes, o
  `terraform validate` e o Checkov rodam à mão, com o resultado registrado no
  resumo da Unit; nenhum `plan` contra a conta real e nenhum `apply` neste
  intent.
- **Portão de carga do site** [Q9, 261221-site-comercial; R-04]: a
  rota do pedido de convite e a da contagem de visitas estão no cenário de
  carga `waitlist` de `scripts/load/`, com o seu teste `node:test`, e nas opções
  do `load-test.yml`; o relatório registra as pausas do GC e o heap usado,
  sem portão. A publicação da API com essas rotas só sai com um run verde desse
  cenário no mesmo SHA; o último run verde é do commit `95a1da2`.
- **Cadastro do usuário: testes obrigatórios por risco** [Q3, Q5,
  261229-cadastro-usuario]: toda mudança no cadastro inclui ou mantém verdes os
  testes de:
  - idade: a pessoa que faz 18 anos hoje passa e a que faz amanhã não passa, com
    o relógio injetável e a regra de fuso escrita no desenho; data futura ou
    impossível é recusada; a recusa por idade não grava nem audita os dados
    enviados;
  - CPF: dígitos verificadores conferidos no servidor, inclusive os números de
    dígitos repetidos, com e sem pontuação; dois cadastros ao mesmo tempo com o
    mesmo CPF criam uma conta só, e o convite de quem perdeu a corrida continua
    válido;
  - e-mail: comparado com o do convite depois de normalizado; um e-mail diferente
    é recusado, e a resposta não mostra o e-mail do convite;
  - cifra: o CPF não aparece legível em nenhuma coluna do banco; o mesmo CPF
    cifrado duas vezes dá valores diferentes; um valor adulterado ou uma chave
    errada falha com erro claro, nunca com um dado errado; o HMAC usa chave
    própria; com uma chave ausente ou curta a API não sobe;
  - uma transação só: qualquer falha depois da assinatura desfaz conta, carteira,
    aceite, cadastro e uso do convite juntos;
  - trava de cadastro pendente: as rotas liberadas respondem sem o cadastro
    (entre elas a leitura da carteira do bot, os saques, sair, renovar a sessão,
    os documentos legais, os pedidos de titular e o envio do próprio cadastro), e
    todas as demais são recusadas com um código de erro próprio; o teste percorre
    o registro de rotas, para uma rota nova não escapar;
  - bloqueio: tudo o que os requisitos disserem que o bloqueio impede é recusado,
    em PAPER e em REAL, inclusive nas tarefas em segundo plano; a leitura da carteira do bot e o saque para a carteira
    principal continuam, com ou sem o kill switch; bloquear e desbloquear é só do
    papel ADMIN, com auditoria;
  - administração: a lista de usuários só responde ao papel ADMIN, devolve o CPF
    só mascarado e nunca o valor inteiro, nem num campo a mais da resposta;
  - isolamento: nenhuma rota do convidado mostra ou muda o cadastro de outra
    conta;
  - exclusão, cópia e prazos: a anonimização não deixa CPF, HMAC do CPF, nome,
    e-mail, país nem data de nascimento em nenhuma tabela, inclusive no convite
    usado, no registro de idempotência e no resumo do pedido de titular; o
    catálogo de retenção, a declaração do expurgo e o `retention.tsv` continuam
    iguais linha a linha;
  - logs, auditoria e erros: nenhum deles leva CPF, e-mail, nome ou data de
    nascimento; o `SensitiveValueScanner` ganha esses tipos de valor, e o
    `verify.sh` procura os valores do cadastro de teste nos logs;
  - navegador: nada do formulário vai para `localStorage`, `sessionStorage`,
    cookie ou endereço da página, conferido no Jest e no spec de ponta a ponta;
  - chave do cadastro desligada: a entrada por convite e o login funcionam como
    hoje, e nenhuma rota nova responde nem grava dado
    [Q6, 261229-cadastro-usuario];
  - texto legal: a versão que o REAL exige e a versão vigente andam juntas
    (`RequiredTermsVersionTest`), e a v5 continua sem mudança.
- **Dados de teste do cadastro** [Q2, Q8, 261229-cadastro-usuario]: só pessoas
  inventadas. O CPF de teste sai de um único ajudante do código de teste, com
  semente fixa; nunca é o CPF de alguém conhecido nem copiado de um cadastro. O
  e-mail usa um domínio reservado para exemplo (`example.test`), e o nome deixa
  claro que é de teste. O gerador de CPF não entra no código de produção. A regra
  vale também para capturas, pranchetas, documentos e cenários de carga.
- **Listas fechadas que o cadastro alcança** [261229-cadastro-usuario]: antes do
  push de cada parte rodamos os testes que uma rota, tabela, prazo, segredo ou
  texto novo quebra de propósito: `RouteRegistryTest`, `U7ContractsTest`,
  `GuestOpenApiContractTest`, `AdminOpenApiContractTest`, `RetentionCatalogTest`,
  `RetentionConformanceTest`, `PrivacyRetentionConformanceTest`,
  `RetentionEnforcerDeclarationTest`, `AnonymizationMigrationIT`,
  `MigrationsBackwardCompatIT`, o `Migration0040IT` novo, os testes dos textos
  legais, `ComposeFilesTest`, `prohibited-terms.test.ts` e
  `services_secrets.tftest.hcl`, este rodado à mão.
- **Capturas das telas do cadastro** [Q4, 261229-cadastro-usuario]: o
  formulário, a trava, a tela Conta, o convite e a tela de usuários do admin
  entram na suíte `apps/web/e2e-captures/`, nos dois temas, em 1280 px e 360 px,
  nos três motores, com dados sintéticos. As pranchetas das telas novas são
  feitas e aprovadas antes do código. Um run só do `captures`, completo e com o
  `apps/admin`, no fim das implementações, comparado lado a lado com as
  pranchetas numa tabela por tela e aprovado pelo fundador; o ponto de controle
  de cada parte é o run verde do `ci` do commit e a aprovação do fundador. O run
  único no fim é a decisão do fundador para este intent, a ser confirmada na
  aprovação desta etapa; só neste intent, ele fica no lugar da regra de
  2026-12-17 de `project.md`, que pede o run em cada parte.
- **Portão de carga do cadastro** [Q7, 261229-cadastro-usuario]: não há cenário
  novo; os de hoje são atualizados para criar contas com cadastro. A publicação
  da API com o cadastro só sai com três runs verdes no mesmo SHA: `u3` (entrada
  por convite, agora com o formulário e a cifra, mantido o limite de p95 de
  500 ms), `charts` (leituras pesadas, porque a trava acrescenta uma conferência
  a cada requisição) e `real` (a trava e o bloqueio alcançam as rotas e os bots
  do REAL). O `charts` já era exigido pela busca de token. Neste intent nada é
  publicado; os runs ficam para o SHA final.
- **Referência de casos do intent `261229-cadastro-usuario`**
  [261229-cadastro-usuario]: medida no commit de partida da primeira parte com
  `playwright test --list` sobre as pastas do `verify.sh` e registrada no resumo
  da Unit; no fim de cada parte, os casos são contados contra ela, sem perda. O
  número conhecido é de 131 casos no commit `af86ab7`.

## Guard Policy

<!-- Affirmed by the team. Mode: strict, relaxed, or off. Strict here holds for every intent, whatever one person asks in chat; relaxed or off here applies to every intent whose policy came from its scope, unless project.md or the person sets another; changing this line changes it. A section under the retired Change Control heading, written by an earlier release, is still read. -->

## Deployment

- **Situação atual**: nenhum ambiente na nuvem está provisionado; o único
  ambiente que roda é o local, no Windows, com Docker Compose. O desenho abaixo
  vem dos estágios de operação do intent `261113-trading-real-bot`, ajustado no
  intent `261201-mainnet-beta-launch` pela decisão do fundador de **não ter
  devnet** (por custo) e de lançar o beta só na mainnet, primeiro no PAPER e
  depois no REAL. Ele vira prática aplicada com o primeiro `apply` da mainnet
  neste intent [Q3].
- **Contas e IaC**: Terraform em `infra/terraform/`; um AWS Organizations com a
  conta de gerenciamento e **uma única conta membro, `mainnet`**, com o SCP; não
  existe conta, estado do Terraform nem GitHub Environment `devnet`. Orçamento
  de US$ 400 por mês na conta `mainnet`, com alertas a 80% e 100%. Região:
  `us-east-1` [Q1, Q2, 261201; Q5, 261201-bot-delete-discovery].
- **Ambiente dos usuários**: os usuários usam só a **mainnet**. Nela o usuário
  cria bots PAPER e REAL lado a lado, com P&L por bot e por modo sempre
  separados. Não existe devnet [Q4]. O modo simulado dos usuários é o PAPER;
  não existe bot operando na rede Solana devnet dentro do ambiente da mainnet.
- **Pré-produção sem devnet** [Q3, 261201]: o que a devnet fazia passa para três
  lugares: (1) o ambiente local com Docker Compose, o validador Solana local e o
  KMS simulado (`scripts/verify.sh`), que prova o código em toda mudança; (2) a
  CI (`ci` e `security` verdes no SHA); (3) a própria mainnet **antes do envio
  dos convites**: o primeiro `apply` roda sem nenhum usuário além do fundador e
  com o REAL desligado, e nessa janela fazemos o ensaio de rollback, o smoke, a
  repetição da carga do C4 (U2-NFR1.24), a verificação das métricas e dos
  alarmes no CloudWatch e as conferências SP-11, SP-12, SP-18 e VR-1, que o
  `validation-report.md` marcava "conferir na devnet".
- **Fluxo de implantação**: implantação manual de um commit de `main` pelo
  `deploy.yml` (`workflow_dispatch`) no GitHub Environment `mainnet`, com
  credencial AWS por OIDC e sem chave longa; não existe staging separado. O
  portão, no lugar do antigo "mesmo SHA verde na devnet", é: `ci` e `security`
  verdes no SHA e a aprovação do fundador; quando a mudança toca o REAL, o
  TxSigner ou uma leitura pesada, também um run verde do `load-test` do mesmo
  SHA [Q4, 261201]. O `deploy.yml` entra antes da primeira implantação; não há
  implantação manual fora dele além do passo do fundador com MFA abaixo
  [Q5, 261201].
- **Passo do fundador com MFA**: antes de cada implantação, o fundador, da
  máquina dele e com MFA, publica a imagem do TxSigner, roda a migração do
  TxSigner, troca a revisão em serviço e confere a prontidão. O papel de
  implantação do GitHub nunca implanta o TxSigner, nunca toca no KMS e nunca liga
  o REAL.
- **Produção**: a mainnet é a produção do PAPER e do REAL. A implantação nela
  exige a aprovação do fundador como revisor obrigatório do Environment
  `mainnet` [Q4].
- **Estratégia**: atualização rolling no ECS (tarefa nova saudável antes de a
  antiga sair), circuit breaker com volta automática, TxSigner primeiro, smoke e
  janela de observação de 10 minutos.
- **Lançamento do beta: primeiro PAPER, depois REAL** [Q9, Q10, 261201]: a
  primeira leva de convites vai a até 20 pessoas (o número medido na carga), só
  para o PAPER (simulado), sem nenhuma liberação de REAL para convidado. Os
  convites só saem com a fatia do esqueleto verde na mainnet e com as pendências
  do `validation-report.md` marcadas "convidados" fechadas (SP-09, SP-10, SP-16,
  SP-17 e SP-18). Mais de 20 pessoas exige antes uma nova medida de capacidade
  (F2 do intent `261121-paper-real-unico`). O REAL chega aos convidados só pelo
  rollout do REAL abaixo.
- **Gates de REAL (G2/G3)**: nesta fase, o fundador (responsável do projeto) é o
  revisor único dos gates do REAL. O G2 é cumprido pelo modelo de ameaças da
  carteira do bot do ADR-005. O G3 (auditoria externa) fica dispensado nesta fase
  e será reavaliado com o crescimento do produto. Falha em G0, G1, G2 ou G4
  impede o avanço da função afetada; cobrança pública e implantação on-chain
  continuam bloqueadas até as aprovações específicas.
- **Rollout do REAL**: o REAL avança por etapas, cada uma aprovada pelo fundador:
  validador local (testes do fundador e CI) desde o primeiro Bolt; depois a
  carteira do fundador na mainnet (Bolts B1 a B6 prontos, conta AWS e KMS reais,
  dois provedores de RPC), que passa a ser também o **primeiro contato com o KMS
  real, o RPC real e a Jupiter real**, já que não há devnet. Nessa etapa, e só
  nela, o teto autorizado da carteira do fundador é baixo, num valor escolhido
  por ele, e antes de qualquer convidado no REAL ele ensaia o kill switch e o
  saque com SOL real [Q7, 261201]; depois até 20 convidados. A abertura aos convidados exige as três condições: quarentena de
  24 horas da liberação, pelo menos 7 dias da carteira do fundador na mainnet sem
  divergência e parecer de custódia decidido. Toda liberação de usuário para o
  REAL passa por uma quarentena de 24 horas entre o registro e o efeito.
- **Rollback**: toda implantação tem caminho de rollback documentado e testado
  (`rollback-runbook.md` do intent `261113-trading-real-bot`); artefatos são
  marcados com o SHA do commit; migrações de banco seguem o padrão
  expand-contract e nunca removem colunas na mesma implantação da mudança de
  aplicação; em produção nenhuma migração é revertida, só as imagens voltam. Uma
  implantação só termina quando o smoke test passa. No REAL, o rollback desliga
  primeiro o flag do REAL (`memetrade.real.enabled` e `txsigner.real.enabled`) ou
  aciona o kill switch REAL, e o saque continua disponível durante todo o
  rollback. **Sem devnet**, o ensaio do rollback (seção 8 do runbook) acontece na
  mainnet antes do envio dos convites, com o REAL desligado e sem dado de
  convidado; os passos do ensaio que usam o REAL entram no ensaio do kill switch
  e do saque com a carteira do fundador [Q3, Q7, 261201].
- **Flags**: as flags do REAL são variáveis de ambiente das definições de tarefa,
  versionadas no Terraform; mudar uma flag é uma implantação auditada separada,
  nunca junto com uma mudança de código. Kill switch e liberação ficam no banco.
  **Sem devnet**, onde o texto anterior pedia "primeiro na devnet, depois na
  mainnet com o mesmo SHA" (flag da quantidade própria da U4, U4-NFR8.3; flag das
  saídas; prova do alarme da razão), a ordem passa a ser: validador local e
  `load-test`; depois a mainnet enquanto o REAL só vale para a carteira do
  fundador [Q8, 261201].
- **Controles antes do beta multiusuário (G1)**: varredura dinâmica (DAST),
  varredura de imagens e SBOM por release continuam candidatos (a definir) e não
  bloqueiam o envio dos convites PAPER [Q10, 261201].
- **Quando implantar**: o fundador é o único on-call; uma implantação na mainnet
  só começa quando ele pode acompanhar a janela de observação e os 30 minutos
  seguintes.
- **Troca de visual e publicação** [C-17, D-03; 261210-restyle-v2]: o intent
  `261210-restyle-v2` não implanta nada (a fase de operação fica fora do escopo
  `mvp`) e não muda API, worker, TxSigner, banco nem AWS. A publicação na AWS e
  os convites esperam o fim da reestilização e seguem o fluxo acima. O portão
  do `load-test` vale para código do servidor (API, worker, TxSigner e as
  leituras pesadas); uma mudança só de visual nos apps web, mesmo nas telas do
  REAL, não conta como "mudança que toca o REAL" e não o aciona; os demais
  itens do portão (`ci` e `security` verdes no SHA e a aprovação do fundador)
  continuam valendo [Q6, 261210-restyle-v2].
- **Gráficos do canvas e publicação** [D-04, D-20, C-14, C-17;
  Q4, 261211-canvas-charts]: o intent `261211-canvas-charts` não implanta nada
  na AWS e não cria recurso AWS novo; a publicação na AWS espera o fim deste
  intent e segue o fluxo acima. Os estágios de operação deste intent deixam a
  implantação pronta: o cenário de carga novo verde no SHA, as métricas e os
  alarmes dos jobs novos (retratos, preço horário e purgas) nas regras de
  `infra/observability/` e no CloudWatch, e o runbook de rollback com as
  tabelas novas. As tabelas novas entram por migração aditiva (expand-contract),
  sem remover coluna, e o rollback volta só as imagens; as tabelas ficam. Os
  convites esperam alguns dias de dado na mainnet depois da publicação (C-17).
- **Fidelidade ao canvas e publicação** [C-19, C-20, R-01, R-02;
  Q1 da viabilidade, 261213-canvas-fidelity]: o intent `261213-canvas-fidelity`
  não implanta nada (a fase de operação fica fora do escopo `mvp`) e não cria
  recurso AWS novo, tabela nem migração; a publicação na AWS espera o fim
  deste intent e segue o fluxo acima. Como a busca de token muda a rota da
  lista do scanner, uma leitura pesada do servidor, a publicação exige, além de
  `ci` e `security` verdes no SHA e da aprovação do fundador, um run verde do
  cenário de carga do scanner ampliado com a busca no mesmo SHA. O resto do
  intent é só visual nos apps web e não aciona o portão por si. O run do
  `load-test` e os runs do `captures` da publicação servem também ao intent
  `261211-canvas-charts`, que retoma depois sobre o SHA final deste.
- **Fidelidade do app ao canvas e publicação** [C-01, C-15, C-16;
  261216-web-canvas-fidelity]: o intent `261216-web-canvas-fidelity` não
  implanta nada (a fase de operação fica fora do escopo `mvp`) e não muda API,
  worker, TxSigner, banco, contrato nem AWS; é só visual no `apps/web` e não
  aciona o portão do `load-test` por si. A publicação na AWS e os convites
  esperam o fim deste intent e seguem o fluxo acima: `ci` e `security` verdes
  no SHA, a aprovação do fundador, o run completo do `captures` aprovado no fim
  do intent e, porque a publicação leva a busca de token do intent
  `261213-canvas-fidelity`, o run verde do cenário `charts` no mesmo SHA.
- **Site comercial e publicação** [Q9, Q10, Q12, 261221-site-comercial; C-01,
  C-02, C-13, C-17, C-20, C-21; D-01, D-02, D-04; I-02]: o intent
  `261221-site-comercial` não implanta nada (a fase de operação fica fora do
  escopo `mvp`). O Terraform do site (bucket S3 privado, lido só pelo
  CloudFront; CloudFront com a política de cabeçalhos que leva a CSP gerada no
  build; certificado em `us-east-1` para o domínio raiz e o `www`; DNS e o
  redirecionamento do `www`) fica escrito e testado à mão, sem `apply`, dentro
  da conta `mainnet` e do teto de US$ 400 por mês. A publicação do site espera:
  a aprovação do advogado da política com a finalidade "pedido de convite"
  (D-01; dada em 2026-12-22, com a v5, que vale desde essa data); a API com as rotas novas na mainnet, pelo fluxo de implantação acima
  (D-04), que só sai com um run verde do cenário de carga das rotas públicas
  no mesmo SHA; `ci` e `security` verdes no SHA; a aprovação do fundador; e o
  run do workflow de capturas do site aprovado (aprovado em 2026-12-25); e a
  chave do pedido de convite (`MEMETRADE_WAITLIST_ENABLED`, desligada por padrão)
  ligada numa implantação só dela. O site é publicado pelo workflow de publicação
  (texto pronto da B5, aplicado pelo responsável), com credencial AWS por OIDC
  restrita ao bucket e à invalidação do CloudFront; cada publicação é marcada
  com o SHA do commit, o rollback publica de novo a saída do build do SHA
  anterior e invalida o cache, e a publicação só termina com o smoke do site
  (a página abre no domínio raiz com a CSP no cabeçalho, o `www` redireciona e
  o formulário chega à API). Os convites continuam presos às condições do
  lançamento do beta acima (C-17).
- **Cadastro do usuário e publicação** [Q5, Q6, Q7, 261229-cadastro-usuario]: o
  intent `261229-cadastro-usuario` não implanta nada (a fase de operação fica
  fora do escopo `classic`). O cadastro fica atrás de uma chave de configuração
  da API, desligada por padrão e ligada só no ambiente de teste, como o pedido de
  convite do site. Com ela desligada, a entrada e o login funcionam como hoje e
  nenhum dado do cadastro é pedido nem gravado. A ordem de publicação é:
  1. os segredos novos são criados no Secrets Manager;
  2. a migração e a API sobem com a chave desligada, junto com os apps;
  3. o advogado aprova a política v6; ela entra em vigor num commit próprio, com
     a data escolhida pelo fundador e a versão exigida pelo REAL mudada junto. A
     versão é escolhida na subida da API, então a data nova pede uma API
     reiniciada;
  4. a chave é ligada numa implantação só dela, depois de a v6 estar vigente.
  Fora do perfil de teste, a API não sobe com a chave ligada enquanto a versão
  vigente não for a v6 ou outra mais nova. A v6 é uma pasta nova em `terms/`; a v5 não muda.
- **Migração do cadastro** [261229-cadastro-usuario]: a partir da `0040`, só de
  expansão (expand-contract), com `--rollback` e o seu `Migration0040IT`. O
  cadastro fica em tabela própria, e uma coluna nova em tabela que já existe
  aceita vazio, porque durante a troca das tarefas, ou numa volta de imagem, a
  API antiga ainda cria contas e convites sem esses dados; essas contas completam
  o cadastro no próximo login.
- **Volta do cadastro** [Q6, 261229-cadastro-usuario]: a primeira ação é desligar
  a chave; a imagem anterior só volta se isso não bastar. A migração não é
  revertida, os dados gravados ficam cifrados e as chaves não são apagadas. O
  saque continua disponível durante toda a volta.
- **Chaves do CPF** [Q5, 261229-cadastro-usuario]: são duas, uma para a cifra e
  outra para o HMAC (a marca que permite achar um CPF repetido sem ler o CPF),
  diferentes entre si e das demais chaves do projeto. Na AWS ficam no Secrets
  Manager e chegam só ao contêiner que as usa, com o papel de execução limitado a
  elas; localmente, no `.env`, com a linha sem valor no `.env.example`. Nenhum
  valor entra no repositório, no Terraform nem no log. Elas ficam **fora** da
  troca manual de 90 dias dos outros segredos: cada CPF guardado leva a versão da
  chave usada, e a troca só acontece com um plano escrito e ensaiado de
  recifragem e de novo cálculo do HMAC. Perder a chave da cifra é perder os CPFs;
  o runbook diz como ela é guardada e recuperada. A API continua sem permissão no
  KMS, que é só do TxSigner. A mudança de segredos e de papéis leva uma avaliação
  de risco no resumo da Unit, e os testes do Terraform rodam à mão.

## Code Style

- **Princípio**: seguimos a configuração do linter e do formatador do
  repositório. A sugestão de um agente só vale quando o linter ainda não cobre o
  assunto. Lint, formatação e verificação de tipos rodam na CI; falha deixa o
  commit vermelho e é corrigida no commit seguinte.
- **Ferramentas**: Prettier e ESLint (`eslint-config-next`) nos apps web;
  Spotless com palantir-java-format no backend e no TxSigner. Não há Checkstyle;
  se um dia entrar, ele cobre só o que o formatador não cobre (nomes, `catch`
  vazio, imports com curinga).
- **Idioma**: código, nomes de tabelas, endpoints, mensagens de log e mensagens de
  commit em inglês; textos de interface em português do Brasil.
- **Nomes**: convenções idiomáticas de cada linguagem (camelCase em TypeScript e
  Java, PascalCase para tipos); `snake_case` em tabelas e colunas; rotas REST sob
  `/api/v1/`; valores de enum de domínio em maiúsculas (`REAL`, `PAPER`), iguais
  no Java, no JSON e no banco.
- **Contrato entre frontend e backend**: os tipos do frontend são gerados a
  partir do contrato da API (`openapi-guest.yaml`, `openapi-admin.yaml`), nunca
  escritos à mão. Uma quebra de contrato falha a CI.
- **Erros da API**: formato RFC 7807 (`ProblemDetail`), com tipo estável por
  categoria, código de erro legível por máquina e `correlationId`. Nunca expomos
  stack trace, SQL ou segredo na resposta nem no log. Erros de domínio (limite
  violado, autorização revogada, saldo PAPER insuficiente, tenant divergente)
  voltam como 4xx e são auditados; erros técnicos (fornecedor, timeout, banco)
  voltam como 5xx/503 e só são repetidos quando a operação é idempotente.
- **Sem falha silenciosa**: nenhum `catch` vazio; toda exceção capturada é
  relançada com contexto, convertida em resultado explícito ou registrada no
  nível adequado.
- **`unknown` como tipo explícito**: dado de mercado ausente tem um tipo próprio
  no código (tipo selado no Java, união discriminada no TypeScript), nunca
  `null`, `Optional` vazio sem motivo ou zero. No frontend, carregando, erro e
  `unknown` são estados visíveis distintos. Desde o intent
  `261213-canvas-fidelity`, o texto da tela para o dado ausente é
  "desconhecido", no mesmo selo neutro, nos dois apps; só o texto muda, e o
  código mantém o tipo `unknown` explícito [C-04; Q5 da captura,
  261213-canvas-fidelity].
- **Valores do REAL em inteiros**: lamports e unidades base em `long` com
  operações exatas, frações em `BigInteger` e preços em `BigDecimal`; no app web,
  `bigint` só dentro de `features/real/money.ts`. Cada modo mostra os valores na
  própria unidade (PAPER em US$, REAL em SOL).
- **Tenant no código**: o tenant vem do contexto de autenticação, nunca do corpo
  da requisição; toda consulta de dados de cliente filtra pelo tenant.
- **Fronteiras de módulos (verificadas por ArchUnit)**: as regras ArchUnit do
  backend (`apps/api/src/test/java/com/memetrade/architecture/`) verificam as
  fronteiras, a pureza do domínio e as proibições de rede, chave, ponto
  flutuante e SDK; módulo novo ganha a sua regra. O backend é organizado por
  módulo (Ledger, Risk, Scanner etc.), não por camada técnica global. Um módulo
  fala com outro só pela interface pública ou por evento, nunca lendo as tabelas
  ou repositórios do outro; dentro do módulo, o domínio não depende de
  infraestrutura nem de classes web. PAPER nunca compartilha dados com REAL.
  Adaptadores externos (descoberta, preços, Solana, roteador de swap,
  pagamentos) ficam atrás de uma interface do módulo dono, com implementação
  simulada para o ambiente local.
- **TypeScript**: modo `strict` ligado.
- **Fim de linha e codificação**: `.editorconfig` e `.gitattributes` fixando LF e
  UTF-8 (com exceção CRLF para `*.cmd`/`*.bat`).
- **Tailwind CSS e shadcn/ui nos apps web** [C-01, C-02, C-04,
  261206-frontend-redesign]: os dois apps usam Tailwind CSS v4 pelo
  plugin `@tailwindcss/postcss`, configurado num `postcss.config.mjs` em cada
  app; `tailwindcss` e `@tailwindcss/postcss` ficam em `devDependencies`, com
  versão exata, e o `postcss` continua fixado pelo `pnpm.overrides`. Não existe
  `tailwind.config.js`: a configuração do Tailwind fica no CSS. Os componentes
  do shadcn/ui são copiados em `src/components/ui` de cada app, só os que
  alguma tela usa, com o mesmo código nos dois apps; não há workspace pnpm nem
  pacote compartilhado. As classes são combinadas pelo helper `cn()` de
  `src/lib/utils.ts` (`clsx` com `tailwind-merge`), e as variantes de um
  componente usam `cva` (`class-variance-authority`).
- **Tema num lugar só** [C-14; Q7, 261206-frontend-redesign]: as cores, as
  fontes, os raios e os espaçamentos do tema são variáveis CSS num único arquivo
  de tema por app, igual nos dois apps, ligado ao Tailwind pelo `@theme`. O
  `tokens.ts` e o `:root` duplicado do `globals.css` saem, e os testes de
  contraste passam a ler esse arquivo. As telas usam só as cores do
  tema, nunca um valor de cor solto numa classe (por exemplo, `bg-[#0b0f17]`).
- **Duas paletas no mesmo arquivo de tema** [C-02, C-11, C-12;
  261210-restyle-v2]: o arquivo de tema de cada app (`src/app/theme.css`) tem a
  paleta clara, que vale por padrão, e a paleta escura num segundo bloco do
  mesmo arquivo, ativado por um seletor no `<html>`; as duas declaram os mesmos
  nomes de variável (os mesmos papéis de cor), e cada uma declara o próprio
  `color-scheme`. Nenhuma regra do tema escuro fica fora do arquivo de tema (o
  `globals.css` continua só com a entrada do Tailwind e o `@apply` da camada
  `base`). As cores que hoje escapam do tema passam a vir dele: a sobreposição
  dos diálogos (`bg-black/60` em `components/ui/dialog.tsx`) e as cores do
  `icon.svg`, ou o ícone fica neutro nos dois temas. O admin usa as mesmas
  paletas com a cor de marca grafite do canvas, e essa é a única diferença
  entre os dois arquivos.
- **Tema escolhido no navegador, aplicado antes da primeira pintura**
  [C-03, C-10, C-11; Q2, 261210-restyle-v2]: o tema claro vale na
  primeira visita; o botão "Tema escuro" do topo troca o tema e guarda a escolha
  no `localStorage` do aparelho; nada vai para a API, o servidor nem o banco. Um
  script próprio do app, pequeno e de conteúdo fixo, roda no `<head>` antes da
  primeira pintura, com o nonce da requisição, lê a escolha guardada e põe o
  seletor do tema no `<html>`; qualquer falha na leitura deixa o tema claro, sem
  erro na tela. Sem `next-themes` nem outro pacote de tema. O layout dos dois
  apps lê o `x-nonce` que o middleware já repassa (hoje só o do web lê). A
  lógica do tema e o botão ficam na moldura (`components/shell` no web e
  `features/layout` no admin) ou em `lib/theme`, nunca nas pastas do REAL, onde
  o ESLint proíbe `localStorage`. O script é embutido num único arquivo da
  moldura em cada app (por exemplo, `src/lib/theme/ThemeScript.tsx`), com o
  texto fixo, sem nenhum valor montado na hora, e com o nonce; não pede nada à
  rede antes da pintura e não muda a CSP, o Dockerfile nem os workflows. A
  regra `react/no-danger` continua valendo em todo `src/**` dos dois apps; o
  ESLint de cada app abre a exceção só para esse arquivo, e um teste Jest
  confere que só ele usa `dangerouslySetInnerHTML` e que o texto do script não
  mudou. Uma exceção nova à `react/no-danger` em outro arquivo exige decisão
  registrada do responsável.
- **Selo de seis variantes** [C-13; Q5 da viabilidade; 261210-restyle-v2]: o
  componente de selo do kit (`components/ui/badge.tsx`, igual nos dois apps)
  passa das quatro variantes de hoje às seis do canvas, cada cor com um único
  sentido em todo o site: modo PAPER, modo REAL, sucesso, atenção, erro e
  neutro (estados sem urgência e dado `unknown`). O selo não leva ícone: o texto
  diz o estado. O símbolo de hoje só sai onde nenhum spec de ponta a ponta nem
  teste Jest lê aquele texto; onde algum lê, o selo ganha o visual novo, mantém
  o texto e o caso entra na lista do fundador.
- **Sem estilo inline** [C-03; Q9, Q10, 261206-frontend-redesign]: nenhum
  componente usa `style={...}` nem gera o atributo `style` no HTML, porque
  a CSP estrita do `apps/web` bloqueia estilo inline; um valor calculado vira
  classe, atributo `data-*` ou propriedade aplicada por JavaScript no navegador.
  Nenhum elemento `<style>` entra sem o nonce da requisição. O ESLint dos dois
  apps proíbe a propriedade `style` em elementos e componentes, pelas regras
  `react/forbid-dom-props` e `react/forbid-component-props`. A CSP do `apps/web`
  só é afrouxada com uma decisão registrada do responsável.
- **Sem CSS escrito à mão** [C-01, 261206-frontend-redesign]: além do arquivo de tema e da entrada do Tailwind no `globals.css`,
  nenhuma folha de estilo é escrita à mão; o estilo das telas fica em classes do
  Tailwind e nos componentes de `src/components/ui`. O CSS antigo de cada app
  sai no fim da migração dele.
- **Componentes copiados sem texto próprio** [C-11, C-12,
  261206-frontend-redesign]: nenhum texto de interface fica escrito dentro de
  `src/components/ui` (por exemplo, o "Close" do diálogo do shadcn/ui); o texto
  vem do catálogo em português do Brasil (`lib/i18n/messages.ts` e os
  `messages.ts` de cada feature), por propriedade, para continuar na varredura
  do `prohibited-terms.test.ts`. Os componentes de `src/components/ui` não
  formatam valores: o REAL continua formatado só por `features/real/money.ts`.
- **Textos só no catálogo** [Q4, 261213-canvas-fidelity]: nenhum texto de
  interface, inclusive `aria-label`, fica escrito direto no código das telas;
  todo texto vem do catálogo do app, para entrar na varredura de termos
  proibidos dos dois apps.
- **Ícones e fontes** [C-14, C-15, 261206-frontend-redesign; C-01, C-02, C-05,
  261213-canvas-fidelity]: os ícones vêm do `lucide-react`, com `aria-hidden` e sempre ao lado de
  um texto ou dentro de um controle com nome acessível; cor nunca é o único
  sinal. Desde o intent `261213-canvas-fidelity`, os itens do menu do
  `apps/web` também levam ícone do `lucide-react`, como o admin; o pacote já é
  dependência dos dois apps e a lista fechada do `real-lint.test.ts` não muda.
  As fontes são arquivos WOFF2 servidos pelo próprio app por `next/font/local`
  (com a licença `OFL.txt` em `src/app/fonts/`), porque a CSP só aceita fonte
  do próprio site e o build não depende da rede: desde o intent
  `261210-restyle-v2`, a Plus Jakarta Sans nos textos e a JetBrains Mono nos
  números, nos dois apps; a Inter sai (C-06, canvas). No intent
  `261213-canvas-fidelity`, a tipografia segue o canvas: h1 com peso 700 e
  espaçamento −0,02em, texto-base de 15 px e a JetBrains Mono 500 como arquivo
  de fonte novo, não como pacote. A CSP não muda e nada usa `style`.
- Exceção única à regra de que toda consulta de dados de cliente filtra pelo tenant: `BotDirectory.ownedByAnotherTenant` consulta fora do tenant para auditar a tentativa de acesso a bot de outra conta; devolve só sim/não, nunca dados do bot, e é restrita por ArchUnit ao caminho do 404 (decisão do responsável, intent 261121-paper-real-unico). (learned 2026-11-24) <!-- cid:261121-paper-real-unico:functional-design:4b1fbf9e0fec15e62daa6053cd036697dd990e782f717c1d40152ee3bbbbfe2c -->
- **Gráficos sem pacote, em SVG do próprio app** [C-09, R-07;
  261211-canvas-charts]: os gráficos do `apps/web` são componentes SVG
  desenhados no app, sem pacote novo de produção (a lista fechada do
  `real-lint.test.ts` não muda) e sem estilo inline: os valores calculados
  viram atributos do SVG (`viewBox`, `d`, `x`, `y`), e as cores vêm das classes
  do tema nos dois temas. O cálculo dos pontos fica numa função pura, separada
  do componente; o componente não formata valores do REAL e não tem texto
  próprio (o texto vem do catálogo em português do Brasil). Uma biblioteca de
  gráfico só entra com decisão registrada do responsável.
- **Séries no servidor** [C-02, C-10, C-11, C-12; 261211-canvas-charts]: a
  série do P&L PAPER fica no módulo `pnl`, lendo o ledger só por
  `LedgerReadModel`; a série de preço fica no `marketdata`, derivada das
  amostras de 5 min antes da limpeza de 24 h; valores em decimal exato; o ponto
  ausente é o tipo `unknown` explícito, nunca `null` nem zero; o tenant vem do
  contexto de autenticação. Cada job novo usa ShedLock, lote e uma transação por
  conta ou por lote, no padrão dos jobs de hoje; entra no pool de agendamento e
  na `RuntimeSettingsGuard`, e cada rota nova entra no `tenancy/route-registry.yml`
  com o seu `negativeTest`. As rotas novas entram no `openapi-guest.yaml`, e os
  tipos do `apps/web` são gerados dele.
- **Regras de base do `globals.css`** [C-03; I-01;
  261216-web-canvas-fidelity]: o `globals.css` de cada app fica só com a
  entrada do Tailwind, a importação do tema e a base mínima: o fundo, a cor e a
  fonte do `html` e do `body` e o foco visível (`:focus-visible`); o `h1` só
  entra na base se a prancheta não for atendida pelas classes das telas
  [Q11, 261216-web-canvas-fidelity]. Nenhuma
  regra de base dá visual a um elemento sem classe (`a`, `p`, listas, `dl` e
  `dd`, `table`, `strong` e `b`, `th`, `h2`, `h3`, `fieldset`): o visual vem
  das classes da tela e do kit, como no admin.
- **Links** [I-01; 261216-web-canvas-fidelity]: um link com aparência de
  botão nunca é sublinhado (o `buttonVariants` leva `no-underline`); um link de
  texto usa a cor de link do tema (`text-link`, a variável `--link`), é
  sublinhado e fica mais escuro no hover, com a cor do hover também no tema.
  `text-primary` não é cor de link.
- **Valores do canvas no tema** [C-05, C-06; 261216-web-canvas-fidelity]:
  sombras, raios, pesos e tamanhos da escala tipográfica do canvas, e as
  larguras e alturas que se repetem entre telas (por exemplo, o conteúdo de
  1180 px, os formulários de 880 px, a conta de 960 px e o topo de 73 px), são
  variáveis do `theme.css`, ligadas ao Tailwind pelo `@theme`; um valor de uma
  tela só pode ficar na classe dela [Q10, 261216-web-canvas-fidelity]; nenhuma
  sombra vem do Tailwind padrão (`shadow-lg`) nem de uma cor solta. Sombra só
  no cartão da entrada e nos diálogos, como no canvas.
- **Kit compartilhado e variantes só do app** [C-04; R-02;
  261216-web-canvas-fidelity]: um arquivo do kit de `src/components/ui` que
  existe nos dois apps só muda quando o visual do admin fica igual, e a mudança
  é copiada nos dois; quando o app pede outro visual, a variante fica num
  arquivo só do web em `src/components/ui`, numa lista fechada do teste de
  paridade do admin [Q9, 261216-web-canvas-fidelity]. Uma variável do tema que
  o admin usa nunca muda de valor por causa do app; o app ganha uma variável
  nova [Q8, 261216-web-canvas-fidelity].
- **A prancheta vale** [Q2 do escopo; 261216-web-canvas-fidelity]: numa troca
  de visual que segue um canvas, cada tela é refeita a partir da sua prancheta,
  não a partir de uma lista de diferenças. Só fica um desvio que a CSP, as
  regras do projeto ou a estrutura lida pelos specs exigem, cada um registrado
  na lista de desvios e aprovado pelo fundador; os desvios do app aceitos em
  intents anteriores deixam de valer.
- **Peso 500 dos textos** [I-02; 261216-web-canvas-fidelity]: `font-medium`
  só é usado no `apps/web` com o arquivo 500 da Plus Jakarta Sans carregado
  pelo `layout.tsx`; no admin, o arquivo existe (paridade das pastas de
  fontes), mas o peso 500 dos textos não é carregado, para o visual dele não
  mudar [Q7, 261216-web-canvas-fidelity].
- **Site estático com CSP por hash** [Q2, Q7, Q12, 261221-site-comercial;
  C-03, C-04, C-05, C-06, C-11; R-01]: o `apps/site` gera só arquivos
  estáticos, sem servidor nem nonce. A CSP do site autoriza scripts por hash
  (SHA-256), calculado no build a partir da saída gerada, nunca por
  `'unsafe-inline'`; o único script próprio inline é o script do tema, com o
  mesmo texto fixo do `apps/web`, e qualquer outro script que o gerador puser
  na página entra pelo hash calculado no build ou sai da página. Nenhum
  elemento usa o atributo `style`, e o ESLint do site tem as mesmas regras
  `react/forbid-dom-props`, `react/forbid-component-props` e `react/no-danger`
  dos outros apps, com a exceção só no arquivo do script do tema. Nenhum
  script, fonte, imagem ou pixel de terceiro: fontes WOFF2 e imagens servidas
  pelo próprio site. "Entrar" e os links de Termos de uso e de Política de
  privacidade apontam para o app; o site não tem login nem páginas legais
  próprias. A escolha do gerador fica para o desenho, pelo critério de
  `raid-log.md` R-01; um gerador fora do Next.js é um pacote novo e entra com
  decisão registrada do responsável.
- **Tema, fontes e kit do site** [Q2, 261221-site-comercial; C-05, C-06,
  C-19]: o `theme.css`, as fontes com o `OFL.txt`, o runtime
  do tema (mesma chave `memetrade.theme`) e o `cn()` do site são cópias dos do
  `apps/web`, conferidas por um teste de paridade no `apps/site`, como o admin
  faz; o que o site precisa a mais vira variável nova ou arquivo só do site, e
  nenhum arquivo do `apps/web` nem do `apps/admin` muda de valor por causa do
  site. Os textos ficam num catálogo do site em português do Brasil, inclusive
  os `aria-label`.
- **Rotas públicas da API para o site** [Q11, 261221-site-comercial; C-08,
  C-09, C-10, C-12]: as rotas do pedido de convite e da contagem de
  visitas seguem o padrão das rotas públicas de hoje: política de CORS própria,
  registrada antes de `/api/v1/**`, só com a origem do site, só os métodos da
  rota e sem credenciais; limitador por IP com contador próprio; filtro numa
  posição do `FilterOrder` antes da autenticação; isenção na
  `AuthenticationFilter`; entrada `GLOBAL` no `tenancy/route-registry.yml`;
  contrato no `openapi-guest.yaml`; comparação de caminho por
  `RequestPaths.normalized`; log só com o modelo da rota, sem IP, e-mail nem
  corpo. O `POST` do pedido de convite manda `Idempotency-Key` como os demais:
  o navegador gera a chave e o CORS da rota libera esse cabeçalho; uma isenção do `IdempotencyKeyFilter` só entra com decisão registrada no
  desenho. A tabela nova entra pela migração `0038`, aditiva, com `--rollback`.
- **"Lista de espera" no admin** [Q12, 261221-site-comercial; C-16, C-19;
  R-05]: a tela segue o padrão das telas do admin
  (`src/app/<rota>/page.tsx` com `AdminShell`, feature própria, textos no
  catálogo do admin, item no `ADMIN_NAV_ITEMS` com ícone do `lucide-react`),
  com rota e rótulo próprios, separados de `/pedidos` (pedidos de titular),
  usando o kit do admin como está; em 360 px a tabela rola dentro de uma
  `TableScroll` e a página não rola para o lado.
- **Cadastro na API** [Q5, 261229-cadastro-usuario]: o cadastro é do módulo
  `identity`, que cria a conta; os outros módulos o leem só por interface
  pública, com regra ArchUnit. A normalização de e-mail tem um lugar só, usado
  pelo `identity` e pela `waitlist`, sem cópia da regra. O CPF tem um tipo próprio
  cujo texto padrão sai mascarado; o valor inteiro só existe entre a chegada da
  requisição e a cifra, e só a peça da cifra o lê de volta. A cifra autentica o
  valor (um dado adulterado é recusado) e usa só o que o JDK oferece, sem pacote
  novo.
- **Contrato do cadastro** [261229-cadastro-usuario]: os campos e as rotas novas
  entram em `openapi-guest.yaml` e `openapi-admin.yaml`, com os tipos dos apps
  gerados deles, e no `tenancy/route-registry.yml` com o teste negativo. Cada
  recusa tem um código de erro estável, e o erro de campo diz o nome do campo,
  nunca o valor. Nenhuma resposta leva o CPF inteiro. Nenhum dado pessoal vai no
  caminho nem nos parâmetros do endereço, porque o endereço vai para logs. Uma
  escrita com `Idempotency-Key` não devolve dado do cadastro, porque a resposta
  fica guardada por 24 horas. As recusas do login continuam com uma auditoria por
  tentativa, só com o código do motivo.
- **Trava e bloqueio** [261229-cadastro-usuario]: a trava de cadastro pendente é
  um filtro próprio, com posição no `FilterOrder`, no desenho do
  `TermsReacceptanceFilter`: caminho comparado por `RequestPaths.normalized`,
  lista fechada de rotas liberadas que reusa `RealTermsRoutes`, e recusa quando o
  estado não pode ser lido. O bloqueio da conta não usa o estado `DISABLED` como
  ele é hoje, porque esse estado encerra a sessão e corta o saque.
- **Formulário do cadastro no app** [261229-cadastro-usuario]: os dados ficam só
  no estado da tela; recarregar a página apaga o que foi digitado, e o texto da
  tela avisa. A conferência no navegador ajuda a pessoa; quem decide é o
  servidor. O campo usa o kit de hoje (`CanvasField`, `CanvasInput` e o
  `<select>` nativo), com rótulo visível, erro ligado ao campo e foco no primeiro
  erro. Nenhum pacote novo de CPF, máscara, data ou países: a lista de países é um
  arquivo do projeto com os códigos ISO 3166-1, e um teste confere que a do app e a
  da API são iguais. Uma página nova do convidado entra em `isPrivatePage`, para
  sair com `no-store`, e um `messages.ts` novo entra no `prohibited-terms.test.ts`.
- **"Usuários" no admin** [Q4, 261229-cadastro-usuario]: a tela segue o padrão das
  telas do admin (`src/app/<rota>/page.tsx` com `AdminShell`, feature própria,
  textos no catálogo, item no `ADMIN_NAV_ITEMS` com ícone do `lucide-react`) e
  usa o kit do admin como está, nos dois temas. O CPF chega já mascarado da API;
  o app nunca recebe o valor inteiro para esconder. Bloquear e desbloquear pedem
  confirmação num diálogo que diz que o saque continua disponível. Em 360 px a
  tabela rola dentro de uma `TableScroll` e a página não rola para o lado.
## Forbidden

<!-- Team-specific forbidden patterns -->

## Mandated

<!-- Team-specific mandates -->

## Corrections

<!-- Self-learning loop appends here. -->
