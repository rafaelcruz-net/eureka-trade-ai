# Especificação de infraestrutura — U4 `u4-real-web`

Base: `construction/u4-real-web/nfr-requirements/` (`performance-requirements.md`, `security-requirements.md`, `tech-stack-decisions.md`) e `nfr-design/` (`performance-design.md`, `security-design.md`, `logical-components.md`), `functional-design/functional-spec.md` (F1 a F5) e `rules.md` (BR7.1 a BR7.6, BR8.7), com as decisões do fundador de 2026-12-15 (Q1 a Q14 do desenho funcional), `inception/domain-design/components.md` (`WebRealScreens`), `inception/contract-design/contract-summary.md` (C3, C5), `team.md` (Deployment: "Flags" e "Fidelidade ao canvas e publicação") e os arquivos de hoje no commit `9869c6a` (`docker-compose.yml`, `infra/docker-compose.test.yml`, `infra/docker-compose.real.yml`, `apps/api/src/main/resources/application.yml`, `apps/txsigner/src/main/resources/application.yml`, `apps/web/src/middleware.ts`, `scripts/verify.sh`) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As decisões citadas como "Q1" a "Q14 do desenho funcional" estão em `construction/u4-real-web/functional-design/functional-design-questions.md`.

## Resumo

A U4 não cria nem muda infraestrutura [scope]. Ela muda só o visual e o texto das cinco telas do REAL do `apps/web` (W15 a W20) e o `RealBadge` onde ele aparece. Não muda `apps/api`, worker, `apps/txsigner`, contrato (`openapi-guest.yaml`, `lib/api/schema.d.ts`), rota, chamada, tabela, job nem flag (BR7.5; NFR7.1). O diff fica em `apps/web/src/**`, em `apps/web/e2e-captures/captures.spec.ts` e numa única linha de teste fora do `apps/web`: os pares `['gain', 'muted']` e `['loss', 'muted']` em `apps/admin/src/lib/theme/contrast.ts`, a cópia que o `apps/admin/src/lib/theme/parity.test.ts` exige igual à do web. Esse arquivo só é importado por testes, então o código de produção do `apps/admin` não muda (NFR9.1). Este intent `mvp` não implanta nada; a publicação na AWS espera o fim do intent e segue o fluxo do `team.md` (Deployment), com o portão de carga do cenário `charts` com a busca, que vem da U2 e que a U4 não amplia (NFR7.2, NFR7.3).

## Implantação

| Faceta | Escolha | Justificativa |
|---|---|---|
| Computação | as mesmas tarefas `api`, `worker`, `txsigner`, `web` e `admin` (contêineres); nenhum processo, job agendado, executor nem pool novo | a Unit só muda o navegador (NFR7.1) |
| Rede | sem mudança: mesmos hosts, balanceador, rotas, portas e regras de segurança | nenhuma tela chama rota nova do REAL; os links novos levam só a páginas do próprio app (`/`, `/real/*`), sem `target` nem site de fora (NFR12.4, NFR13.2) |
| Armazenamento | nenhuma tabela, coluna, índice, migração nem contagem de changesets dos `Migration00xxIT` muda | nada novo é gravado; o passo do trilho da ativação fica só no estado da tela, sem `localStorage` nem `sessionStorage` (NFR15.1) |
| Ambientes | local (Docker Compose do `verify.sh`) e CI; a mainnet não recebe a U4 neste intent | `team.md` (Deployment); escopo `mvp` sem fase de operação |
| IaC | nenhuma linha em `infra/terraform/` nem em `infra/observability/` | nenhum recurso novo |
| Tamanho das tarefas | CPU e memória sem mudança | nenhuma leitura nem chamada a mais por tela (NFR13.2, NFR13.3) |
| Imagens | os mesmos Dockerfiles; nenhuma dependência nova nos `package.json` dos dois apps, no `pnpm-lock.yaml` nem no `pom.xml`; nenhum arquivo de fonte novo (o teto de 107 520 bytes por app continua) | NFR13.1, NFR13.4 |
| Configuração e segredos | nenhuma variável de ambiente nova, nenhum `NEXT_PUBLIC_*`, nenhum segredo | NFR15.10 |
| Flags do REAL | `memetrade.real.enabled` e `txsigner.real.enabled` sem mudança (ver "REAL desligado por padrão") | NFR15.2; `team.md` (Deployment, Flags) |
| CSP | `apps/web/src/middleware.ts` não muda: `style-src 'self' 'nonce-…'`, `font-src 'self'`, sem `'unsafe-inline'` | NFR12.1; `project.md` (Forbidden) |

