# Desenho funcional — U3 `u3-resto-paper` — Perguntas

Base: `inception/units-generation/unit-of-work.md` (U3) e `unit-of-work-story-map.md`, `inception/user-stories/stories.md` (US3.1 a US3.3 e a US1.6, compartilhada), `inception/requirements-analysis/requirements.md` (FR1, FR2, FR12 a FR18; NFR1, NFR2, NFR9 a NFR15), `inception/domain-design/components.md` (`WebPaperScreens`), `inception/contract-design/contract-summary.md` (C3 a C6), `inception/delivery-planning/bolt-plan.md` (B3), `ideation/rough-mockups/wireframes.md` e `user-flow.md` (W4 a W14), `inception/refined-mockups/interaction-spec.md`, a lista fechada de desvios (`ideation/feasibility/feasibility-assessment.md`, nº 1 a nº 21, mais os nº 22 e nº 23 decididos na U2), as pranchetas `WebBots`, `WebBotNovo`, `WebBot`, `WebPnl`, `WebConta`, `WebConvite`, `WebNovoAceite` e `WebTermos`, a comparação de 2026-12-13 e o código de hoje no commit `08753ae`: `BotList.tsx`, `BotCreate.tsx`, `BotWizard.tsx`, `SelectionStep.tsx`, `ModeStep.tsx`, `BotDetail.tsx`, `LastCycleTokens.tsx`, `messages.ts` e `mode-messages.ts` de `features/bots`, `PnlScreen.tsx`, `PeriodSelector.tsx`, `PnlModeBlock.tsx`, `ComparisonView.tsx`, `ReconciliationPanel.tsx`, `LedgerList.tsx`, `AccountScreen.tsx`, `InviteScreen.tsx`, `ReacceptanceScreen.tsx`, `LegalSummary.tsx`, `LegalPage.tsx`, `LegalDocument.tsx`, `Logo.tsx`, o `BotSummaryView.java` da API e os specs `u5-bots-decision`, `u7-ledger-pnl`, `u3-identity-access`, `reacceptance`, `legal-documents`, `zz-discovery-paper`, `zz-paper-real-unico`, `zz-bot-deletion`, `zz-real-discovery` e `u9-dashboard` [desc] [scope].

As respostas seguem a opção recomendada, por pedido do fundador de 2026-12-14 ("Faça sempre todas as recomendadas") [desc]. As que tocam dinheiro (P&L e saldo), segurança (controles de risco, o REAL) ou texto legal (termos, privacidade, aceite), ou que pedem um desvio novo da lista fechada ou mudam uma restrição aprovada (AC1.6.2, FR1.5), foram ao fundador: as Q4 a Q12, respondidas por ele com a opção A em 2026-12-14 ("Todas A"). Os desvios aceitos levam os números nº 24 (Q6), nº 25 (Q7), nº 26 (Q8), nº 27 (Q9), nº 28 (Q10), nº 29 (Q11) e nº 30 (Q12); a Q5 (A) muda a restrição "No servidor, só a busca do FR7" por decisão do fundador. A Q17, aberta depois das respostas por uma premissa errada da Q8, foi respondida pelo fundador com a opção A em 2026-12-14 (desvio nº 31). As Q18 a Q20 nasceram da revisão 1 (R-02, R-03 e R-07) e foram respondidas pelo fundador com a opção A em 2026-12-14 (desvios nº 32 e nº 33; a Q19 não abre desvio). A confirmação do resumo está desligada neste intent.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As perguntas das etapas anteriores são citadas como "Qn dos esboços", "Qn dos esboços refinados", "Qn das práticas" e "Qn da U2", todas respondidas.

## Assumptions & Open Questions

None.

## Já decidido

