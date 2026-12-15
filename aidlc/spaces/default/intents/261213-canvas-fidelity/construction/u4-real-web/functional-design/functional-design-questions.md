# Desenho funcional — U4 `u4-real-web` — Perguntas

Base: `inception/units-generation/unit-of-work.md` (U4) e `unit-of-work-story-map.md`, `inception/user-stories/stories.md` (US4.1 e a US1.6, compartilhada), `inception/requirements-analysis/requirements.md` (FR1, FR2, FR4.4, FR19; NFR1, NFR2, NFR9 a NFR15), `inception/domain-design/components.md` (`WebRealScreens`), `inception/contract-design/contract-summary.md` (C3 e C5: "U4: features/real/messages.ts (sem textos novos além dos do canvas)"), `inception/delivery-planning/bolt-plan.md` (B4), `ideation/rough-mockups/wireframes.md` (W15 a W20), `ideation/feasibility/investigation-notes.md` §2 e `raid-log.md` (A-03), a lista fechada de desvios (nº 1 a nº 21 da viabilidade, nº 22 e nº 23 da U2, nº 24 a nº 33 da U3), as pranchetas `WebReal`, `WebRealAtivacao`, `WebRealSaque`, `WebRealModo` e `WebRealOrdens`, a comparação de 2026-12-13 e o código de hoje no commit `9d501a0`: `RealArea.tsx`, `real-classes.ts`, `RealBadge.tsx`, `OrderStateBadge.tsx`, `RealPnlCard.tsx`, `MoneyConfirmDialog.tsx`, `ModeSelector.tsx`, `OverviewScreen.tsx`, `ActivationScreen.tsx`, `DepositWithdrawScreen.tsx`, `ModeScreen.tsx`, `OrdersScreen.tsx` e `messages.ts` de `features/real`, os specs `real-bot-wallet`, `real-swap`, `real-ops`, `real-ui`, `real-v1-exports`, `real-v2-exits`, `u3-real-csp` e `zz-real-*`, os testes Jest de `features/real` e a suíte `e2e-captures` [desc] [scope].

As respostas seguem a opção recomendada, por pedido do fundador ("Faça sempre todas as recomendadas") [desc]. As perguntas que tocam dinheiro, segurança, texto legal ou o comportamento e os textos do REAL sobre risco, saque, limites e custódia, ou que pedem um desvio novo da lista fechada (AC1.6.2, FR1.5), foram ao fundador: as Q5 a Q14, respondidas por ele com A em 2026-12-15, que também confirmou a Q1 (A). Os desvios aceitos levam os números nº 34 (Q5), nº 35 (Q6), nº 36 (Q8), nº 37 (Q10), nº 38 (Q12), nº 39 (Q13) e nº 40 (Q14); o próximo livre é o nº 41. As Q1 e Q7 substituem decisões do intent `261210-restyle-v2`. A confirmação do resumo está desligada neste intent.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As perguntas das etapas anteriores são citadas como "Qn dos esboços", "Qn da viabilidade" e "Qn da U3", todas respondidas.

## Assumptions & Open Questions

None.

## Já decidido

- Títulos (h1 pela moldura, com o `RealBadge` dentro, C3): W15 "Carteira do bot · Visão geral", W16 "Carteira do bot", W18 "Depósito e saque", os três iguais ao app; W19 "Modo do REAL" e W20 "Ordens", textos novos da prancheta (o contrato C5 aceita textos novos do canvas no `features/real/messages.ts`).
- A premissa A-03 da viabilidade ("as 24 frases conferidas das 5 telas já estão no catálogo; muda o layout, não o texto") está incompleta: o catálogo não tem "Modo do REAL", "Salvar modo", "Ordens" como título, "Tabela de ordens REAL", "Saldo" como nome da seção, os nomes do trilho "2 · Consentimento" e "3 · Pronto", a frase "Envie SOL da sua carteira principal para o endereço da carteira do bot:" nem a nota "O saque para a carteira principal fica disponível a qualquer momento, inclusive com o REAL pausado.". Os textos sem efeito sobre dinheiro entram pelas regras; os do depósito e do saque entraram pelas Q11 e Q12.
- A parte B4 não tem desvio na lista fechada (FR1.6, AC4.1.1). Os desvios que valem nessas telas vêm da moldura: nº 1 (o item "Carteira do bot" só com o REAL ligado) e nº 2 (o rodapé legal).
- Os valores do REAL continuam só por `features/real/money.ts`, com as 9 casas decimais de hoje; as 6 casas das pranchetas ("2,450000 SOL") são dado de exemplo (FR1.2).
- A prancheta `WebRealAtivacao` desenha o consentimento e, abaixo, o "Pronto" com a anotação "Etapa 3, depois da assinatura" e a borda tracejada; a prancheta `WebRealModo` desenha o diálogo ao lado do formulário com a anotação "Diálogo de confirmação". As anotações e as posições lado a lado são da prancheta, não da tela: o "Pronto" troca o consentimento depois da assinatura, com borda cheia, e o diálogo continua modal.
- Os rádios dos modos continuam nativos (`team.md`, "Controles que os testes dirigem"): o `real-ui` e o `real-v2-exits` os acham por `getByLabel`.
- Nada muda no servidor, no TxSigner, nas chamadas, nas chaves de idempotência, nas assinaturas, nos limites nem nas condições do saque; a mudança é só de visual e de texto, e não aciona o portão de carga (`team.md`, Testing Posture, "Desempenho").
- As capturas nos dois temas e a comparação lado a lado acontecem uma vez só, no fim do intent (`project.md`, 2026-12-14).

