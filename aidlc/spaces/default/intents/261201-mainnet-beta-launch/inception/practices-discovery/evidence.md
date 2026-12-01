# Evidências — Practices Discovery do intent `261201-mainnet-beta-launch`

Conversa: português (Brasil). Execução: re-run brownfield, só o líder (`aidlc-pipeline-deploy-agent`); colaboradores
desligados no escopo `infra`, então não há arquivos de contribuição. Base afirmada: `team.md` (cinco seções) e
`project.md` (`## Mandated` e `## Forbidden`). Rascunho em 2026-12-01T18:32:16Z e integração em
2026-12-01T18:41:23Z, as duas no commit `1f3c73d`. A entrevista (`practices-discovery-questions.md`, Q1 a Q11) foi
respondida e o resumo consolidado foi confirmado pelo fundador ("Looks correct").

## Sources

- Pedido do fundador (`project-description.json` e a mensagem seguinte): "Lançar a plataforma: levar o MemeTrade aos
  usuários reais na mainnet (beta), com o que falta para isso" e "Não quero provisionar o devnet, conforme mencionado
  quero mainnet por questão de custos e disparar os convites para uso. Em um primeiro momento simulado e depois real.
  conforme ultimas atualizações".
- `aidlc/spaces/default/memory/team.md`, `project.md`, `org.md` e `phases/inception.md`.
- `aidlc-state.md` deste intent (escopo `infra`, Test Strategy `Standard`, estágios a executar; `code-generation` e
  `build-and-test` ficam de fora).
- `git log` até `1f3c73d`, `git tag`, `git branch -a`.
- `.github/workflows/ci.yml`, `security.yml`, `load-test.yml` (gatilhos e permissões).
- `infra/terraform/main.tf`, `org/main.tf`, `environments/devnet.tfvars.example`, `environments/mainnet.tfvars.example`,
  `modules/delivery/main.tf`, `modules/services/main.tf`, `modules/services/github-actions.tf`, e a lista de
  `infra/terraform/tests/`.
- `docker-compose.yml`, `infra/docker-compose.real.yml`, `scripts/verify.sh`.
- `docs/runbooks/real-operations.md` e `docs/runbooks/real-exits.md`.
- Código de produção que cita a rede: `apps/api/.../botwallet/domain/Network.java`, `ReleaseRules.java`,
  `infra/github/ConfiguredCiStatus.java`, `api/RealReleaseInfo.java`, `apps/txsigner/.../infra/aws/ProductionChecks.java`.
- Intent `261113-trading-real-bot`: `operation/deployment-pipeline/cd-config.md`, `deployment-strategy.md`,
  `rollback-runbook.md`; `operation/environment-provisioning/environment-inventory.md` e `validation-report.md`.
- Intent `261121-paper-real-unico`: `operation/feedback-optimization/feedback-loop.md`,
  `construction/build-and-test/build-and-test-summary.md` e `performance-test-instructions.md`.
- CodeKB (`aidlc/spaces/default/codekb/eureka-trader-ai/`): `code-structure.md`, `technology-stack.md`,
  `dependencies.md`, `code-quality-assessment.md`, `architecture.md`, `business-overview.md`.
- Entrevista: `practices-discovery-questions.md` deste estágio (Q1 a Q11 e a confirmação do resumo), mais a conversa do
  fundador sobre um bot na devnet dentro do ambiente da mainnet.
- Conhecimento do agente: `.claude/knowledge/aidlc-pipeline-deploy-agent/` (`cicd-patterns.md`,
  `deployment-strategies.md`, `branching-strategies.md`) e `.claude/knowledge/aidlc-shared/`.

## O que foi inspecionado e o que se concluiu

### Git e forma de trabalho

- 85 commits, todos em `main`, sem branch local além de `main`; as branches remotas são só do Dependabot. Commits
  diários com prefixo `feat:`/`fix:`/`docs:`/`ci:`/`test:`/`chore:` citando Unit ou intent. Tags anotadas
  `v2026.11.08-1` e `v2026.11.12-1`. **Conclusão:** a `## Way of Working` afirmada continua valendo como está.
