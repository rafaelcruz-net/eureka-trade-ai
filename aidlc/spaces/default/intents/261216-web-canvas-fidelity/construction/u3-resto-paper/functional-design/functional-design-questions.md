# Perguntas do Design Funcional da U3 (u3-resto-paper)

Contexto: as pranchetas WebBots, WebBotNovo, WebBot, WebPnl, WebConta, WebConvite, WebNovoAceite e WebTermos foram comparadas com as telas de hoje (`apps/web/src/features/bots`, `pnl`, `account`, `data-requests`, `auth`, `reacceptance` e `legal`). Pela prática "A prancheta vale", cada tela é refeita a partir da prancheta. As perguntas tratam de duas coisas: o que a prancheta pede e o app não tem dado para mostrar (FR9.1: a API ganha a leitura ou o campo; FR9.2: cada leitura nova é aprovada pelo fundador antes do código) e o que existe hoje e a prancheta não desenha. Na U2, o fundador escolheu tirar o que a prancheta não desenha e apagar os casos de teste dessas funções (Q3 e Q6 da U2). As respostas abaixo seguem esse precedente, menos onde uma regra do projeto, a LGPD ou o aceite explícito exigem manter.

## Q1. [Produto] Lista de bots: o que fica do que a prancheta WebBots não desenha?

Hoje a lista tem o filtro por modo, a coluna Modo, os botões Pausar, Retomar e Excluir na linha e o "Desfazer" depois de excluir. A prancheta tem o h1 "Bots PAPER" e as colunas Nome, Estado, Seleção, P&L e Ações, só com "Abrir" (ou "Retomar" no rascunho). As telas do REAL (WebReal, U4) não listam os bots REAL, e a lista é hoje o único caminho até eles.

A. Segue a prancheta, mas a lista continua com os bots dos dois modos: o h1 vira "Bots", e a coluna Modo e o filtro por modo ficam no visual do canvas (desvio registrado). Pausar e Excluir saem da linha e ficam só no detalhe, como na prancheta WebBot. O "Desfazer" aparece na lista depois de excluir pelo detalhe. Os avisos de hoje passam para o aviso do canvas (Recomendado)
B. Segue a prancheta ao pé da letra: só bots PAPER na lista, e os bots REAL ficam sem lista até a U4
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Novo bot: como ficam as etapas que a prancheta WebBotNovo não desenha?

A prancheta desenha só a primeira etapa: as pílulas, os cartões de "Como o bot escolhe os tokens", o nome, "Voltar" e "Criar rascunho". Hoje a primeira etapa também pede o modo (Simulado ou Real) e a estratégia modelo, e as etapas 2 a 5 (`BotWizard`) existem.

A. A primeira etapa segue a prancheta. A escolha do modo e a da estratégia modelo ficam nela, como cartões de opção no mesmo visual, porque sem elas não se cria um bot REAL nem se escolhe a estratégia. As etapas 2 a 5 usam o mesmo visual (pílulas, cartões, "Voltar" e "Continuar"). Rádios e caixas que os specs dirigem continuam nativos. Cada caso entra na lista de desvios (Recomendado)
B. A primeira etapa fica só com o que a prancheta desenha, e o modo e a estratégia vão para uma etapa seguinte
X. Other (please specify)

[Answer]: A

## Q3. [Produto] Detalhe do bot: de onde vem a coluna "Decisão" dos tokens do último ciclo?

A prancheta WebBot mostra, para cada token do último ciclo, a decisão ("Compra PAPER", "Mantém posição", "Sem sinal"). Hoje a resposta do último ciclo traz só o token e os campos; as decisões vêm numa lista à parte, sem o ciclo.

A. A API ganha o campo `decision` em cada token do último ciclo, lido no módulo dono das decisões, filtrado pelo tenant, com "desconhecido" quando o ciclo não registrou decisão para o token. O contrato, os tipos do app e os testes de contrato mudam juntos (leitura nova, FR9.1) (Recomendado)
B. A coluna fica de fora (desvio registrado)
X. Other (please specify)

[Answer]: B (mudada pela Q13, depois da revisão)

## Q4. [Produto] Detalhe do bot: o que fica do que a prancheta WebBot não desenha?

