# Especificação funcional — U3 `u3-resto-paper`

Histórias desta Unit (`inception/user-stories/stories.md`): US3.1, US3.2 e US3.3, e a US1.6, compartilhada com as outras Units (a U3 aplica a régua que a U1 criou) [desc].

Base: `functional-design-questions.md` (Q1 a Q3 e Q13 a Q16 com a recomendada; Q4 a Q12 e Q17 a Q20 com a opção A, decisão do fundador em 2026-12-14) [Q1] [Q2] [Q3], `rules.md` desta pasta, `inception/requirements-analysis/requirements.md` (FR1, FR2, FR12 a FR18; NFR1, NFR2, NFR9 a NFR15), `inception/units-generation/unit-of-work.md` (U3), `inception/domain-design/components.md` (`WebPaperScreens`), `inception/contract-design/contract-summary.md` (C3 a C6), `ideation/rough-mockups/wireframes.md` e `user-flow.md` (W4 a W14) e `inception/refined-mockups/interaction-spec.md` [scope].

Unit `ui`, sem entidade nova: esta especificação é a fonte dos fluxos de tela e das transições de estado. Não há diagrama de entidades, porque a Unit não cria nem muda entidade; a única mudança no servidor, a da Q5 (A), é o campo opcional `selectionKind` no `BotSummary`, calculado na leitura (BR1.8), e ela troca a restrição "No servidor, só a busca do FR7" por decisão do fundador. O resumo das regras no fim é derivado de `rules.md`, que é a fonte.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q3]: as perguntas de `functional-design-questions.md`, nesta pasta.

## Fluxos

### F1 — Lista de bots (`/bots`, W4) (US3.1; BR1.1 a BR1.8)

1. A pessoa abre `/bots`; a moldura desenha o h1 "Bots PAPER" (`bots-title`), sem selo.
2. A tela lê a página de bots (agora com `selectionKind` em cada item) e o P&L por modo, como hoje; enquanto carrega, o status "Carregando os bots…".
3. Com bots: a linha de controles mostra o filtro por modo (Todos, Simulado, Real), "Filtrar por estado", a contagem "N de M bots ativos" e "Criar bot". Acima da tabela, o aviso do simulado e o aviso da quantidade própria do REAL, com as condições de hoje; o texto de abertura de hoje não aparece (desvio nº 24).
4. A tabela "Tabela de bots" mostra Nome, Modo, Estado (selo e motivo), Seleção (rótulo do tipo, ou "desconhecido" sem `selectionKind`), P&L (na unidade do modo, "—" no rascunho, "desconhecido" com motivo quando falta preço) e Ações ("Abrir" ou "Retomar", mais os botões rápidos e "Excluir o bot" de hoje, desvio nº 24).
5. Trocar o modo ou o estado lê a lista de novo com o filtro, como hoje; sem resultado, o vazio de hoje com "Ver todos os bots".
6. "Criar bot" leva a `/bots/new` (F2). "Retomar" leva o rascunho ao assistente (F3). "Abrir" leva ao detalhe (F4). Um botão rápido segue o fluxo de hoje (comando, ou o diálogo de exclusão com "Desfazer").
7. Em 360 px, os controles quebram em linhas e a tabela rola dentro da região, sem rolagem lateral da página.

### F2 — Etapa 1 "Estratégia" (`/bots/new`, W5) (US3.1, US2.2 pela C6; BR2.1 a BR2.6, BR2.12, BR2.13)

