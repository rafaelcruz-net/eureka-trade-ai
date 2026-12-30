# Project-Level Rules

> Project-specific specialisation and corrections. Loaded after `org.md` and
> `team.md` as strict-additive guidance; contradictions with broader policy
> are rejected. Populated by practices-discovery and the self-learning loop.
>
> Use sparingly: most teams don't need a project layer. Reach for it
> only when this specific project needs stable, durable guidance beyond the
> team practice (for example, package-specific release checks or an additional
> regression suite for a legacy component).

## Way of Working

<!-- Project-specific specialisation. Example: -->
<!-- This monorepo requires package-scoped branch names and a package owner -->
<!-- review in addition to the team's normal merge policy. -->

## Walking Skeleton

<!-- Project-specific specialisation. Example: -->
<!-- The walking skeleton must exercise the legacy service adapter as well -->
<!-- as the new service boundary. -->

- Desde 2026-12-12, a prova de cada ponto de controle do AI-DLC é só o run verde do `ci` do commit (jobs `smoke` e `e2e`), com a árvore limpa fora dos registros do AI-DLC e o commit no remoto; o `scripts/verify-checkpoint.sh` não roda mais o `verify.sh` na máquina local, que não aguenta por falta de memória. Uma falha 429 do Maven Central na CI se resolve repetindo só o job que falhou. (learned 2026-12-13) <!-- cid:261211-canvas-charts:code-generation:a70ebfa903a29b581f965686b3a8b64dfcb0678aad74937f4f9b805b85c75b64 -->

- No intent `261213-canvas-fidelity`, o run do `captures` nos dois temas e a revisão visual lado a lado acontecem uma vez só, no fim do intent (depois da U5), e não no fim de cada parte; o ponto de controle de cada parte é o run verde do `ci` do commit e a aprovação do fundador (decisão do fundador em 2026-12-14). (learned 2026-12-14) <!-- cid:261213-canvas-fidelity:code-generation:7e8d57fc1eabe38a4a37955fda3c44269371e7a2643319c94a8786633c2aa64b -->

- No intent `261221-site-comercial`, o run das capturas (`site-captures` e a tela "Lista de espera" do admin no `captures`) e a comparação lado a lado com o canvas acontecem uma vez só, no final das implementações e antes da publicação do site, e não no fim de cada parte; o ponto de controle de cada parte é o run verde do `ci` do commit e a aprovação do fundador (decisão do fundador em 2026-12-22). Isso substitui, neste intent, a regra de fechar cada parte só depois do run das capturas. (learned 2026-12-22) <!-- cid:261221-site-comercial:code-generation:8ff20ed99d3470ce728567b83e897b1f294aa7baaecbe5bb8ac73b06563de6b1 -->

## Testing Posture

<!-- Project-specific specialisation. -->

- Um spec de ponta a ponta que muda a conta do smoke (por exemplo, com uma operação PAPER) roda por último no verify.sh, com o prefixo `zz-` na pasta, porque o Playwright roda os arquivos em ordem alfabética e os specs anteriores esperam a conta sem essas operações. (learned 2026-11-22) <!-- cid:261121-paper-real-unico:code-generation:e2e43ca4edddcaf336eb0bbe3da9898d8543747c21735b19871bf9ee3330774e -->

- Todo cenário de carga da API registra no relatório, sem portão, as pausas do GC e o heap usado; num contêiner de 1 GB a JVM escolhe o GC serial, e uma pausa da JVM inteira derruba todas as leituras ao mesmo tempo. (learned 2026-12-01) <!-- cid:261121-paper-real-unico:performance-validation:5c369386d5e45dd5775ff857813a10ab58499c633b6c4f5a07c797b224e9a838 -->

- Antes do push de uma Unit que cria rota, limpeza por retenção, migração ou arquivo copiado entre os apps, rodar os testes antigos com lista fechada que a mudança alcança (listas de rotas como `U7ContractsTest` e `RouteRegistryTest`, `RetentionEnforcerDeclarationTest`, as contagens de changesets dos `Migration00xxIT` e os testes de paridade entre `apps/web` e `apps/admin`), porque são eles que deixam a CI vermelha quando entra algo novo. (learned 2026-12-13) <!-- cid:261211-canvas-charts:code-generation:41546373224ad8f2b897661b1d8b5fadb652ce282ca6d38bcc05255b38bac685 -->

