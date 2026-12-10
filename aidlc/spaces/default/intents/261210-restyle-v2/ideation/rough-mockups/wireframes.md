# Esboços — Reestilização v2

Base: `rough-mockups-questions.md` (Q1 a Q5), `ideation/intent-capture/intent-statement.md` (problema, público e limite do produto), `ideation/scope-definition/scope-document.md` e `intent-backlog.md`, e o canvas em `docs/design/reestilizacao-v2/canvas/` (as pranchetas citadas abaixo estão lá, com o nome do arquivo `.dc.html`).

O objetivo do intent é a confiança: um tema claro e suave, com cara de produto financeiro, para os convidados no `apps/web` e o fundador no `apps/admin` (`intent-statement.md`, Q1 e Q2). O limite do produto também vem de lá: as regras de negócio, as rotas, os textos e os `data-testid` que os specs leem não mudam, e as telas que o canvas não desenhou não ganham layout novo (`intent-statement.md`, Q8 e Q9).

O canvas é a fonte dos esboços (Q1): esta página só descreve as regiões e a hierarquia de cada tela e aponta para a prancheta. A hierarquia de hoje não muda: mesmo título h1, mesmas seções e mesma ordem que os specs leem (Q3).

## Moldura das telas com sessão (`apps/web`)

```
+--------------+--------------------------------------------------------------+
| MemeTrade    | h1 da tela  [selo do modo]   [Tema escuro] [Enviar feedback] |
|              |                              [Carteira A1b2…]  [Sair]        |
| Painel       +--------------------------------------------------------------+
| Scanner      | aviso da fonte simulada (quando houver)                      |
| Bots PAPER   |                                                              |
| P&L PAPER    | conteúdo da tela: cartões, tabelas e formulários             |
| Carteira do  | (fundo claro #F6F7F9, superfícies brancas, raio 20 px)       |
|  bot [REAL]  |                                                              |
| Conta        |                                                              |
+--------------+--------------------------------------------------------------+
  nav (232 px)   header + main
```

Em texto: menu lateral à esquerda (a partir de 1280 px; abaixo disso vira menu em painel), topo com o título h1, o selo do modo quando a tela tem um, o botão "Tema escuro", "Enviar feedback", a carteira abreviada e "Sair"; o conteúdo vem abaixo (Q2, Q4). Pranchetas: `WebNav.dc.html`, `WebTop.dc.html`.

No `apps/admin` a moldura é a mesma, com a marca grafite, o menu "Navegação da administração" e o topo `AdminTop.dc.html` com "Administrador" e "Sair"; as telas do REAL ganham as abas `AdminRealTabs.dc.html`.

### Celular (360 px): sem prancheta

Nenhuma das 41 pranchetas desenha a largura de 360 px: não há esboço do menu em painel nem do aviso de computador. Nessa largura não entra layout novo (C-14). O menu em painel e o aviso de hoje continuam com a mesma estrutura e só recebem o guia de estilo (`Estilo.dc.html`) nos dois temas. O aviso de hoje é o `DesktopOnlyNotice` do `apps/web`. Ele aparece abaixo de 1280 px, fora de `/termos` e `/privacidade`, e diz "Esta versão é feita para computador. Use uma janela com pelo menos 1280 pixels de largura." Ele vira um aviso de atenção do guia, sem mudar o texto nem o `data-testid`.

## Telas sem sessão

```
+---------------------------------------------------------------+
| [M] MemeTrade Analytics                         [Tema escuro] |
+---------------------------------------------------------------+
|                  cartão central (raio 24 px)                  |
|                  h1 · texto · aviso · botões                  |
+---------------------------------------------------------------+
```

Em texto: cabeçalho com a marca e o botão "Tema escuro" (Q2); cartão central com o h1, o texto e as ações.

## Telas do `apps/web`

A coluna **h1** traz o título de hoje, conferido no código; é o título que fica (Q3). Os selos "◇ SIMULADO" e "◆ REAL" ficam dentro do h1, como hoje. Quando o h1 do canvas é outro, a coluna **Canvas** mostra o texto do canvas, que não é adotado. A coluna **Cobertura** diz se a tela tem prancheta **própria**, **parcial** (outra prancheta serve de base) ou **nenhuma**. Uma tela parcial ou sem prancheta segue o guia de estilo (`Estilo.dc.html`), sem layout novo.