1. A pessoa abre `/bots/new`, com ou sem `?chain=&mint=`. Sem sessão, a origem guardada é a de `botCreateOrigin` e ela volta aqui depois de entrar (C6).
2. A tela mostra o h1 "Novo bot", a lista "Etapas" com o item 1 atual e o h2 "Etapa 1 de 5: Estratégia" só para leitores de tela; o foco vai ao rádio "Simulado".
3. A pessoa escolhe o Modo (Real indisponível com o REAL desligado, com o aviso de hoje), a Estratégia modelo, "Como o bot escolhe os tokens" (padrão "Escolher tokens" com `mint`, "Descoberta automática" sem) e o "Nome do bot".
4. "Voltar" leva a `/bots` sem criar nada. Recarregar a página volta tudo ao padrão; nada fica guardado no navegador.
5. "Criar rascunho" (Simulado): confere o nome (1 a 60 caracteres), cria o bot com estratégia, nome e modo e abre `/bots/new/<id>?kind=<tipo>`, com `chain` e `mint` quando vieram. Em erro, a mensagem de hoje ao lado do botão; nada muda.
6. Real: o botão diz "Continuar para a confirmação" e abre o diálogo de hoje; a recusa volta ao Simulado com o motivo, como hoje; a confirmação abre o assistente com `kind`, como no PAPER, e o caminho segue o F3b.

### F3 — Assistente PAPER (`/bots/new/<id>`, W6) (US3.1; BR2.1 a BR2.3, BR2.6 a BR2.11)

1. O assistente lê o bot e a estratégia. Com a seleção gravada vazia (sem tokens e sem regras, o estado do rascunho novo) e `kind` válido no endereço, a seleção começa nesse tipo; com `kind` igual a `TOKENS` e `mint`, o token entra uma vez só, com o aviso "Token vindo do scanner adicionado à seleção.". Esses três valores são lidos uma só vez, na primeira carga; a leitura do rascunho não depende mais do endereço. Quando o `wizard-next-1` grava, o assistente tira `kind`, `chain` e `mint` do endereço com `router.replace`, sem ler o rascunho de novo e sem sair da Etapa 3; recarregar depois disso abre o tipo gravado (BR2.6; o `draftStep` não serve de critério, porque o rascunho novo já nasce com 1).
2. A etapa aberta segue o servidor (BR2.11): `draftStep` 1 → Etapa 2; 2 → Etapa 3; 3 → Etapa 4; `VALIDATED` → Etapa 5.
3. Etapa 2 "Seleção de tokens": o grupo do tipo (já marcado), o conteúdo do tipo e os parâmetros da estratégia; `wizard-next-1` grava o passo 1 e abre a Etapa 3. Sem seleção pronta, o botão fica desabilitado com o motivo de hoje.
4. Etapa 3 "Saldo virtual": o campo do saldo; `wizard-next-2` confere o valor e abre a Etapa 4, sem gravar.
5. Etapa 4 "Limites": os limites com os padrões do saldo; `wizard-next-3` grava o passo 2 e, em seguida, o passo 3; o bot fica `VALIDATED` e a Etapa 5 abre. Se o passo 3 falhar, a Etapa 4 fica com a mensagem de erro de hoje e o mesmo botão tenta os dois passos de novo.
6. Etapa 5 "Revisão": o resumo e as hipóteses; `wizard-start` "Iniciar bot PAPER" inicia o bot e leva ao detalhe (F4); a recusa mostra a frase de hoje.
7. "Voltar" nas Etapas 3, 4 e 5 abre a anterior com os dados da tela, sem gravar. A Etapa 2 não tem "Voltar", como hoje a primeira página do assistente: voltar à etapa 1 criaria outro rascunho. A cada troca, o foco vai ao primeiro campo da etapa nova (na Revisão, ao h3 "Revisão").
8. Consequências conhecidas do remapeamento da Q1 (revisão 1, R-06): (b) o bot fica `VALIDATED` ao sair da Etapa 4, antes de a pessoa ver a Revisão; "Voltar" da Revisão abre a Etapa 4 com o bot ainda `VALIDATED`, e gravar o passo 2 de novo o devolve a `DRAFT` e cria outra versão de limites, como hoje ao voltar de "Início"; quem abandona na Revisão vê "Abrir" na lista e "Retomar" no detalhe; (c) o saldo digitado na Etapa 3 só é gravado pelo `wizard-next-3`, então recarregar nas Etapas 3 ou 4 antes disso reabre pelo `draftStep` gravado, com o saldo gravado ou o padrão.