- Títulos: h1 "Bots PAPER" na lista (FR12), "Novo bot" no assistente, o nome do bot no detalhe, "P&L PAPER" no P&L (FR15, desvio nº 5), "Conta" na conta; o h1 vem da moldura pela propriedade `title` (C3).
- Desvios da parte B3: nº 4, 5, 7, 11, 12, 13, 14, 19 e 20 (FR1.6). Os nº 22 e nº 23 da U2 não tocam as telas desta Unit.
- Assistente: etapas 1 Estratégia, 2 Seleção de tokens, 3 Saldo virtual, 4 Limites e 5 Revisão; a etapa 1 tem Modo, Estratégia modelo, "Como o bot escolhe os tokens", "Nome do bot", "Voltar" e "Criar rascunho"; a Revisão termina no detalhe do bot (`wireframes.md` W5 e W6, `user-flow.md`); a entrada `/bots/new?chain=&mint=` continua (C6).
- Conta: sem "Conta criada em" (desvio nº 11) e sem "Modo REAL: indisponível no beta" (AC3.3.1).
- Convite com a marca "MemeTrade" (desvio nº 7); novo aceite, Termos de uso e Política de privacidade com "MemeTrade Analytics", como na prancheta.
- Os campos que os testes dirigem continuam nativos (`team.md`, "Controles que os testes dirigem"): os rádios do período do P&L (`pnl-period-*`), do modo da lista (`bots-mode-filter-*`), do modo e da estratégia da etapa 1 e do tipo de seleção (`wizard-kind-*`), e os `<select>` do estado e da comparação.
- O ciclo do bot roda a cada 5 minutos, em valor fixo (`memetrade.bots.slot-cron`, "never read from the environment").
- As capturas nos dois temas e a comparação lado a lado acontecem uma vez só, no fim do intent (`project.md`, 2026-12-14).

## Q1. [Assistente] Como as etapas 2 a 5 do PAPER se ligam aos passos que o servidor já grava?

Hoje o servidor grava o rascunho em três passos (`step: 1` parâmetros e seleção; `step: 2` saldo virtual e limites juntos; `step: 3` validação, que deixa o bot `VALIDATED`), e a tela tem quatro páginas: "Estratégia e tokens" (`wizard-next-1`), "Limites e saldo" (`wizard-next-2`), "Revisão" (`wizard-next-3`) e "Início" (`wizard-start`). O canvas tem Seleção de tokens, Saldo virtual, Limites e Revisão, e a Revisão termina no bot. O FR13.2 proíbe mudar o servidor. Seis specs clicam `wizard-next-1`, `wizard-next-2`, `wizard-next-3` e `wizard-start` nessa ordem, e o `zz-bot-deletion` espera o bot `VALIDATED` logo depois de `wizard-next-3` (ele precisa do bot marcado como excluído, não apagado de verdade).

A. As quatro páginas passam a ser: Etapa 2 "Seleção de tokens" (o conteúdo de hoje de "Estratégia e tokens", com `wizard-next-1`, que grava o `step: 1`); Etapa 3 "Saldo virtual" (só o campo de hoje, `wizard-next-2` confere o valor na tela e segue, sem gravar); Etapa 4 "Limites" (os campos de hoje, com os padrões tirados do saldo; `wizard-next-3` grava o `step: 2` com saldo e limites e, em seguida, o `step: 3`, deixando o bot `VALIDATED`); Etapa 5 "Revisão" (o resumo e o texto das hipóteses de hoje, "Voltar" e `wizard-start` com "Iniciar bot PAPER"). Os `data-testid` continuam, os specs clicam na mesma ordem e só os textos "Etapa N de 5: …" que eles leem mudam. Ao reabrir um rascunho: `draftStep` 1 abre a Etapa 2, 2 abre a Etapa 3, 3 abre a Etapa 4, e `VALIDATED` abre a Revisão (Recomendada: segue o canvas sem mudar o servidor, mantém a ordem dos cliques dos seis specs e o estado `VALIDATED` que o `zz-bot-deletion` exige)
B. Gravar o `step: 2` já na Etapa 3, com os limites padrão, e de novo na Etapa 4 (duas gravações do mesmo passo, sem ganho para a pessoa)
X. Other (please specify)

[Answer]: A

## Q2. [Assistente] Como "Como o bot escolhe os tokens" sai da etapa 1 e chega ao assistente sem mudar o servidor?

A prancheta põe o grupo na etapa 1, antes de "Criar rascunho". A criação do bot (`createBot`) recebe só estratégia, nome e modo; o tipo de seleção é gravado no `step: 1`. Quatro specs marcam o tipo no assistente (`wizard-kind-DISCOVERY`, `wizard-kind-CUSTOM_RULES`, `wizard-kind-TOKENS`).

