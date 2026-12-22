# Esboços de tela — perguntas

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- Entradas: `intent-statement.md` (estágio `intent-capture/`), `scope-document.md` e `intent-backlog.md` (estágio `scope-definition/`).
- [memory:M1] `aidlc/spaces/default/memory/project.md#Corrections`: "No beta, tratar acessibilidade básica como navegação por teclado, foco visível, rótulos visíveis e contraste legível no tema escuro, sempre com cor acompanhada de texto ou ícone; exigir WCAG 2.1 AA completo antes de abrir ao público."
- [memory:M2] `aidlc/spaces/default/memory/team.md#Code Style`: "numa troca de visual que segue um canvas, cada tela é refeita a partir da sua prancheta, não a partir de uma lista de diferenças."

Contexto lido no canvas e no código (commit `cbb6f99`):

- O canvas tem duas pranchetas, ambas de 1440 px: "Site · tema claro" e "Site · tema escuro". Não há prancheta de tela pequena.
- Há um só formulário (e-mail e "Pedir convite") na chamada principal; o botão "Pedir convite" do topo e o da chamada final levam a ele.
- O canvas não desenha o que acontece depois de enviar o pedido (sucesso, erro, limite atingido).
- O admin já tem uma tela `/pedidos` (pedidos de titular) e a tela `/convites`.

## Q1. [Telas pequenas] Como fica o site abaixo de 1440 px, sem prancheta própria?

A. Eu desenho a adaptação em coluna única até 360 px, a partir das pranchetas de 1440 px, e ela vai para a sua aprovação nas capturas (Recomendado)
B. Antes de construir, você pede uma prancheta de tela pequena no Claude Design
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Telas pequenas] O que o topo mostra em telas pequenas?

A. Marca, botão de tema, "Entrar" e "Pedir convite"; os links das seções somem, porque a página é uma só e se percorre rolando (Recomendado)
B. Marca e um botão de menu que abre um painel com os links das seções, o tema e "Entrar"
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q3. [Formulário] O que a pessoa vê depois de pedir o convite?

A. O formulário dá lugar a uma mensagem: "Pedido recebido. Os convites saem aos poucos, sem data marcada." A mesma mensagem aparece quando o e-mail já tinha pedido, para o site não revelar quem já pediu (Recomendado)
B. A mesma mensagem de sucesso, mas, quando o e-mail já tinha pedido, a mensagem diz isso
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Formulário] Como o formulário trata os erros?

A. E-mail inválido: mensagem junto do campo, sem enviar. Limite de pedidos atingido ou falha da API: mensagem acima do botão, em texto e não só em cor, com "tente de novo mais tarde"; o e-mail digitado continua no campo (Recomendado)
B. Uma mensagem única de erro para todos os casos
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q5. [Admin] Onde fica a lista de espera no admin?

A. Uma tela nova "Lista de espera" no menu do admin: tabela com e-mail, data do pedido e prazo de guarda; em cada linha, "Emitir convite" (o código aparece uma vez num diálogo, como na tela de convites) e "Apagar" (com confirmação). Lista vazia mostra uma explicação (Recomendado)
B. Uma seção dentro da tela de convites de hoje
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q6. [Acessibilidade] Que nível de acessibilidade o site cumpre?

O site é a página aberta ao público, e a regra do projeto pede WCAG 2.1 AA completo antes de abrir ao público.

A. WCAG 2.1 AA no site, nos dois temas; a lista no admin segue o nível básico do beta, como o resto do admin (Recomendado)
B. O nível básico do beta em tudo
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q7. [Formulário] Como fica a idade mínima de 18 anos no formulário?

O canvas mostra uma frase de risco e "18 anos" logo abaixo do formulário.

A. Fica como no canvas: só a frase, sem caixa de confirmação (Recomendado)
B. Uma caixa obrigatória "Tenho 18 anos ou mais" antes do botão
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Abaixo de 1440 px, o site vira coluna única até 360 px, adaptada a partir das pranchetas e aprovada por você nas capturas [Q1]; o topo em tela pequena mostra marca, tema, "Entrar" e "Pedir convite", sem os links das seções [Q2].
- Depois do pedido, o formulário dá lugar à mesma mensagem de recebido, inclusive quando o e-mail já tinha pedido [Q3].
- Erros por caso: e-mail inválido junto do campo; limite ou falha da API acima do botão, em texto, com o e-mail mantido no campo [Q4].
- No admin, uma tela nova "Lista de espera" com a tabela, "Emitir convite" (código uma vez num diálogo) e "Apagar" (com confirmação), e explicação quando vazia [Q5].
- O site cumpre WCAG 2.1 AA nos dois temas; a tela do admin segue o nível básico do beta [Q6].
- A idade mínima fica como no canvas: só a frase, sem caixa de confirmação [Q7].

- Looks correct
- Request changes

[Answer]: Looks correct