### F3b — Assistente REAL (`/bots/new/<id>`, bot REAL) (US3.1; BR3.1, BR3.2)

1. A lista "Etapas" mostra 1 Estratégia, 2 Seleção de tokens, 3 Limites REAL da conta, 4 Revisão e 5 Início.
2. Etapa 2 "Seleção de tokens": a mesma do PAPER; `wizard-next-1` grava o passo 1.
3. Etapa 3 "Limites REAL da conta": o `RealBotLimitsStep` de hoje, que lê os limites da conta e grava o passo 2.
4. Etapa 4 "Revisão": o resumo de hoje e, com o tipo `DISCOVERY`, o aceite "Entendo que o bot escolhe sozinho os tokens que compra com o meu SOL"; `wizard-next-3` fica desabilitado até o aceite e grava o passo 3 com `realDiscoveryAccepted`.
5. Etapa 5 "Início": `wizard-start` "Iniciar bot real", como hoje. Nenhuma regra do REAL muda; os valores do REAL vêm só de `money.ts`.

### F4 — Detalhe do bot (`/bots/<id>`, W7) (US3.1; BR4.1 a BR4.8)

1. A moldura mostra "Bots PAPER" enquanto carrega; com o bot, o nome e o selo do modo dentro do h1.
2. A seção "Estado do bot" mostra o selo do estado, os motivos, a volta, a linha "<tipo> · ciclo a cada 5 min", a linha do modo de hoje (`bot-mode-line`, "Modo: … · não pode ser trocado", texto sem mudança), os comandos de hoje (Pausar ou Retomar, Encerrar, Excluir, "Editar limites" e "Editar seleção" quando valem), o aviso de comando (`bot-notice`) e o aviso de pausa com posições (`bot-paused-positions`). Os cartões de parte summary e filters de hoje saem, e o conteúdo deles vai para esta seção e para as duas seções da prancheta.
3. Os cartões de resumo: no PAPER, "Saldo virtual" (o definido no assistente), "P&L" (desde o início, US$), "Posições abertas" (as linhas abertas da leitura `getPnl` do bot, com carregando e erro próprios; falha nunca vira 0) e "Ordens PAPER" (o `total` da leitura `listBotTrades` com `limit` 1, que sobe do `TradesPanel` para o detalhe); no REAL, só "P&L" (SOL, por `money.ts`), sem "Posições abertas" (desvio nº 32). Cada cartão mostra o carregando ou o erro da leitura de onde vem o dado, com "Tentar de novo" (desvio nº 25).
4. "Filtros em uso" (a versão do filtro padrão e as regras) ao lado de "Tokens do último ciclo" (sem "Decisão", com os seis cabeçalhos de hoje; a frase do limite de 10 e do `unknown` só num bot de descoberta automática).
5. Abaixo, as partes result, limits e activity de hoje, com os h2 `bot-part-*` de hoje: o P&L do bot com o aviso do simulado e as linhas do REAL, "Limites em uso" com o uso do dia, as ordens, as recusas e as decisões; o nav de atalhos não existe mais (desvio nº 25).
6. Um comando segue o fluxo de hoje (pausar, retomar, o diálogo de encerrar, o de excluir com "Desfazer" na lista, o de vender e encerrar do REAL).
7. Bot inexistente ou de outra conta: "Bot não encontrado." com "Ver meus bots", como hoje.

### F5 — P&L (`/pnl`, W8) (US3.2; BR5.1 a BR5.8)