A. A etapa 1 ganha o grupo nativo com as três opções da prancheta ("Descoberta automática", "Escolher tokens", "Meus filtros", com as descrições da prancheta no catálogo), com `data-testid` `bot-create-kind-<tipo>`. O padrão é "Escolher tokens" quando o endereço traz `mint` e "Descoberta automática" nos demais casos (FR13.2). A escolha fica só no estado da tela; "Criar rascunho" leva a escolha ao assistente no endereço (`/bots/new/<id>?kind=<tipo>`, junto com `chain` e `mint` quando vieram). Na Etapa 2 o grupo continua, com os `wizard-kind-*` de hoje, já marcado com a escolha da etapa 1, para a pessoa trocar sem voltar (a etapa 2 não tem prancheta e segue o guia de estilo). O `kind` do endereço só vale enquanto o servidor não gravou o `step: 1` (`draftStep` até 1); um valor fora da lista é ignorado. Com `kind` diferente de `TOKENS`, o token do scanner não entra na seleção. O rótulo "Usar meus filtros" passa a "Meus filtros" em todo o app. Nada fica guardado no navegador (Recomendada: cumpre o FR13.2, não muda o servidor e os specs que marcam o tipo na Etapa 2 continuam iguais)
B. O grupo sai da Etapa 2 e só existe na etapa 1 (os quatro specs passam a marcar o tipo antes de "Criar rascunho", e trocar o tipo depois do rascunho deixa de ser possível)
X. Other (please specify)

[Answer]: A

## Q3. [Assistente] O que acontece com o texto "Etapa N de 5: …" e com o foco ao trocar de etapa?

A prancheta mostra a lista "Etapas" (`ol aria-label="Etapas"`, cinco itens numerados, o atual realçado) e não mostra o h2 de progresso de hoje (`bot-create-step` e `wizard-step`, lidos por cinco specs). Hoje a troca de etapa põe o foco no h2. O `wireframes.md` decidiu o foco: "primeiro rádio do grupo Modo" na etapa 1 e "primeiro campo da etapa atual" nas etapas 2 a 5.

A. As duas telas (etapa 1 e assistente) mostram a mesma lista "Etapas" da prancheta, com os cinco itens e `aria-current="step"` no atual. O h2 de progresso continua, com o mesmo id, `data-testid` e texto ("Etapa 1 de 5: Estratégia", "Etapa 2 de 5: Seleção de tokens" e assim por diante), só para leitores de tela (classe `sr-only`). O foco segue o `wireframes.md`: ao abrir a etapa 1, o rádio "Simulado"; ao trocar de etapa, o primeiro campo da etapa (na Revisão, que não tem campo, o h3 "Revisão", visível e com `tabIndex=-1`). Os casos Jest de foco no h2 passam a conferir o primeiro campo e entram na lista do resumo da Unit (Recomendada: segue a prancheta e o foco decidido nos esboços, sem foco invisível e sem apagar caso)
B. Manter o h2 visível no cartão da etapa (um elemento a mais que a prancheta, desvio novo que voltaria ao fundador)
X. Other (please specify)

[Answer]: A

## Q4. [Assistente REAL] Quais são as cinco etapas de um bot REAL? (fica com o fundador: REAL)

O bot REAL não tem saldo virtual: hoje a página "Limites e saldo" vira "Limites REAL da conta" (`RealBotLimitsStep`), e a Revisão pede o aceite "Entendo que o bot escolhe sozinho os tokens que compra com o meu SOL" antes de `wizard-next-3`, que grava o `step: 3` com `realDiscoveryAccepted`; depois vem "Início" com "Iniciar bot real". O `zz-real-discovery` e o `zz-paper-real-unico` conferem esse caminho (`wizard-next-3` desabilitado até o aceite). A prancheta `WebBotNovo` só desenha o PAPER.