## Guard Policy

<!-- Project-specific. Mode: strict, relaxed, or off. Strict here holds for every intent, whatever one person asks in chat; relaxed or off here applies to every intent whose policy came from its scope, unless the person sets another; changing this line changes it. A section under the retired Change Control heading, written by an earlier release, is still read. -->

## Deployment

<!-- Project-specific specialisation. -->

## Code Style

<!-- Project-specific specialisation. -->

- Em 360 px, uma tabela larga rola dentro de uma região própria (`TableScroll`: `role="region"`, `aria-label` e `tabIndex=0`), e a página nunca rola para o lado; o spec de ponta a ponta confere a largura de 360 px de cada tela nova. (learned 2026-11-22) <!-- cid:261121-paper-real-unico:code-generation:69f1b8574d4c0c6531685caf4f11e7508fadcc0ec0de542f36eca325e035f075 -->

- Todo token de tamanho novo no `@theme` (texto, larguras) entra também na configuração do `twMerge` em `lib/utils.ts` dos dois apps; sem isso, `cn()` apaga uma das classes quando duas classes de texto se juntam (por exemplo, o tamanho some ao lado da cor). (learned 2026-12-17) <!-- cid:261216-web-canvas-fidelity:code-generation:abdd9a033299f64e9bebe5a1ac831b3f792795552b8bba3c310836e0a0783497 -->

## Tech Stack

<!-- Technology choices locked for this project. -->

## Decided

<!-- Decisions made in earlier stages that should not be re-asked. -->
<!-- Format: DECIDED: [decision] (Stage [slug], [date]) -->

## Scope Overrides

<!-- Custom scope rules for this project. -->

## Forbidden

<!-- Populated by practices-discovery affirmation gate. -->
<!-- Format: NEVER [behavior] (affirmed [date]) -->
<!-- Example: NEVER throw exceptions across service layer boundaries (affirmed 2026-05-17) -->

- NEVER solicitar, receber ou armazenar seed phrase, chave privada ou aprovação genérica irrestrita do usuário. (origem: C-02, PRD §7 e §16) (affirmed 2026-10-26)

- NEVER tratar o login por mensagem assinada como autorização para operar. (origem: C-02) (affirmed 2026-10-26)

- NEVER executar ordens no navegador depois que o bot é ativado. (origem: PRD §12) (affirmed 2026-10-26)

- NEVER classificar um token com dado `unknown` como seguro nem exibir score quando a cobertura for insuficiente. (origem: C-16, PRD §9) (affirmed 2026-10-26)

- NEVER usar dados futuros em treinamento ou backtest. (origem: PRD §5) (affirmed 2026-10-26)

- NEVER movimentar fundos reais ou implantar contratos on-chain sem aprovação explícita do responsável do projeto. (origem: PRD §19, initiative brief) (affirmed 2026-10-26)

- NEVER prometer lucro ou garantia de detecção de fraude em telas ou comunicações. (origem: C-16) (affirmed 2026-10-26)

- NEVER usar ponto flutuante para valores monetários, quantidades de token ou P&L; usar decimal exato ou inteiros em unidades base. (origem: PRD §10 e métricas do beta) (affirmed 2026-10-26)

- NEVER registrar em log segredos, tokens de sessão, cabeçalhos `Authorization`, nonces ou assinaturas de login. (origem: PRD §12, PRD §15 US15) (affirmed 2026-10-26)

- NEVER expor segredo em variável `NEXT_PUBLIC_*` ou em qualquer código entregue ao navegador. (origem: PRD §12, C-02) (affirmed 2026-10-26)

- NEVER incluir no código de produção APIs de importação ou geração de chave secreta ou de frase mnemônica. (origem: C-02, PRD §7) (affirmed 2026-10-26)