1. A pessoa abre `/pnl`; o h1 "P&L PAPER" recebe `tabIndex=-1`, como hoje.
2. O grupo "Período", em cima, com Hoje, 7 dias, 30 dias, Tudo e Intervalo (rádios nativos no visual do segmento); o período começa no do endereço (ou Tudo) e lê os dois blocos de novo, como hoje.
3. O bloco PAPER: h2 "Simulado, em dólares" com o selo PAPER; os cartões Realizado, Não realizado, "Total do período" e "Taxas" do período (desvio nº 31, no lugar de "Ordens PAPER"); "P&L por bot" com "Simulado: não é dinheiro real." e a tabela Bot, Realizado, Não realizado, Total; "Ver por token"; "Ledger e conciliação" com o estado da reconciliação e a lista do ledger; o aviso do simulado (desvio nº 26).
4. O bloco REAL: h2 "Real, em SOL" com o selo REAL; os cartões Realizado, Não realizado e "Total do período"; a linha de taxas de hoje, no lugar de hoje, para o total fechar (desvio nº 33); a tabela por bot em SOL com "Sem bot" e as rateadas (desvio nº 26).
5. No fim, a comparação entre um bot PAPER e um bot REAL, como hoje; "Comparar com o período anterior" não existe (desvio nº 27).
6. Nenhum total soma os blocos. Valor sem preço: "desconhecido" com o motivo, nunca zero; um bloco com erro mostra o erro e "Tentar de novo" só nele.

### F6 — Conta (`/conta`, W9) (US3.3; BR6.1 a BR6.5)

1. A pessoa abre `/conta`; o foco vai ao h1 "Conta" (`focusTitleKey`, como hoje).
2. "Seus dados": Carteira; "Termos aceitos" com a versão, a data e o botão que mostra o texto aceito; os links Termos de uso e Política de privacidade; "Situação dos termos"; provedor e fim da sessão no fim (desvio nº 28). Não mostra "Conta criada em" nem "Modo REAL: indisponível no beta".
3. "Pedidos sobre os seus dados (LGPD)": a abertura com o prazo de 15 dias, "Tipo de pedido" (Acesso, Correção, Exclusão, Outro), "Texto do pedido" com a ajuda sobre a frase secreta e "Fazer um pedido"; enviar segue o fluxo de hoje ("Pedido registrado…").

### F7 — Convite (`/convite`, `/convite/<código>`, W10 e W11) (US3.3; BR7.1 a BR7.3)

1. Sem código: cabeçalho com "MemeTrade" e "Tema escuro", h1 "Entrar com convite", "O beta é só por convite. Cole o código que você recebeu.", "Código do convite" e "Continuar".
2. Com código válido: o h2 "Você foi convidado"; "Convite válido até <data>. Leia os documentos e conecte a sua carteira para criar a conta."; os links Termos de uso e Política de privacidade com a versão; o texto dos termos e o do aviso de risco por extenso (desvio nº 29); as duas caixas de hoje; "Conectar <carteira>" desabilitado até as duas marcas, com "Marque os dois aceites…"; no fim, "Nunca pedimos sua frase secreta nem sua chave privada.".
3. Os estados de hoje (código inexistente, usado, expirado, limite de tentativas, documentos que não carregam, carteira ausente, assinatura recusada, carteira já ligada) ficam com os textos de hoje.

### F8 — Novo aceite (`/novo-aceite`, W12) (US3.3; BR7.2, BR7.4, BR7.5)

1. Com termos vencidos, a pessoa é levada a `/novo-aceite`; cabeçalho com "MemeTrade Analytics" e "Tema escuro", h1 "Novo aceite dos termos".
2. A abertura da prancheta; a nota dos bots PAPER e a linha "Versão …" de hoje (desvio nº 30).
3. A região "Resumo da versão vigente" mostra os dois resumos da API em artigos, cada um com o link "Ler os termos de uso completos" ou "Ler a política de privacidade completa" ("(abre em outra aba)" no nome acessível).
4. As duas caixas de hoje e "Aceitar e continuar", desabilitado com "Marque as duas caixas para continuar."; aceitar volta à tela de origem, como hoje.

### F9 — Termos de uso e Política de privacidade (`/termos`, `/privacidade`, W13 e W14) (US3.3; BR8.1, BR8.2)

