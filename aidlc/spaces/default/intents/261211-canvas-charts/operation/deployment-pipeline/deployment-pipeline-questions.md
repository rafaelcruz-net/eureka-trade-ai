# Deployment Pipeline — Perguntas

Base: `construction/ci-pipeline/ci-config.md` e `quality-gates.md`, `verification/phase-check-construction.md`, os `infrastructure-design/infrastructure-specification.md` e `cicd-pipeline.md` e os `code-generation/code-summary.md` das três Units (`u1-pnl-chart`, `u2-scanner-trend`, `u3-token-price-chart`), o texto pronto do `deploy.yml` (`261113-trading-real-bot`, `cd-config.md`, seção 4.4, com as mudanças do `261201-mainnet-beta-launch`), o `rollback-runbook.md` do intent `261201-bot-delete-discovery`, `.github/workflows/load-test.yml`, `infra/terraform/` e team.md (Deployment, Walking Skeleton).

Já decidido e sem pergunta (team.md e project.md):

- implantação manual de um commit de `main` pelo `deploy.yml` no Environment `mainnet`, com OIDC e a sua aprovação; o `deploy.yml` ainda não existe e entra pelas suas mãos antes da primeira implantação;
- rolling no ECS com circuit breaker, TxSigner primeiro (este intent não muda o TxSigner, então o seu passo com MFA só confirma a revisão atual), smoke e 10 minutos de observação;
- portão: `ci` e `security` verdes e, como as séries são leituras pesadas do servidor, um run verde do `load-test` (cenário `charts`) do mesmo SHA; o cenário só pode ser escolhido depois que você colar o trecho do `load-test.yml` (ação 1 do `ci-config.md`);
- migrações só de expansão (`0035` com `pnl_snapshot` e o changeset novo da tabela horária), rodadas pelo `db-migrate` antes da troca das tarefas; nenhuma migração revertida em produção, só as imagens voltam e as tabelas ficam;
- este intent não implanta nada e não cria recurso AWS (team.md, "Gráficos do canvas e publicação"); a publicação espera o fim do intent e os convites esperam alguns dias de dado na mainnet (C-17);
- os pools do `worker` (32 e 40) já estão no `infra/terraform/main.tf` de `main`; a imagem nova exige esses valores e uma imagem anterior aceita os dois (de 31 a 33 e de 39 a 48), então o primeiro `apply` não precisa de ordem especial;
- as duas passadas (retratos do P&L PAPER e preço horário) não têm flag: valem desde a primeira implantação. O P&L começa no "Ainda não há histórico" (C-07), e o preço recupera até 23 horas das amostras de 5 min já guardadas.

Ficam três decisões deste intent.

## Q1. [Rollback] Até que imagem o rollback pode voltar depois que a mainnet gravar retratos e preços horários?

A. Sem piso: qualquer imagem anterior continua sendo alvo, porque a imagem antiga não lê `pnl_snapshot` nem a tabela horária, aceita os pools de hoje e a anonimização continua igual (os retratos levam só o identificador interno). O `rollback-runbook.md` deste intent registra três efeitos. (1) As horas em que a imagem antiga ficar em serviço ficam para sempre como lacuna `NOT_RECORDED` no gráfico do P&L, porque a passada do P&L não recupera hora passada; o preço recupera até 23 horas ao reimplantar o SHA do intent. (2) A limpeza de 31 dias dos retratos e a de 7 dias da tabela horária param. (3) Por isso a imagem antiga fica em serviço no máximo 30 dias; passado esse prazo, você apaga com MFA, por SQL, os retratos com mais de 31 dias e os pontos horários com mais de 7, para cumprir o prazo declarado sob `PAPER_HISTORY`. O ensaio do rollback na janela antes dos convites deixa uma lacuna de uma ou duas horas no P&L da sua conta.
B. Piso a partir do primeiro retrato gravado: só imagens que já contenham a U1 servem de alvo. Nenhuma limpeza para e nenhum prazo é preciso, mas na primeira publicação não há imagem anterior com a U1 na mainnet: um defeito do intent só se corrige com um commit novo, nunca com uma volta de imagem.
X. Other (please specify)

[Answer]: A

## Q2. [deploy.yml] Como o `deploy.yml` confere o `load-test` verde do mesmo SHA?

A. Pelo cenário. No trecho do `load-test.yml` que você já vai colar (ação 1), entra também a linha `run-name: load-test ${{ inputs.scenario }} ${{ github.sha }}`. O job `verify` do `deploy.yml` ganha um input `load_scenarios` (por exemplo, `charts`) e recusa a implantação sem um run verde de título `load-test <cenário> <SHA>` para cada cenário pedido. Custo: uma linha a mais no `load-test.yml`, uns dez no `deploy.yml` e, nos runs antigos sem `run-name`, a impossibilidade de servir de prova (um run novo do cenário no SHA).
B. Manter o texto pronto como está: ele aceita qualquer run verde do `load-test` no SHA, sem olhar o cenário. A lista de conferência do aprovador ganha a linha "run verde do cenário `charts` neste SHA", e a conferência fica com você. Um run de outro cenário (por exemplo, `u1`, mais curto) passa no portão automático.
X. Other (please specify)

[Answer]: A

## Q3. [Convites] Quantos dias de dado na mainnet entram como critério para os convites, ao lado das condições já afirmadas?

A. 7 dias completos de retratos depois da primeira implantação com este intent: o 7D do P&L e o preço horário ficam cheios, e só o 30D ainda mostra "histórico desde". A estratégia de implantação registra o critério, e a contagem recomeça se um rollback deixar mais de 6 horas de lacuna `NOT_RECORDED`. Os convites saem pelo menos uma semana depois da publicação.
B. 24 horas completas: o 1D do P&L fica cheio, e o 7D e o 30D mostram "histórico desde". Os convites podem sair no dia seguinte à publicação, se as demais condições estiverem fechadas, com o primeiro contato dos convidados ainda com pouco histórico (R-05).
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **Rollback sem piso:** qualquer imagem anterior serve. O `rollback-runbook.md` registra três efeitos:
  - as horas em que a imagem antiga ficar em serviço viram lacuna `NOT_RECORDED` permanente no P&L; o preço recupera até 23 horas;
  - as limpezas de 31 e de 7 dias param;
  - a imagem antiga fica em serviço no máximo 30 dias; passado esse prazo, o responsável apaga com MFA, por SQL, o que passou do prazo.
- **`load-test` conferido pelo cenário:** o trecho do `load-test.yml` ganha `run-name: load-test ${{ inputs.scenario }} ${{ github.sha }}`. O job `verify` do texto pronto do `deploy.yml` ganha o input `load_scenarios` e recusa a implantação sem um run verde de cada cenário pedido (`charts`) no SHA. Os runs antigos sem `run-name` não servem de prova.
- **Convites:** saem só depois de 7 dias completos de retratos na mainnet desde a primeira implantação com este intent. A contagem recomeça se um rollback deixar mais de 6 horas de lacuna, e o critério se soma às condições já afirmadas.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