- NEVER incluir o SDK Solana no código de produção; ele fica só no código de teste, e a produção confere a assinatura com Ed25519 nativo do Java e uma decodificação Base58 própria. (learned 2026-10-30) <!-- cid:261026-memetrade-saas-mvp:nfr-requirements:1f680480a2d9448ad50732994f56a261c1e8eee90fdea88e1ac5f163c77a5802 -->

- NEVER deixar o navegador montar ou enviar transação no modo Assinada; o navegador só assina, e montagem, envio e acompanhamento ficam no servidor. (origem: ADR-008) (affirmed 2026-11-14)

- NEVER deixar o TxSigner assinar transação fora da política de conteúdo (programas permitidos, destinos, saída mínima e teto autorizado) nem saque para endereço que não seja a carteira principal registrada. (origem: ADR-004, ADR-005) (affirmed 2026-11-14)

- NEVER abrir a devnet aos usuários; os usuários usam só a mainnet, e a devnet fica para os testes do fundador e a pré-produção. (origem: Q4) (affirmed 2026-11-21)

- NEVER somar os modos PAPER e REAL num total geral, em tela, API ou relatório. (origem: Q8) (affirmed 2026-11-21)

- NEVER abrir a devnet aos usuários; os usuários usam só a mainnet. (origem: Q11 do intent 261201-mainnet-beta-launch, reescrita da regra de Q4 de 2026-11-21) (affirmed 2026-12-01)

- NEVER provisionar conta, ambiente ou estado do Terraform `devnet` na AWS sem uma nova decisão registrada do fundador. (origem: pedido do fundador e Q1 do intent 261201-mainnet-beta-launch) (affirmed 2026-12-01)

- NEVER liberar o REAL a um convidado durante a fase só PAPER do beta. (origem: pedido do fundador e Q9 do intent 261201-mainnet-beta-launch) (affirmed 2026-12-01)

- NEVER enviar convites antes de a fatia de ponta a ponta estar verde na mainnet e de as pendências SP-09, SP-10, SP-16, SP-17 e SP-18 estarem fechadas. (origem: Q6 e Q10 do intent 261201-mainnet-beta-launch) (affirmed 2026-12-01)

- NEVER afrouxar a CSP do `apps/web` (por exemplo, `'unsafe-inline'` em `style-src`) sem uma decisão registrada do fundador. (origem: Q2 do Feasibility, C-03 e Q10 da descoberta de práticas do intent 261206-frontend-redesign) (affirmed 2026-12-06)

- NEVER mudar o visual do `apps/admin` por efeito de uma mudança feita para o `apps/web`. (origem: Q12 da descoberta de práticas do intent 261216-web-canvas-fidelity) (affirmed 2026-12-17)

- NEVER pôr `'unsafe-inline'` em `script-src` nem em `style-src` da CSP do site comercial (`apps/site`); os scripts são autorizados por hash. (origem: C-03 e Q12 da descoberta de práticas do intent 261221-site-comercial) (affirmed 2026-12-21)

- NEVER carregar no site comercial (`apps/site`) script, fonte, imagem ou pixel de terceiro. (origem: C-04 e Q12 da descoberta de práticas do intent 261221-site-comercial) (affirmed 2026-12-21)

- NEVER gravar cookie nem guardar o IP do visitante na contagem de visitas do site comercial. (origem: C-10 e Q12 da descoberta de práticas do intent 261221-site-comercial) (affirmed 2026-12-21)

- NEVER mudar o visual do `apps/admin` por efeito de uma mudança feita para o site comercial (`apps/site`). (origem: C-19 e Q12 da descoberta de práticas do intent 261221-site-comercial) (affirmed 2026-12-21)

- NEVER registrar o CPF em log. (origem: fluxo do cadastro declarado pelo fundador e Q8 da descoberta de práticas do intent 261229-cadastro-usuario) (affirmed 2026-12-29)

- NEVER guardar o CPF no navegador. (origem: fluxo do cadastro declarado pelo fundador e Q8 da descoberta de práticas do intent 261229-cadastro-usuario) (affirmed 2026-12-29)