- Último commit `1f3c73d` corrigiu um `security` vermelho de `136ba87` no commit seguinte, como a prática manda.

### CI e workflows

- `ci.yml`: PR, push para `main` e `workflow_dispatch`; `permissions` de leitura; ações por SHA. `security.yml`: PR e
  push para `main`. `load-test.yml`: só `workflow_dispatch`, cenários `u1` a `pnl-by-mode` e `real`, todos no
  ambiente da CI ("never devnet, mainnet nor a real KMS").
- **Não existe `deploy.yml`.** O texto pronto está no `cd-config.md` do intent `261113-trading-real-bot`, seção 4.4, e
  depende da devnet: o input `environment` tem `[devnet, mainnet]`, o job `verify` exige um run verde
  `deploy devnet <sha> (deploy)` antes da mainnet e o resumo pede "the rollback was rehearsed on devnet".
- CodeKB `technology-stack.md` e `code-quality-assessment.md` confirmam a integridade da CI (ações por SHA,
  `contents: read`, `WorkflowsTest`) e não registram nenhum caminho de implantação.

### Terraform e contas

- `infra/terraform/main.tf`: um estado por ambiente; a variável `environment` só aceita `devnet` ou `mainnet`;
  `check "founder_on_mainnet"`; orçamento padrão US$ 350; flags do REAL `false` versionadas. A estimativa registrada é
  US$ 312 a 321 por mês na mainnet e US$ 293 a 302 na devnet (us-east-1): sem a devnet, o custo mensal na AWS cai
  quase pela metade.
- `org/main.tf`: o SCP é anexado a `{ devnet, mainnet }` e a variável `devnet_account_id` é obrigatória; o teste
  `org/tests/scp.tftest.hcl` e `tests/offline_plan.tftest.hcl` citam a devnet. **A IaC precisa mudar** para uma única
  conta membro (trabalho dos estágios de infraestrutura e provisionamento deste intent, não desta prática).
- `modules/delivery/main.tf`: o papel de implantação confia só no GitHub Environment de mesmo nome; continua válido com
  só o Environment `mainnet`.
- `mainnet.tfvars.example` pede `initial_image_tag = "<40-character SHA already green on the devnet>"`: o texto muda.
- Região e campos legais (`legal_storage_location`, `legal_international_transfer`, `legal_dpo_email`) continuam
  `<to define>`.

### Código de produção

- `Network` tem `LOCALNET`, `DEVNET`, `MAINNET`; `ReleaseRules` aplica "fundador primeiro" e "no máximo 20
  convidados" **só na MAINNET**; `ConfiguredCiStatus` só é aceito fora da mainnet; `ProductionChecks` do TxSigner exige
  o perfil `production` para `MAINNET`. **Conclusão:** nenhuma salvaguarda do REAL no código depende de existir uma
  devnet; deixar de usar `DEVNET` não exige mudança de código. Isso importa porque este escopo não roda Code
  Generation.

### Ambiente local e verificação

- `docker-compose.yml` + `infra/docker-compose.test.yml` + `infra/docker-compose.real.yml` sobem postgres, api, worker,
  web, admin, TxSigner com KMS simulado e o validador Solana local; `scripts/verify.sh` roda os specs de ponta a ponta
  e apaga a carteira de teste. CodeKB `architecture.md` e `code-structure.md` descrevem o mesmo monorepo "tudo local".
  **Conclusão:** esse é o substituto natural da devnet como pré-produção do código.

### CodeKB sem impacto nas práticas

- `dependencies.md`: dependências entre módulos e bibliotecas; nada depende do ambiente de implantação.
- `business-overview.md`: confirma o beta PAPER por convite (convite emitido pelo administrador + assinatura de
  carteira) e registra "rollout em devnet antes da mainnet", que esta decisão muda.