A prancheta mostra o cartão de estado (Pausar, Encerrar e Excluir), os quatro números, "Filtros em uso" e "Tokens do último ciclo" com Token, Liquidez, Holders e Decisão. Hoje também existem "Editar limites" e "Editar seleção", a linha do modo, as colunas Volume 24 h, Idade e Risco e os cartões "Resultado" (P&L do bot e, no REAL, as linhas por token), "Limites e uso" e "Atividade" (ordens, recusas e decisões).

A. Segue a prancheta, com duas exceções. "Editar limites" e "Editar seleção" ficam como botões de borda no cartão de estado, porque não há outro caminho para essas funções. "Filtros em uso" mostra todas as regras do filtro do bot, não só as quatro do exemplo. Saem a linha do modo (o selo do topo já diz o modo), as três colunas e os três cartões. Os casos de teste dessas partes são apagados, como na U2, e a queda na contagem fica no resumo (Recomendado)
B. Segue a prancheta e mantém os três cartões abaixo, no visual do canvas (desvio registrado)
X. Other (please specify)

[Answer]: A

## Q5. [Produto] P&L: de onde vem o número "Ordens PAPER" do período?

A prancheta WebPnl troca o cartão "Taxas" por "Ordens PAPER" (a contagem do período). Nenhuma rota dá hoje essa contagem por conta e por período.

A. O bloco PAPER de `GET /api/v1/pnl/by-mode` ganha a contagem das execuções PAPER da conta no período, lida pelo `LedgerReadModel`, filtrada pelo tenant e pela pessoa. As taxas continuam dentro do total (Recomendado)
B. O cartão "Taxas" continua no lugar de "Ordens PAPER" (desvio registrado)
X. Other (please specify)

[Answer]: A

## Q6. [Produto] P&L: como fica a lista "Ledger e conciliação"?

A prancheta mostra uma lista simples "quando · o que · valor" (por exemplo, "Compra PAPER · TOKEN A · Descoberta automática") e o selo "Conciliado". Hoje o ledger vem agrupado por operação ("Ver hipóteses", "Ver mais"), sem o símbolo do token nem o nome do bot, e a conciliação tem "Verificar agora".

A. A lista segue a prancheta. O nome do bot vem da lista de bots que o app já lê. O símbolo do token entra como campo novo e opcional nos lançamentos do ledger, com "desconhecido" quando falta. "Ver mais" fica como o botão de borda do canvas, porque a lista é paginada. O selo mostra o estado da conciliação (Conciliado, Divergente ou desconhecido). "Verificar agora" e as hipóteses saem (Recomendado)
B. O ledger agrupado de hoje fica, no visual do canvas (desvio registrado)
X. Other (please specify)

[Answer]: A

## Q7. [Produto] P&L: o que sai da tela?

A prancheta é "P&L PAPER", com os períodos Hoje, 7 dias, 30 dias e Tudo. Hoje a tela também tem o período "Intervalo", o bloco REAL, "Ver por token" e a comparação de um bot PAPER com um bot REAL. O P&L REAL aparece na prancheta WebReal ("P&L REAL (com taxas)", U4).

A. Saem "Intervalo", o bloco REAL (o P&L REAL fica na tela do REAL da U4), "Ver por token" e a comparação PAPER com REAL. Os períodos ficam no visual do controle segmentado, com rádios nativos por baixo, porque os specs os dirigem com `check()`. Os casos de teste dessas partes são apagados, como na U2 (Recomendado)
B. Mantém o bloco REAL na tela de P&L até a U4
X. Other (please specify)

[Answer]: A

## Q8. [Produto] P&L: onde aparece o valor do período anterior?

AC3.5.1 diz que "cada número" mostra também o valor anterior, mas o contrato C2, aprovado no Contract Design, traz só o total do período (atual e anterior, pelos retratos horários). A prancheta não desenha onde o valor aparece.

A. Só o cartão "Total do período" ganha a linha "Período anterior: +US$ X" (13 px, cor discreta), com "desconhecido" quando falta retrato; os outros três números ficam sem comparação. A diferença com AC3.5.1 entra na lista de desvios (Recomendado)
B. Os quatro números mostram o valor anterior, o que muda o contrato C2 (realizado, não realizado e contagem do período anterior)
X. Other (please specify)

[Answer]: A