A. O REAL mantém as páginas e o aceite de hoje, só com os nomes novos onde cabem: Etapa 2 "Seleção de tokens" (`wizard-next-1`), Etapa 3 "Limites REAL da conta" (o passo de hoje), Etapa 4 "Revisão" (com o aceite e `wizard-next-3`, como hoje) e Etapa 5 "Início" (`wizard-start`, "Iniciar bot real"). A lista "Etapas" do REAL mostra esses nomes; nenhuma regra do REAL muda, e os specs do REAL só mudam o texto "Etapa 2 de 5: Seleção de tokens" (Recomendada: o caminho do aceite do REAL não muda e nenhum caso do REAL muda de comportamento)
B. O REAL segue a lista do PAPER, com "Limites REAL da conta" nas etapas 3 e 4 e o aceite e "Iniciar bot real" juntos na Revisão (muda o momento do aceite e os casos do REAL)
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-14)

## Q5. [Lista de bots] De onde vem o valor da coluna "Seleção"? (fica com o fundador: desvio novo ou mudança de restrição)

A prancheta `WebBots` mostra em "Seleção" o tipo de cada bot ("Escolher tokens", "Descoberta automática", "Meus filtros"), e o FR12 pede a coluna. Conferido no código: o item da lista (`BotSummary`, `BotSummaryView.java`) não traz o tipo de seleção; só a leitura de um bot (`GET /api/v1/bots/{id}`) traz `tokenSelection`. A restrição dos requisitos diz "No servidor, só a busca do FR7". Qualquer saída muda essa restrição ou abre um desvio novo, e por isso volta ao fundador (AC1.6.2, FR1.5), como o desvio nº 23 da U2.

A. Acrescentar o campo opcional `selectionKind` (`DISCOVERY`, `CUSTOM_RULES` ou `TOKENS`) ao `BotSummary`, calculado do bot que a API já carrega, sem tabela, migração nem rota nova; o `openapi-guest.yaml`, o `GuestOpenApiContractTest` e os tipos gerados do web mudam juntos; a lista mostra o rótulo do catálogo, e um item sem o campo mostra "desconhecido". Muda a restrição "No servidor, só a busca do FR7" (Recomendada: uma leitura por página como hoje, mudança só aditiva e coberta pelos testes de contrato)
B. O app lê cada bot da página (`GET /api/v1/bots/{id}`) para montar a coluna: sem mudança no servidor, mas uma leitura a mais por bot listado
C. A coluna não entra (desvio novo nº 24)
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-14)

## Q6. [Lista de bots] O que fica dos elementos de hoje que a prancheta não mostra? (fica com o fundador: controle de risco e textos de dinheiro)

A prancheta tem só "Filtrar por estado", a contagem, "Criar bot" e a tabela com um link "Abrir" ou "Retomar" por linha. Hoje a lista tem também: os botões rápidos por linha (pausar, retomar e os demais comandos rápidos, e "Excluir o bot", lido pelo `zz-bot-deletion`), o texto de abertura "Seus bots PAPER operam só com saldo virtual. Nenhuma operação usa dinheiro real nem assina transações.", o aviso "O resultado simulado não garante o resultado real." (`bots-disclaimer`, lido pelo `zz-paper-real-unico`), o aviso fixo da quantidade própria do REAL (`bots-own-quantity-notice`) e o filtro por modo (desvio nº 4, já decidido).

A. Ficam os botões rápidos por linha (inclusive "Excluir o bot"), o aviso do simulado e o aviso do REAL, no visual do canvas, como desvio novo nº 24; o texto de abertura sai, porque a lista mostra PAPER e REAL e a frase fala só do PAPER; o filtro por modo fica na mesma linha de "Filtrar por estado", à esquerda (Recomendada: não perde atalho de controle de risco nem aviso, e nenhum caso é apagado)
B. Seguir a prancheta: a linha só tem "Abrir" ou "Retomar"; pausar e excluir ficam só no detalhe do bot; os avisos saem (o `zz-bot-deletion` passa a excluir pelo detalhe, e o caso do aviso do simulado muda)
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-14)

## Q7. [Detalhe do bot] Como ficam os cartões de resumo e as partes que a prancheta não mostra? (fica com o fundador: P&L e controle de risco)

