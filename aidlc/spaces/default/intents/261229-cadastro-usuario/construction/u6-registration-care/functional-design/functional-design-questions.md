# Desenho funcional da U6: perguntas

Fontes: `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `decisions.md` (ADR-001 a ADR-010), `contract-summary.md` (C3, C4, C6, C8, C11, C12, C13), `interaction-spec.md`, `mockups.md` e as pranchetas 12 a 16 e 18.

Código lido: `RegistrationService`, `RegistrationChecks`, `RegistrationCompletion`, `JdbcRegistrationStore`, `RegistrationGateFilter`, `AccountStandingRoutes`, `JdbcAccountStandings`, `RegistrationConfig`, `PersonDataPort`, `AccessSummary`, `AnonymizationService`, as rotas do admin, `AccountScreen` e `WaitlistPage`.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador. Ele pode mudar qualquer uma ao revisar o plano de código desta parte.

## Q1. [R-04] A tela Usuários funciona com o cadastro desligado?

O bloqueio da próxima parte precisa funcionar com a chave ligada ou desligada (FR10.3), e ele é feito nessa tela.

A. Funciona. Toda conta aparece como ativa, com a carteira e a data de entrada, sem os dados do cadastro; a busca acha só pela carteira, e corrigir não está disponível (Recomendado)
B. Não funciona; a rota responde 404
X. Other (please specify)

[Answer]: A

## Q2. [R-06] O CPF é obrigatório quando o admin muda o país para Brasil?

A. É, se a conta ainda não tem CPF. É a mesma regra que vale para a pessoa (Recomendado)
B. Não; o admin pode salvar sem CPF
X. Other (please specify)

[Answer]: A

## Q3. [CPF de quem mora fora] O admin pode informar um CPF para quem mora fora do Brasil?

A. Só para trocar um CPF que já está guardado. Quem mora fora e nunca teve CPF aqui continua sem (Recomendado)
B. Sempre
X. Other (please specify)

[Answer]: A

## Q4. [Limite] O que conta no limite de 5 tentativas por hora quando a pessoa muda os dados?

A. Todo envio com os campos certos e com os dados atuais, somado às tentativas de completar o cadastro. Campo errado e tela desatualizada não contam (Recomendado)
B. Só o envio que traz CPF
X. Other (please specify)

[Answer]: A

## Q5. [Nada mudou] O que acontece quando alguém salva sem mudar nada?

A. A resposta é de sucesso, e nada é gravado: nem versão nova, nem auditoria, nem motivo (Recomendado)
B. Grava uma mudança vazia
X. Other (please specify)

[Answer]: A

## Q6. [CPF ilegível] O que aparece quando um CPF guardado não pode ser decifrado?

A. Uma máscara inteira, "***.***.***-**", e o alarme da U1 dispara. As outras linhas da lista continuam. Dizer "sem CPF" seria falso (Recomendado)
B. A lista inteira falha
X. Other (please specify)

[Answer]: A

## Q7. [Cópia com o cadastro desligado] A cópia dos dados traz um cadastro guardado antes de a chave ser desligada?

A. Traz. Os dados continuam guardados, então a pessoa precisa recebê-los. Sem a chave da cifra, o CPF sai com a máscara inteira (Recomendado)
B. Não traz
X. Other (please specify)

[Answer]: A

## Análise das respostas

As respostas não se contradizem. A Q1 cumpre o FR10.3 sem mostrar dado do cadastro com ele desligado, e muda uma frase do contrato, registrada em `functional-spec.md`. A Q2 e a Q3 mantêm uma regra só para a pessoa e para o admin: CPF só nasce para quem mora no Brasil. A Q4 segue o que a U4 já faz. A Q6 e a Q7 usam a mesma máscara inteira, que nunca diz que falta um dado que existe.
