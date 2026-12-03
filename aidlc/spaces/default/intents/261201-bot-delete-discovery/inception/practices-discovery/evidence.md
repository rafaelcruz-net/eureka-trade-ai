# Evidências — Descoberta de Práticas (261201-bot-delete-discovery)

Integração final do líder (`aidlc-pipeline-deploy-agent`), execução só do líder (sem agentes de apoio e sem arquivos de contribuição). Projeto brownfield,
reexecução: a base é o `team.md` afirmado em 2026-12-01 no intent `261201-mainnet-beta-launch`.

## O que foi inspecionado

| Fonte | O que mostrou |
|---|---|
| `aidlc/spaces/default/memory/team.md` | As cinco seções afirmadas (Way of Working, Walking Skeleton, Testing Posture, Deployment, Code Style); levadas adiante sem mudança em `team-practices.md`. |
| `aidlc/spaces/default/memory/project.md` | Mandated, Forbidden e Corrections em vigor. Nada novo é exigido por este intent; a correção de 2026-12-01 sobre o orçamento (US$ 400 numa só conta) diverge do US$ 350 ainda escrito em `team.md` → `## Deployment`. |
| `aidlc/spaces/default/memory/org.md` | Padrões do framework; todos já substituídos pela base do time. |
| `git log --oneline -30` (HEAD `d625870`) | Commits direto em `main`, prefixos `feat:`/`fix:`/`docs:`/`ci:`/`test:` em inglês citando Unit ou intent; correções de CI vermelha no commit seguinte (`fix: security ... (red security ea91f0b)`). Confirma trunk-based sem branch por Bolt. |
| `.github/workflows/` | Só `ci.yml` (jobs `backend`, `frontend`, `contract`, `smoke`, `admin`, `txsigner`, mais `e2e`), `security.yml` (`secrets`, `sast`, `dependencies`) e `load-test.yml` (manual). Ainda não existe `deploy.yml`, como o `team.md` registra. |
| `scripts/verify.sh` | Compose com `docker-compose.yml`, `infra/docker-compose.test.yml` e `infra/docker-compose.real.yml`; o Playwright roda a lista fixa de specs, terminando em `e2e/zz-paper-real-unico`. Um spec novo precisa ser acrescentado a essa lista. |
| `apps/web/e2e/` | 21 pastas de spec; `u4-discovery` e `u5-bots-decision` são as mais próximas deste intent. |
| `codekb/eureka-trader-ai/` (`reverse-engineering-timestamp.md`, `architecture.md`, `code-structure.md`, `code-quality-assessment.md`) e `inception/reverse-engineering/developer-scan.md` | Não existe exclusão de bot (nenhum `DELETE`, nenhuma coluna `deleted_at`, nenhuma rota DELETE no `openapi-guest.yaml`); o ledger PAPER e o REAL recusam UPDATE/DELETE por gatilho, então só um rascunho (DRAFT/VALIDATED) pode ser apagado de verdade, e mesmo assim o gatilho `bot_limits_version_immutable` recusa DELETE para um VALIDATED PAPER. BR1.3 recusa a seleção vazia em `BotConfigValidator`, `BotCommandService.validate` e no assistente web. `TokenSelectionResolver` já limita a 10 tokens, ordena por liquidez e deixa `unknown` de fora. Não existe tabela, rota nem tela de filtro padrão. O diretório do P&L inclui STOPPED e exclui DRAFT/VALIDATED. O 404 de outra conta nos bots sai sem auditoria; só o caminho do P&L audita `TENANT_MISMATCH`, restrito por ArchUnit. Testes presentes: `bots` 23 Test e 50 IT, `decision` 6 e 0, `scanner` 5 e 4, `administration` 2 e 10. |
| `ideation/` do intent (brief, constraint-register, scope, perguntas da Captura e da Viabilidade) | Ordem "valor primeiro" (descoberta no PAPER primeiro); rascunho nunca operado apagado de verdade; desfazer só por alguns segundos; descoberta no REAL sem flag própria e com qualquer token que passe no filtro, nos controles de risco e na lista de bloqueio; R1 aceito pelo fundador; tudo antes dos convites, sem data fixa; CO-4 já exige o `load-test` na implantação. |
| `aidlc/spaces/default/intents/261201-mainnet-beta-launch/aidlc-state.md` | O intent de lançamento continua aberto em `build-and-test`; os dois intents dividem o tronco. |
| `git status` | Mudanças locais fora deste estágio (`docs/teste-local.md`, `scripts/local-test.sh`, codekb e registros do AI-DLC sem commit); não alteram nenhuma prática. |