## Q1. [Marcas do REAL] O que fazer com as marcas visuais do REAL que as pranchetas não desenham?

Hoje o `RealBadge` mostra "◆ REAL" (o "◆" escondido do leitor de tela) no menu, no topo, na lista de bots, no assistente, no detalhe do bot, no P&L e nas telas do REAL; o `OrderStateBadge` põe um símbolo antes do estado (○ ◔ ◑ ◕ ✔ ✖ ⟳ ⊘); e os cartões do REAL têm a borda lateral violeta (`border-l-4 border-l-real`). As pranchetas (`WebNav`, `WebTop`, `WebBots`, `WebReal*`) e o `Estilo` desenham o selo só com "REAL", os estados só com o texto e os cartões sem borda lateral; o `team.md` já diz que "o selo não leva ícone: o texto diz o estado". As três marcas ficaram no intent `261210-restyle-v2` porque os testes liam os textos, e neste intent os testes mudam junto. O texto "REAL", o par violeta, a unidade SOL e o selo dentro do h1 continuam.

A. Tirar as três marcas, como nas pranchetas: o `RealBadge` mostra só "REAL" em todos os lugares onde aparece (o componente é desta Unit, e os testes da U1 e da U3 que leem "◆ REAL" mudam junto), o `OrderStateBadge` mostra só o texto do estado (o valor reservado da ordem em conferência continua), e os cartões do REAL perdem a borda lateral (Recomendada: segue as pranchetas e a regra do selo do `team.md`; o REAL continua dito por texto em cada tela)
B. Manter as três marcas, como desvio novo
C. Tirar o "◆" e os símbolos dos estados e manter a borda lateral, como desvio novo
X. Other (please specify)

[Answer]: A

Confirmada pelo fundador em 2026-12-15: o "◆", os símbolos dos estados das ordens e a borda violeta saem. A decisão nova substitui as do intent `261210-restyle-v2` que mantinham essas três marcas (lista do fundador da U3 daquele intent).

## Q2. [Ativação] Como o trilho "Etapas da ativação" mostra cada passo?

A prancheta troca o "Passo N de 3" de cada cartão por uma lista no alto: "Termos do REAL" (concluído, no par de sucesso), "2 · Consentimento" (atual, no par do REAL, `aria-current="step"`) e "3 · Pronto" (futuro, neutro). Ela só desenha o estado do passo 2, e o passo concluído aparece sem número. Nenhum spec lê "Passo N de 3"; o `ActivationScreen.test.tsx` lê.

A. O trilho fica no alto da tela em todos os passos, com os nomes do catálogo: o passo atual e os futuros com "N · nome" (no passo 1, "1 · Termos do REAL"), o concluído só com o nome, no par de sucesso, e com "concluído" só para leitores de tela, do catálogo; o atual leva `aria-current="step"`. O "Passo N de 3" de cada cartão sai, e o caso Jest passa a conferir o item atual do trilho (Recomendada: segue a prancheta e diz o passo concluído por texto, não só pela cor)
B. Manter o "Passo N de 3" em cada cartão, além do trilho, como desvio novo
X. Other (please specify)

[Answer]: A

## Q3. [Prova] Como a comparação do fim do intent fotografa a ativação (W16)?