### Notas finais do intent anterior (`feedback-loop.md`)

- F2: acima de 20 pessoas, rever heap, `max-events` e `mem_limit` (heap a 482 MB de 512 MB).
- F3: repetição de C4 (U2-NFR1.24) "na devnet" e conferência dos SLOs depois do primeiro `apply`.
- F4/F7: erro 429 do Maven e pendências da CI do responsável.
- F8: métricas de capacidade no CloudWatch a decidir.

## Cada prática que dependia da devnet e o que foi decidido

A coluna "Decisão" traz o texto do rascunho, confirmado na entrevista; a marca `[PD-n]` liga cada linha à pergunta da
tabela "Decisões da entrevista" abaixo. Toda linha marcada "Sim" recebeu a compensação escolhida pelo fundador.

| # | Onde | Texto anterior | Decisão | Enfraquece um controle do REAL? |
|---|---|---|---|---|
| D1 | `team.md` Deployment, "Contas e IaC" | duas contas membro, `devnet` e `mainnet` | uma conta membro `mainnet` no mesmo AWS Organizations com o SCP | Não: o isolamento da chave da mainnet fica igual. [PD-1] |
| D2 | `team.md` Deployment, "Ambiente dos usuários" | a devnet serve aos testes do fundador e à pré-produção | pré-produção = ambiente local + CI + `load-test` + janela na mainnet antes dos convites | **Sim, parcialmente:** some o ensaio com KMS real, rede real e AWS real sem nenhum usuário. A janela antes dos convites compensa para o PAPER. [PD-2] |
| D3 | `team.md` Deployment, "Fluxo de implantação"; `deploy.yml` (job `verify`) | o mesmo SHA passa primeiro pela devnet | o portão vira `ci` + `security` verdes + aprovação do fundador + `load-test` verde quando a mudança toca REAL, TxSigner ou leitura pesada | **Sim:** perde-se a prova do SHA num ambiente AWS igual antes da produção. [PD-3] |
| D4 | `team.md` Deployment, "Rollout do REAL" | validador local e devnet (testes do fundador) | validador local; depois a carteira do fundador na mainnet, que passa a ser o primeiro contato com KMS, RPC e Jupiter reais, com teto baixo escolhido pelo fundador e ensaio do kill switch e do saque com SOL real antes de qualquer convidado | **Sim, compensado:** o primeiro uso real do KMS e do swap já mexe com dinheiro real do fundador. A quarentena de 24 h, a aprovação do fundador, o kill switch, o saque sempre disponível, os 7 dias sem divergência e o limite de 20 convidados ficam iguais. [PD-4] |
| D5 | `rollback-runbook.md` seção 8 | ensaio de rollback na devnet antes da primeira mainnet | ensaio na mainnet antes dos convites, REAL desligado, sem dado de convidado | **Sim, para o REAL:** os passos 2 a 4 do ensaio (carteira do bot de teste, depósito, REAL do fundador) só podem ser feitos com SOL real. [PD-2, PD-4] |
| D6 | Flags: `real-operations.md` seção 11 (U4-NFR8.3, quantidade própria), `real-exits.md` (saídas), "prova do alarme da razão na devnet" | primeiro na devnet, depois na mainnet com o mesmo SHA | validador local e `load-test`; depois mainnet enquanto o REAL vale só para o fundador | **Sim:** a flag vai direto ao ambiente com dinheiro real. [PD-5] |
| D7 | U2-NFR1.24 (C4 do P&L na devnet), F3 | repetir C4 na devnet | repetir C4 na mainnet antes dos convites | Não: é medida de desempenho; feita antes de existir dado de convidado. [PD-2] |
| D8 | `validation-report.md` SP-11, SP-12, SP-18, VR-1 | "testadas na devnet" / "pendente de verificação na devnet" | conferir no primeiro `apply` da mainnet, antes dos convites | **Sim, para SP-11 e VR-1** (riscos H19 a H22): a conferência passa a ser feita no ambiente que guarda a chave real. [PD-2] |
| D9 | `project.md` Forbidden (Q4) | "a devnet fica para os testes do fundador e a pré-produção" | nova regra "NEVER abrir a devnet aos usuários; os usuários usam só a mainnet."; a segunda metade do texto antigo fica superada (ver abaixo) | Não. [PD-8] |
| D10 | `team.md` Testing Posture, "Determinismo" | nenhum teste da CI usa devnet, mainnet, KMS real ou chave real | **sem mudança** | — |
| D11 | `mainnet.tfvars.example`, `cd-config.md` seção 6 (matriz de promoção) | "SHA already green on the devnet"; etapa 2 = devnet | texto e matriz sem a etapa 2 | Igual a D3. |