## O que foi inferido

- **Way of Working, Deployment e Code Style**: nenhuma evidência pede mudança; o intent não toca AWS, Terraform nem
  workflows. O que muda é só o que se aplica a este intent (portão com `load-test` dos cenários `real` e
  `pnl-by-mode`; migração expand-contract; moldes de rota idempotente do `BotCommandService` e do
  `RealAdminController`).
- **Testing Posture**: `Methodology: custom` e a frase do `Ordering` continuam as afirmadas. Os efeitos da exclusão no
  ledger e no P&L, a idempotência de excluir e desfazer e os limites de risco das ordens de descoberta já estão no
  núcleo financeiro. A seleção da descoberta automática e as regras de exclusão do bot não aparecem de forma explícita
  na ordem afirmada → proposta Q2.
- **Walking Skeleton**: o intent tem Units novas e ponto de controle ligado (`Construction Checkpoints: enabled`), então
  precisa de uma fatia própria. A menor fatia que já entrega o valor é a descoberta automática no PAPER (P1) → proposta
  Q1. O spec muda a conta do smoke e por isso leva o prefixo `zz-` (regra do `project.md`).
- **Regras descobertas**: nenhuma restrição rígida nova. Candidata considerada e não promovida: "NEVER apagar de verdade
  um bot que já operou" (Q2 da Definição de Escopo). Ela já é garantida pelo ledger append-only e pelos gatilhos do
  banco, e a fronteira exata de "rascunho que nunca operou" é pendência da Análise de Requisitos → confirmação Q4.
- **Orçamento**: o `team.md` diz US$ 350 na conta `mainnet`; a correção aprendida em 2026-12-01 diz US$ 400 com
  alertas a 80% e 100% → confirmação Q5.

## Decisões da entrevista

Entrevista em `practices-discovery-questions.md`, todas respondidas e o resumo consolidado confirmado ("Looks correct").

| Pergunta | Resposta | Efeito nos artefatos |
|---|---|---|
| Q1. Fatia fina de ponta a ponta deste intent | A: a descoberta automática no PAPER, num spec novo `zz-` acrescentado ao `verify.sh` depois de `zz-paper-real-unico` | `team-practices.md` → `## Walking Skeleton` ganha o item "Fatia do intent `261201-bot-delete-discovery`". A verificação continua sendo `bash scripts/verify.sh`. |
| Q2. Testes antes do código na seleção da descoberta e nas regras de exclusão | A: as duas entram | A frase do `- **Ordering**:` passa a citar a seleção de tokens da descoberta automática e as regras de exclusão do bot; `- **Methodology**: custom` continua; o `- **Methodology evidence**:` ganha o motivo deste intent (a seleção decide sozinha o que um bot REAL compra, risco R1). |
| Q3. Testes obrigatórios por risco deste intent | A: na lista permanente do `team.md` | Sete itens novos em "Testes obrigatórios por risco" (ledger e P&L do bot excluído; só o rascunho apagado de verdade; REAL só parado e sem posição; bot excluído não opera; 404 para bot de outra conta; descoberta sem `unknown` e com no máximo 10 tokens por ciclo; filtro padrão auditado e só do ADMIN). |
| Q4. Regra "NEVER apagar de verdade um bot que já operou" | A: não registrar | `discovered-rules.md` fica com `## Mandated` e `## Forbidden` em `None.`. |
| Q5. Orçamento em `## Deployment` | A: US$ 400 por mês, alertas a 80% e 100% | O item **Contas e IaC** troca os US$ 350 por US$ 400 por mês na conta `mainnet`, com alertas a 80% e 100%, igual à correção do `project.md` de 2026-12-01. |

## Notas operacionais deste intent (não são prática do time)

Saíram de `team-practices.md` porque valem só para este intent; servem de entrada para os estágios seguintes.