## Q9. [Produto] Conta: de onde vem "Conta criada em" e o que sai?

A prancheta WebConta mostra três caixas (Carteira, Conta criada em, Termos aceitos), a frase com os links dos documentos e os pedidos LGPD com uma lista simples. A conta não traz hoje a data de criação. Hoje a tela também tem Provedor, Sessão, "ver/ocultar" os textos aceitos, o contador de caracteres, a coluna Prazo e "Abrir" com o detalhe do pedido.

A. A resposta da conta ganha `createdAt` (instante em UTC, mostrado no fuso da pessoa). Saem Provedor, Sessão, "ver/ocultar", a introdução e a ajuda. O contador fica, porque o campo tem limite de 1.000 caracteres. "Abrir" e o detalhe do pedido ficam, porque é ali que a pessoa lê a resposta ao pedido LGPD; o prazo passa para o detalhe (Recomendado)
B. Segue a prancheta ao pé da letra, sem o detalhe do pedido
X. Other (please specify)

[Answer]: A

## Q10. [Produto, jurídico] Convite e novo aceite: como fica o aceite?

As pranchetas WebConvite e WebNovoAceite mostram versões separadas dos termos e da privacidade e caixas só para termos e privacidade, sem a caixa do aviso de risco. Hoje há uma versão única dos documentos, o aceite registra só essa versão, e há duas caixas: termos e privacidade, e aviso de risco. O convite mostra hoje o texto inteiro dos termos e do risco; a prancheta mostra links.

A. O visual segue as pranchetas, mas as duas caixas de hoje ficam: "Li e aceito os Termos de uso e a Política de privacidade (versão N)." e "Li e entendi o aviso de risco.". A versão continua única. O texto inteiro sai do convite e dá lugar aos links da prancheta e ao resumo, como no novo aceite. A API e o registro do aceite não mudam. A caixa do risco e a versão única entram na lista de desvios (Recomendado)
B. Segue as pranchetas: tira a caixa do aviso de risco e separa as versões, o que muda a API, o registro do aceite e o texto jurídico
X. Other (please specify)

[Answer]: A

## Q11. [Produto, jurídico] Termos e privacidade: o que fica do que a prancheta WebTermos não desenha?

A prancheta mostra o índice "Nesta página", o artigo com as seções em caixas (o aviso de risco logo depois do resumo) e o rodapé. Hoje a página também tem o aviso PAPER, o banner de versão antiga, o aviso de não publicável, a tabela de retenção, "Local, transferência e encarregado", "Seus pedidos" e o histórico de versões.

A. O visual segue a prancheta: cabeçalho com "Entrar", índice ao lado, aviso de risco depois do resumo e rodapé. Todo o conteúdo jurídico de hoje fica (retenção, local e encarregado, seus pedidos, histórico de versões), cada bloco como seção em caixa no índice, porque a política de privacidade da LGPD precisa dele. O banner de versão antiga e o aviso de não publicável ficam no aviso do canvas. O aviso PAPER fica como a primeira caixa (Recomendado)
B. Segue a prancheta ao pé da letra e tira o que ela não desenha
X. Other (please specify)

[Answer]: A

## Q12. [Produto] Confirma apagar os casos de teste das funções que saem?

As respostas Q1, Q4, Q6, Q7 e Q9 tiram funções que specs de ponta a ponta e testes Jest conferem (por exemplo, o bloco REAL e "Ver por token" no `u7-ledger-pnl` e no `zz-paper-real-unico`, "Verificar agora" no `u7-ledger-pnl` e os cartões do detalhe no `u5-bots-decision` e no `zz-discovery-paper`). A prática diz que um ajuste nunca apaga caso; na U2, o fundador abriu uma exceção.

A. Confirma, como na U2: apaga os casos das funções que saem, como exceção registrada por decisão do fundador. As regras obrigatórias por risco continuam cobertas por outros testes (dito onde, no resumo), e a queda na contagem do `verify.sh` fica no resumo da Unit (Recomendado)
B. Mantém as funções, no visual do canvas, como desvios registrados
X. Other (please specify)

[Answer]: A

## Q13. [Produto] Seguimento de Q3: a coluna "Decisão" depois da revisão

