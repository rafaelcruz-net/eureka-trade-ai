# Regras descobertas — intent `261201-mainnet-beta-launch`

> Só as restrições duras que o fundador disse no pedido de 2026-12-01 ("Não quero provisionar o devnet, conforme
> mencionado quero mainnet por questão de custos e disparar os convites para uso. Em um primeiro momento simulado e
> depois real. conforme ultimas atualizações") ou confirmou na entrevista do mesmo dia
> (`practices-discovery-questions.md`, Q1 a Q11, com o resumo confirmado). As regras já afirmadas no `project.md` não
> se repetem aqui.

## Mandated

- ALWAYS manter na AWS só o ambiente `mainnet` nesta fase, num AWS Organizations com a conta de gerenciamento e uma única conta membro `mainnet`, sem conta, estado do Terraform nem GitHub Environment `devnet`, por custo. (origem: pedido do fundador e Q1 do intent 261201-mainnet-beta-launch)

- ALWAYS enviar a primeira leva de convites do beta a no máximo 20 pessoas e só para o modo PAPER (simulado), e liberar o REAL a convidados só depois, pelas etapas do rollout do REAL já afirmadas. (origem: pedido do fundador e Q9 do intent 261201-mainnet-beta-launch)

- ALWAYS fazer o primeiro uso do REAL na mainnet só com a carteira do fundador, com um teto autorizado baixo escolhido por ele e com o ensaio do kill switch e do saque com SOL real antes de qualquer convidado no REAL. (origem: Q7 do intent 261201-mainnet-beta-launch)

- ALWAYS exigir, para implantar um SHA na mainnet, `ci` e `security` verdes e a aprovação do fundador e, quando a mudança toca o REAL, o TxSigner ou uma leitura pesada, também um run verde do `load-test` do mesmo SHA. (origem: Q4 do intent 261201-mainnet-beta-launch)

## Forbidden

- NEVER abrir a devnet aos usuários; os usuários usam só a mainnet. (origem: Q11 do intent 261201-mainnet-beta-launch, reescrita da regra de Q4 de 2026-11-21)

- NEVER provisionar conta, ambiente ou estado do Terraform `devnet` na AWS sem uma nova decisão registrada do fundador. (origem: pedido do fundador e Q1 do intent 261201-mainnet-beta-launch)

- NEVER liberar o REAL a um convidado durante a fase só PAPER do beta. (origem: pedido do fundador e Q9 do intent 261201-mainnet-beta-launch)

- NEVER enviar convites antes de a fatia de ponta a ponta estar verde na mainnet e de as pendências SP-09, SP-10, SP-16, SP-17 e SP-18 estarem fechadas. (origem: Q6 e Q10 do intent 261201-mainnet-beta-launch)
