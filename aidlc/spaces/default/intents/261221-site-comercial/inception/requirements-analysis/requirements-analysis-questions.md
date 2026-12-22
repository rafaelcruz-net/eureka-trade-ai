# Análise de requisitos — perguntas

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- Entradas: `intent-statement.md` (estágio `intent-capture/`), `constraint-register.md` e `raid-log.md` (estágio `feasibility/`), `scope-document.md` (estágio `scope-definition/`), `wireframes.md`, `user-flow.md` e `reviews/review-01.md` (estágio `rough-mockups/`), `developer-scan.md` (estágio `reverse-engineering/`) e `team-practices.md` (estágio `practices-discovery/`).

Contexto lido no código (commit `cbb6f99`) e nas etapas anteriores:

- A política v4 foi aprovada na íntegra pelo advogado e vale a partir de 2027-01-01; ela diz que o MemeTrade não usa rastreamento e não tem a finalidade "pedido de convite". Cada versão dos textos legais é uma pasta própria, e uma versão nova exige novo aceite de quem já usa o app. Nenhum convidado entrou ainda: hoje só o fundador usa o app.
- Emitir um convite no admin hoje pede um tenant ativo e uma validade (de 1 hora a 30 dias), mostra o link `<app>/convite/<código>` uma vez com "Copiar link" e não guarda e-mail.
- O canvas diz na chamada final "receba o acesso por e-mail", e o produto não tem serviço de envio de e-mail.
- A revisão dos esboços deixou achados para os requisitos: o texto da chamada final (R-01), 320 px e larguras intermediárias (R-02), o diálogo do convite (R-03), colunas e estados da lista (R-04), a lista em 360 px (R-05), a prévia sem rótulo de exemplo (R-06), foco e estado sem JavaScript (R-07), títulos e link "Pular para o conteúdo" (R-08).

## Q1. [Jurídico] Como a política de privacidade ganha a finalidade "pedido de convite"?

A política v4 não cobre o e-mail do pedido de convite nem a contagem de visitas, e o site só vai ao ar com a política aprovada pelo advogado.

A. Uma versão nova, a v5, com a finalidade "pedido de convite" (e-mail, uso só para mandar o convite, guarda de 90 dias ou até virar convite) e uma frase sobre a contagem de visitas sem cookie e sem IP; o texto vai ao advogado, e a v5 vale a partir da data aprovada por ele, antes da publicação do site e dos convites. Como só o fundador usa o app, o novo aceite pesa só para ele (Recomendado)
B. Reabrir a v4 com o advogado, antes de ela valer em 2027-01-01, e trocar o texto dentro da mesma versão
C. Um aviso de privacidade só do pedido de convite, mostrado no site, sem mudar a política do app
X. Other (please specify)

[Answer]: B

## Q2. [Produto] O que a chamada final promete sobre o acesso?

O canvas diz "Peça o seu convite e receba o acesso por e-mail". O produto não envia e-mail: o fundador copia o link do convite e o manda por fora.

A. Fica como no canvas: o fundador manda o link do convite, da caixa de e-mail dele, para o e-mail do pedido; a política diz que o e-mail serve para isso, e a mensagem de recebido continua "sem data marcada" (Recomendado)
B. Troca o texto por uma promessa sem e-mail (por exemplo, "Peça o seu convite. Os convites saem aos poucos"), registrada como desvio do canvas
X. Other (please specify)

[Answer]: A

## Q3. [Produto] Como fica "Emitir convite" na lista de espera?

Hoje o convite pede um tenant ativo e uma validade, mostra o link uma vez e não guarda o e-mail.

A. O mesmo diálogo da tela de convites: o fundador escolhe o tenant e a validade, com as mesmas recusas; o link aparece uma vez com "Copiar link" e o pedido é apagado quando o convite é emitido. Se ele fechar sem copiar, revoga o convite em "Convites" e emite outro pela tela de convites, com o e-mail que ele já tem; o convite continua sem guardar e-mail (Recomendado)
B. Um diálogo mais curto, com o tenant e a validade já preenchidos por um padrão
X. Other (please specify)

[Answer]: A

## Q4. [Produto] O que a tabela da lista de espera mostra?

A. E-mail, data do pedido e "Apagado em" (data do pedido mais 90 dias), as datas com dia, mês e ano; sem coluna de situação, porque o pedido sai da lista quando vira convite ou é apagado. Os mais antigos primeiro, com paginação como as outras listas do admin. Cada ação mostra "em andamento" e, se falhar, uma mensagem em texto; se o pedido já tiver saído (por outra aba ou pela guarda), a lista avisa e se atualiza; depois que a linha sai, o foco vai para a linha seguinte ou, se a lista ficar vazia, para o título. Em 360 px, a tabela rola numa região própria e a página não rola para o lado (Recomendado)
B. Os mesmos dados, com os mais recentes primeiro
X. Other (please specify)

[Answer]: A

## Q5. [Produto] O que conta como visita e onde aparece a conversão?

A contagem é própria, por dia, sem cookie e sem guardar IP.

