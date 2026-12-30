## Review

**Verdict:** READY
**Reviewer:** aidlc-product-lead-agent
**Date:** 2026-12-29T17:49:03Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/inception/refined-mockups/mockups.md > O que falta decidir | A tela diz que o app não tem nenhum contato de suporte e deixa o fundador decidir. Os requisitos já dizem que o suporte é o e-mail de contato da política de privacidade (Premissas, FR3.3), e a v5 traz esse e-mail. As telas 6, 9 e 10 ficam com "[contato do suporte]". | Usar o e-mail da política nas telas 6, 9 e 10. Se o fundador quiser outro, registrar que a premissa dos requisitos mudou. | Resolved (reviewer) |
| R-02 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/inception/refined-mockups/mockups.md > Regras das telas, "Itens da lista de saídas" | "Sacar" aparece sempre. Quem só usou o simulado não tem carteira do bot, que é o caso de quase todo convidado nesta fase. Na tela de saque de hoje, sem carteira do bot, o app redireciona para a ativação do REAL (`RealArea`), uma rota que a trava e o bloqueio recusam. A pessoa cai num beco sem saída. | Definir o que aparece sem carteira do bot: esconder "Sacar", ou mostrar o item com o texto "você não tem saldo no REAL", sem redirecionar. Desenhar esse caso nas telas 8, 9 e 10. | Resolved (reviewer) |
| R-03 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/inception/refined-mockups/interaction-spec.md > Lista de saídas e Faixa e telas com só saídas | "Vender tudo", "assinar venda", "cancelar saída" e "Pedidos" levam a "telas que já existem", sem prancheta nem estados. Pelo código, essas telas leem rotas fora das listas liberadas (FR4.4, FR7.4). O REAL e as ordens leem primeiro a liberação do REAL e caem em erro. A Conta só mostra os pedidos sobre os dados depois de ler a conta. A tela de saque também tem depósito, e a de visão geral tem troca de modo. "Cancelar saída" fica na aba de condicionais de Ordens, mas o único link para isso é "Abrir bots". | Para REAL (visão geral, saque, ordens com condicionais) e Conta no modo só saídas, dizer o que aparece, o que some e o que a tela deixa de ler, ou que a leitura precisa ser liberada. Dar a "cancelar saída" um link que chegue a Ordens. Incluir ao menos as pranchetas de ordens ou condicionais e da Conta só com pedidos. | Resolved (reviewer) |
| R-04 | Major | docs/design/cadastro-usuario/pranchetas.html > 11 BotsSoSaidas | A prancheta diz ser "a tela de hoje" com a faixa, mas mostra "Parar" e "Fechar posições" em cada item de uma lista em cartões, com "1 posição aberta". A lista de hoje (`BotList`) é uma tabela sem comandos; os comandos ficam só no detalhe do bot (`BotDetail`). As duas telas também leem o P&L, que seria recusado. | Decidir se os comandos continuam no detalhe (desenhar o detalhe no modo só saídas e corrigir a 11) ou se a lista ganha comandos novos (descrever confirmação e estados). Dizer o que acontece com as colunas e blocos de P&L. | Resolved (reviewer) |
| R-05 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/inception/refined-mockups/interaction-spec.md > Aceites e carteira, States | Faltam estados que a entrada de hoje já tem e que agora acontecem com o cadastro digitado: carteira já vinculada, convite revogado, vencido ou usado entre os passos, versão dos termos que mudou, `429` e falha do servidor na criação da conta. | Acrescentar esses estados ao passo 2 e dizer, em cada um, se o que foi digitado continua. | Resolved (reviewer) |
| R-06 | Minor | docs/design/cadastro-usuario/pranchetas.html > 5 CadastroAceite | A prancheta diz mostrar os aceites de hoje, mas não tem os resumos dos termos e da privacidade (`LegalSummary`), que o mapeamento diz reaproveitar. | Mostrar os resumos na prancheta 5 (e na 6) ou registrar que eles saem. | Resolved (reviewer) |
| R-07 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/inception/refined-mockups/interaction-spec.md > Seu cadastro, na Conta, e Diálogos do admin | Ao salvar na Conta (13) e nos diálogos do admin não há estado de falha do servidor, nem, no admin, de cadastro mudado por outra pessoa. Também não se diz se "Seu cadastro" aparece com o cadastro desligado ou numa conta sem cadastro. | Acrescentar esses estados. | Resolved (reviewer) |
| R-08 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/inception/refined-mockups/mockups.md > Regras das telas, "Convite vindo da lista de espera" | O e-mail "vem preenchido", sem dizer se pode ser mudado. FR1.1 diz que ele vem do pedido, sem ser digitado de novo. A lista de espera usa hoje um diálogo próprio, que as pranchetas não mostram. | Dizer que o e-mail aparece só para leitura no diálogo da lista de espera. | Resolved (reviewer) |
| R-09 | Minor | docs/design/cadastro-usuario/pranchetas.html > 16 AdminUsuariosDialogos | O diálogo de bloquear é `role="dialog"` na prancheta e `alertdialog` na especificação. Nas molduras de 360 px da prancheta 3, o valor saiu `aria-invalid="truem"`. | Alinhar o papel do diálogo e corrigir o atributo. | Resolved (reviewer) |
| R-10 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/inception/refined-mockups/interaction-spec.md > Faixa e telas com só saídas, linha "Bot (19)" | FR4.8 manda a pessoa continuar vendo bots, posições e ordens. No simulado, o detalhe do bot de hoje mostra o número de ordens (`listBotTrades`). A tela 19 não o mostra nem o lista em "O que sai", e a tela Ordens só existe para quem tem carteira do bot. Quem só usou o simulado fica sem ver as ordens, e essa leitura fica fora da lista liberada. | Manter o número de ordens no bot do simulado na tela 19 e incluir a leitura na lista liberada, ou registrar que o fundador aceita não mostrá-lo. | New |
| R-11 | Minor | docs/design/cadastro-usuario/pranchetas.html > 11 e 19 a 22, topo da tela | O topo dessas telas não tem "Sair". FR4.4 e FR7.4 pedem que sair continue disponível, e o topo de hoje tem "Feedback", a carteira e "Sair". A regra do menu não diz o que acontece com eles. "Feedback" seria recusado, e o diálogo de encerramento de hoje ainda oferece "Excluir bot" ao concluir. | Dizer que, só com saídas, o topo mantém "Sair" (e a carteira) e perde "Feedback", e que o diálogo de encerramento não oferece "Excluir bot". | New |
| R-12 | Minor | docs/design/cadastro-usuario/pranchetas.html > 18 CadastroAvisos, "Falha ao criar a conta" | O aviso afirma "Nada foi guardado" quando o servidor não responde. Se a resposta se perder depois da gravação, a conta e o CPF foram guardados, e a nova tentativa cai em "Esta carteira já tem conta", que repete que nada foi guardado. | Trocar por um texto que não afirme o que o app não sabe, por exemplo "Não foi possível confirmar a criação da conta. Tente de novo ou entre pela entrada normal.", e ajustar o aviso da carteira que já tem conta. | New |
| R-13 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/inception/refined-mockups/interaction-spec.md > Lista de saídas, States | "Assinar uma venda" e "Cancelar uma saída automática" só aparecem quando há uma, mas os estados tratam só a leitura da carteira. Se a leitura das ordens ou das saídas automáticas falhar, os itens somem, e nas telas 8, 9 e 10 não há outro link para Ordens. | Dizer que, com falha dessas leituras, o item continua (ou há um link para Ordens) e aparece o aviso com "Tentar de novo". | New |