- NEVER usar dados de pessoas reais em testes, capturas, pranchetas ou exemplos do cadastro. (origem: Q8 da descoberta de práticas do intent 261229-cadastro-usuario) (affirmed 2026-12-29)

## Mandated

<!-- Populated by practices-discovery affirmation gate. -->
<!-- Format: ALWAYS [behavior] (affirmed [date]) -->
<!-- Example: ALWAYS use Result<T,E> for fallible operations in service layer (affirmed 2026-05-17) -->

- ALWAYS manter REAL e PAPER estritamente separados em fundos, ordens, ledger, posições e P&L. (origem: C-03, PRD §15 US12) (affirmed 2026-10-26)

- ALWAYS manter o trading REAL automático desabilitado até que os gates G2 e G3 do PRD e as aprovações jurídicas sejam cumpridos; PAPER continua operacional. (origem: C-01, C-09, PRD §7 e §16) (affirmed 2026-10-26)

- ALWAYS representar dado de mercado ausente como `unknown`, nunca como zero, exibindo fonte, timestamp, frescor e cobertura. (origem: C-05, PRD §4) (affirmed 2026-10-26)

- ALWAYS deduplicar operações por chave de idempotência e verificar os limites autorizados e os controles de risco antes de cada ordem, inclusive em PAPER. (origem: C-04, PRD §14) (affirmed 2026-10-26)

- ALWAYS validar o tenant no servidor em toda leitura e escrita de dados de cliente. (origem: PRD §11 e §16) (affirmed 2026-10-26)

- ALWAYS registrar o ledger como append-only, corrigindo erros apenas com lançamentos compensatórios. (origem: PRD §13) (affirmed 2026-10-26)

- ALWAYS gravar e trafegar instantes em UTC, convertendo para o fuso do usuário só na interface. (origem: revisão do desenvolvedor) (affirmed 2026-10-26)

- ALWAYS bloquear commits e merges que contenham segredos, com varredura no pré-commit e na CI. (origem: PRD §12, fase Construction) (affirmed 2026-10-26)

- ALWAYS versionar os lockfiles e instalar as dependências a partir deles na CI. (origem: cadeia de suprimentos, PRD §12) (affirmed 2026-10-26)

- ALWAYS fixar pelo SHA do commit as ações de terceiros usadas na CI. (origem: integridade da CI) (affirmed 2026-10-26)

- ALWAYS considerar, nesta fase, o gate G2 cumprido pelo modelo de ameaças da carteira do bot do ADR-005 e o gate G3 dispensado por decisão do fundador, que é o revisor único dos gates do REAL; com isso, o REAL automático pode ser liberado nos três modos por usuário, e só depois da liberação aprovada pelo fundador com quarentena de 24 horas. (origem: ADR-008, ADR-005) (affirmed 2026-11-14)

- ALWAYS gerar e manter a chave da carteira do bot dentro do KMS, não exportável, e deixar só o serviço de assinatura isolado (TxSigner), com credencial própria, assinar com ela; nenhum código de produção gera, lê ou exporta essa chave. (origem: ADR-008, ADR-005, ADR-010) (affirmed 2026-11-14)

- ALWAYS manter o saque para a carteira principal registrada disponível a qualquer momento, inclusive com o kill switch acionado, com o REAL desligado, sem a liberação vigente ou sem o novo aceite dos termos. (origem: ADR-008, ADR-005, contract-summary "Termos") (affirmed 2026-11-14)

- ALWAYS usar, nos pontos de controle do AI-DLC e nas implantações, só um commit com a CI verde. (origem: Q2) (affirmed 2026-11-21)

- ALWAYS corrigir uma `main` vermelha no commit seguinte, antes de qualquer outra mudança. (origem: Q2) (affirmed 2026-11-21)

- ALWAYS manter na AWS só o ambiente `mainnet` nesta fase, num AWS Organizations com a conta de gerenciamento e uma única conta membro `mainnet`, sem conta, estado do Terraform nem GitHub Environment `devnet`, por custo. (origem: pedido do fundador e Q1 do intent 261201-mainnet-beta-launch) (affirmed 2026-12-01)

