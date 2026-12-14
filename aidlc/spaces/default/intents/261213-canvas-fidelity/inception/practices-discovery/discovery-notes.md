# Notas da descoberta (rascunho do lead, fase 1)

Rascunho de trabalho do `aidlc-pipeline-deploy-agent` para o estágio Practices Discovery do intent
`261213-canvas-fidelity` (escopo `mvp`, brownfield, solo, colaboradores desligados). Não é um artefato declarado: os
quatro artefatos (`team-practices.md`, `discovered-rules.md`, `evidence.md`, `practices-discovery-timestamp.md`) saem
na fase 2, depois das respostas do fundador. Commit de leitura: `6c27b4d` (`main`); o commit de partida do intent é
`0367a99`. Só leitura: nenhum build, teste ou programa do projeto foi executado.

## 1. O que foi lido

- Stage file `.claude/aidlc-common/stages/inception/practices-discovery.md`.
- Práticas atuais: `aidlc/spaces/default/memory/team.md` (as cinco seções, já afirmadas, re-run) e `project.md`.
- Modelos de formato: `261210-restyle-v2/.../practices-discovery-questions.md` e `261211-canvas-charts/.../practices-discovery-questions.md`.
- Entradas aprovadas deste intent: `ideation/intent-capture/intent-statement.md`, `ideation/feasibility/{feasibility-assessment,constraint-register,raid-log}.md`, `ideation/scope-definition/{scope-document,intent-backlog}.md`, `ideation/rough-mockups/rough-mockups-questions.md` (seção "Já decidido") e as listas de perguntas e respostas das quatro etapas (todas com A e o resumo confirmado).
- Varredura: `inception/reverse-engineering/developer-scan.md` e a seção "Área dos frontends e da lista do scanner (2026-12-13)" de `aidlc/spaces/default/codekb/eureka-trader-ai/code-quality-assessment.md`.
- Código conferido por leitura: `apps/web/src/app/font-guard.test.ts`, `apps/web/src/app/layout.tsx`, `apps/web/src/app/layout.test.tsx`, `apps/web/src/app/fonts/` (5 WOFF2 + `OFL.txt`), `apps/admin/src/app/fonts/`, `apps/web/src/content/prohibited-terms.test.ts`, `apps/web/e2e-captures/captures.spec.ts`, `.github/workflows/captures.yml` (`timeout-minutes: 90`), uso de `lucide-react` no `apps/web/src`.

## 2. Evidência por seção do `team.md`

### Way of Working
- Nada muda: commits direto em `main`, CI (`ci`, `security`), workflows só com o fundador, mensagens em inglês com prefixo. Os últimos commits seguem o padrão (`docs: canvas-fidelity <estágio> - ...`).
- Pendências do fundador que este intent usa, já decididas no escopo (Q5 do escopo): `timeout-minutes` do `captures.yml` de 90 para 180 (ainda em 90 no arquivo) antes do fim da B1; cenário do scanner ampliado com a busca no `load-test.yml` antes da publicação; linhas novas de spec no `verify.sh`.
- Texto do `team.md` a atualizar na fase 2 (fato, sem pergunta): a nova pendência do `load-test.yml` (cenário do scanner com a busca, texto pronto entregue na B2), no lugar ou ao lado da pendência do `261211-canvas-charts`.

### Walking Skeleton
- A prática exige uma fatia por intent. B1 é o esqueleto (C-17; backlog B1): tipografia (h1 700/−0,02em, texto-base 15 px, JetBrains Mono 500), moldura do web (h1 no topo com o selo do modo, ícones no menu, marca "MemeTrade"), "desconhecido" na tela, login com o painel de apresentação e os links de Termos e Política.
- Prova do ponto de controle já fixada em `project.md` (Walking Skeleton, 2026-12-13): só o run verde do `ci` (jobs `smoke` e `e2e`), árvore limpa fora dos registros do AI-DLC, commit no remoto (C-21). O texto "Verificação dos pontos de controle" do `team.md` ainda diz que o `verify-checkpoint.sh` roda primeiro o `verify.sh` local; na fase 2 o texto da equipe acompanha a regra do `project.md` (sem pergunta: já decidido).
- Em aberto: se a B1 ganha um spec novo e o que ele confere (pergunta Q2).