A prancheta `WebBot` tem: a seção "Estado do bot" (selo, linha da seleção e do ciclo, "Pausar", "Encerrar", "Excluir"), quatro cartões (Saldo virtual, P&L, Posições abertas, Ordens PAPER), "Filtros em uso" e "Tokens do último ciclo" com Token, Liquidez e Holders (sem "Decisão", desvio nº 12). Hoje o detalhe tem também os atalhos das partes, o bloco "P&L do bot" (com as linhas do P&L REAL e o aviso do simulado, `bot-pnl-disclaimer`), "Limites em uso" e o uso do dia, "Editar limites" e "Editar seleção", as ordens (com a coluna "Origem", lida pelo `zz-paper-real-unico`), as recusas e as decisões; e "Tokens do último ciclo" tem seis colunas (Token e os cinco campos do filtro), que o `zz-discovery-paper` lê para provar que a descoberta nunca escolhe token com campo `unknown`. Num bot REAL, "Saldo virtual" e "Ordens PAPER" não existem.

A. A ordem da prancheta vem primeiro (estado, cartões, "Filtros em uso" ao lado de "Tokens do último ciclo"); as partes de hoje ficam abaixo, na ordem de hoje e com os mesmos `data-testid`, e os atalhos das partes saem; "Editar limites" e "Editar seleção" ficam junto de "Pausar", "Encerrar" e "Excluir". Os cartões do PAPER mostram o saldo virtual do bot, o P&L "desde o início" do bloco de hoje (US$, "desconhecido" quando falta preço), o número de posições abertas e o número de ordens PAPER; no REAL, os cartões são "P&L" em SOL e "Posições abertas", sem "Saldo virtual" nem "Ordens PAPER". "Tokens do último ciclo" mantém os cinco campos do filtro (sem "Decisão"), para a prova do `unknown` não enfraquecer. Tudo isso entra como desvio novo nº 25 (Recomendada: nenhuma função, aviso ou caso se perde, e o P&L de cada modo fica na própria unidade)
B. Seguir a prancheta à risca: só as partes da prancheta, e a tabela do último ciclo com Token, Liquidez e Holders (as demais partes e conferências saem ou vão para outras telas)
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-14)

## Q8. [P&L] Como o bloco PAPER e o bloco REAL ficam no layout da prancheta? (fica com o fundador: P&L)

A prancheta `WebPnl` só tem o PAPER: o grupo "Período" (Hoje, 7 dias, 30 dias, Tudo), "Comparar com o período anterior", quatro cartões (Realizado, Não realizado, Total do período, Ordens PAPER), "P&L por bot" (Bot, Realizado, Não realizado, Total, com "Simulado: não é dinheiro real.") e "Ledger e conciliação" (com "Conciliado"). O desvio nº 5 mantém os blocos PAPER e REAL, cada um com h2 e selo próprios, sem soma. Hoje a tela tem também: o período "Intervalo" com datas, "Ver por token" do PAPER (`pnl-paper-section`, lido pelo `u7-ledger-pnl`), a comparação entre um bot PAPER e um bot REAL (`compare-*`, lida pelo `zz-paper-real-unico`), as linhas "Sem bot" e as rateadas do REAL, e o painel de reconciliação ("Reconciliado às", lido pelo `u7-ledger-pnl`). Os rádios do período são dirigidos por spec (`pnl-period-LAST_7`, `pnl-period-TODAY`) e continuam nativos.

A. O grupo "Período" fica em cima, valendo para os dois blocos, com os rádios nativos no visual do segmento da prancheta, na ordem Hoje, 7 dias, 30 dias, Tudo ("Tudo" no lugar de "Desde o início", com o mesmo valor `ALL`) e "Intervalo" por último. O bloco PAPER segue a prancheta (h2 próprio com o selo PAPER, os quatro cartões, "P&L por bot" com o aviso do simulado, "Ver por token" logo abaixo e "Ledger e conciliação" com o estado da reconciliação de hoje); o bloco REAL vem depois, com h2 próprio (texto de hoje), o selo REAL, os mesmos cartões sem "Ordens PAPER" e a tabela por bot em SOL com "Sem bot" e as rateadas; a comparação entre bots fica no fim. Nenhum total soma os blocos. Os textos lidos por specs mudam com o catálogo novo só onde a prancheta tem texto próprio, e o que a prancheta não tem (Intervalo, Ver por token, comparação, Sem bot, rateadas) entra como desvio novo nº 26 (Recomendada: mantém todas as funções e provas de separação dos modos)
B. Seguir a prancheta no PAPER e tirar o que ela não tem (Intervalo, Ver por token, comparação), com o REAL só nos cartões
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-14)