A suíte `e2e-captures` entra na conta do smoke, que já tem a carteira do bot ativa (os specs `real-*` a deixam assim); por isso `/real/ativacao` redireciona para `/real`, e o consentimento e o "Pronto", que a prancheta desenha, nunca são fotografados. Sem a foto, a comparação lado a lado da W16 não fecha.

A. Na suíte `e2e-captures`, a captura da W16 responde por `page.route` as leituras da liberação (`ACTIVE`) e da carteira do bot (`404`), só nesse teste, e fotografa o passo do consentimento nos dois temas, em 1280 e 360 px; nada muda no app nem na conta do smoke, e a suíte continua fora do `verify.sh` (Recomendada: a foto mostra o estado que a prancheta desenha, sem criar conta nova nem tocar no servidor)
B. Semear só no perfil de teste uma segunda conta sem carteira do bot e com a liberação, e entrar com ela na suíte
C. Comparar a W16 sem captura, pela revisão do fundador no ambiente local
X. Other (please specify)

[Answer]: A

## Q4. [Modo] O diálogo de troca de modo mostra o rótulo "Efeito"?

Os diálogos de dinheiro (`MoneyConfirmDialog`) mostram pares rótulo e valor: "Valor", "Destino" e "Efeito". A prancheta `WebRealModo` desenha o diálogo "Voltar para Assinada" só com o h2, a frase "As ordens ainda não enviadas serão canceladas. A troca vale na hora.", "Cancelar" e "Confirmar". Os diálogos de troca de modo não têm valor nem destino; os de ativação, teto, saque e "Vender tudo e sacar" têm, e não têm prancheta.

A. Quando o diálogo não tem valor nem destino (as duas trocas de modo), a frase do efeito aparece como parágrafo, sem o rótulo "Efeito", com o mesmo `data-testid`; os diálogos com valor ou destino continuam com os três pares de hoje. A frase, o foco inicial em "Cancelar", o "Enviando…" e o erro com "Tentar de novo" não mudam (Recomendada: segue a prancheta onde ela desenha e não mexe nos diálogos de dinheiro)
B. Manter o rótulo "Efeito" em todos os diálogos, como desvio novo
X. Other (please specify)

[Answer]: A

## Q5. [Visão geral] A linha "Saldo conferido em …" fica no cartão do saldo? (para o fundador: saldo)

O app mostra, abaixo das quatro partes do saldo, "Saldo conferido em <hora>" (`real-overview-as-of`), a hora da última conferência do saldo com a rede. A prancheta `WebReal` não tem essa linha. O spec `real-ui` (caso 1) confere que ela aparece.

A. Manter a linha, abaixo das partes, no texto de 13 px da prancheta; é desvio novo, e o spec não muda (Recomendada: a pessoa vê de quando é o saldo do dinheiro real, como o `project.md` pede para o dado de mercado)
B. Tirar a linha, como na prancheta; o caso do `real-ui` passa a conferir a ausência dela
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-15). Desvio nº 34.

## Q6. [Visão geral] O cartão "Teto de operação" segue a prancheta? (para o fundador: limites)

A prancheta mostra o h2, um formulário em linha com "Novo teto em SOL" (o campo já preenchido com um valor) e "Salvar teto", e embaixo as duas frases fixas "Baixar o teto vale na hora, sem assinatura. Subir o teto pede uma assinatura de consentimento na sua carteira.". O app mostra o teto atual e o máximo ("Teto: 3,000000000 SOL (máximo 10,000000000 SOL)", `real-cap-current`, mais "· Ajustado pelo administrador" quando foi o administrador), o campo vazio, só a frase do caminho que o valor digitado vai seguir (baixar ou subir) e o botão abaixo do campo. O spec `real-ui` (caso 1) confere cada frase depois de digitar o valor; o `OverviewScreen.test.tsx` lê `real-cap-current`. Em nenhuma opção a regra muda: baixar continua direto, subir continua pedindo o consentimento.

A. Manter a linha do teto atual, com o aviso do administrador, e a frase do caminho conforme o valor digitado; o campo e "Salvar teto" ficam em linha, como na prancheta. É desvio novo, e os testes não mudam (Recomendada: a pessoa vê o teto que vale hoje e quem o ajustou, e a frase diz o caminho do valor que ela digitou)
B. Seguir a prancheta: o campo abre com o teto atual, as duas frases ficam fixas e a linha do teto atual sai (o máximo e o aviso do administrador deixam de aparecer); o `OverviewScreen.test.tsx` muda, e o `real-ui` continua passando
C. Manter a linha do teto atual com o aviso do administrador e usar as duas frases fixas da prancheta; é desvio novo
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-15). Desvio nº 35.

