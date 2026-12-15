# Especificação de infraestrutura — U5 `u5-admin`

Base: `construction/u5-admin/nfr-requirements/` (`performance-requirements.md`, `security-requirements.md`, `tech-stack-decisions.md`) e `nfr-design/` (`performance-design.md`, `security-design.md`, `logical-components.md`, com a revisão 1, R-01 a R-06), `functional-design/functional-spec.md` (F1 a F11), `rules.md` (BR12.1, BR12.7 a BR12.10 e a tabela "Casos afetados (BR12.1)") e `frontend-components.md`, com as decisões do fundador de 2026-12-15 (Q3 B, Q8 C, Q9 B com a frase de irreversibilidade, Q10 A, Q11 A, Q12 A; as demais com a recomendada; desvios nº 41 e nº 42; o par `text-secondary` sobre `muted` autorizado), `inception/domain-design/components.md` (`AdminShell`, `AdminScreens`), `inception/contract-design/contract-summary.md` (C4, C5), `team.md` (Deployment: "Flags" e "Fidelidade ao canvas e publicação") e os arquivos de hoje no commit `e0d6245` (o código dos apps é o mesmo do `c5ec61a`): `docker-compose.yml`, `infra/docker-compose.test.yml`, `infra/docker-compose.real.yml`, `apps/api/src/main/resources/application.yml`, `apps/txsigner/src/main/resources/application.yml`, `apps/admin/src/middleware.ts`, `apps/admin/src/lib/theme/parity.test.ts` e `scripts/verify.sh` [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As decisões citadas como "Q1" a "Q12 do desenho funcional" estão em `construction/u5-admin/functional-design/functional-design-questions.md`; a "Q1 do desenho de infraestrutura" está em `infrastructure-design-questions.md` desta pasta.

## Resumo

A U5 não cria nem muda infraestrutura [scope]. Ela muda só o visual e o texto da entrada, da moldura e das 17 telas do `apps/admin` (A00 a A17). Não muda `apps/api`, worker, `apps/txsigner`, contrato (`openapi-admin.yaml`, `apps/admin/src/lib/api/schema.d.ts`), rota, chamada, tabela, job nem flag (BR12.8; NFR7.1). Fora de `apps/admin/src/**`, o diff fica em seis arquivos do `apps/web`, todos autorizados:

| Arquivo | O que muda | Por quê |
|---|---|---|
| `apps/web/src/components/ui/page-heading.tsx` | propriedade opcional `describedBy` (vira `aria-describedby` no h1); cópia byte a byte da do admin | o `parity.test.ts` do admin exige o kit igual; sem a propriedade, nenhuma tela do web muda (contrato C4, acréscimo opcional livre) |
| `apps/web/src/components/ui/page-heading.test.tsx` | casos da propriedade nova | cobertura do kit no web |
| `apps/web/src/lib/theme/contrast.ts` | o par `['text-secondary', 'muted']` no `TEXT_PAIRS` | cópia exigida pelo `parity.test.ts`; só testes importam o módulo; autorizado pelo fundador (revisão 1 do desenho de NFR, R-06) |
| `apps/web/src/app/theme.test.ts` | `toContainEqual(['text-secondary', 'muted'])` | confere o par novo nas duas paletas |
| `apps/web/e2e/real-ui/real-ui.spec.ts` | só o caso 5: "Vigente" e o motivo do kill switch REAL preenchido na tela | BR12.1; Q10 e Q12 |
| `apps/web/e2e/zz-admin-default-filter/admin-default-filter.spec.ts` | o cartão e o aviso fixo saem; a versão vigente passa à linha do histórico e ao "Versão vigente: N" | Q8 (C); fora do `verify.sh` |

Este intent `mvp` não implanta nada; a publicação na AWS espera o fim do intent e segue o fluxo do `team.md` (Deployment), com o portão de carga do cenário `charts` com a busca, que vem da U2 e que a U5 não amplia (NFR7.2, NFR7.3).

## Implantação

| Faceta | Escolha | Justificativa |
|---|---|---|
| Computação | as mesmas tarefas `api`, `worker`, `txsigner`, `web` e `admin` (contêineres); nenhum processo, job agendado, executor nem pool novo | a Unit só muda o navegador do admin (NFR7.1) |
| Rede | sem mudança: mesmos hosts, balanceador, rotas, portas, CORS administrativo e regras de segurança | nenhuma tela chama rota nova; os links novos ("Documentos", "← Voltar para os pedidos", "Detalhe", abas "Áreas do REAL") levam só a páginas do próprio admin, sem `target` nem site de fora (NFR12.4, NFR13.2) |
| Armazenamento | nenhuma tabela, coluna, índice, migração nem contagem de changesets dos `Migration00xxIT` muda | nada novo é gravado; o motivo do kill switch REAL fica só no `useState` da tela, nunca no `localStorage`, no `sessionStorage` nem em cookie (NFR15.1) |
| Ambientes | local (Docker Compose do `verify.sh`) e CI; a mainnet não recebe a U5 neste intent | `team.md` (Deployment); escopo `mvp` sem fase de operação |
| IaC | nenhuma linha em `infra/terraform/` nem em `infra/observability/` | nenhum recurso novo |
| Tamanho das tarefas | CPU e memória sem mudança | nenhuma leitura nem chamada a mais por tela (NFR13.2, NFR13.3) |
| Imagens | os mesmos Dockerfiles; nenhuma dependência nova nos `package.json` dos dois apps, nos `pnpm-lock.yaml` nem nos `pom.xml`; nenhum arquivo de fonte novo (o teto de 107 520 bytes de fontes por app continua); os ícones `ShieldCheck`, `ArrowLeft` e `Check` vêm do `lucide-react` 1.84.0 que o admin já tem | NFR13.1, NFR13.4 |
| Configuração e segredos | nenhuma variável de ambiente nova, nenhum `NEXT_PUBLIC_*`, nenhum segredo; o serviço `admin` do `docker-compose.yml` não muda | NFR15.1, NFR15.11 |
| Flags do REAL | todas sem mudança (ver "REAL desligado por padrão") | `team.md` (Deployment, Flags); NFR15.4, NFR15.5 |
| CSP do admin | `apps/admin/src/middleware.ts` não muda: a política inteira de hoje, com `style-src 'self' 'unsafe-inline'` (limitação aceita R-07 do admin: o Next.js injeta estilo inline, e estilo não executa script) e `script-src` com nonce e `'strict-dynamic'`; a U5 não aperta nem afrouxa | NFR12.1; o `middleware.test.ts` compara a política inteira |
| CSP do web | `apps/web/src/middleware.ts` não muda (sem `'unsafe-inline'`); a regra do `project.md` (Forbidden) não é tocada | NFR12.1 |

## REAL desligado por padrão

Conferido no commit `e0d6245`; a U5 não muda nenhuma destas linhas. A lista cobre todas as flags do REAL que a camada de teste liga ou deixa no padrão (aprendizado da revisão da U4, R-01):

| Flag (variável) | `application.yml` (padrão) | `infra/docker-compose.real.yml` (só local e CI) | Papel |
|---|---|---|---|
| `memetrade.real.enabled` (`MEMETRADE_REAL_ENABLED`) | `false`, fixo, sem padrão vindo do ambiente | `'true'` na `api` e no `worker` | desligado, as rotas que abrem risco respondem `403 REAL_DISABLED`; leitura e saque continuam |
| `memetrade.real.seed-test-release` (`MEMETRADE_REAL_SEED_TEST_RELEASE`) | `false` | `'true'` só na `api` | a liberação de teste só existe nessa camada |
| `memetrade.real.exits.enabled` (`MEMETRADE_REAL_EXITS_ENABLED`) | `${MEMETRADE_REAL_EXITS_ENABLED:false}` | `'true'` na `api` e no `worker`, com `MEMETRADE_REAL_EXITS_ADAPTER: simulated` | saídas condicionais do REAL |
| `memetrade.real.close-requests.enabled` (`MEMETRADE_REAL_CLOSE_REQUESTS_ENABLED`) | `${MEMETRADE_REAL_CLOSE_REQUESTS_ENABLED:false}` | `'true'` na `api` e no `worker` | pedidos de fechamento usados pelo `zz-real-close-delete` |
| `memetrade.real.own-quantity-sell` (`MEMETRADE_REAL_OWN_QUANTITY_SELL`) | `${MEMETRADE_REAL_OWN_QUANTITY_SELL:false}` | não definida (fica `false`) | venda só da quantidade própria do bot |
| `txsigner.real.enabled` (`TXSIGNER_REAL_ENABLED`) | `false` | `'true'` no `txsigner` | desligado, o TxSigner não cria chave e só assina saque de carteira criada antes |
| `docker-compose.yml` e `infra/docker-compose.test.yml` | — | nenhuma variável do REAL | composição padrão com o REAL desligado |
| Terraform (`infra/terraform/`, definições de tarefa) | sem mudança | — | mudar uma flag é implantação auditada separada, nunca junto com código (`team.md`) |

A camada `infra/docker-compose.real.yml` entra pelo `COMPOSE` da linha 11 do `scripts/verify.sh`, então está ligada nos jobs `smoke` e `e2e` e no `captures` (o `run-captures.sh` roda uma cópia do `verify.sh`); ela nunca chega à AWS. Os specs do admin que rodam no `verify.sh` (`real-ui`, `u8-admin-feedback`, `u4-admin-width`, `data-requests`, `anonymization`) já rodam com esse REAL local ligado hoje, e a U5 não muda isso. O kill switch REAL e a liberação continuam no banco, sem flag nova.

## Serviços de infraestrutura

| Serviço | Papel | Configuração | Observações |
|---|---|---|---|
| PostgreSQL (RDS na mainnet; contêiner no local e na CI) | banco | sem mudança | nenhuma consulta nova; as telas usam as leituras de hoje (`getSystemStatus`, `getKillSwitch`, `listInvites`, `listFeedback` por cursor, `listDefaultFilterVersions`, `getAffectedBots` só ao afrouxar, `getBetaGoals`, `listDataRequests`, `getDataRequest`, `listRealUsers` com 20 por página, `getRealUser`, `listRealTokenBlocks`, `getRealKillSwitch`, `listRealDivergences`); a coluna Divergência lê `openDivergences` da mesma resposta de `listRealUsers` (Q11) |
| Trilha de auditoria (tabela de hoje, servidor) | auditoria | sem mudança | as ações do admin fazem as mesmas chamadas, com o mesmo corpo e a mesma `Idempotency-Key`; o motivo do kill switch REAL chega à mesma rota e à mesma auditoria (NFR15.3, NFR15.4, NFR15.6) |
| TxSigner e KMS (simulado no local; real na mainnet) | assinatura | sem mudança | nenhuma tela do admin assina nem envia transação |
| Balanceador (ALB) | balanceador | sem mudança | nenhuma rota nem parâmetro de query novo |
| Limitadores de hoje | proteção das rotas | sem mudança | nenhuma leitura a mais por abertura (NFR13.2) |
| Cache, fila, busca, CDN, DNS | nenhum | — | nada novo |

## Infraestrutura compartilhada

| Recurso compartilhado | Unit dona | Units que usam | Fronteira de acesso |
|---|---|---|---|
| `components/ui/page-heading.tsx` (kit, dois apps) | U1 (contrato C4) | U5 muda; U1 a U4 usam no web | cópia byte a byte nos dois apps, conferida pelo `parity.test.ts` do admin; sem `describedBy` o h1 é o de hoje |
| `lib/theme/contrast.ts` (só testes, dois apps) | U1 (contrato C5) | U4 e U5 acrescentam pares | cópia byte a byte (`parity.test.ts`); lido pelo `theme.test.ts` dos dois apps, pelo `shell.test.tsx` e pelo `base.test.tsx` do web e pelo `real-admin.test.tsx` do admin |
| Catálogos do admin (`lib/i18n/messages.ts`, `features/real/messages.ts`, `features/legal/messages.ts`) | U1 (contrato C5) | U5 | lista fechada `CATALOGS` do `prohibited-terms.test.ts`; nenhum `*messages.ts` novo |

Nenhum outro recurso é compartilhado. Os componentes novos (`LegalTabs`, `StatusCard`, `StatusGroup`, `FeedbackCard`, `BackLink`) e o `components/Dialog.tsx` do admin ficam fora de `src/components/ui` e não pedem cópia no web.

## Compatibilidade e rollback

Não há implantação neste intent. No ambiente local e na CI, voltar a U5 é reverter o commit, sem migração, dado, flag nem contrato a desfazer. Como a API não muda, não há combinação de versões a tratar: o admin novo e o antigo leem o mesmo contrato. Na publicação futura, o rollback segue o `rollback-runbook.md` de hoje: só as imagens do `admin` e do `web` voltam; o saque continua disponível durante todo o rollback, como hoje.

## Assumptions & Open Questions

None.
