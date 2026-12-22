# Evidências da descoberta de práticas — intent `261221-site-comercial`

Escrito em 2026-12-21 pelo `aidlc-pipeline-deploy-agent` (rascunho do Passo 2, integrado no Passo 5 com as respostas
da entrevista), numa execução só do líder (os colaboradores estão desligados neste escopo `mvp`, então não há
contribuições de apoio). Projeto brownfield, nova
execução: a base afirmada são as cinco seções de `aidlc/spaces/default/memory/team.md`, mais as regras de
`aidlc/spaces/default/memory/project.md`. Nenhum teste, build ou programa do projeto foi executado; tudo vem de leitura
de arquivos e do histórico do git, no commit `cbb6f9906137a471295258ad4455a58832247c8c`.

## O que foi inspecionado

### Base afirmada

- `aidlc/spaces/default/memory/team.md`: as cinco seções (Way of Working, Walking Skeleton, Testing Posture,
  Deployment, Code Style), copiadas por inteiro em `team-practices.md`. Conferido com `diff` contra as linhas 8 a 1108
  do `team.md` (sem `## Guard Policy`): nenhuma linha afirmada sai; a única linha alterada é o `**Ordering**`, que
  ganha a cláusula do pedido de convite (Q6, opção A). Acrescentadas no topo de Way of Working as duas
  linhas exigidas pela etapa (`Integration branch: main` e `Changes reach main: by direct push`), que traduzem a frase
  afirmada "As mudanças entram direto em `main`".
- `aidlc/spaces/default/memory/project.md`: regras que alcançam o intent: CSP do `apps/web` sem `'unsafe-inline'`;
  visual do `apps/admin` intocado por efeito do `apps/web`; sem promessa de lucro; convites só depois da fatia verde na
  mainnet e das SP; ponto de controle = run verde do `ci` (2026-12-13); rodar antes do push os testes de lista fechada
  que uma rota, um expurgo, uma migração ou um arquivo copiado alcançam (2026-12-13); token novo do `@theme` também no
  `twMerge` (2026-12-17); tabela larga numa `TableScroll` em 360 px (2026-11-22); comparação por parte numa troca de
  visual (2026-12-17).
- `aidlc/spaces/default/memory/org.md`: só como referência; as práticas da equipe já substituem os padrões.

### Ideação do intent

- `ideation/intent-capture/intent-statement.md` e `stakeholder-map.md` (o fundador decide sozinho, C-25).
- `ideation/feasibility/constraint-register.md` (C-01 a C-25) e `raid-log.md` (R-01 a R-08, A-01 a A-04, I-01, I-02,
  D-01 a D-05).
- `ideation/scope-definition/scope-document.md` e `intent-backlog.md` (B1 a B6; a B1 entrega o texto pronto do job da
  CI do site e a escolha do gerador pelo critério de R-01).
- `ideation/rough-mockups/reviews/review-01.md` (achados R-01 a R-08 do esboço: 320 px e 360 px, foco e estados,
  prévia ilustrativa, lista de espera em 360 px). São requisitos de produto; aqui só pesam na prática de
  acessibilidade e de capturas.

### Engenharia reversa

- `inception/reverse-engineering/developer-scan.md` (varredura focada no commit `cbb6f99`).
- `aidlc/spaces/default/codekb/eureka-trader-ai/code-structure.md` (seção "Atualização de 2026-12-21": onde vivem as
  peças que o site toca, layout das migrações, padrões de rota pública e de tela nova do admin; nenhum app web tem
  hoje um terceiro irmão nem saída estática).
- `aidlc/spaces/default/codekb/eureka-trader-ai/technology-stack.md` (seção de 2026-12-21: Next.js 15.5.28
  `standalone` com nonce por requisição; nenhuma CSP por hash existe; nenhum CloudFront, S3, ACM ou Route 53 no
  Terraform; nenhum serviço de e-mail).
- `aidlc/spaces/default/codekb/eureka-trader-ai/dependencies.md` (seção de 2026-12-21: tabela "teste ↔ código" com os
  testes de lista fechada e de guarda que cada mudança alcança; o site seria uma origem nova que nenhuma política
  conhece).
- `aidlc/spaces/default/codekb/eureka-trader-ai/code-quality-assessment.md` (seção de 2026-12-21: guardas alcançadas,
  dívida — `IdempotencyKeyFilter` com URI crua, limitadores na memória de cada tarefa — e riscos: imutabilidade dos
  textos v4, "Não usamos rastreamento", `Idempotency-Key` contra `sendBeacon`, convite sem e-mail, CI e Dependabot sem
  o terceiro app).
