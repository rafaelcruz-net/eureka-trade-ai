# Desenho funcional da U2: perguntas

Fontes: `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `contract-summary.md` (C5, C7, C12), `mockups.md` e `interaction-spec.md`.

Código lido: `InviteService`, `JdbcInviteRepository`, `AdminInviteController`, `WaitlistAdministration`, `WaitlistPurgeJob`, `IdentityJobRunner`, `RuntimeSettingsGuard`, `InvitesPage`, `IssueInviteDialog` e `InviteFromWaitlistDialog`.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador. Ele pode mudar qualquer uma ao revisar o plano de código desta parte.

## Q1. [R-03] Com o cadastro desligado, o convite guarda o e-mail?

O FR10.1, já aprovado, diz que, com o cadastro desligado, os convites funcionam como hoje e nenhum dado do cadastro é pedido nem gravado. Além disso, a política em vigor não fala desse e-mail.

A. Não guarda. A tela não pede o e-mail, e a lista de espera emite como hoje. Um convite emitido assim deixa de valer quando o cadastro for ligado, e o fundador emite outro (Recomendado)
B. Guarda desde já, para os convites continuarem valendo quando o cadastro for ligado. O FR10.1 muda, e a v6 precisa vigorar antes
X. Other (please specify)

[Answer]: A

## Q2. [Limpeza] De quanto em quanto tempo apagar o e-mail dos convites vencidos?

A. A cada hora, também com o cadastro desligado. Uma falha isolada ainda cabe nas 24 horas prometidas (Recomendado)
B. Uma vez por dia. Uma falha já passa do prazo
X. Other (please specify)

[Answer]: A

## Q3. [Tela] Como o admin sabe se deve pedir o e-mail?

A. A lista de convites passa a dizer se o cadastro está ligado (Recomendado)
B. Uma configuração própria do app do admin, que pode ficar diferente da API
X. Other (please specify)

[Answer]: A

## Q4. [Envio repetido] Como guardar a marca do pedido de emissão, que agora tem um e-mail?

A. Com a chave que a U1 já exige na subida. Uma marca simples permitiria testar e-mails (Recomendado)
B. Com a marca simples de hoje
X. Other (please specify)

[Answer]: A

## Análise das respostas

As respostas não se contradizem. A Q1 confirma o FR10.1 e o AC8.2.1. A Q2 cumpre as 24 horas do FR1.3 com folga. A Q3 acrescenta um campo ao C5, que não o previa. A Q4 estende à emissão o que o ADR-009 já pede nas rotas do cadastro.
