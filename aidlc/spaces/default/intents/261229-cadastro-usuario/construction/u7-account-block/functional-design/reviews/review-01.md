## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2027-01-01T03:10:00Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/functional-design/rules.md > BR2.2 | O desbloqueio trava "conta, dono dos bots, bots". A linha de dono só existe para quem já criou um bot. A trava de dono de hoje falha sem essa linha (`bots/infra/LockOrder.java:85-93`, "The person has no owner row"). Seguindo o texto, o desbloqueio de uma pessoa sem bot daria erro e a conta ficaria bloqueada. | Escrever na BR2.2 que a trava de dono é opcional, como em `lockOwnerIfPresent` (`LockOrder.java:99`): sem linha, não há bot para pausar e o desbloqueio segue. Incluir o teste "desbloquear quem nunca criou um bot". | New |
| R-02 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/functional-design/rules.md > BR4.2 | A BR4.2 diz "não completa nem muda o cadastro", mas a conferência com a trava só fala de "a rota". Os fluxos citam só o envio do cadastro. A mudança pela própria pessoa (`PUT`) trava a conta e não lê a situação (`identity/domain/change/RegistrationChange.java:177-182`). Um bloqueio que chega depois do filtro ainda deixa a mudança ser gravada. Além disso, `POST /registration` está hoje na lista sempre aberta, que nem lê a situação (`identity/web/AccountStandingRoutes.java:40`, `AccountStandingFilter.java:64`). | Dizer que completar (`POST`) e mudar (`PUT`) conferem o bloqueio depois da trava da conta, também na segunda transação de recusa. Dizer que `POST /registration` passa a um terceiro tipo de rota: aberta para todos, menos para a conta bloqueada. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/functional-design/functional-spec.md > F1 e F2 | As duas rotas novas do admin precisam funcionar com o cadastro desligado, e há duas armadilhas no código. A entrada das rotas de usuários devolve `404` com o cadastro desligado para tudo que não é a busca (`administration/web/AdminUsersEntryFilter.java:97`), e hoje não cobre `block` nem `unblock` (linha 75). A marca do corpo usada na correção falha com o cadastro desligado (`identity/domain/correction/RegistrationCorrectionService.java:144-148`). | Dizer que `block` e `unblock` passam pela mesma entrada (caminho normal, limite de 8 KiB, linha de log sem o motivo) e nunca dão `404` pelo cadastro desligado. Dizer que a marca do corpo vem do `RequestDigest`, que existe sempre, e não da operação da correção. Testar as duas rotas com o cadastro desligado. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/functional-design/functional-spec.md > F4 | Uma ordem REAL já criada (esperando assinatura, ou assinada e não enviada) só é barrada se a conta ainda estiver bloqueada na hora. Se o admin desbloqueia logo, ela pode seguir e comprar, com o bot já pausado. A nova conferência do bot só acontece antes de criar a ordem (`realexecution/infra/DecisionConsumer.java:233`). A FR7.7 diz que os bots ficam pausados até a pessoa retomar. | Escolher e escrever: aceitar esse caso curto (ele acaba no prazo de assinatura) como suposição aprovada pelo fundador, ou cancelar no desbloqueio as compras de bot ainda não enviadas. Ajustar a tabela do F4. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/functional-design/functional-spec.md > Telas | A página "Sua conta está bloqueada" não tem endereço definido. A lista de páginas sem cache não a inclui (`apps/web/src/middleware.ts:59-67`). O app só relê a situação nos códigos de cadastro (`apps/web/src/lib/api/guest-api.ts:58-59`), e o desenho não cita esses dois pontos. | Dar o caminho da página, incluí-la em `isPrivatePage` e dizer que `ACCOUNT_BLOCKED` entra em `isStandingRefusalCode`, com teste. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Nenhuma | Não executada | O pedido proíbe rodar build, testes e docker. As afirmações sobre o código foram conferidas por leitura. |

### Summary

O desenho é coerente com o contrato e com o código de hoje, e dá para implementar: o saque e as saídas não dependem do bloqueio, e a ordem das travas não cria ciclo. O ponto a corrigir antes do código é o desbloqueio de quem não tem bot; os demais fecham detalhes de corrida, de cadastro desligado e de tela.
