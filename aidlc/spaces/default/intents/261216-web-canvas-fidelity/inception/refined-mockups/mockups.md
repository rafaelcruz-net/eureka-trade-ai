# Esboços refinados: telas, estados e desvios

Entradas: `ideation/rough-mockups/wireframes.md` e `user-flow.md` (estrutura de cada prancheta e fluxo), `inception/user-stories/stories.md` (US1.1 a US4.6), `inception/requirements-analysis/requirements.md` e `inception/practices-discovery/team-practices.md`. O visual final de cada tela é a sua prancheta do canvas; este arquivo acrescenta o que a prancheta não mostra: estados, selo do topo, testes que continuam e desvios.

## Por tela

| Tela (rota) | Prancheta | Selo do topo | Estados | O que continua para os testes |
|---|---|---|---|---|
| Entrada (`/entrar`) | Entrar | — | conectando, carteira ausente, erro de assinatura | papéis, h1 "Entrar", rótulos dos botões da carteira |
| Painel (`/`) | Main e PainelEscuro | PAPER e REAL lado a lado | carregando, vazio (sem bots, sem histórico), erro por cartão | `data-testid` `dashboard-*`, `pnl-modes`, um h1 |
| Scanner (`/scanner`) | Scanner e ScannerEscuro | nenhum | carregando, vazio, erro, busca sem resultado, "desconhecido" | `data-testid` do scanner, tabela com `tbody`, `tr`, `td`, `columnheader` |
| Bots (`/bots`) | WebBots | MODO PAPER (simulado) | carregando, vazio, erro | `data-testid`, `data-status`, `data-deleted` |
| Novo bot (`/bots/new`, `/bots/new/[botId]`) | WebBotNovo | MODO PAPER (simulado) | erro de validação, erro ao salvar | controles nativos dirigidos pelos testes |
| Bot (`/bots/[botId]`) | WebBot | MODO PAPER (simulado) | carregando, erro, bot não encontrado | `data-testid` do bot, diálogos com nome acessível |
| P&L (`/pnl`) | WebPnl | MODO PAPER (simulado) | carregando, vazio ("Ainda não há histórico"), erro, comparação desligada | `pnl-modes`, tabelas |
| Conta (`/conta`) | WebConta | nenhum | carregando, erro, pedido enviado | `account-details` |
| Convite (`/convite`, `/convite/[codigo]`) | WebConvite | nenhum | código inválido, expirado, erro | rótulos do aceite |
| Novo aceite (`/novo-aceite`) | WebNovoAceite | nenhum | carregando, erro | caixas de aceite |
| Termos e privacidade | WebTermos | nenhum | carregando, erro | h1, índice |
| Carteira do bot (`/real`) | WebReal | REAL | carregando, erro, REAL desligado | `data-testid` do REAL |
| Ativação (`/real/ativacao`) | WebRealAtivacao | REAL | assinando, erro | etapa atual com `aria-current` |
| Depósito e saque (`/real/deposito-saque`) | WebRealSaque | REAL | carregando, erro, saque recusado | rótulos e botões de saque |
| Modo (`/real/modo`) | WebRealModo | REAL | salvando, erro | `fieldset` com `legend` |
| Ordens (`/real/ordens`) | WebRealOrdens | REAL | carregando, vazio, erro | `tablist`, tabela |
| Página não encontrada | WebConvite (cabeçalho e cartão) | — | — | h1 |

Os estados seguem os cartões, os avisos e os selos da prancheta da própria tela (Q4).

## Comparação com o período anterior (P&L)

- A caixa "Comparar com o período anterior" fica ativa em Hoje e 7 dias. Em 30 dias e Tudo fica desligada e, abaixo dela, o texto de apoio diz "A comparação vale só para Hoje e 7 dias." (Q2).
- Com a caixa marcada, cada número mostra o valor do período anterior abaixo do atual, em texto de apoio e fonte mono; um valor anterior ausente aparece como "desconhecido", no selo neutro (Q1).
- "Hoje" compara com o mesmo trecho de ontem; "7 dias" com as 168 horas anteriores; os cortes usam o fuso do usuário (Q1).

## Última ordem (painel)

- A coluna "Última ordem" de "Seus bots" mostra data e hora no fuso do usuário, em texto de apoio, alinhada à direita, como na prancheta; sem ordem, mostra "desconhecido" (Q3).

## Desvios em relação às pranchetas

| ID | Tela | Desvio | Motivo | Aprovação |
|---|---|---|---|---|
| DV-01 | Scanner | O topo do scanner segue a prancheta e fica sem "Sair" e "Enviar feedback"; os dois continuam nas outras telas | Decisão do fundador (Q4 dos requisitos, Q6 desta etapa) | Fundador |
| DV-02 | Depósito e saque | "Sacar" na cor principal, diferente da cor de ação de dinheiro do guia Estilo | Segue a prancheta da tela (Q7 dos requisitos) | Fundador |
| DV-03 | Telas sem prancheta escura separada | O escuro é comparado com a prancheta aberta no modo escuro do canvas | Q5 das histórias | Fundador |
| DV-04 | Elementos sem dado na API | Só as duas leituras novas (última ordem e período anterior); outro elemento sem dado vira desvio listado na parte | Q3 das histórias | Fundador, por parte |

## Assumptions & Open Questions

None.