## Q7. [Visão geral] O cartão "P&L REAL (com taxas)" ganha as setas e perde o selo do título? (para o fundador: P&L REAL)

A prancheta mostra "▼ −0,031200 SOL" e "▲ +0,012400 SOL" (a seta antes do sinal, na cor do sinal), o h2 sem selo e a frase "Separado do PAPER; os valores nunca são somados." à direita do h2. O app escreve o sinal sem seta (decisão Q2 da U3 do intent `261210-restyle-v2`) e põe o `RealBadge` dentro do h2 (`real-pnl-badge`), a marca do cartão próprio do P&L REAL desde o intent `261113-trading-real-bot`. O h1 da tela já tem o selo REAL, e o h2 diz "P&L REAL". O valor continua vindo só do `money.ts`, e o P&L REAL nunca é somado ao PAPER.

A. Seguir a prancheta: a seta (▲ acima de zero, ▼ abaixo, nenhuma em zero ou sem preço) entra antes do valor, escondida do leitor de tela, porque o sinal escrito já diz a direção; o selo sai do h2; a frase fica à direita do h2 a partir de 1280 px. O `real-look.test.tsx` ("no arrow") e o caso do selo do `OverviewScreen.test.tsx` mudam junto (Recomendada: segue a prancheta; o cartão continua só do REAL, dito no h2 e no h1)
B. Manter como hoje, sem seta e com o selo no h2, como desvio novo
C. Pôr as setas e manter o selo no h2, como desvio novo
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-15). Segue a prancheta, sem desvio. Substitui a decisão "sem seta" (Q2 da U3 do intent `261210-restyle-v2`).

## Q8. [Visão geral] A lista de posições com "Definir stop e alvo" fica no cartão do P&L REAL? (para o fundador: comportamento do REAL)

Abaixo dos três valores, o app lista as posições REAL ("Posição <token>: quantidade · Custo de compra · Valor atual"), cada uma com "Definir stop e alvo", que abre o diálogo das saídas automáticas; sem posição, "Nenhuma posição REAL.". A prancheta mostra só os três valores. O spec `real-v2-exits` (caso 2) cria uma saída automática por esse botão em `/real`; ele é a única entrada das saídas automáticas no app.

A. Manter a lista e o botão abaixo dos três valores, no visual de `Estilo`; é desvio novo, e o spec não muda (Recomendada: sem ela a pessoa perde o custo e o valor de cada posição e a única entrada das saídas automáticas)
B. Tirar a lista da visão geral e levar as posições com o botão para outra tela sem prancheta; o `real-v2-exits` muda
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-15). Desvio nº 36.

## Q9. [Ativação] O passo do consentimento ganha o botão "Cancelar"? (para o fundador: fluxo do REAL)

A prancheta tem "Cancelar" ao lado de "Assinar na carteira". O app não tem: a pessoa sai pelo menu, e o diálogo de confirmação que "Assinar na carteira" abre já tem o próprio "Cancelar". Nada foi criado no servidor antes da assinatura.

A. Pôr "Cancelar" como link em pílula de contorno que leva ao painel (`/`), sem chamada ao servidor; o teto digitado se perde (Recomendada: segue a prancheta, e sair antes da assinatura não muda nada no REAL)
B. Não pôr o botão, como desvio novo
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-15). Segue a prancheta, sem desvio.

## Q10. [Ativação] O passo "Pronto" mantém o botão "Copiar" do endereço da carteira do bot? (para o fundador: custódia)

A prancheta mostra "Endereço da carteira do bot" e o endereço numa caixa, sem "Copiar". O app tem "Copiar" ao lado (`real-activation-copy`), e o spec `real-bot-wallet` confere que ele aparece. A tela "Depósito e saque" tem o mesmo endereço com "Copiar", nas duas versões.

A. Manter "Copiar" ao lado do endereço; é desvio novo, e o spec não muda (Recomendada: copiar evita erro ao digitar o endereço para onde vai o dinheiro real)
B. Tirar "Copiar", como na prancheta; o caso do `real-bot-wallet` passa a conferir a ausência e o "Ir para Depósito e saque"
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-15). Desvio nº 37.