## O que não muda

`## Way of Working` (salvo a nota do `deploy.yml`), `## Code Style`, a metodologia e a ordem de testes, o piso de 80%,
os testes obrigatórios por risco, os gates G2/G3, a quarentena de 24 h, o kill switch, o saque sempre disponível, o
passo do fundador com MFA, a estratégia rolling e o "Quando implantar".

## Decisões da entrevista

Todas as respostas foram a opção recomendada, e o fundador confirmou o resumo consolidado ("Looks correct").

| Pergunta | Marca do rascunho | Resposta | O que muda nos artefatos |
|---|---|---|---|
| Q1 | PD-1 | A | Organizations com a conta de gerenciamento e só a conta membro `mainnet`, com SCP e orçamento de US$ 350. |
| Q2 | PD-11 | A | Região `us-east-1`. |
| Q3 | PD-2 | A | Pré-produção = ambiente local, CI e `load-test`, mais a janela na mainnet antes dos convites (REAL desligado, sem convidados) para ensaio de rollback, smoke, carga do C4 e SP-11, SP-12, SP-18 e VR-1. |
| Q4 | PD-3 | B | Portão da mainnet: `ci` e `security` verdes e aprovação do fundador; `load-test` verde do mesmo SHA quando a mudança toca REAL, TxSigner ou leitura pesada. Vira regra `ALWAYS`. |
| Q5 | PD-10 | A | O fundador acrescenta o `deploy.yml` só para a `mainnet` (texto pronto ajustado) e o `WorkflowsTest` aceita `id-token: write` antes do primeiro deploy. |
| Q6 | PD-9 | A | Fatia deste intent: primeiro `apply` na mainnet com REAL desligado, provado por smoke versionado contra os hosts da mainnet; `verify.sh` continua para o código. |
| Q7 | PD-4 | A | Primeiro REAL: carteira do fundador com teto baixo escolhido por ele e ensaio do kill switch e do saque com SOL real antes de qualquer convidado. Vira regra `ALWAYS`. |
| Q8 | PD-5 | A | Flags do REAL: primeiro validador local e `load-test`, depois mainnet enquanto o REAL vale só para o fundador. |
| Q9 | PD-6 | A | Primeira leva de até 20 convidados, só PAPER. Viram regras `ALWAYS` e `NEVER`. |
| Q10 | PD-7 | A | Antes dos convites: SP-09, SP-10, SP-16, SP-17, SP-18 fechadas e esqueleto verde na mainnet; DAST, varredura de imagens e SBOM continuam candidatos. Vira regra `NEVER`. |
| Q11 | PD-8 | A | Regra reescrita "NEVER abrir a devnet aos usuários; os usuários usam só a mainnet." entra pela promoção. |

### Alternativa considerada e recusada: bot na devnet dentro do ambiente da mainnet

