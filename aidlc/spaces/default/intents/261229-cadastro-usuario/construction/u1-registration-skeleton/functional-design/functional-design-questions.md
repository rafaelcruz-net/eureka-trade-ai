# Desenho funcional da U1: perguntas

Fontes: `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `contract-summary.md`, `mockups.md` e `interaction-spec.md`.

Código lido: `LoginVerificationService`, `InviteAccountCreation`, `AuthController`, `InviteLookupController`, `RequestDigest`, `AnonymizationService`, `DataSubjectRequest`, `AuditEventValidator`, `SmokeAccountSeeder`, `SmokeInviteSeeder` e `InviteScreen`.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador. Ele pode mudar qualquer uma ao revisar o plano de código desta parte.

## Q1. [Nome, R-07] Aceitar um nome de uma palavra só?

A. Não: vale o FR2.3, já aprovado, que pede pelo menos duas palavras. Quem tem um nome só no documento repete o nome, e o suporte explica isso a quem perguntar (Recomendado)
B. Sim: qualquer nome com uma letra passa, e o FR2.3 muda
X. Other (please specify)

[Answer]: A

## Q2. [Envio repetido] A entrada precisa guardar uma marca do que foi enviado?

O desenho anterior supunha que sim, com uma chave secreta. O código mostra que a entrada não guarda nada para repetição: quem impede a repetição é a mensagem de login, que só vale uma vez.

A. Continuar sem guardar nada na entrada. A peça que calcula a marca com chave, a chave dela e a conferência na subida ficam prontas nesta parte, como aprovado, para a configuração do ambiente mudar uma vez só. A primeira rota a usá-la é a de completar o cadastro, na U4 (Recomendado)
B. Passar a guardar a marca com chave também na entrada
X. Other (please specify)

[Answer]: A

## Q3. [Exclusão] O que acontece com o e-mail de contato de um pedido que a pessoa fez por e-mail?

A exclusão apaga o texto livre dos pedidos. O e-mail de contato também é dado pessoal, quase sempre igual ao do cadastro, mas o fundador ainda precisa dele para responder que a conta foi excluída.

A. Apagar na exclusão quando a resposta já foi enviada; se ainda não foi, apagar assim que o envio for marcado (Recomendado)
B. Apagar tudo na exclusão, e o fundador anota o e-mail antes
C. Deixar como está, até a limpeza de hoje dos pedidos encerrados
X. Other (please specify)

[Answer]: A

## Q4. [E-mail repetido] Duas contas podem ter o mesmo e-mail?

A. Sim: a regra aprovada é uma conta por CPF. Cada convite confere só o próprio e-mail (Recomendado)
B. Não: um e-mail, uma conta
X. Other (please specify)

[Answer]: A

## Análise das respostas

As respostas não se contradizem. A Q1 confirma o FR2.3. A Q2 é mais protetora do que o ADR-009 pedia e não muda o contrato C11. A Q3 completa o ADR-009, que falava só do texto livre. A Q4 segue o FR3.2.