A. Cada abertura da página conta uma visita (recarregar conta de novo, porque não identificamos a pessoa); robôs que se declaram como robôs não contam. No admin, um resumo no topo da "Lista de espera" mostra visitas, pedidos e a conversão (pedidos ÷ visitas) de hoje, dos últimos 7 dias e dos últimos 28 dias; o número é indicativo, e a meta só vem depois de 4 semanas de dados (Recomendado)
B. Uma marca do dia guardada no aparelho para contar cada pessoa uma vez por dia
X. Other (please specify)

[Answer]: A

## Q6. [Produto] Que desvios do canvas entram na página?

A. Três acréscimos, todos na lista de desvios para a sua aprovação nas capturas: a prévia do app ganha um rótulo visível "Exemplo ilustrativo"; entra o link "Pular para o conteúdo"; e a página cabe em 320 px e nas larguras entre 361 e 1439 px sem rolar para o lado, com a prévia e o bloco "Resultado por modo" empilhados ou rolando numa região própria com nome acessível. A seção "Em resumo" fica sem título, como no canvas (Recomendado)
B. Só o que a acessibilidade exige (320 px e o link de pular); a prévia fica como no canvas
X. Other (please specify)

[Answer]: A

## Q7. [Produto] O que a página faz sem JavaScript e onde fica o foco depois do envio?

A. Sem JavaScript, a página mostra todo o conteúdo e, no lugar do formulário, a frase "Para pedir o convite, ative o JavaScript no navegador". Com JavaScript: depois do sucesso, a mensagem de recebido recebe o foco e é anunciada; num erro do campo, o foco vai para o campo; num limite atingido ou falha da API, a mensagem é anunciada e o foco fica no botão (Recomendado)
B. Sem JavaScript, o formulário fica escondido e nada é dito; o foco segue o padrão do navegador
X. Other (please specify)

[Answer]: A

## Q8. [Segurança] Quais limites a rota do pedido de convite e a da contagem usam?

A API já usa 5 por minuto por IP em rotas públicas parecidas.

A. Pedido de convite: 5 por minuto por IP e 3 tentativas por hora por e-mail; contagem de visitas: 60 por minuto por IP; acima do limite, `429 RATE_LIMITED` com `Retry-After`. Os limites ficam na configuração da API, e as recusas por limite viram métrica com uma regra de alerta em `infra/observability/` (Recomendado)
B. Limites mais folgados por IP (por exemplo, 20 por minuto), para quem divide o IP com muita gente (rede de celular)
X. Other (please specify)

[Answer]: A

## Q9. [Jurídico] E se o texto revisto da v4 não for aprovado até 2027-01-01?

Pergunta de seguimento da Q1: a v4 passa a valer em 2027-01-01, daqui a 10 dias, e o texto revisto precisa da aprovação do advogado antes disso para entrar na própria v4.

A. A v4 vale em 2027-01-01 com o texto aprovado hoje; se a aprovação do texto revisto chegar depois, a finalidade "pedido de convite" e a frase da contagem entram numa v5 (com novo aceite, hoje só do fundador), e o site espera essa aprovação (Recomendado)
B. Adiar a data em que a v4 passa a valer até o advogado aprovar o texto revisto
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- A finalidade "pedido de convite" e a frase da contagem de visitas entram na própria v4, revista com o advogado antes de ela valer em 2027-01-01 [Q1]; se a aprovação chegar depois dessa data, a v4 vale com o texto de hoje e a finalidade vai para uma v5, com novo aceite, e o site espera essa aprovação [Q9].
- A chamada final fica como no canvas ("receba o acesso por e-mail"): o fundador manda o link do convite da caixa de e-mail dele, e a política diz que o e-mail serve para isso [Q2].
- "Emitir convite" na lista de espera usa o diálogo de hoje (tenant e validade, mesmas recusas, link uma vez com "Copiar link"), e o pedido é apagado quando o convite sai; o convite continua sem guardar e-mail [Q3].
- A tabela da lista mostra e-mail, data do pedido e "Apagado em", com ano, os mais antigos primeiro, paginada, com estados de andamento e erro, aviso de pedido que já saiu, regra de foco e rolagem própria em 360 px [Q4].
- Cada abertura da página conta uma visita, sem contar robôs que se declaram; um resumo no topo da lista de espera mostra visitas, pedidos e conversão de hoje, 7 e 28 dias, como número indicativo [Q5].
- Três acréscimos ao canvas, na lista de desvios para sua aprovação: rótulo "Exemplo ilustrativo" na prévia, link "Pular para o conteúdo" e a página sem rolagem lateral de 320 a 1439 px [Q6].
- Sem JavaScript, a página mostra o conteúdo e um aviso no lugar do formulário; com JavaScript, o foco segue o resultado do envio (mensagem, campo ou botão) [Q7].
- Limites: pedido com 5 por minuto por IP e 3 tentativas por hora por e-mail, contagem com 60 por minuto por IP, `429 RATE_LIMITED` com `Retry-After`, e alerta para recusas por limite [Q8].

- Looks correct
- Request changes

[Answer]: Looks correct