1. Página pública, sem sessão: cabeçalho com "MemeTrade Analytics", "Tema escuro" e "Entrar".
2. A partir de 1280 px, o índice "Nesta página" na coluna da esquerda e o documento na da direita; o h1, a linha "Versão N · vigente desde …" e as seções vêm da API, como texto.
3. Cada link do índice leva o foco ao h2 da seção. Abaixo de 768 px, o índice fica atrás de "Mostrar o índice".
4. Versão antiga, versão não publicada, versão não encontrada e erro: os textos de hoje.

## Transições de estado

### Assistente do bot PAPER (BR2.5 a BR2.11)

```mermaid
stateDiagram-v2
    [*] --> Etapa1
    Etapa1 --> [*] : Voltar ou sair (nenhum bot)
    Etapa1 --> Etapa2 : Criar rascunho (bot DRAFT, draftStep 1)
    Etapa2 --> Etapa3 : wizard-next-1 grava o passo 1
    Etapa3 --> Etapa2 : Voltar
    Etapa3 --> Etapa4 : wizard-next-2 (sem gravar)
    Etapa4 --> Etapa3 : Voltar
    Etapa4 --> Etapa4 : passo 3 falhou
    Etapa4 --> Etapa5 : wizard-next-3 grava os passos 2 e 3 (bot VALIDATED)
    Etapa5 --> Etapa4 : Voltar
    Etapa5 --> Detalhe : wizard-start (bot ACTIVE)
    Etapa5 --> Etapa5 : início recusado
    Detalhe --> [*]
```

Em texto: a etapa 1 não cria nada até "Criar rascunho". A etapa 2 grava o passo 1; a 3 não grava; a 4 grava os passos 2 e 3 e deixa o bot `VALIDATED`; a 5 inicia o bot. "Voltar" nunca grava. Ao reabrir, a etapa vem de `draftStep` e do estado (BR2.11).

### Assistente do bot REAL (BR3.1)

```mermaid
stateDiagram-v2
    [*] --> Etapa1R
    Etapa1R --> Etapa2R : confirmação do diálogo (bot DRAFT)
    Etapa2R --> Etapa3R : wizard-next-1 grava o passo 1
    Etapa3R --> Etapa2R : Voltar
    Etapa3R --> Etapa4R : Continuar grava o passo 2
    Etapa4R --> Etapa3R : Voltar
    Etapa4R --> Etapa5R : aceite (com DISCOVERY) e wizard-next-3 grava o passo 3 (bot VALIDATED)
    Etapa5R --> Etapa4R : Voltar
    Etapa5R --> Detalhe : wizard-start Iniciar bot real
    Detalhe --> [*]
```

Em texto: o REAL mantém as páginas de hoje (Seleção de tokens, Limites REAL da conta, Revisão com o aceite, Início); só os nomes da lista "Etapas" e do h2 mudam.

### Tipo de seleção entre a etapa 1 e a etapa 2 (BR2.5, BR2.6)

| Entrada | Etapa 1 começa em | Etapa 2 começa em |
|---|---|---|
| `/bots/new` | Descoberta automática | o tipo escolhido na etapa 1 (`kind`) |
| `/bots/new?chain=&mint=` | Escolher tokens | o tipo escolhido; com `TOKENS`, o token já na seleção, uma vez só |
| recarga antes do `wizard-next-1` (seleção gravada vazia, `kind` ainda no endereço) | — | o `kind` do endereço |
| depois do `wizard-next-1` (`kind`, `chain` e `mint` tirados do endereço por `router.replace`) | — | o tipo gravado no servidor |
| seleção gravada com tokens ou regras, com qualquer `kind` | — | o tipo gravado (o `kind` do endereço é ignorado) |
| `kind` fora da lista | — | a regra de hoje: `TOKENS` com `mint`, senão o tipo gravado |

### Estados das telas (BR9.5)

Cada tela tem os estados de hoje: carregando (status em texto, com o esqueleto decorativo), erro (aviso com "Tentar de novo" e, onde existe, o código para o suporte), vazio e não encontrado. O canvas não desenha esses estados, e eles mantêm os textos e os `data-testid` de hoje no visual de `Estilo`.

