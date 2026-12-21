# Perguntas da Análise de Requisitos

Contexto: o pedido é claro (cada tela do `apps/web` segue a sua prancheta, nos dois temas) e as etapas anteriores já decidiram telas, partes, tema, kit, testes e comparação. Estas perguntas cobrem o que ficou em aberto nos esboços (`ideation/rough-mockups/wireframes.md`) e nas revisões, e o critério de diferença que a revisão da captura pediu.

## Q1. [Produto] O que conta como diferença entre a tela e a prancheta?

A revisão da captura apontou que "igual à prancheta" sem critério não fecha o trabalho.

A. Uma lista de conferência por tela, nos dois temas: layout (regiões, ordem e colunas), cartões (raio, borda, sombra e espaçamento interno), tipografia (família, tamanho e peso), cores (os papéis do canvas), links e botões (forma, cor e sublinhado), selos e textos; uma diferença de até 2 px numa medida não conta; qualquer outra é corrigida ou vira desvio aprovado pelo fundador
B. Só a impressão geral do fundador na comparação, sem lista
X. Other (please specify)

[Answer]: A

## Q2. [Produto] O que fazer com elementos da prancheta que precisam de um dado que a API não entrega hoje?

Por exemplo, a coluna "Última ordem" na tabela "Seus bots" do painel ou a caixa "Comparar com o período anterior" no P&L. O intent não muda a API (C-01).

A. Entram os elementos cujo dado o app já recebe; os que precisam de dado novo da API ficam fora e entram na lista de desvios, para um intent próprio
B. Mudar a API para entregar o dado que falta
C. Mostrar o elemento com valor "desconhecido"
X. Other (please specify)

[Answer]: B

## Q3. [Produto] A frase "Ao entrar, você aceita os Termos de uso e a Política de privacidade" volta para a entrada?

A prancheta Entrar mostra a frase; o intent anterior a tirou e manteve o aceite explícito (caixa de aceite no convite e no novo aceite).

A. Não volta: a entrada fica sem a frase, com os links de Termos de uso e de Política de privacidade e o aceite explícito; vira um desvio aprovado, porque é texto com efeito jurídico
B. Volta como na prancheta
X. Other (please specify)

[Answer]: B

## Q4. [Design] O topo do scanner fica diferente do das outras telas?

A prancheta do scanner mostra no topo só "Tema escuro" e a carteira, sem "Enviar feedback" e "Sair"; o componente WebTop tem os quatro.

A. Não: o topo é o mesmo em todas as telas (o componente WebTop, com as quatro ações); a diferença da prancheta do scanner vira desvio aprovado
B. Sim: o scanner segue a prancheta dele, sem "Enviar feedback" e "Sair"
X. Other (please specify)

[Answer]: B

## Q5. [Design] Que selo de modo aparece no topo?

O painel (Main) mostra os selos "PAPER" e "REAL" lado a lado; o WebTop mostra "MODO PAPER (simulado)" nas telas do PAPER e "REAL" nas do REAL.

A. Cada tela segue a sua prancheta: o painel mostra os dois selos lado a lado, as telas do PAPER mostram "MODO PAPER (simulado)" e as do REAL mostram "REAL"
B. Um selo só em todas as telas, "MODO PAPER (simulado)" ou "REAL"
X. Other (please specify)

[Answer]: A

## Q6. [Design] Como ficam os diálogos que não têm prancheta (excluir bot, encerrar bot e os demais)?

A. Seguem o diálogo da prancheta WebRealModo: cartão com raio 24, espaçamento interno de 28 px, sombra do diálogo, título 20/700 e os botões à direita (secundário e principal)
B. Ficam como estão hoje
X. Other (please specify)

[Answer]: A

## Q7. [Design] Qual cor tem o botão "Sacar"?

O guia Estilo define uma cor própria para ações de dinheiro (vermelho), mas a prancheta WebRealSaque mostra "Sacar" na cor principal.

A. Segue a prancheta da tela: "Sacar" na cor principal
B. Segue o guia Estilo: "Sacar" em vermelho
X. Other (please specify)

[Answer]: A

## Q8. [Produto] Até onde a API muda para entregar os dados das pranchetas?

Na Q2 você escolheu mudar a API. A declaração do intent, a viabilidade e o escopo aprovados dizem que a API, o backend e os contratos não mudam (C-01).

A. O escopo cresce só para isso: a API ganha as leituras (ou campos) que as pranchetas pedem e o app não recebe hoje, sem regra de negócio nova; cada mudança entra no contrato `openapi-guest.yaml` com os tipos gerados, os testes de contrato, o isolamento por conta e, se for leitura pesada, o portão de carga; a lista exata sai do design
B. Voltar atrás: a API não muda, e esses elementos ficam como desvio (a opção A da Q2)
X. Other (please specify)

[Answer]: A

## Q9. [Produto] Como a frase da entrada convive com o aceite explícito?

Na Q3 você escolheu que a frase "Ao entrar, você aceita os Termos de uso e a Política de privacidade" volta. Hoje o aceite é explícito, por caixa marcada no convite e no novo aceite, e o login não registra aceite.

A. A frase volta como informação, com os dois links; o aceite continua explícito no convite e no novo aceite, e o login não passa a registrar aceite
B. A frase passa a valer como aceite: entrar registra o aceite da versão vigente
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: diferença medida por uma lista de conferência por tela, nos dois temas (layout, cartões, tipografia, cores, links e botões, selos e textos); até 2 px numa medida não conta; o resto é corrigido ou vira desvio aprovado pelo fundador.
- Q2 e Q8: a API muda só para entregar as leituras ou campos que as pranchetas pedem e o app não recebe hoje, sem regra de negócio nova, com contrato, tipos gerados, testes de contrato, isolamento por conta e portão de carga se for leitura pesada; a lista exata sai do design.
- Q3 e Q9: a frase "Ao entrar, você aceita os Termos de uso e a Política de privacidade" volta à entrada como informação, com os dois links; o aceite continua explícito no convite e no novo aceite, e o login não registra aceite.
- Q4: o topo do scanner segue a prancheta dele, sem "Enviar feedback" e "Sair".
- Q5: cada tela segue o selo da sua prancheta (painel com PAPER e REAL; telas do PAPER com "MODO PAPER (simulado)"; telas do REAL com "REAL").
- Q6: os diálogos sem prancheta seguem o diálogo de WebRealModo.
- Q7: "Sacar" segue a prancheta, na cor principal.

Does this all look correct before I generate the requirements artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