- ALWAYS enviar a primeira leva de convites do beta a no máximo 20 pessoas e só para o modo PAPER (simulado), e liberar o REAL a convidados só depois, pelas etapas do rollout do REAL já afirmadas. (origem: pedido do fundador e Q9 do intent 261201-mainnet-beta-launch) (affirmed 2026-12-01)

- ALWAYS fazer o primeiro uso do REAL na mainnet só com a carteira do fundador, com um teto autorizado baixo escolhido por ele e com o ensaio do kill switch e do saque com SOL real antes de qualquer convidado no REAL. (origem: Q7 do intent 261201-mainnet-beta-launch) (affirmed 2026-12-01)

- ALWAYS exigir, para implantar um SHA na mainnet, `ci` e `security` verdes e a aprovação do fundador e, quando a mudança toca o REAL, o TxSigner ou uma leitura pesada, também um run verde do `load-test` do mesmo SHA. (origem: Q4 do intent 261201-mainnet-beta-launch) (affirmed 2026-12-01)

None. (affirmed 2026-12-10)

None. (affirmed 2026-12-11)

None. (affirmed 2026-12-14)

- ALWAYS fechar cada parte de uma troca de visual que segue um canvas aprovado só depois do run verde do `ci` do commit e do run do `captures` da parte comparado lado a lado com as pranchetas e aprovado pelo fundador. (origem: Q12 da descoberta de práticas do intent 261216-web-canvas-fidelity) (affirmed 2026-12-17)

- ALWAYS apagar o pedido de convite do site comercial 90 dias depois de feito ou quando ele vira convite, o que vier primeiro. (origem: C-14 e Q12 da descoberta de práticas do intent 261221-site-comercial) (affirmed 2026-12-21)

- ALWAYS publicar o site comercial só depois de o advogado aprovar a política de privacidade com a finalidade "pedido de convite" e o prazo de guarda. (origem: C-13 e Q12 da descoberta de práticas do intent 261221-site-comercial) (affirmed 2026-12-21)

- ALWAYS guardar o CPF cifrado no banco e mostrá-lo no admin só mascarado. (origem: fluxo do cadastro declarado pelo fundador e Q8 da descoberta de práticas do intent 261229-cadastro-usuario) (affirmed 2026-12-29)

- ALWAYS manter disponíveis o saque para a carteira principal registrada e a leitura da carteira do bot para uma conta com cadastro pendente ou bloqueada. (origem: fluxo do cadastro declarado pelo fundador e Q8 da descoberta de práticas do intent 261229-cadastro-usuario) (affirmed 2026-12-29)

- ALWAYS incluir os dados do cadastro na exclusão da conta, na cópia dos dados da pessoa e no catálogo de retenção. (origem: fluxo do cadastro declarado pelo fundador e Q8 da descoberta de práticas do intent 261229-cadastro-usuario) (affirmed 2026-12-29)

- ALWAYS pôr em vigor a política de privacidade v6, com os dados do cadastro, só depois da aprovação do advogado. (origem: fluxo do cadastro declarado pelo fundador e Q8 da descoberta de práticas do intent 261229-cadastro-usuario) (affirmed 2026-12-29)

## Corrections