## Q9. [P&L] "Comparar com o período anterior" entra? (fica com o fundador: P&L)

A prancheta mostra a caixa "Comparar com o período anterior". O produto não tem essa comparação: a API devolve o P&L de um período, e mostrar o anterior pede uma segunda leitura e uma regra nova de apresentação (o que é "anterior" em "Tudo" e em "Intervalo", e como mostrar a diferença sem prometer resultado).

A. Não entra: a caixa não aparece, e a diferença entra como desvio novo nº 27 (Recomendada: nenhuma regra de P&L nova num intent de visual, como o "desde o início" do painel no desvio nº 3)
B. Entra só no PAPER, com uma segunda leitura do mesmo bloco no período anterior de mesmo tamanho e a caixa desabilitada em "Tudo"
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-14)

## Q10. [Conta] O que fica em "Seus dados"? (fica com o fundador: texto legal e sessão)

A prancheta `WebConta` mostra em "Seus dados": Carteira, "Termos aceitos" (versão e data) e os links Termos de uso e Política de privacidade; depois "Pedidos sobre os seus dados (LGPD)". Hoje a conta mostra também o provedor da carteira, o fim da sessão, o botão que abre o texto dos termos e do aviso de risco aceitos (`account-terms-toggle`) e o painel "Situação dos termos" (`terms-status-*`, lido pelo spec `reacceptance`). Os testes Jest da conta leem provedor, sessão e o botão. Na seção dos pedidos, a prancheta usa "Tipo de pedido" com Acesso, Correção, Exclusão e Outro, "Texto do pedido" e "Fazer um pedido"; hoje a seção tem a abertura "Você pode pedir acesso, correção ou exclusão dos seus dados, ou fazer outro pedido sobre eles. Respondemos em até 15 dias corridos.", os tipos "Acesso aos meus dados", "Correção de dados", "Exclusão de dados" e "Outro pedido", "Descreva o pedido" com a ajuda "Não inclua frase secreta, chave privada nem senha." e "Enviar pedido".

A. "Seus dados" segue a prancheta: Carteira, "Termos aceitos" com a versão e a data do aceite e o botão de hoje que mostra o texto aceito, e os links; logo abaixo, no mesmo cartão, "Situação dos termos" de hoje. Provedor e fim da sessão ficam no fim da lista. Na seção dos pedidos, os rótulos e os tipos passam aos da prancheta, e a abertura com o prazo de 15 dias e a ajuda sobre a frase secreta ficam. Os elementos a mais entram como desvio novo nº 28 (Recomendada: a pessoa continua vendo o que aceitou, quando a sessão termina, o prazo de resposta e o aviso de não mandar segredo, e nenhum caso é apagado)
B. Seguir a prancheta à risca: provedor, sessão, o texto aceito, a abertura com o prazo e a ajuda saem da conta
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-14)

## Q11. [Convite] Os textos dos termos e do aviso de risco continuam por extenso no convite? (fica com o fundador: texto legal)

A prancheta `WebConvite` mostra, no estado com código, links para Termos de uso e Política de privacidade com a versão de cada um, uma frase de abertura nova ("Convite válido até …. Leia os documentos e conecte a sua carteira para criar a conta."), "Conectar Phantom" e "Nunca pedimos sua frase secreta nem sua chave privada." no fim. Hoje o convite mostra por extenso o texto dos termos (`invite-terms`) e o do aviso de risco (`invite-risk`), as duas caixas (desvio nº 13), "Conectar carteira" ou "Conectar <carteira>" e a frase da frase secreta logo abaixo do h1. No estado sem código, a prancheta traz "O beta é só por convite. Cole o código que você recebeu." no lugar da ajuda de hoje.