Durante a entrevista, o fundador perguntou se um bot poderia operar na rede Solana devnet dentro do ambiente da
mainnet, como modo simulado com rede de verdade. Pesos apresentados: a Jupiter não roda na devnet, então o swap
real não teria como ser exercitado; misturar duas redes no mesmo ambiente cria risco de cruzar endereços, ledgers e
flags (`MEMETRADE_REAL_NETWORK` e `TXSIGNER_NETWORK` são únicos por ambiente, e o `ReleaseRules` só aplica "fundador
primeiro" e "no máximo 20 convidados" na `MAINNET`); e o `project.md` proíbe abrir a devnet aos usuários. Decisão do
fundador: "Vamos seguir assim então" — o modo simulado continua sendo o PAPER, e o primeiro teste em rede real é a
carteira do fundador na mainnet com teto baixo (Q7).

### Regra antiga do `project.md` superada por este intent

A regra afirmada em 2026-11-21 em `project.md` `## Forbidden` diz: "NEVER abrir a devnet aos usuários; os usuários
usam só a mainnet, e a devnet fica para os testes do fundador e a pré-produção. (origem: Q4)". A primeira metade
continua valendo e aparece, com o texto reescrito, em `discovered-rules.md` (o texto novo não é idêntico a nenhuma
linha do `project.md`, então entra). A segunda metade ("a devnet fica para os testes do fundador e a pré-produção")
fica **superada** pela decisão deste intent (Q1, Q3, Q11). A promoção só acrescenta regras e não consegue editar a
antiga; o condutor corrige o texto antigo pelo ritual de aprendizados ou por uma edição do fundador. Até essa
correção, a linha antiga contradiz a regra nova "ALWAYS manter na AWS só o ambiente `mainnet`"; nenhuma outra regra
nova contradiz uma regra que continua valendo no `org.md`, no `team.md` ou no `project.md` (as demais só acrescentam
condições a regras existentes, como o "commit com a CI verde" e a quarentena de 24 h).

## Pendências que passam para a Requirements Analysis

- **Texto do `deploy.yml`:** o texto pronto (`cd-config.md` 4.4 do intent `261113-trading-real-bot`) precisa perder o
  Environment `devnet`, a conferência do run `deploy devnet <sha>` e a linha do ensaio na devnet, e ganhar o portão de
  Q4 (incluindo o `load-test` do mesmo SHA para mudanças do REAL, do TxSigner ou de leitura pesada). Só o fundador
  altera `.github/workflows/`; o `WorkflowsTest` precisa aceitar `id-token: write` só no `deploy.yml`.
- **IaC com duas contas:** `infra/terraform/org/main.tf` (SCP anexado a `{devnet, mainnet}`, `devnet_account_id`
  obrigatório), `org/tests/scp.tftest.hcl`, `tests/offline_plan.tftest.hcl`, a validação `devnet`/`mainnet` das
  variáveis `environment`, `environments/devnet.tfvars.example` e o texto "SHA already green on the devnet" do
  `mainnet.tfvars.example`, além da matriz de promoção (`cd-config.md` seção 6) e da seção 8 do `rollback-runbook.md`.
- **SP-03, SP-04, SP-06 e SP-07** (`validation-report.md` seção 11, "bloqueia antes de: mainnet"): são código de
  aplicação, e o escopo `infra` não roda Code Generation. A situação no código atual não foi conferida neste estágio;
  se faltar código, a Requirements Analysis propõe a mudança de escopo.
- **Campos legais:** `legal_storage_location`, `legal_international_transfer` e `legal_dpo_email` continuam
  `<to define>`, e a mainnet roda com `MEMETRADE_LEGAL_REQUIRE_PUBLISHABLE=true`; com a região `us-east-1`, a
  transferência internacional de dados precisa ser declarada.
- **Capacidade acima de 20 pessoas (F2):** heap, `max-events` e `mem_limit` revistos e nova carga antes de qualquer
  leva maior que 20.
- **Acessibilidade:** o beta por convite segue os critérios básicos do `project.md`; WCAG 2.1 AA completo só antes de
  abrir ao público.

## Perguntas da entrevista (texto do rascunho, mantido como registro)

1. **[PD-1] Contas na AWS sem devnet.** A) manter o AWS Organizations com a conta de gerenciamento e uma única conta
   membro `mainnet`, com o SCP (recomendada: guarda as proteções do SCP sem custo de workload a mais); B) uma conta
   avulsa, sem Organizations; X) outra.
