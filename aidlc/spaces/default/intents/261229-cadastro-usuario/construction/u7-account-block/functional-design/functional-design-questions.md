# Desenho funcional da U7: perguntas

Fontes: `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `decisions.md`, `contract-summary.md` (C2, C4, C6, C9, C10, C12, C13), `interaction-spec.md`, `mockups.md`, as pranchetas 10, 11, 14, 16 e 19 a 22 e os desenhos da U4, da U5 e da U6.

Código lido: `StandingRule`, `JdbcAccountStandings`, `AccountStandingFilter`, `AccountStandingRoutes`, `RegistrationCompletion`, `RegistrationErasureImpl`, `JdbcUserDirectory`, `AccountCountsRefresher`, `CorrectRegistration`, `BotStateMachine`, `LockOrder`, `CycleRunner`, `OrderDriver`, `DashboardMarkPoller`, `StandingSwitch`, `ExitShell`, `RegistrationPage` e a tela Usuários.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador. Ele pode mudar qualquer uma ao revisar o plano de código desta parte.

## Q1. [R-04] Com o cadastro desligado, o que acontece quando a situação da conta não pode ser lida?

Hoje, com ele desligado, a situação nem é lida. O bloqueio precisa valer do mesmo jeito (FR10.3), então ela passa a ser lida sempre.

A. Vale a regra da U4: nada novo é aberto nem comprado até a leitura voltar; as saídas e o saque continuam (Recomendado)
B. Com o cadastro desligado, a falha deixa passar
X. Other (please specify)

[Answer]: A

## Q2. [Repetir] O que acontece com o motivo quando o admin bloqueia uma conta que já está bloqueada?

A. Nada muda: fica o primeiro motivo, sem novo registro na auditoria (Recomendado)
B. O motivo novo substitui o primeiro
X. Other (please specify)

[Answer]: A

## Q3. [Situação anterior] O que aparece para o admin sobre o cadastro de uma conta bloqueada?

A. Os dados do cadastro, se há, e o selo "Bloqueada". Sem cadastro, aparece "sem cadastro", sem dizer se estava pendente ou recusado; isso volta a aparecer no desbloqueio (Recomendado)
B. Duas situações ao mesmo tempo
X. Other (please specify)

[Answer]: A

## Q4. [Corrigir] O admin pode corrigir o cadastro de uma conta bloqueada?

A. Pode. A correção não muda a situação da conta. A própria pessoa não pode mudar nem completar o cadastro enquanto bloqueada (Recomendado)
B. Não pode
X. Other (please specify)

[Answer]: A

## Q5. [Tela] Para onde vai a pessoa bloqueada?

A. Para uma página própria, "Sua conta está bloqueada", com as saídas. A página do cadastro continua só para quem precisa completá-lo (Recomendado)
B. Para a página do cadastro, com outro texto
X. Other (please specify)

[Answer]: A

## Q6. [Cópia dos dados] A cópia dos dados diz que a conta está bloqueada e por quê?

A. Não. A pessoa já vê na tela que está bloqueada, e o motivo é de uso interno (FR7.5). Se ela pedir o motivo num pedido de acesso, o fundador responde por escrito (Recomendado)
B. A cópia traz o bloqueio e o motivo
X. Other (please specify)

[Answer]: A

## Q7. [Pausa na volta] Quais bots o desbloqueio pausa?

A. Todos os ativos e também os que já estavam pausados, para nenhum voltar sozinho à meia-noite (Recomendado)
B. Só os ativos
X. Other (please specify)

[Answer]: A

## Análise das respostas

As respostas não se contradizem. A Q1 usa uma regra só de falha, com o cadastro ligado ou desligado; o custo é que uma falha do banco, que já impede quase tudo, também impede abrir telas. A Q2 segue o FR7.8. A Q3 e a Q4 seguem o contrato e a U6. A Q5 segue `mockups.md`, que pede rota nova. A Q6 é uma escolha de transparência, e o advogado pode mudá-la ao ler a v6. A Q7 é o C10 do contrato.