<!-- Project-specific corrections from human feedback. -->
<!-- Format: NEVER/ALWAYS [behavior] (learned [date]) -->
- Separar oferta pública de alternativa efetivamente usada pelos convidados; validar a rotina dos usuários em pesquisa antes de tratar uma ferramenta como concorrente confirmado. (learned 2026-10-26) <!-- cid:261026-memetrade-saas-mvp:market-research:76550d2968b9e6292fca7074ed0b6882121c7aa6a001f840d9865826589655a2 -->
- Priorizar cobertura e frescor dos dados na pesquisa de mercado; manter a ordem secundária dos critérios como hipótese até validá-la com usuários. (learned 2026-10-26) <!-- cid:261026-memetrade-saas-mvp:market-research:fd94b48c3fc2e6212c4327038247cc561ec51a201eef445d082810982f99a84f -->
- Tratar o "Must mais enxuto" do beta como núcleo descoberta → avaliação → PAPER → P&L reconciliável; manter isolamento, permissões e auditoria como base Must e deixar filtros salvos, alertas e métricas avançadas como Should. (learned 2026-10-26) <!-- cid:261026-memetrade-saas-mvp:scope-definition:ea6e38abe3e141510174d8bade99b4d4253906657a58ab6b4c6b1858ad7a626b -->
- No beta, tratar acessibilidade básica como navegação por teclado, foco visível, rótulos visíveis e contraste legível no tema escuro, sempre com cor acompanhada de texto ou ícone; exigir WCAG 2.1 AA completo antes de abrir ao público. (learned 2026-10-26) <!-- cid:261026-memetrade-saas-mvp:rough-mockups:b4b2c90a26ef239f63fd50e7e80fd46ad84c2f6d56e0e8a4e4295f44e41cef6c -->
- Na Geração de Unidades, quando o texto do plano aprovado não estiver gravado, montar as Units a partir da lista de Units da última resposta que fixou a quantidade (Q13 neste projeto: esqueleto, auditoria, identidade, descoberta, bots e decisão, barreira, ledger e P&L, administração com feedback, painel). (learned 2026-10-27) <!-- cid:261026-memetrade-saas-mvp:units-generation:f16264147846e9fd928a7f4125eecdc3ac669a304b3ced32d6978e5b2d60742d -->
- No Contract Design deste monólito modular, tratar as interfaces Java públicas entre módulos como contratos de esquema compartilhado, ao lado do OpenAPI (REST) e do AsyncAPI (eventos). (learned 2026-10-27) <!-- cid:261026-memetrade-saas-mvp:contract-design:1e6822e0921e9de7da0ff41365913cc94938b244058c95077933b789bd61b2b4 -->
- Com token de acesso na memória e renovação por cookie SameSite=Strict, manter a API e os dois apps web no mesmo site e abrir o canal ao vivo do painel com fetch em leitura contínua, não com EventSource. (learned 2026-10-27) <!-- cid:261026-memetrade-saas-mvp:contract-design:8237ba335f4d533c5ebd6e9b750569a841ee3d90bdeb05ac85cace36da7ca7c1 -->
- Com o papel ADMIN restrito à entrada administrativa, o smoke do esqueleto entra com uma conta BETA_USER semeada só no perfil de teste, com carteira de teste gerada no código de teste e nunca no código de produção. (learned 2026-10-27) <!-- cid:261026-memetrade-saas-mvp:contract-design:dfc151ed4d55c9320dbd68125c860e7e276b82bd6913727ac9f0bc475e386f39 -->
- No planejamento de entrega, quando houver uma estratégia por fases e uma pontuação WSJF, usar a estratégia para definir as fases e o WSJF para ordenar dentro de cada fase, respeitando o grafo de dependências. (learned 2026-10-27) <!-- cid:261026-memetrade-saas-mvp:delivery-planning:dd6cc730b78453bff57f6ef7be53383fd57ce9840fc392c369bc5f02b6302c17 -->
- Em empate próximo no WSJF, preferir a Unit que destrava o núcleo financeiro (por exemplo, U4 antes de U3) e registrar o desvio na justificativa da ordem. (learned 2026-10-27) <!-- cid:261026-memetrade-saas-mvp:delivery-planning:c15ccee05ca9888bc8f2b51e38b309764f68d9a5d5c7e1584fe5797a84f6af1a -->
- Quando a pessoa lista Units de uma mesma fase sem dizer que a ordem importa, ordenar essas Units pelo WSJF e registrar a ordem aplicada. (learned 2026-10-27) <!-- cid:261026-memetrade-saas-mvp:delivery-planning:fde591c7bd490e46981484a81ad95499aa224ddcd0235d66236d9463d7ad0276 -->
- Usar o mecanismo comum de idempotência do módulo de identidade por interface em toda Unit nova, em vez de cada Unit ter o seu. (learned 2026-10-30) <!-- cid:261026-memetrade-saas-mvp:functional-design:57e114ffd1e70198bd175e5d87afaee30cd18045545e3092d416c182c459cd6c -->
- Na Geração de Código, escrever o traceability.json já no formato do verificador de rastreabilidade: IDs NFRx.y sem o prefixo da Unit, uma linha por AC, BR e NFR da Unit e um único arquivo existente por alvo OK, com os demais arquivos e testes numa nota. (learned 2026-11-20) <!-- cid:261113-trading-real-bot:build-and-test:5dc20de0de78865e335888d210c885b73b28f7b2bfa7ef9d5e0b86eed04a6b7f -->
- Na observabilidade na nuvem, o CloudWatch Agent lê as métricas a cada 60 s, para manter o custo de ingestão baixo; alarmes que disparam com dado ausente usam janela de pelo menos duas leituras. (learned 2026-11-20) <!-- cid:261113-trading-real-bot:observability-setup:45bb3abfcc3ed8faedb44032d9cc70aeba0d5fc20f9255a81041472a9a9db1b9 -->
- Correção da regra anterior de 60 s: na observabilidade na nuvem, o CloudWatch Agent lê as métricas a cada 120 s; alarmes que disparam com dado ausente usam janelas múltiplas de 240 s (duas leituras) e os demais pelo menos 180 s (uma leitura); o orçamento mensal de cada conta é de US$ 350. (learned 2026-11-20) <!-- cid:261113-trading-real-bot:observability-setup:7f2ff85588c0c2b8b423268bc45244d391f23183f1a676dfc213f82b9e07e92f -->
- Um erro 429 do Maven Central na CI ou no build da imagem é falha de infraestrutura: repete-se só o job que falhou e registra-se o caso como defeito; o código não muda para contorná-lo, porque o Dockerfile e os workflows são do responsável. (learned 2026-12-01) <!-- cid:261121-paper-real-unico:performance-validation:b9529f5abe8a33e1923460b10ab8e4e883568cb248a5eec7959f1e349429602f -->
- Correção da regra Forbidden de 2026-11-21 (Q4) sobre a devnet: desde o intent 261201-mainnet-beta-launch não existe devnet na AWS; a parte "a devnet fica para os testes do fundador e a pré-produção" deixa de valer. A pré-produção é o ambiente local, a CI, o load-test e uma janela na mainnet com o REAL desligado, e o primeiro teste com rede real é a carteira do fundador na mainnet com teto baixo. (learned 2026-12-01) <!-- cid:261201-mainnet-beta-launch:practices-discovery:509854b2095e81d2ae1b4777a500a34d8c5a1e5dd4813827d583fd9a6a50448f -->
- Correção do orçamento: desde o intent 261201-mainnet-beta-launch há uma só conta AWS (`mainnet`), com teto de US$ 400 por mês e alertas a 80% e 100%; os US$ 350 por conta do team.md (Deployment) e da correção do CloudWatch neste arquivo deixam de valer. (learned 2026-12-01) <!-- cid:261201-mainnet-beta-launch:infrastructure-design:6e8476fa9dc47af1b81c35ac1f2e241ac0c9627c0ceaf504b15440b854d82b6c -->
- Correção da R-04 nos gráficos do `apps/web` (decisão do fundador em 2026-12-20): uma lacuna (ponto `unknown`) nunca vira zero; no gráfico do P&L ela é ligada por uma ponte tracejada e, na tendência do scanner, a linha segue contínua entre os pontos conhecidos. Isso substitui o "nunca uma linha ligando os pontos vizinhos" do `team.md`. (learned 2026-12-21) <!-- cid:261216-web-canvas-fidelity:build-and-test:0dce460d781a0b8e7ac80bf3fd2602a350813fa962f3fc1a5dbf49f2fe200a5b -->
- Correção do `team.md` sobre o pedido de convite do site (decisão do fundador no desenho da U1 do intent `261221-site-comercial`): a rota não tem limite por e-mail; ela tem só o limite por IP, que recusa com `429 RATE_LIMITED` e `Retry-After`, e o pedido único por e-mail. O teste do limite por e-mail pedido no `team.md` deixa de valer. (learned 2026-12-22) <!-- cid:261221-site-comercial:code-generation:bb08a5b16c8ac58311c539cff7733c6fde90db091094b6107f4d00e85e49781c -->