| Tela | Prancheta | Cobertura | h1 (de hoje, fica) | Canvas, quando diverge | Regiões (landmarks) | Entrada do teclado |
|---|---|---|---|---|---|---|
| W1 `/entrar` | `Entrar.dc.html` | própria | Entrar | — | header, main | link "Pular para o conteúdo" (já existe no código, não vem do canvas), depois "Conectar Phantom" |
| W2 `/` painel | `Main.dc.html`, `PainelEscuro.dc.html` | própria | Painel | — | nav, header, main | menu lateral, depois o topo |
| W3 `/scanner` | `Scanner.dc.html`, `ScannerEscuro.dc.html` | própria | Scanner | — | nav, header, main, form de filtros | primeiro campo dos filtros |
| W4 `/bots` | `WebBots.dc.html` | própria | Meus bots | Bots PAPER | nav, header, main, região da tabela | filtro de estado |
| W5 `/bots/new` | `WebBotNovo.dc.html` | própria | Novo bot | — | nav, header, main, form | primeira opção de seleção |
| W6 `/bots/new/[botId]` | `WebBotNovo.dc.html` (etapas) | parcial | Assistente do bot + selo do modo; o h1 não muda por etapa | — | nav, header, main, form | campo da etapa atual |
| W7 `/bots/[botId]` | `WebBot.dc.html` | própria | nome do bot + selo do modo | — | nav, header, main | ações do bot |
| W8 `/pnl` | `WebPnl.dc.html` | própria | Resultado | P&L PAPER | nav, header, main, regiões das tabelas | grupo de períodos |
| W9 `/conta` | `WebConta.dc.html` | própria | Conta | — | nav, header, main | primeiro campo do pedido |
| W10 `/convite` | `WebConvite.dc.html` | própria | Entrar com convite | — | header, main | campo do código, depois "Conectar Phantom" |
| W11 `/convite/[codigo]` | `WebConvite.dc.html` | parcial (mesma tela, com o código) | Entrar com convite | — | header, main | "Conectar Phantom" |
| W12 `/novo-aceite` | `WebNovoAceite.dc.html` | própria | Novo aceite dos termos | — | header, main, form | primeira caixa de aceite |
| W13 `/termos` | `WebTermos.dc.html` | própria | Termos de uso | — | header, nav "Nesta página", main, footer | índice da página |
| W14 `/privacidade` | `WebTermos.dc.html` | parcial (mesmo leiaute) | Política de privacidade | — | header, nav "Nesta página", main, footer | índice da página |
| W15 `/real` | `WebReal.dc.html` | própria | Carteira do bot · Visão geral + selo REAL | — | nav, header, main | "Depósito e saque" |
| W16 `/real/ativacao` | `WebRealAtivacao.dc.html` | própria | Carteira do bot + selo REAL; o h1 não muda por passo | — | nav, header, main | ação do passo atual |
| W17 `/real/carteira` | — | nenhuma: a rota só redireciona para `/real` | (o de W15) | — | — | — |
| W18 `/real/deposito-saque` | `WebRealSaque.dc.html` | própria | Depósito e saque + selo REAL | — | nav, header, main | "Copiar", depois o valor do saque |
| W19 `/real/modo` | `WebRealModo.dc.html` | própria | Como o bot opera com dinheiro real? + selo REAL | — | nav, header, main, form, dialog | primeira opção de modo |
| W20 `/real/ordens` | `WebRealOrdens.dc.html` | própria | Ordens REAL + selo REAL | — | nav, header, main, tablist | primeira aba |

## Telas do `apps/admin`

O `apps/admin` não tem rota `/entrar`. A entrada aparece no lugar de qualquer tela protegida quando não há sessão (`AdminShell`). O h1 dela é "Entrada do administrador" e o visual vem de `AdminEntrar.dc.html`.