A. O texto dos termos e o do aviso de risco continuam por extenso, abaixo dos dois links da prancheta, porque as caixas pedem "Li e aceito os termos de uso" e "Li e entendi o aviso de risco" sobre o que a pessoa leu na tela; os links levam às páginas públicas e mostram a versão do convite (a da política só quando a API a traz). As frases novas da prancheta entram no catálogo, sem mudar o sentido de nenhum texto legal, e a frase da frase secreta vai para o fim. O texto por extenso fica como desvio novo nº 29 (Recomendada: o aceite continua sobre o texto mostrado)
B. Seguir a prancheta: só os links com a versão, sem o texto por extenso na tela
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-14)

## Q12. [Novo aceite] Os textos da tela mudam para os da prancheta? (fica com o fundador: texto legal)

A prancheta `WebNovoAceite` tem a abertura "Os documentos mudaram. Leia o resumo da versão vigente e aceite para continuar usando o app.", os links "Ler os termos de uso completos" e "Ler a política de privacidade completa" e não tem a nota "Enquanto você não aceita, seus bots PAPER ativos continuam rodando, mas as outras telas ficam bloqueadas." nem a linha "Versão …" (lida pelo spec `reacceptance`). Hoje os links dizem "(abre em outra aba)". As caixas continuam as de hoje (desvio nº 14); os tópicos do resumo vêm da API e os da prancheta são exemplo.

A. A abertura passa ao texto da prancheta; os links passam ao texto da prancheta, com "(abre em outra aba)" só para leitores de tela, porque eles abrem outra aba; a nota dos bots PAPER e a linha "Versão …" ficam, como desvio novo nº 30 (Recomendada: a pessoa continua sabendo o que acontece com os bots enquanto não aceita e qual versão aceita)
B. Seguir a prancheta à risca: a nota dos bots e a linha da versão saem
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-14)

## Q13. [Convite] Os rótulos "/convite" e "/convite/K7Q2-M9XA" da prancheta aparecem na tela?

A prancheta `WebConvite` mostra os dois estados lado a lado, cada um com um rótulo do endereço acima do título.

A. Não: são anotações da prancheta para dizer qual estado é qual, como os marcadores entre colchetes (FR1.2), e não entram como texto real (Recomendada: o endereço já está na barra do navegador, e o texto não diz nada à pessoa)
B. Mostrar o endereço acima do título
X. Other (please specify)

[Answer]: A

## Q14. [Termos e privacidade] Como o índice "Nesta página" fica ao lado do texto?

A prancheta `WebTermos` põe o índice "Nesta página" numa coluna à esquerda e o documento à direita. Hoje o índice fica dentro do `article`, numa coluna à direita a partir de 1280 px, com o botão "Mostrar o índice" abaixo de 768 px; no HTML ele vem depois do h1, da versão e do resumo.

A. A partir de 1280 px, o índice vai para a coluna da esquerda pela grade, sem mudar a ordem do HTML (o h1 continua sendo o primeiro conteúdo do `main`, e a ordem de leitura não muda), com "Nesta página" visível e o `nav` com o mesmo nome; entre 768 px e 1280 px ele fica acima das seções, como hoje; abaixo de 768 px o botão de hoje continua (estado que o canvas não desenha, AC1.6.3). O texto legal e as partes de hoje (aviso do PAPER, retenção, encarregado, pedidos, histórico de versões) não mudam (Recomendada: segue a prancheta em 1280 px sem mexer na ordem de leitura nem no texto)
B. Mover o `nav` para antes do h1 no HTML
X. Other (please specify)

[Answer]: A

## Q15. [Estados sem prancheta] Os textos "Voltar para Meus bots" e "Ver meus bots" mudam com o título novo "Bots PAPER"?

Esses links aparecem no "não encontrado" do detalhe do bot, um estado que o canvas não desenha; o `zz-bot-deletion` lê "Ver meus bots".

A. Ficam como hoje: pela AC1.6.3, estado que o canvas não desenha mantém os textos de hoje (Recomendada: segue a regra comum e não muda o spec)
B. Passar a "Voltar para Bots PAPER" e "Ver Bots PAPER"
X. Other (please specify)

[Answer]: A

## Q16. [Detalhe do bot] O que mostra a linha "Descoberta automática · ciclo a cada 5 min" da prancheta?