A revisão mostrou que a premissa da Q3 não vale. O sistema grava uma só decisão por ciclo (no máximo um token comprado ou vendido; HOLD e NO_TRADE sem token), só no PAPER, e o registro de seleção do ciclo não guarda o ciclo. Não existe decisão por token.

A. Tira a coluna: a tabela fica com Token, Liquidez e Holders, como desvio registrado; a API não muda para isso (Recomendado)
B. Deriva por token: liga a seleção ao ciclo por migração; o token da decisão mostra Compra ou Venda, o token com posição aberta "Mantém posição" e os demais "Sem sinal"; no REAL, "desconhecido"
X. Other (please specify)

[Answer]: A

## Q14. [Produto] Os tipos novos do P&L entram nas listas PAPER do `NeverSumModesArchitectureTest`?

A prática diz que essas listas fechadas só ganham entrada com decisão registrada do fundador. Os tipos novos são `PnlPeriodComparison`, `PnlSnapshotTotal` e a contagem `paperOrders` do bloco PAPER.

A. Aprova: os três entram nas listas PAPER, porque são só PAPER e a lista é o que faz o teste garantir que nunca se somam ao REAL (Recomendado)
B. Não aprova: a comparação e a contagem ficam fora desta Unit
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: a lista de bots segue WebBots, mas continua com os bots dos dois modos: h1 "Bots", e a coluna Modo e o filtro por modo ficam (desvio). Pausar e Excluir saem da linha e ficam no detalhe; o "Desfazer" aparece na lista depois de excluir pelo detalhe.
- Q2: a primeira etapa do novo bot segue WebBotNovo. O modo e a estratégia modelo ficam nela, como cartões de opção, e as etapas 2 a 5 usam o mesmo visual. Os controles dirigidos por specs continuam nativos.
- Q3 e Q13: a coluna "Decisão" sai da tabela dos tokens do último ciclo (desvio), porque o sistema grava uma só decisão por ciclo e só no PAPER; a API não muda para isso.
- Q4: o detalhe do bot segue WebBot. "Editar limites" e "Editar seleção" ficam no cartão de estado, e "Filtros em uso" mostra todas as regras. A tabela do último ciclo fica com Token, Liquidez e Holders. Saem a linha do modo, as colunas Volume 24 h, Idade e Risco e os cartões Resultado, Limites e uso e Atividade.
- Q5: o bloco PAPER do P&L ganha a contagem das ordens PAPER do período (leitura nova), no lugar do cartão Taxas.
- Q6: "Ledger e conciliação" vira a lista simples da prancheta. O símbolo do token entra como campo novo e opcional no ledger, e o nome do bot vem da lista de bots. Ficam "Ver mais" e o selo da conciliação; saem "Verificar agora" e as hipóteses.
- Q7: o P&L fica só PAPER, com Hoje, 7 dias, 30 dias e Tudo. Saem "Intervalo", o bloco REAL (que vai para a tela do REAL na U4), "Ver por token" e a comparação PAPER com REAL. Os períodos têm o visual segmentado, com rádios nativos por baixo.
- Q8: só "Total do período" mostra o valor do período anterior, como no contrato C2. A diferença com AC3.5.1 ("cada número") entra nos desvios.
- Q9: a conta ganha `createdAt`. Saem Provedor, Sessão, "ver/ocultar", a introdução e a ajuda. Ficam o contador de caracteres e o detalhe do pedido LGPD (onde se lê a resposta), com o prazo no detalhe.
- Q10 (jurídico): convite e novo aceite no visual das pranchetas, mas com as duas caixas de hoje (termos e privacidade; aviso de risco) e a versão única. A API e o registro do aceite não mudam. O convite troca o texto inteiro pelos links e pelo resumo.
- Q11 (jurídico): termos e privacidade no visual de WebTermos, com o aviso de risco depois do resumo. Todo o conteúdo jurídico de hoje fica, em caixas no índice (retenção, local e encarregado, seus pedidos, histórico, aviso PAPER, versão antiga).
- Q12: os casos de teste das funções que saem são apagados, como exceção registrada por decisão do fundador, igual à U2. A queda na contagem do `verify.sh` fica no resumo da Unit.
- Q14: `PnlPeriodComparison`, `PnlSnapshotTotal` e `paperOrders` entram nas listas PAPER do `NeverSumModesArchitectureTest`, por decisão do fundador.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