- `aidlc/spaces/default/codekb/eureka-trader-ai/architecture.md` (seção "Superfície pública, convites e borda na
  nuvem": a cadeia de filtros e a ordem; seção "Onde o pedido de convite e a contagem de visitas entrariam").
- `aidlc/spaces/default/codekb/eureka-trader-ai/business-overview.md` (seção "Contexto do intent
  `261221-site-comercial`": convite de uso único sem e-mail, sem envio de e-mail, sem lista de espera, sem contagem).

### Repositório

- `git log --oneline -30` e `git rev-parse HEAD` (`cbb6f99`, 2026-12-21): commits direto em `main`, mensagens em
  inglês com prefixo de tipo e o intent citado (`feat: textos-legais - …`, `docs: canvas of the commercial site…`);
  nada mostra branch ou PR.
- `.github/workflows/`: `ci.yml`, `security.yml`, `load-test.yml`, `captures.yml`. O `ci` tem os jobs `backend`,
  `frontend`, `contract`, `smoke`, `admin`, `txsigner` e `e2e`, todos com `pnpm --dir apps/web` ou `apps/admin`; nenhum
  job conhece um terceiro app. O `captures.yml` roda `apps/web/e2e-captures/run-captures.sh` e ainda não tem a entrada
  `screens` nem o `CAPTURES_RECORD_DIR` (a pendência do intent `261216-web-canvas-fidelity` continua com o
  responsável).
- `.github/dependabot.yml`: npm só para `/apps/web` e `/apps/admin` (espera de 5 dias), Docker para os três
  Dockerfiles, Compose e Actions; nenhuma entrada para um terceiro app.
- `scripts/verify.sh`: sobe `docker-compose.yml` com `infra/docker-compose.test.yml` e `infra/docker-compose.real.yml`
  e roda o Playwright do `apps/web` (pnpm fixado pelo `packageManager` do `apps/web`); 33 pastas em `apps/web/e2e/`
  (31 de specs, mais `runner` e `support`). Nenhum serviço da composição serve arquivos estáticos hoje.

## O que foi inferido

| Tema | Inferência | Base |
|---|---|---|
| Branches | Trunk-based com push direto em `main` continua; o site não muda isso | `git log`; `team.md` |
| Terceiro app | O site precisa de pasta, pnpm, Node, lint, formatação, tipos, Jest 80% e um job próprio; os workflows e (por coerência) o `dependabot.yml` ficam com o responsável, a partir de texto pronto | `developer-scan.md`; `ci.yml`; `dependabot.yml`; C-22 |
| CSP por hash | Nenhum código do projeto faz CSP por hash; a guarda precisa ler a saída do build e a CSP precisa ser um único arquivo usado pelo servidor local e pelo CloudFront | `technology-stack.md`; R-01; C-03 |
| Esqueleto | A fatia é a B1 (página mínima + pedido ponta a ponta); o ambiente local precisa servir a saída estática para o spec atravessar a fatia, o que muda a composição de teste e o `verify.sh` | `intent-backlog.md`; `verify.sh` |
| Prova | Run verde do `ci` (com o job `site` aplicado) + run das capturas do site comparado com a prancheta; sem `verify.sh` local (a forma das capturas foi decidida em Q5) | `project.md` (2026-12-13, 2026-12-17); C-23 |
| Metodologia | O pedido de convite guarda e-mail (dado pessoal) e tem guarda de 90 dias e apagamento: cabe na "lógica de dados pessoais" (testes antes) | `team.md` (Ordering); C-14 |
| Rotas públicas | O padrão existe (CORS próprio, limitador, `FilterOrder`, isenção, `GLOBAL`), mas o `IdempotencyKeyFilter` exige chave em todo `POST`; isso alcança o beacon | `architecture.md`; `code-quality-assessment.md` |
| Retenção | Linha nova no `RetentionCatalog` exige o `retention.tsv` de v2, v3 e v4 iguais; a escolha entre editar o v4 ou criar o v5 é de requisitos (B2), não de prática | `dependencies.md`; I-01 |
| Carga | A regra de hoje fala de "leitura pesada"; uma rota pública de escrita sem login é outra categoria e precisa de decisão | `team.md` (Desempenho) |
| Implantação | Nada implanta; Terraform escrito e testado à mão; a publicação do site depende do advogado, da API na mainnet e do fluxo de hoje | `scope-document.md`; D-01, D-04 |
| Acessibilidade | O site promete WCAG 2.1 AA, mas a equipe não tem portão automático de acessibilidade | `team.md` (Acessibilidade); `review-01.md` R-02 |

## Decisões da entrevista

Respostas do fundador em `practices-discovery-questions.md` (Q1 a Q12), com o resumo consolidado confirmado
("Looks correct").

| Pergunta | Opção | Decisão |
|---|---|---|
| Q1. Onde fica o site e como entra na CI | A | `apps/site/` com pnpm e lockfile próprios (sem workspace) e o Node 24; job `site` novo no `ci`, `pnpm audit` do site no `security` e entrada npm de `/apps/site` no Dependabot, com textos prontos da B1 aplicados pelo responsável antes do ponto de controle do esqueleto. |
| Q2. Tema, fontes e script do tema | A | Cópias do `apps/web` travadas por teste de paridade no `apps/site`; o que faltar vira variável ou arquivo só do site; nada do `apps/web` nem do `apps/admin` muda de valor. |
| Q3. Prova no navegador | A | Spec novo em `apps/web/e2e/` rodado pelo `verify.sh`, com a composição de teste servindo o build do site; o responsável acrescenta as linhas do `verify.sh` e da composição. |
| Q4. Fatia fina primeiro | A | A B1 (página mínima nos dois temas com CSP por hash + formulário → rota pública → banco, com a guarda de 90 dias) é aprovada antes das demais partes. |
| Q5. Capturas do site | B | Suíte de capturas própria no `apps/site` (dois temas, 1280 px e 360 px, três motores), num workflow manual novo cujo texto pronto o AI-DLC entrega e o responsável aplica; comparação numa tabela por prancheta no resumo da Unit, aprovada por parte; a "Lista de espera" do admin continua na `apps/web/e2e-captures/`, pelo filtro de telas. |
| Q6. Testes antes do código | A | Só o pedido único por e-mail, a guarda de 90 dias e o apagamento ao virar convite entram na lógica de dados pessoais; o resto implementa e depois testa. |
| Q7. Guarda da CSP por hash | A | Teste sobre a saída do build; a CSP sai de um único arquivo gerado no build, usado pelo servidor local e pelo Terraform do CloudFront. |
| Q8. WCAG 2.1 AA | A | axe (pacote só de teste, com decisão registrada) no spec do site, nos dois temas, mais a rolagem lateral em 320 px e 360 px; os outros apps continuam sem esse portão. |
| Q9. Carga das rotas públicas | A | Cenário de carga novo em `scripts/load/` com teste `node:test` e texto pronto do `load-test.yml`; a API com as rotas só é publicada com um run verde desse cenário no mesmo SHA. |
| Q10. Infraestrutura e publicação | A | Nada vai ao ar: Terraform do site escrito e testado à mão (testes, `validate`, Checkov) e texto pronto do workflow de publicação; a publicação espera o advogado, a API na mainnet, `ci` e `security` verdes, as capturas aprovadas e o fundador. |
| Q11. `Idempotency-Key` no pedido | A | O navegador gera a chave e o CORS libera o cabeçalho; isenção do filtro só com decisão registrada no desenho. |
| Q12. Regras permanentes | A | As seis candidatas viram regras (`discovered-rules.md`): dois `ALWAYS` e quatro `NEVER`. |

## Incertezas que continuam

- O gerador do site (Next.js com exportação estática ou outro) é decidido no desenho, pelo critério de `raid-log.md`
  R-01; a prática só fixa a guarda da CSP e a regra do pacote novo.
- A versão da política de privacidade (v4 editada ou v5) e o momento da troca ficam para os requisitos (B2, I-01,
  R-03).
- A entrada `screens` e o `CAPTURES_RECORD_DIR` do `captures.yml` continuam pendentes com o responsável (intent
  `261216-web-canvas-fidelity`); a captura da "Lista de espera" do admin pelo filtro de telas depende dela.
- O tempo de um run do workflow novo de capturas do site ainda não foi medido; o limite do job sai no texto pronto e
  é ajustado com o tempo medido no primeiro run.
- A referência de casos do `verify.sh` deste intent ainda não foi medida (`playwright test --list` no commit de
  partida da B1).
- Uma isenção do `IdempotencyKeyFilter` para a contagem de visitas (por causa do `sendBeacon`) fica para o desenho,
  só com decisão registrada (Q11).
