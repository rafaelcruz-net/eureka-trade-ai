# Desenho de segurança: U4 `u4-account-standing`

Fontes: `security-requirements.md`, `reliability-requirements.md`, `tech-stack-decisions.md`, `functional-spec.md` F1 a F10, `contract-summary.md` C2, C4, C8, C9, C12 e C13 e `nfr-design-questions.md`.

## SD-1. Situação da conta

- `identity.api.AccountStandings` é a única porta. A implementação fica em `identity.infra` e existe na API e no worker, porque lê só a chave ligada ou desligada, nunca uma chave do CPF.
- Uma consulta pela chave da conta, com tenant: papel e estado da conta, se há cadastro e o motivo da recusa. A regra BR3.1 fica numa função pura, testada por tabela.
- Desligado: responde `ACTIVE` sem consultar e as variantes com trava não travam.
- Conta não encontrada, conta fora de uso, erro do banco e espera longa viram `AccountStandingUnavailable`. Quem chama não tem como confundir isso com "pode".
- `BLOCKED` já existe no tipo e no contrato; nenhum caminho o devolve até a U7.

## SD-2. Trava de rotas

- `AccountStandingFilter`, em posição própria logo depois do filtro do novo aceite. `FilterOrder.RATE_LIMIT` passa de +17 para +18 e a trava ocupa +17.
- Só olha convidado com sessão, em `/api/v1/`. O caminho vem de `RequestPaths.normalized`, como no filtro do aceite.
- A lista `AccountStandingRoutes` guarda método e modelo de caminho, com três grupos: carteira do bot, saques, sessão e textos legais; comuns; saídas. Nenhum dos três lê a situação, porque a resposta é a mesma em todas. O primeiro grupo reusa `RealTermsRoutes`. Um identificador no caminho vale por um trecho só.
- Fora da lista: `403` com `REGISTRATION_REQUIRED` ou `REGISTRATION_REFUSED`. Falha ao ler, também só fora da lista: `503`. Os dois antes do limite por pessoa, da leitura do corpo e da chave de repetição.
- O filtro põe `no-store` nas suas respostas, como as demais.
- O teste lê `route-registry.yml` e exige que toda rota de convidado esteja num grupo ou numa segunda lista, a das fechadas, que só existe no teste. Rota nova sem decisão derruba a CI.

## SD-3. Completar o cadastro

- `RegistrationEntryFilter` atende `POST /api/v1/registration`, depois da trava e antes da leitura do corpo: desligado é `404`; limite por endereço de rede no mesmo contador da conferência do convite; corpo de até 4 KiB. É a peça da U1, com as partes comuns extraídas, sem mudar o que a rota do convite responde.
- O controlador monta a marca do corpo com `RequestDigest` e chama `RegistrationCompletion`. O corpo com campo desconhecido é `400`, como na U1.
- `RegistrationCompletion` guia as duas transações (RD-1). As regras são as de `RegistrationChecks` e `RegistrationService`; o e-mail do convite vai vazio.
- O limite por conta usa a janela da U1, generalizada para qualquer identificador, numa instância própria. Conta depois de os campos passarem e antes da idade.
- As respostas de recusa saem de `RegistrationProblems`, as mesmas da entrada.
- `GET /api/v1/account-standing` lê a situação com o motivo. `CPF_IN_USE` vira `NOT_ACCEPTED` num lugar só.

## SD-4. Compras no PAPER

- Em `OrderGateService`, depois da procura por uma avaliação anterior e antes das conferências: compra e `botsMayBuy` falso dá só `ACCOUNT_RESTRICTED`. A avaliação e a recusa são gravadas como as demais, sem gatilho de pausa.
- O detalhe da recusa leva `RESTRICTED` como medida e `ACTIVE` como limite, na unidade `REFERENCE`. Nenhum dos dois revela o motivo.
- Uma venda não chama `AccountStandings`.

## SD-5. Compras no REAL

| Passo | Onde | O que faz |
|---|---|---|
| Barreira | `TransactionalRealRiskGate.evaluate`, depois da decisão já gravada | recusa com `ACCOUNT_RESTRICTED`, sem reserva |
| Reserva | `handOver`, depois da trava da pessoa | fecha a reserva como `EXPIRED`, estado que o banco já aceita, sem contar nas vencidas, e responde "conta com restrição"; a fila fecha a decisão com `ACCOUNT_RESTRICTED` |
| Assinatura automática | `OrderDriver.sign`, antes de pedir | cancela a ordem |
| Repetição de assinatura | `SigningDeadlineJob`, antes de pedir | cancela a ordem |
| Assinatura da pessoa | `SigningSessionService`, ao abrir e na transação que toma a ordem | `403`; a ordem não muda |
| Envio | `OrderDriver.send`, na mesma transação que grava `SENT` | cancela a ordem |

- A assinatura da pessoa usa `personMaySignBuy`; os outros passos usam `botsMayBuy`.
- Depois de tomada a ordem, uma falha do serviço de assinatura segue o caminho de hoje.
- Um teste de arquitetura lista os lugares que pedem assinatura ou gravam `SENT` e falha se surgir outro.

## SD-6. Posições

- `GET /api/v1/bots/{botId}/positions` lê o bot dentro do tenant. PAPER sai de `LedgerReadModel`; REAL, de `BotHoldingsAdapter`, a mesma leitura do fechamento, com a quantidade disponível, a que o fechamento usaria (BR6.1), sem exigir o bot parado nem o REAL ligado.
- `GET /api/v1/real/positions` soma as posições de `RealLedger` nas carteiras de `RealStateQuery.botWalletIds`.
- A quantidade sai como decimal exato em texto, com as casas do token. Token sem casas conhecidas é falha, não zero.

## SD-7. Painel ao vivo

`DashboardMarkPoller.refresh` lê a situação uma vez, só quando tem algo a enviar, inclusive o sinal de vida, e antes do primeiro envio. Não ativa ou falha: fecha o canal e devolve a vaga. Na abertura, a trava de SD-2 já recusou.

## SD-8. Nada pessoal em cópias e exclusão

- `registration_refusal` tem conta, tenant, motivo e hora.
- `RegistrationErasure` apaga a recusa junto com o cadastro, com a chave ligada ou não. A linha do prazo já existe no catálogo desde a U3.
- Os dois eventos entram na lista fechada do validador da auditoria, com `reason` só em `REGISTRATION_REFUSED`.
- O log da rota segue o da conferência da U1: modelo da rota, resultado e duração.

## Pontos da revisão

A revisão deu o desenho como pronto, com um ponto maior e quatro menores, todos corrigidos: travar e ler em comandos separados, estado da reserva fechada, ordem assinada durante uma falha, quantidade mostrada nas posições e venda do ciclo durante a recusa.