## Q11. [Depósito] Qual frase abre o cartão "Depositar"? (para o fundador: depósito)

A prancheta diz "Envie SOL da sua carteira principal para o endereço da carteira do bot:", com o endereço logo abaixo. O app mostra "Envie SOL da sua carteira principal para" (a frase do catálogo com o endereço tirado) e o endereço abaixo.

A. Usar a frase da prancheta, como texto novo do catálogo; os testes leem o endereço pelo `data-testid` e não mudam (Recomendada: a frase de hoje fica cortada, e a da prancheta diz para onde vai o SOL)
B. Manter a frase de hoje, como desvio novo
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-15). Segue a prancheta, sem desvio.

## Q12. [Saque] Quais textos o cartão "Sacar" mostra? (para o fundador: saque)

Rótulo do valor livre: a prancheta diz sempre "Disponível para saque agora"; o app diz "Disponível para saque" e só passa a "Disponível para saque agora" quando o saque está limitado por uma divergência em conferência (o `DepositWithdrawScreen.test.tsx` confere essa troca). Nota: a prancheta termina o cartão com "O saque para a carteira principal fica disponível a qualquer momento, inclusive com o REAL pausado.", que o catálogo não tem. Em nenhuma opção a condição do saque muda: ele continua sempre à vista e habilitado, inclusive com o kill switch, com o REAL desligado e sem o novo aceite.

A. Manter os dois rótulos de hoje (a troca para "agora" continua dizendo a limitação) e pôr a nota da prancheta, como texto novo do catálogo; o rótulo é desvio novo (Recomendada: a nota afirma o que o `project.md` garante, e a troca do rótulo continua avisando a limitação)
B. Seguir a prancheta: sempre "Disponível para saque agora" e a nota; o caso Jest da divergência passa a conferir só o limite do servidor no erro
C. Manter os dois rótulos e não pôr a nota; os dois itens são desvio novo
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-15). Desvio nº 38.

## Q13. [Ordens] Quais colunas a tabela de ordens mostra? (para o fundador: dinheiro)

A prancheta tem cinco colunas: Data e hora, Lado, Token, Valor (o valor em SOL) e Estado. O app tem oito: "Data (seu fuso)", Token, Lado, Quantidade (o que entrou na ordem), Saída (o que saiu), Taxa, Estado e Transação (o link do explorador ou a assinatura abreviada). O selo "Em conferência" do app mostra também o valor reservado. O spec `real-ui` (caso 3) lê a assinatura abreviada na coluna Transação, e o `OrdersScreen.test.tsx` lê as quantidades, a taxa ("sem dado" quando falta) e o link. Uma coluna "Valor" única exigiria escolher, por lado, qual quantidade é em SOL, regra nova de apresentação do dinheiro.

A. Manter as oito colunas e os valores de hoje, no visual da prancheta (cabeçalhos em caixa alta de 12 px, valores na Mono à direita, selo do estado sem símbolo); só a coluna da data passa a "Data e hora (seu fuso)". É desvio novo; o `real-ui` não muda (Recomendada: nenhuma informação de dinheiro some e nenhuma regra nova de valor entra)
B. Seguir a prancheta, com as cinco colunas; "Valor" mostra a entrada numa compra e a saída numa venda; a taxa, a transação e a quantidade de token saem da tabela (ficam nos cartões abaixo de 768 px); o `real-ui` (caso 3) e o `OrdersScreen.test.tsx` mudam
C. As cinco colunas da prancheta, mais Taxa e Transação no fim; é desvio novo
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-15). Desvio nº 39.

## Q14. [Ordens] A exportação do histórico (CSV) fica na tela de ordens? (para o fundador: dado fiscal)

O app mostra, abaixo das abas, o painel "Exportar histórico (CSV)", com "De", "Até" e o botão. A prancheta `WebRealOrdens` não tem esse painel. O spec `real-v1-exports` (caso 3) baixa o arquivo nessa tela, e nenhuma outra tela do app oferece a exportação.

A. Manter o painel abaixo das abas, no visual dos cartões de `Estilo`; é desvio novo, e o spec não muda (Recomendada: é a única saída do histórico fiscal do REAL para a pessoa)
B. Tirar o painel desta tela e levá-lo para outra tela sem prancheta; o `real-v1-exports` muda
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-15). Desvio nº 40.
