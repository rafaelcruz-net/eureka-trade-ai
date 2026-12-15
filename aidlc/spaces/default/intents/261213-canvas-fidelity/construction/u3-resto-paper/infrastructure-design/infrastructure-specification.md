# Especificação de infraestrutura — U3 `u3-resto-paper`

Base: `construction/u3-resto-paper/nfr-requirements/` (`performance-requirements.md`, `security-requirements.md`, `tech-stack-decisions.md`) e `nfr-design/` (`performance-design.md`, `security-design.md`, `logical-components.md`), `functional-design/functional-spec.md` (F1 a F9) e `rules.md` (BR1.8, BR1.9), com as decisões do fundador de 2026-12-14 (Q5 `selectionKind`; Q19 sem portão de carga), `inception/domain-design/components.md` (`WebPaperScreens`), `inception/contract-design/contract-summary.md` (C3 a C5 e as regras de dono), `team.md` (Deployment: "Fidelidade ao canvas e publicação") e os arquivos de hoje (`docker-compose.yml`, `apps/api/openapi/openapi-guest.yaml`, `apps/web/src/middleware.ts`) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As decisões citadas como "Q5" e "Q19 do desenho funcional" estão em `construction/u3-resto-paper/functional-design/functional-design-questions.md`.

## Resumo

A U3 não cria nem muda infraestrutura [scope]. A Unit muda as telas do PAPER, da conta, do convite, do novo aceite e das páginas legais do `apps/web`, e faz uma única mudança no servidor: o campo opcional `selectionKind` no `BotSummary` do módulo `bots`, copiado do `TokenSelection` do bot que a leitura já carrega (JSONB da própria linha `bot`) dentro de `BotSummaryView.of(Bot, Instant)`. Não há rota, consulta, tabela, coluna, índice, migração, job, fila nem cache novo (NFR7.1). O `apps/admin` não muda. Este intent `mvp` não implanta nada; a publicação na AWS espera o fim do intent e segue o fluxo do `team.md` (Deployment), com o portão de carga do cenário `charts` com a busca, que vem da U2 e que a U3 não amplia (Q19; NFR7.2, NFR7.3).

## Implantação

| Faceta | Escolha | Justificativa |
|---|---|---|
| Computação | as mesmas tarefas `api`, `worker`, `web` e `admin` (contêineres); nenhum processo, job agendado, executor nem pool novo | o campo é um enum copiado de um agregado já em memória; `of` continua com a assinatura `(Bot, Instant)`, sem repositório nem porta, o que impede uma leitura a mais por construção (NFR7.1) |
| Rede | sem mudança: mesmos hosts, mesmo balanceador, mesmas rotas, portas e regras de segurança; o canal ao vivo do painel continua o mesmo (fetch em leitura contínua) | `GET /api/v1/bots`, os comandos e o canal ao vivo só ganham um campo opcional na resposta; `tenancy/route-registry.yml` sem mudança (NFR15.3) |
| Armazenamento | nenhuma tabela, coluna, índice nem migração; nenhuma contagem de changesets dos `Migration00xxIT` muda | o `selectionKind` não é gravado: é calculado na leitura a partir da coluna JSONB de seleção que já existe (BR1.8) |
| Corpo da resposta idempotente | o `BotCommandService.command` passa a guardar o enum no corpo serializado de um item, alguns bytes a mais por comando, na tabela de idempotência de hoje, sem mudança de esquema nem de retenção | NFR7.1, NFR15.3; nenhum dado da seleção além do tipo |
| Ambientes | local (Docker Compose do `verify.sh`) e CI; a mainnet não recebe a U3 neste intent | `team.md` (Deployment); escopo `mvp` sem fase de operação |
| IaC | nenhuma linha em `infra/terraform/` nem em `infra/observability/` | nenhum recurso novo |
| Tamanho das tarefas | CPU e memória das tarefas sem mudança | custo por item de alguns bytes no JSON, em páginas de no máximo 100 itens (`MAX_LIMIT` de hoje); sem efeito mensurável no heap (NFR7.1) |
| Imagens | os mesmos Dockerfiles; nenhuma dependência nova nos `package.json` dos dois apps, no `pnpm-lock.yaml` nem no `pom.xml`; nenhum arquivo de fonte novo (o teto de 107 520 bytes por app continua) | NFR13.1, NFR13.4 |
| Configuração e segredos | nenhuma variável de ambiente nova, nenhum `NEXT_PUBLIC_*`, nenhum segredo; as flags do REAL não mudam | NFR15.5; `team.md` (Deployment, Flags) |
| CSP | os middlewares dos dois apps não mudam: `style-src 'self' 'nonce-…'`, `font-src 'self'`, sem `'unsafe-inline'`; `Referrer-Policy: no-referrer` | NFR12.1; `project.md` (Forbidden) |

## Serviços de infraestrutura

| Serviço | Papel | Configuração | Observações |
|---|---|---|---|
| PostgreSQL (RDS na mainnet; contêiner no local e na CI) | banco | sem mudança: mesmo pool Hikari, sem `statement_timeout` novo, nenhuma consulta nova | a lista de bots, o `DashboardMarkPoller` e os comandos usam as leituras de hoje (`bots.list`); o campo vem do JSONB já lido |
| Balanceador (ALB) | balanceador | sem mudança: o mesmo alvo da `api` e do `web`, o mesmo log de acesso no S3 com expiração de 90 dias | nenhuma rota nem parâmetro de query novo; o `kind` que o `BotCreate` põe no endereço do assistente é rota do `web` (`/bots/new/{botId}?kind=…`), só com os três valores fechados, nunca texto da pessoa, e sai do endereço depois do passo 1 (NFR15.4) |
| Limitadores de hoje | proteção das rotas | sem mudança | nenhuma tela da U3 faz leitura a mais por abertura (NFR13.2) |
| Cache, fila, busca, CDN, DNS | nenhum | — | nada novo |

Não há recurso compartilhado novo entre Units. O `BotSummary` é do módulo `bots`; o contrato `openapi-guest.yaml` e os tipos gerados do `apps/web` mudam no mesmo commit, e o `openapi-admin.yaml` não tem `BotSummary`, então o `apps/admin` não muda. A moldura e o kit da U1 e a busca da U2 são usados sem mudança de infraestrutura.

## Compatibilidade e rollback

Não há implantação neste intent. No ambiente local e na CI, voltar a U3 é reverter o commit, sem migração nem dado a desfazer. O campo é opcional e aditivo (`contract-summary.md`, "Regras de dono e de mudança": campo opcional é mudança livre), então as quatro combinações funcionam:

| Combinação | Efeito |
|---|---|
| app novo com API nova | a coluna "Seleção" mostra o tipo |
| app novo com API antiga (rollback só da imagem da `api`) | o item vem sem o campo e a coluna mostra "desconhecido" no selo neutro, nunca vazio nem um tipo inventado (NFR15.4) |
| app antigo com API nova (rollback só da imagem do `web`) | o app antigo ignora o campo; o painel monta o `BotSummary` campo a campo e descarta o extra (`envelopes.ts`) |
| resposta idempotente guardada antes da implantação, repetida depois | volta sem o campo e cai no "desconhecido" do caso acima |

Na publicação futura, o rollback segue o `rollback-runbook.md` de hoje: só as imagens voltam, sem migração a reverter.

## Assumptions & Open Questions

None.