### Testing Posture
- Decisão do fundador (2026-12-13, Q1/Q2/Q8 da captura; C-06): os textos que specs e Jest leem mudam com o canvas. Isso contraria "Troca de visual nos apps web: o que não muda" e "Testes Jest numa troca de visual" do `team.md`. Em aberto: a redação (pergunta Q1).
- Busca de token: filtro de leitura na rota `GET /api/v1/scanner/tokens` (lista fechada `ScannerQueryParser.ACCEPTED`, CTE `cand` em `JdbcMarketListingQuery`, termo no `ScannerQuery.filtersDigest` do cursor). Não é regra financeira, de dados pessoais nem de carteira. Em aberto: ordem dos testes (pergunta Q3).
- Referência de casos do `verify.sh`: 110 casos em 31 arquivos (29 pastas) no `0367a99` (C-06), contra 125 em 29 arquivos no `6dab7e7` do `team.md`; a explicação sai na B1 (Q5 do escopo; I-04). Já decidido: na fase 2 o texto registra a referência deste intent (110 no `0367a99`) e que a causa da diferença sai na B1.
- `prohibited-terms.test.ts` (só em `apps/web/src/content/`) varre `messages` e três catálogos importados; sete catálogos do web e todo o admin ficam fora (developer-scan, dívida técnica). Dois textos fora de catálogo: `aria-label="Paginação"` (`ScannerScreen.tsx:443`) e `aria-label="Carteiras disponíveis"` (`LoginScreen.tsx:101`). O `team.md` exige decisão registrada do fundador para mudar esse teste. Em aberto (pergunta Q4).
- Listas fechadas de fontes: `font-guard.test.ts` (web e admin, `FONT_FILES` com 5 WOFF2, mais a paridade das cópias do admin e a licença) e `layout.test.tsx` (pesos 400/600 da JetBrains Mono). Com a Mono 500 (C-05) as duas listas mudam junto; é mudança de comportamento decidida, não ajuste para passar. Já decidido.
- Fato a corrigir no texto (fase 2, sem pergunta): o `team.md` ("Fontes nos testes") ainda fala do mock de `next/font/google`; desde o defeito D-U1-1 do `261210-restyle-v2` as fontes são WOFF2 locais carregadas por `next/font/local`, e o `font-guard.test.ts` proíbe `next/font/google`.
- `captures.spec.ts`: W01–W20 do web nos dois temas; A01–A17 do admin só no claro (comentário: "The admin gets its theme script in U4; until then..."); sem captura do detalhe do token nem da entrada do admin. A captura do detalhe já foi decidida (B2, R-08). A régua "captures de cada parte nos dois temas" (Q8 da captura) alcança o admin. Em aberto: tempo do run e onde fotografar o admin escuro (pergunta Q5).

### Deployment
- Já decidido (Q1 da viabilidade; C-20; R-01): a busca muda a lista do scanner (leitura pesada) e aciona o portão do `load-test` na publicação; o cenário `charts` (`scripts/load/charts.mjs`) é ampliado com a busca na B2, com `node:test` e texto pronto do `load-test.yml` para o fundador. O intent não implanta nada. Fase 2: o texto de `## Deployment` ganha um item "Fidelidade ao canvas e publicação".

### Code Style
- Já decidido: JetBrains Mono 500 como arquivo WOFF2 com a licença OFL (`OFL.txt` já existe nas duas pastas `fonts/`), não pacote (C-05; C-02); `lucide-react` já é dependência do web (usado em `TopBar`, `ThemeToggle`, `LoginScreen` etc.) e entra no menu, sem mudar a lista fechada do `real-lint.test.ts`; CSP sem mudança, nada de `style` (C-03; Forbidden do `project.md`); "desconhecido" só no texto da tela, com o tipo `unknown` explícito no código (C-04).
- Possível regra fixa nova: em aberto (pergunta Q6, recomendação "nenhuma").

## 3. Riscos que as perguntas cobrem
- R-04 (volume de testes ajustados): Q1 define a regra que autoriza o ajuste e o que nunca muda (`data-testid`, papéis, estrutura).
- R-06 (busca fura o isolamento ou trata `unknown` como valor): Q3.
- R-07 (360 px) e o caminho de teclado (`keyboard.spec.ts`: 10 Tabs até conectar, 30 até o primeiro valor do scanner; `LoginScreen.test.tsx`): Q2.
- I-03 (limite do `captures`): Q5.

## 4. Incertezas
- Tempo do run do `captures` com o admin nos dois temas: não medido. Estimativa grosseira: hoje 20 telas do web × 2 temas + 17 do admin × 1 = 57 fotos por largura e motor; com o admin escuro, 74 (cerca de +30% sobre a faixa de 1,5 a 2 h da viabilidade), o que pode encostar nos 180 min.
- Causa da diferença 125 × 110 casos: só na B1.
