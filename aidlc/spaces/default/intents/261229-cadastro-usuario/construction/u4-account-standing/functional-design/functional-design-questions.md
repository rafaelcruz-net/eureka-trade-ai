# Desenho funcional da U4: perguntas

Fontes: `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `decisions.md` (ADR-001 a ADR-010) e `contract-summary.md` (C2, C4, C8, C9, C11, C12, C13).

Código lido: a trava do novo aceite, `RegistrationService`, a barreira do PAPER e a do REAL, `CycleRunner`, `LockOrder`, `DecisionConsumer`, `OrderDriver`, `SigningSessionService`, `SigningDeadlineJob`, o canal ao vivo, a leitura de posições, a exclusão da conta e os cenários de `scripts/load/`.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador. Ele pode mudar qualquer uma ao revisar o plano de código desta parte.

## Q1. [Assinatura] O que acontece com uma compra que já espera a assinatura da pessoa quando o cadastro está pendente ou recusado?

A. A compra fica como está e vence no prazo de hoje. Assinar é recusado; recusar a ordem continua possível (Recomendado)
B. A compra é cancelada na hora
X. Other (please specify)

[Answer]: A

## Q2. [Nova tentativa] Quem foi recusado pode tentar de novo?

O FR4.6 já diz que os bots voltam a comprar quando um cadastro válido é gravado.

A. Pode, até 5 vezes por hora por conta. Cada recusa fica na auditoria, e vale o motivo da última (Recomendado)
B. Não pode; só o admin resolve
X. Other (please specify)

[Answer]: A

## Q3. [Limite] A tentativa recusada por idade conta no limite de 5 por hora?

O contrato conta só a que chega à conferência do CPF. A recusa por idade vem antes, mas também grava a recusa e um evento na auditoria.

A. Conta. Sem isso, uma conta poderia encher a auditoria e testar datas à vontade (Recomendado)
B. Não conta, como está no contrato
X. Other (please specify)

[Answer]: A

## Q4. [Canal ao vivo] O que o painel ao vivo faz quando não dá para ler a situação da conta?

A. Fecha sem enviar mais nada; o app tenta abrir de novo (Recomendado)
B. Continua enviando até conseguir ler
X. Other (please specify)

[Answer]: A

## Q5. [Decisão repetida] Se a mesma decisão de compra chega duas vezes à barreira, qual resposta vale para uma conta recusada?

A. A repetição continua sendo tratada primeiro, como hoje: "repetida" no PAPER, e a resposta já gravada no REAL. A situação é conferida nas decisões novas e, no REAL, de novo antes de reservar, assinar e enviar (Recomendado)
B. A situação da conta vem antes de tudo
X. Other (please specify)

[Answer]: A

## Q6. [Contagem] Como contar as contas pendentes e recusadas?

A. Uma contagem a cada minuto, na API. Com o cadastro desligado, mostra zero (Recomendado)
B. Contar a cada leitura da métrica, o que pesa no banco
X. Other (please specify)

[Answer]: A

## Análise das respostas

As respostas não se contradizem. A Q1 segue o FR4.8, que só recusa a assinatura da compra. A Q2 aplica o FR4.6 e o limite do contrato. A Q3 muda uma frase do contrato, registrada em `functional-spec.md`. A Q4 segue "falha ao ler, não libera". A Q5 mantém a proteção contra ordem repetida. A Q6 cumpre o NFR10 sem peso novo nas rotas.