## Documentos compartilhados que a Q5 e a Q19 contrariam

A Q5 (A) leva a U3 ao servidor com o campo opcional `selectionKind` no `BotSummary` (BR1.8), e a Q19 (A) diz que esse campo não aciona o portão de carga da publicação (BR1.9). Os documentos abaixo, herdados das etapas anteriores, ainda dizem o contrário. Esta Unit não os edita: a decisão do fundador de 2026-12-14 (Q5 e Q19 deste desenho) prevalece sobre eles, e quem ler os dois lados segue este desenho.

| Documento | O que diz hoje | O que vale para a U3 |
|---|---|---|
| `inception/units-generation/unit-of-work.md`, U3, "Fronteira" | "só o `apps/web`, sem rota nova" | `apps/web` e o `BotSummaryView` do módulo `bots` na API, sem rota nova, com o campo opcional e os testes de contrato da BR1.8 |
| `inception/domain-design/components.md` (introdução e `WebPaperScreens`, "API guest (rotas de hoje) … sem rota nem contrato novo") | no servidor, mudam só os módulos `scanner` e `marketdata` | o módulo `bots` também muda, só no `BotSummaryView` (campo calculado na leitura) |
| `inception/requirements-analysis/requirements.md`, "Restrições" (C-09, C-10) | "No servidor, só a busca do FR7" | a busca do FR7 e o `selectionKind` da Q5 |
| `aidlc/spaces/default/memory/team.md`, Deployment, "Fidelidade ao canvas e publicação" | só a busca de token aciona o portão; "o resto do intent é só visual" | o `selectionKind` não é só visual, mas não aciona o portão (Q19, BR1.9); o portão da busca continua |

## Resumo das regras (derivado de `rules.md`)

| Grupo | Regras | Do que trata |
|---|---|---|
| BR1 | BR1.1 a BR1.9 | lista de bots no layout de `WebBots`, com a coluna Seleção pelo `selectionKind`, o desvio nº 24 e o portão de carga que o campo não aciona (Q19) |
| BR2 | BR2.1 a BR2.13 | assistente PAPER nas cinco etapas de `WebBotNovo`, sem mudar o servidor, e a entrada C6 |
| BR3 | BR3.1 a BR3.2 | assistente REAL com as páginas e o aceite de hoje e o REAL só por `money.ts` |
| BR4 | BR4.1 a BR4.8 | detalhe do bot no layout de `WebBot`, com os cartões (o REAL só com P&L, desvio nº 32) e as partes de hoje (desvio nº 25) |
| BR5 | BR5.1 a BR5.8 | P&L com "P&L PAPER", os dois blocos sem soma (desvio nº 26), sem a comparação com o período anterior (desvio nº 27) o quarto cartão "Taxas" (desvio nº 31) e a linha de taxas do REAL (desvio nº 33) |
| BR6 | BR6.1 a BR6.5 | conta no layout de `WebConta` (desvio nº 28) |
| BR7 | BR7.1 a BR7.5 | convite (desvio nº 29) e novo aceite (desvio nº 30) com as caixas de hoje |
| BR8 | BR8.1 a BR8.2 | termos e privacidade com "Nesta página" |
| BR9 | BR9.1 a BR9.7 | régua comum, ajustes de teste e a lista de desvios |

## Assumptions & Open Questions

- As Q17 a Q20 foram respondidas pelo fundador com A em 2026-12-14: cartão "Taxas" no PAPER (desvio nº 31), sem "Posições abertas" no detalhe do bot REAL (desvio nº 32), `selectionKind` sem portão de carga (BR1.9) e a linha de taxas do REAL (desvio nº 33).
- O ciclo de 5 minutos é o `slot-cron` fixo do servidor (`0 1/5 * * * *`, "never read from the environment"); se um dia ele virar configurável, a linha do detalhe (BR4.3) volta a ser pergunta.