2. **[PD-2] O que substitui a devnet como pré-produção.** A) ambiente local + CI + `load-test` e uma janela na
   mainnet antes dos convites (REAL desligado, sem convidado) para o ensaio de rollback, o smoke, a repetição de C4 e
   as conferências SP-11, SP-12, SP-18 e VR-1 (recomendada); B) só ambiente local e CI; C) um ambiente temporário na
   própria conta `mainnet`, criado e destruído a cada rodada; X) outra.
3. **[PD-3] Portão do `deploy.yml` no lugar de "mesmo SHA verde na devnet".** A) `ci` e `security` verdes no SHA e a
   aprovação do fundador; B) o mesmo de A e, quando a mudança toca REAL, TxSigner ou leitura pesada, um run verde do
   `load-test` do mesmo SHA (recomendada: devolve parte da prova que a devnet dava); X) outra.
4. **[PD-4] Primeiro REAL sem devnet.** A carteira do fundador na mainnet passa a ser o primeiro uso de KMS, RPC e
   Jupiter reais. A) manter a etapa e acrescentar, só nela, um teto autorizado baixo escolhido pelo fundador e o
   ensaio do kill switch e do saque com SOL real antes de qualquer convidado (recomendada); B) manter a etapa como
   está; X) outra.
5. **[PD-5] Ordem de ligar as flags do REAL** (quantidade própria da U4, saídas, alarme da razão). A) validador local e
   `load-test`; depois a mainnet enquanto o REAL vale só para a carteira do fundador; nunca durante a fase com
   convidados no REAL sem esse passo (recomendada); B) direto na mainnet com a aprovação do fundador; X) outra.
6. **[PD-6] Convites PAPER primeiro.** Confirmar as duas regras propostas em `discovered-rules.md` e quantos
   convidados recebem o PAPER: A) até 20, o número medido na carga (recomendada; mais que isso pede a revisão do F2);
   B) mais de 20, com a medida de capacidade antes; X) outra.
7. **[PD-7] O que precisa estar fechado antes de enviar os convites.** A) as pendências "convidados" do
   `validation-report.md` (SP-09, SP-10, SP-16, SP-17, SP-18) e o esqueleto verde na mainnet; DAST, varredura de
   imagens e SBOM continuam candidatos (recomendada); B) A mais varredura de imagens e SBOM; C) A mais DAST, varredura
   de imagens e SBOM; X) outra.
8. **[PD-8] A regra antiga do `project.md` sobre a devnet.** A) o fundador ajusta o texto no `project.md` para
   "NEVER abrir a devnet aos usuários; os usuários usam só a mainnet", tirando a parte da pré-produção, e as regras
   novas entram pela promoção (recomendada); B) manter o texto antigo junto com as regras novas; X) outra.
9. **[PD-9] Fatia mínima de ponta a ponta deste intent** (uma versão mínima que atravessa tudo, feita primeiro para
   provar que as peças se ligam). A) o primeiro `apply` na mainnet com o REAL desligado, provado por um smoke
   versionado contra os hosts da mainnet, com o `verify.sh` mantido para o código (recomendada); B) só o
   `verify.sh` local, sem prova na nuvem; X) outra.
10. **[PD-10] Caminho da primeira implantação.** A) o fundador adiciona o `deploy.yml` ajustado (só `mainnet`, portão
    de PD-3) e o `WorkflowsTest` com `id-token: write` antes do primeiro deploy (recomendada); B) as primeiras
    implantações pelo fundador com MFA (Terraform e CLI) e o `deploy.yml` depois; X) outra.
11. **[PD-11] Região da conta `mainnet`.** A) `us-east-1`, onde o custo foi estimado (recomendada pelo custo); B)
    `sa-east-1` (São Paulo), com dados no Brasil e custo maior; X) outra. Pode ficar para a Requirements Analysis se o
    fundador preferir.