> R-01 Reviewer note: `mockups.md` usa o e-mail de contato da política; as pranchetas 6, 9 e 10 mostram o endereço que está nos textos da v5.

> R-02 Reviewer note: "Itens da lista de saídas" e os estados de `ExitActions` definem o caso sem carteira do bot, sem link para a ativação. A prancheta 8 o desenha; 9 e 10 seguem a mesma regra escrita.

> R-03 Reviewer note: Há pranchetas 21 (Ordens, Condicionais) e 22 (Conta só com pedidos), a tabela do que fica, sai e é lido, e o link "Ver saídas" para Condicionais.

> R-04 Reviewer note: A 11 virou a lista sem comandos e sem P&L, e a 19 desenha os comandos dentro do bot, inclusive "Encerrar posições" no REAL encerrado.

> R-05 Reviewer note: Os estados do passo 2 foram acrescentados, com o destino do que foi digitado, e desenhados na 18.

> R-06 Reviewer note: As pranchetas 5 e 6 mostram os resumos dos documentos e o aviso de risco.

> R-07 Reviewer note: A especificação traz falha ao salvar, conflito, cadastro desligado e conta sem cadastro.

> R-08 Reviewer note: O e-mail do pedido aparece só para leitura, nas regras e na prancheta 16.

> R-09 Reviewer note: O diálogo de bloquear é `alertdialog` e o atributo `aria-invalid` foi corrigido.

### Summary

Os nove achados anteriores estão resolvidos, e não encontrei nas telas novas nada que impeça o desenho seguinte. Restam quatro pontos menores, sobre o modo só saídas e o texto de falha, que o fundador pode pedir agora ou deixar para o desenho da parte; nenhum bloqueia o saque.