| Tela | Prancheta | Cobertura | h1 (de hoje, fica) | Canvas, quando diverge | Regiões | Entrada do teclado |
|---|---|---|---|---|---|---|
| Entrada (sem sessão, em qualquer tela protegida) | `AdminEntrar.dc.html` | própria | Entrada do administrador | — | header, main | "Conectar Phantom" |
| Acesso restrito (403, em qualquer tela protegida) | — | nenhuma | Acesso restrito | — | header, main | — |
| A1 `/` | `AdminEstado.dc.html` | própria | Estado do sistema | — | nav, header, main | "Atualizar" |
| A2 `/convites` | `AdminConvites.dc.html` | própria | Convites | — | nav, header, main, dialog | "+ Emitir convite" |
| A3 `/feedback` | `AdminFeedback.dc.html` | própria | Feedback dos convidados | — | nav, header, main | "Carregar mais" |
| A4 `/filtro-padrao` | `AdminFiltro.dc.html` | própria | Filtro padrão da descoberta automática | — | nav, header, main, form | primeiro campo |
| A5 `/metas` | `AdminMetas.dc.html` | própria | Metas do beta | — | nav, header, main | região da tabela |
| A6 `/kill-switch` | `AdminKillSwitch.dc.html` | própria | Kill switch | — | nav, header, main, dialog | "Acionar kill switch" |
| A7 `/pedidos` | `AdminPedidos.dc.html` | própria | Pedidos de titular (LGPD) | — | nav, header, main | filtro de situação |
| A8 `/pedidos/novo` | `AdminPedidoNovo.dc.html` | própria | Registrar pedido recebido por e-mail | — | nav, header, main, form | tipo de pedido |
| A9 `/pedidos/[id]` | `AdminPedido.dc.html` | própria | Pedido de {tipo} (Acesso, Correção, Exclusão, Outro) | — | nav, header, main, dialog | "Voltar para os pedidos" |
| A10 `/real` | `AdminRealUsuarios.dc.html` | própria | REAL · Usuários + selo REAL | — | nav, header, main, abas | primeira aba |
| A11 `/real/usuarios/[id]` | `AdminRealUsuario.dc.html` | própria | REAL · Detalhe do usuário + selo REAL | — | nav, header, main | ações |
| A12 `/real/divergencias` | `AdminRealDivergencias.dc.html` | própria | REAL · Divergências + selo REAL | — | nav, header, main | região da tabela |
| A13 `/real/kill-switch` | `AdminRealKillSwitch.dc.html` | própria | Kill switch REAL + selo REAL | — | nav, header, main | "Ligar kill switch REAL" |
| A14 `/real/restauracao` | `AdminRealRestauracao.dc.html` | própria | REAL · Restauração + selo REAL | — | nav, header, main | "Confirmar restauração" |
| A15 `/real/tokens` | `AdminRealTokens.dc.html` | própria | REAL · Tokens bloqueados + selo REAL | — | nav, header, main, dialog | "+ Bloquear token" |
| A16 `/termos` | `AdminTermos.dc.html` | própria | Termos de uso | — | header, main | aba do documento |
| A17 `/privacidade` | `AdminTermos.dc.html` | parcial (mesmo leiaute) | Política de privacidade | — | header, main | aba do documento |

A16 e A17 são públicas e não usam a moldura com menu; por isso as regiões não têm `nav`.

## Estados sem esboço

As pranchetas mostram o estado com dados, e o canvas não desenha os demais. Os estados abaixo são visíveis e distintos (`team.md`). Eles mantêm a estrutura, os textos e os `data-testid` de hoje e recebem o guia de estilo (`Estilo.dc.html`) nos dois temas, sem layout novo:

- **carregando:** por exemplo, o status "Carregando…" do admin;
- **vazio:** listas e tabelas sem linhas;
- **erro:** a falha de carga, inclusive o h1 "Não foi possível carregar o documento" de `/termos` e `/privacidade`;
- **não encontrado:** inclusive o h1 "Versão não encontrada" e o bot ou o pedido inexistente;
- **`unknown`:** o dado de mercado ausente, com o selo Neutro "desconhecido" do guia;
- **acesso restrito:** o 403 do admin.

Os selos desses estados usam as seis variantes do guia nos dois temas, sem ícone (escopo, C-13).

## Acessibilidade em todas as telas (Q5)

Nos dois temas: teclado em toda ação, foco visível, rótulos visíveis, contraste de 4,5:1 no texto e 3:1 em bordas e anéis, cor sempre com texto (selos sem ícone dizem o estado por escrito). O botão "Tema escuro" tem nome acessível e `aria-pressed`. O link "Pular para o conteúdo" já existe nos dois apps e continua igual, só com o visual novo.

## Tamanhos (Q4)

Computador a partir de 1280 px, com o menu lateral; celular em 360 px, com o menu em painel e o aviso de "feita para computador" (sem prancheta; ver "Celular (360 px): sem prancheta"). Nenhuma tela rola para o lado, nos dois temas; tabelas largas rolam dentro da própria região.

## Decisões do canvas já resolvidas

O documento do canvas (`aidlc/spaces/default/knowledge/documents/reestilizacao-v2-canvas.md`) listava quatro decisões em aberto. O escopo já resolveu todas:

1. **Tema escuro:** o claro é o padrão e a escolha fica guardada no navegador (`scope-document.md`, Q2; C-10).
2. **Script do tema:** é um script próprio, com o nonce da requisição e sem `next-themes` (`scope-document.md`, Q2; C-03, C-05).
3. **Selos com símbolo:** são seis variantes sem ícone. Os glifos "◆" e "◇" que ficam no h1 continuam `aria-hidden`, e nenhum texto que os specs leem muda (`scope-document.md`, Q1 e Q2; C-07, C-13).
4. **Capturas:** rodam nos dois temas e nos três navegadores (`scope-document.md`, Q2; C-18; `intent-statement.md`).

## Assumptions & Open Questions

None.