A prancheta mostra, abaixo do estado, o tipo de seleção e o intervalo do ciclo. O tipo está no bot lido (`tokenSelection`), e o ciclo é fixo em 5 minutos no servidor.

A. A linha mostra o rótulo do tipo de seleção do bot ("Descoberta automática", "Escolher tokens" ou "Meus filtros") e "ciclo a cada 5 min", os dois do catálogo; num rascunho que ainda não gravou a seleção, só o tipo (Recomendada: os dois dados são reais e fixos, sem leitura nova)
B. Mostrar só o tipo de seleção
X. Other (please specify)

[Answer]: A

## Q17. [P&L] De onde vem o cartão "Ordens PAPER" da tela de P&L? (fica com o fundador: P&L; aberta depois da Q8)

A Q8 (A) pôs no bloco PAPER os quatro cartões da prancheta, mas a premissa estava incompleta: conferido no código, nenhuma leitura da tela de P&L traz o número de ordens PAPER do período. O bloco por modo (`PaperModeBlock`) traz realizado, não realizado, taxas, total e as linhas por bot, sem contagem de ordens; o relatório por token (`PnlReport`) também não; e o ledger (`GET /api/v1/ledger`) não aceita período. Só a lista de ordens de um bot (`GET /api/v1/bots/{botId}/trades`) traz um `total`, sem período. No detalhe do bot o cartão "Ordens PAPER" usa esse `total` e não depende desta pergunta.

A. O quarto cartão do bloco PAPER mostra "Taxas" do período, que o bloco já traz (US$), no lugar de "Ordens PAPER", como desvio novo nº 31 (Recomendada: nenhuma leitura nem cálculo novo, e o cartão completa a conta Realizado + Não realizado − Taxas = Total)
B. O cartão "Ordens PAPER" soma o `total` da lista de ordens de cada bot PAPER (uma leitura a mais por bot e sem filtro de período, então ele não segue o período escolhido)
C. Acrescentar ao `PaperModeBlock` um campo opcional com o número de ordens do período (mudança no servidor e no cálculo do P&L)
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-14)

## Q18. [Detalhe do bot REAL] O cartão "Posições abertas" do bot REAL fica? (revisão 1, R-02; fica com o fundador: REAL)

Conferido no código: no bot REAL, `BotDetail.fetchBot` zera as posições ("The REAL bot has no simulated positions"), e o bloco por bot REAL não traz contagem de posições. O cartão não tem fonte sem uma leitura nova do REAL, que a BR3.2 proíbe, e com o código de hoje mostraria 0.

A. O cartão sai: o detalhe do bot REAL mostra só o cartão "P&L" em SOL, e a diferença entra na lista fechada como desvio novo nº 32 (Recomendada: nenhuma leitura nova do REAL e nenhum zero inventado)
B. O cartão fica com "desconhecido" fixo
C. Uma leitura nova das posições REAL do bot
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-14)

## Q19. [Publicação] O campo `selectionKind` aciona o portão de carga da publicação? (revisão 1, R-03)

O `team.md` (Deployment, "Fidelidade ao canvas e publicação") diz que só a busca de token aciona o portão do `load-test`, porque o resto do intent é visual. A Q5 acrescenta um campo ao `BotSummary`, devolvido pela lista, pelos comandos e pelo canal ao vivo, inclusive de bots REAL.

A. Não aciona: o campo é aditivo e calculado do bot que a leitura já carrega (`TokenSelection.kind`), sem consulta, junção ou leitura nova e sem mudar o caminho do REAL; o custo é copiar um enum por item. A justificativa fica registrada no desenho (BR1.9), e o portão da busca continua valendo para a publicação (Recomendada)
B. Aciona: a publicação pede também um run do cenário `real`
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-14)

## Q20. [P&L] A linha de taxas do bloco REAL fica? (revisão 1, R-07)

Hoje o bloco REAL mostra as taxas, e o total REAL é o realizado bruto menos as taxas. A prancheta `WebPnl` não tem bloco REAL.

A. A linha de taxas do bloco REAL fica, no lugar de hoje, para o total fechar com os cartões; a diferença entra na lista fechada como desvio novo nº 33 (Recomendada: a conta do REAL continua legível)
B. A linha sai
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-14)
