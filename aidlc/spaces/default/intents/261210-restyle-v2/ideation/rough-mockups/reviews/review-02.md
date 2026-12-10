## Review

**Verdict:** READY
**Reviewer:** aidlc-product-lead-agent
**Date:** 2026-12-10T10:48:05Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261210-restyle-v2/ideation/rough-mockups/wireframes.md > Tamanhos (Q4) e Moldura das telas com sessão | O texto promete o celular em 360 px (menu em painel e aviso de "feita para computador"), mas nenhuma prancheta do canvas é citada para essa largura. Nenhum dos 41 arquivos cobre o menu em painel nem o aviso; só 3 arquivos mencionam 360 ou mobile (AdminKillSwitch, Main, WebConvite). O desenvolvedor não tem esboço do menu em painel nem do aviso, nos dois temas. | Citar a prancheta que mostra o menu em painel e o aviso em 360 px. Se não existir, registrar a lacuna e dizer que a construção segue o guia de estilo (`Estilo.dc.html`) sem layout novo. | Resolved (reviewer) |
| R-02 | Major | aidlc/spaces/default/intents/261210-restyle-v2/ideation/rough-mockups/wireframes.md > tabelas de telas (coluna h1) e nota final "onde o h1 de hoje for outro, vale o de hoje" | A tabela diz que os h1 são "os do canvas", mas deixa a escolha entre canvas e código para depois. Os specs leem o h1 (Q3). Exemplos que podem divergir: W15 "Carteira do bot · Visão geral", W20 "Ordens REAL", A9 "Pedido de …", A8 "Registrar pedido recebido por e-mail". Sem a lista de divergências, quem implementa não sabe qual título usar. | Conferir cada h1 da tabela contra o código atual e marcar na tabela os que divergem, indicando o valor vigente. Ou trocar a coluna pelo h1 de hoje. | Resolved (reviewer) |
| R-03 | Minor | aidlc/spaces/default/intents/261210-restyle-v2/ideation/rough-mockups/wireframes.md > Telas do `apps/web` (W6, W16, W17, W13/W14, W10/W11) e scope-document.md > "telas fora do canvas" | O escopo prevê telas fora do canvas, tratadas pelo guia de estilo. Os esboços atribuem uma prancheta a todas as telas e não dizem qual não tem desenho próprio. W6 `/bots/new/[botId]` aponta para `WebBotNovo.dc.html` "(etapas)", e W16/W17 dividem `WebRealAtivacao.dc.html`. Também faltam telas e estados que os esboços não citam, como erro, 404 e carregando. Não dá para saber o que vem do canvas e o que precisa de decisão. | Marcar na tabela cada tela sem prancheta própria ou só parcialmente coberta, com a fonte do visual (guia de estilo). Listar as telas e estados que não têm esboço. | Resolved (reviewer) |
| R-04 | Minor | aidlc/spaces/default/intents/261210-restyle-v2/ideation/rough-mockups/wireframes.md > seções de regiões e Acessibilidade | Os esboços descrevem só o estado com dados. Vazio, erro, `unknown` e carregando são estados visíveis distintos pelo `team.md`. Nenhum é apontado, e a variante escura dos selos e desses estados também não. O texto "A hierarquia de hoje não muda" cobre o layout, não esses estados. | Acrescentar uma linha dizendo que os estados vazio, erro, `unknown` e carregando seguem o guia de estilo nos dois temas, e citar a prancheta do guia. Ou declarar o ponto como fora dos esboços. | Resolved (reviewer) |
| R-05 | Minor | aidlc/spaces/default/intents/261210-restyle-v2/ideation/rough-mockups/wireframes.md > W1 (Entrada do teclado) e ## Assumptions & Open Questions | W1 cita o link "Pular para o conteúdo" como primeira entrada do teclado, mas `Entrar.dc.html` não contém esse texto. É comportamento atual, não desenho do canvas, e isso não está dito. A seção final diz `None.`, mas o documento do canvas lista quatro decisões em aberto: o padrão claro, o script do tema, os selos com símbolo e as capturas. Todas são tratadas em outras etapas, sem referência aqui. | Dizer que o link de pulo é herdado do código atual e não do canvas. Citar, nesta seção ou no texto, que as decisões em aberto do canvas já estão resolvidas no escopo (Q1 a Q4 do scope-definition). | Resolved (reviewer) |
| R-06 | Minor | aidlc/spaces/default/intents/261210-restyle-v2/ideation/rough-mockups/wireframes.md > Telas do `apps/web` e Telas do `apps/admin` (coluna h1) | Conferi por amostragem os h1 de Meus bots e Resultado no código. Os demais ficam sem prova de conferência na própria página; a construção pode confiar em algum h1 que divergiu. | Na construção, rodar uma conferência única de todos os h1 da tabela contra os specs antes de adotar o visual. Isso não bloqueia a aprovação. | New |

> R-01 Reviewer note: A seção "Celular (360 px): sem prancheta" registra que nenhuma das 41 pranchetas desenha 360 px, diz que a construção segue o guia de estilo (`Estilo.dc.html`) sem layout novo e descreve o `DesktopOnlyNotice` atual. A seção "Tamanhos" aponta para ela.

> R-02 Reviewer note: A coluna h1 agora traz o título de hoje e a coluna "Canvas, quando diverge" marca as divergências (W4 "Meus bots" contra "Bots PAPER"; W8 "Resultado" contra "P&L PAPER"). Conferi `mode-messages.ts` de bots (`Meus bots`) e de P&L (`Resultado`) no código, e os dois batem.

> R-03 Reviewer note: A coluna "Cobertura" marca própria, parcial ou nenhuma (W6, W11, W14, W17, A17 e o 403 do admin). A seção "Estados sem esboço" lista carregando, vazio, erro, não encontrado, `unknown` e acesso restrito. Todas as pranchetas citadas existem na pasta do canvas.

> R-04 Reviewer note: "Estados sem esboço" diz que esses estados seguem o guia de estilo nos dois temas e que os selos usam as seis variantes.

> R-05 Reviewer note: O link "Pular para o conteúdo" está marcado como herdado do código. A seção "Decisões do canvas já resolvidas" cita as quatro decisões em aberto e onde o escopo as resolveu. O `intent-statement.md` agora é citado.

### Summary

Os dois Major e os três Minor anteriores foram resolvidos: o 360 px está declarado como lacuna do canvas com a regra de construção, e os h1 foram conferidos contra o código com as divergências marcadas. As pranchetas citadas existem e a cobertura e os estados sem esboço estão explícitos, então a engenharia pode começar sem voltar com perguntas. Fica só uma sugestão menor, de conferir todos os h1 na construção.