- **Way of Working**: o trabalho entra direto em `main`, sem worktree nem branch por Bolt, em commits pedidos pelo
  responsável, com a mensagem citando o intent `261201-bot-delete-discovery` ou a Unit. O intent
  `261201-mainnet-beta-launch` segue aberto ao mesmo tempo (estágio `build-and-test`); os dois dividem o tronco, e cada
  commit cita o seu intent. Este intent não muda nenhum workflow de `.github/workflows/`; o spec de ponta a ponta novo
  entra no `scripts/verify.sh` pela mão do responsável, como no intent `261121-paper-real-unico`.
- **Walking Skeleton**: depois do esqueleto aprovado, o mesmo spec `zz-` (ou um segundo `zz-`) passa a cobrir a
  exclusão, o desfazer, as partes do REAL e a tela do filtro padrão no admin. A prova do ponto de controle segue o
  `verify-checkpoint.sh` (local ou o run verde do `ci` do mesmo commit).
- **Testing Posture**: além do que Q2 acrescentou, já caem nos testes antes do código o efeito da exclusão no ledger e
  no P&L, a deduplicação por chave de idempotência de excluir e de desfazer e os limites e controles de risco das ordens
  dos bots de descoberta (inclusive a lista de bloqueio do REAL na compra). Ficam test-after: o assistente de criação,
  a tela do bot com os filtros em uso, a lista com "Excluir", os diálogos e o aviso "Desfazer", a tela do filtro padrão
  no admin, as rotas e os contratos OpenAPI novos e a migração. A Test Strategy do intent é `Standard`, com o piso de
  80% somado.
- **Deployment**: nenhuma mudança na AWS, no Terraform nem em `.github/workflows/`; o `deploy.yml` ainda não existe e
  continua com o responsável. Como a descoberta automática e a exclusão tocam o REAL e a leitura do P&L por bot, a
  implantação deste intent na mainnet só sai com `ci` e `security` verdes no SHA, a aprovação do fundador e um run verde
  do `load-test` do mesmo SHA (cenário `real` e o cenário `pnl-by-mode`). A migração segue expand-contract: a marcação
  de excluído e a tabela do filtro padrão entram como acréscimo, sem remover coluna nem afrouxar o gatilho append-only
  do ledger. A descoberta no REAL não tem flag própria (Q2 da Viabilidade); o rollback dela é o mesmo do REAL: desligar
  o flag do REAL ou acionar o kill switch, com o saque sempre disponível. A primeira leva de convites continua só
  PAPER; a descoberta no REAL só chega a convidado pelo rollout do REAL.
- **Code Style**: a rota nova de exclusão fica sob `/api/v1/` e segue o molde dos comandos idempotentes do
  `BotCommandService` (chave de idempotência e erros de domínio em `ProblemDetail` 4xx auditados); a rota do filtro
  padrão no admin segue o molde do `RealAdminController` (rota administrativa idempotente com motivo); os tipos dos dois
  apps saem do `openapi-guest.yaml` e do `openapi-admin.yaml`; os valores de liquidez e volume do filtro são decimais,
  nunca ponto flutuante; tabelas e colunas novas em `snake_case`; a tela nova do admin cumpre a regra de 360 px com
  `TableScroll`. Se o módulo dono do filtro padrão for novo, ele ganha a sua regra ArchUnit.

## Incertezas que ficam

- **Ordem entre dois specs `zz-`**: `zz-paper-real-unico` e o spec novo mudam a conta do smoke. O novo roda depois, mas
  não pode depender da conta sem as operações do anterior, nem o anterior pode quebrar com o que o novo deixa (por
  exemplo, um bot de descoberta a mais na lista). A Geração de Código confere a ordem e o nome da pasta.
- **Auditoria do 404 de outra conta na exclusão (ponto para o Functional Design)**: o 404 de um bot de outra conta na
  exclusão sai hoje pelo `BotNotFoundException`, sem auditoria. Auditar essa tentativa como `TENANT_MISMATCH` exigiria
  ampliar a exceção única de `BotDirectory.ownedByAnotherTenant` (restrita por ArchUnit ao caminho do 404 do P&L); a
  regra atual não muda sem nova decisão do responsável. O teste obrigatório de Q3 exige só o 404 sem o dado.
- **Fronteira de "rascunho que nunca operou"**: o gatilho `bot_limits_version_immutable` recusa DELETE para um
  VALIDATED PAPER; a definição exata de qual estado pode ser apagado de verdade fica para a Análise de Requisitos.