## REAL desligado por padrão

Conferido no commit `9869c6a`; a U4 não muda nenhuma destas linhas:

| Lugar | Valor de hoje | Papel |
|---|---|---|
| `apps/api/src/main/resources/application.yml` (`memetrade.real.enabled`, api e worker) | `false`, fixo, sem padrão vindo do ambiente | só `MEMETRADE_REAL_ENABLED=true` numa implantação liga; desligado, as rotas de risco respondem `403 REAL_DISABLED` |
| `apps/api/src/main/resources/application.yml` (`memetrade.real.seed-test-release`) | `false` | a liberação de teste só existe no perfil de teste com a variável ligada |
| `apps/txsigner/src/main/resources/application.yml` (`txsigner.real.enabled`) | `false` | desligado, o TxSigner não cria chave e só assina saque de carteira criada antes |
| `docker-compose.yml` e `infra/docker-compose.test.yml` | nenhuma variável do REAL | composição padrão com o REAL desligado |
| `infra/docker-compose.real.yml` | `MEMETRADE_REAL_ENABLED`, `MEMETRADE_REAL_SEED_TEST_RELEASE` e `TXSIGNER_REAL_ENABLED` em `'true'` | camada de teste local: validador Solana local e KMS simulado; usada pelo `verify.sh` (linha 11), portanto pelos jobs `smoke` e `e2e` e pelo `captures`; nunca chega à AWS |
| Terraform (`infra/terraform/`, definições de tarefa) | sem mudança | mudar uma flag é implantação auditada separada, nunca junto com código (`team.md`) |

Observação para o fundador: o `performance-design.md` da U4 (NFR4.3, "Estado de hoje") diz que o `captures` não liga o REAL. O `captures` roda uma cópia do `verify.sh`, que sobe a camada `infra/docker-compose.real.yml`; então o REAL está ligado no servidor local do `captures`, como nos specs `real-*`. O desenho das capturas não muda por isso: as respostas simuladas por `page.route` deixam W15 a W20 no estado da prancheta (W16 sem carteira, no consentimento) qualquer que seja o estado da conta do smoke depois dos specs `zz-real-*`, e abortam todo método que grava. Detalhe em `cicd-pipeline.md`.

## Serviços de infraestrutura

| Serviço | Papel | Configuração | Observações |
|---|---|---|---|
| PostgreSQL (RDS na mainnet; contêiner no local e na CI) | banco | sem mudança | nenhuma consulta nova; as telas usam as leituras de hoje (`reads.release`, `reads.wallet`, `reads.pnl`, `reads.orders` com `limit` 20, `listRealConditionals` com `limit` 20 só na aba aberta) |
| TxSigner e KMS (simulado no local; real na mainnet) | assinatura | sem mudança | nenhuma tela ganha caminho que assina, envia ou prepara transação; "Cancelar" do consentimento é só um link para `/` (NFR15.4) |
| Balanceador (ALB) | balanceador | sem mudança | nenhuma rota nem parâmetro de query novo |
| Limitadores de hoje | proteção das rotas | sem mudança | nenhuma leitura a mais por abertura (NFR13.2); a exportação continua com o limite de 10 por hora (NFR15.5) |
| Cache, fila, busca, CDN, DNS | nenhum | — | nada novo |

Não há recurso compartilhado novo entre Units. O `RealBadge` é do `apps/web` e o `badge.tsx` do kit não muda, então nenhum arquivo de `src/components/ui` precisa de cópia no `apps/admin`. A única peça compartilhada tocada é o par de arquivos de teste `lib/theme/contrast.ts` (web e admin), mantido igual pelo `parity.test.ts`.

## Compatibilidade e rollback

Não há implantação neste intent. No ambiente local e na CI, voltar a U4 é reverter o commit, sem migração, dado, flag nem contrato a desfazer. Como a API não muda, não há combinação de versões a tratar: o app novo e o antigo leem o mesmo contrato. Na publicação futura, o rollback segue o `rollback-runbook.md` de hoje: só a imagem do `web` volta; o saque continua disponível durante todo o rollback, como hoje.

## Assumptions & Open Questions

None.
