# Mapa de telas: pranchetas do canvas e rotas do app

Entradas: `ideation/intent-capture/intent-statement.md`, `ideation/scope-definition/scope-document.md` e `ideation/scope-definition/intent-backlog.md`, mais as respostas de `rough-mockups-questions.md`. As pranchetas do canvas são os esboços (Q1): este mapa não desenha nada novo; registra, por tela, a rota, a prancheta e a estrutura que o app tem de seguir. Pranchetas em `docs/design/reestilizacao-v2/canvas/`, desenhadas a 1440 px.

## Valores comuns do canvas

| Grupo | Valor na prancheta |
|---|---|
| Fontes | Plus Jakarta Sans 400, 500, 600 e 700 nos textos; JetBrains Mono 400 e 500 nos números, carteiras e códigos (no app, arquivos WOFF2 locais, nunca Google Fonts; C-07) |
| Escala | h1 do topo 24/700 −0,02em; h2 de cartão 17/700; texto 15/400 com altura 1,5; apoio 13/400; rótulo de campo 13/600; cabeçalho de tabela 12/600 em maiúsculas com 0,04em (o scanner sem maiúsculas) |
| Raios | Cartão 20 px; cartão de entrada e convite 24 px; campo e item do menu 12 px; caixas internas e avisos 14 px; opções em cartão 16 px; selo 6 px; botões, etapas e segmentados 999 px |
| Sombras | Só o cartão da entrada (0 12px 32px a 6%) e os diálogos (0 24px 48px a 14%); os demais cartões têm só borda de 1 px |
| Espaçamento | Conteúdo com 28 px 32 px 48 px e largura máxima de 1180 px (880 px nos formulários, 960 px na conta); cartão com 24 px (28 px nos formulários); grade de cartões com 20 px |
| Botões | Sempre pílula. Principal: cor de destaque, peso 700; secundário: borda de 1 px, peso 600; discreto: transparente. Altura 44 px (40 px no topo e nas ações de linha; 48 a 52 px nos botões grandes). Link com aparência de botão nunca é sublinhado |
| Link de texto | Cor própria de link (#3047D9 no claro, #A9B8FF no escuro), sublinhado, mais escuro no hover |
| Campo | 44 px de altura, raio 12, borda de 1 px, 15 px; o rótulo fica acima, com 6 px |
| Selo | 12/600, raio 6, 2 px 8 px; seis variantes (PAPER, REAL, sucesso, atenção, erro e neutro) |
| Paletas | Os mesmos papéis de cor no claro e no escuro; no canvas o escuro é um objeto de tema; no app ficam em `theme.css`, no bloco do escuro |

## Moldura (B1)

| Prancheta | Estrutura | Acessibilidade |
|---|---|---|
| WebNav | Coluna de 232 px: logo "M" 32 px e "MemeTrade" 16/700; itens Painel, Scanner, Bots PAPER, P&L PAPER, Carteira do bot (com selo REAL à direita) e Conta, cada um com ícone de 20 px, 44 px de altura e raio 12; ativo com fundo próprio e peso 600; sem sublinhado | `nav` com nome acessível; item ativo com `aria-current` |
| WebTop | 73 px: à esquerda h1 24/700 e o selo do modo; à direita, pílulas de 40 px (Tema escuro com ícone, Enviar feedback com borda, a carteira em fonte mono num chip que não é botão, Sair transparente) | `header`; o h1 da tela fica aqui |

## Telas

| Prancheta | Rota | Parte | Estrutura | Acessibilidade |
|---|---|---|---|---|
| Entrar (W01) | `/entrar` | B1 | Duas colunas: à esquerda o painel de apresentação (logo, "MemeTrade Analytics", Tema escuro, frase 44/700, texto e duas pílulas de borda); à direita o cartão de 420 px, raio 24, sombra, com h1 "Entrar" 28/700, aviso com ícone, botão "Conectar Phantom" de 52 px em largura total e a linha dos links de termos e privacidade | h1 "Entrar"; `main`; foco inicial no botão de conectar |
| Estilo | — | B1 | Guia de estilo: tipografia, cores dos dois temas e componentes; não é rota, é a referência dos valores comuns acima | — |
| Main e PainelEscuro (W02) | `/` | B2 | Topo com h1 "Painel" e os selos dos modos; aviso de fonte simulada; dois cartões de saldo ("Simulado · PAPER" e "Real · carteira do bot", valor 40/700, P&L do período, rodapé); cartão "P&L PAPER" com 1D/7D/30D e o gráfico; cartão "Do scanner" com lista; cartão "Seus bots" com o botão "Novo bot" e a tabela Nome, Modo, Estado, P&L, Última ordem | h1 "Painel"; h2 por cartão; o aviso é `role=status` |
| Scanner e ScannerEscuro (W03) | `/scanner` | B2 | Topo com h1 "Scanner" e a hora; aviso das fontes; cartão de filtros (Buscar token, Liquidez mínima, Ordenar por, Aplicar); cartão "Tokens" com a tabela de 7 colunas (Token com avatar, Preço, 24h, Tendência, Volume 24h, Liquidez, Cobertura) e a nota sobre "desconhecido"; ao lado, o cartão de detalhe com preço, gráfico, 5m/1h/4h/1D, quatro caixas e o botão "Criar bot PAPER com este token" | h1 "Scanner"; tabela com `columnheader`; a tabela larga rola na própria região em 360 px |
| WebBots (W04) | `/bots` | B3 | h1 "Bots PAPER"; filtro de estado, contagem e o botão "Criar bot"; cartão com a tabela Nome, Estado, Seleção, P&L, Ações (botão de borda "Abrir" ou "Retomar") | h1; tabela; filtro com rótulo visível |
| WebBotNovo (W05) | `/bots/new` e `/bots/new/[botId]` | B3 | h1 "Novo bot"; etapas em pílulas numeradas (Estratégia, Seleção de tokens, Saldo virtual, Limites, Revisão); cartão-formulário com o grupo "Como o bot escolhe os tokens" em opções de cartão, o nome do bot e os botões "Voltar" e "Criar rascunho" | h1; `fieldset` com `legend`; etapa atual com `aria-current` |
| WebBot (W07) | `/bots/[botId]` | B3 | h1 com o nome do bot; cartão de estado com selo, a linha do ciclo e os botões Pausar, Encerrar e Excluir; quatro números (Saldo virtual, P&L, Posições abertas, Ordens PAPER); "Filtros em uso" ao lado de "Tokens do último ciclo" com tabela | h1; h2 por cartão |
| WebPnl (W08) | `/pnl` | B3 | h1 "P&L PAPER"; segmentado de período e a caixa "Comparar com o período anterior"; quatro números; cartão "P&L por bot" com tabela; cartão "Ledger e conciliação" com o selo "Conciliado" e a lista | h1; segmentado com estado marcado |
| WebConta (W09) | `/conta` | B3 | h1 "Conta"; cartão "Seus dados" com três caixas e os links de termos; cartão "Pedidos sobre os seus dados (LGPD)" com tipo, texto, botão e a lista de pedidos | h1; rótulos visíveis |
| WebConvite (W10 e W11) | `/convite` e `/convite/[codigo]` | B3 | Sem menu; cabeçalho simples; cartão "Entrar com convite" (código em mono, Continuar) e cartão "Você foi convidado" (links dos termos, aceite, Conectar Phantom) | h1 por rota |
| WebNovoAceite (W12) | `/novo-aceite` | B3 | Cabeçalho simples; coluna de 720 px; h1 "Novo aceite dos termos"; dois resumos com links; cartão com as duas caixas e "Aceitar e continuar" | h1; caixas com rótulo |
| WebTermos (W13 e W14) | `/termos` e `/privacidade` | B3 | Cabeçalho com Tema escuro e o botão "Entrar"; índice "Nesta página" à esquerda; artigo com h1 36/700, versão, seções em caixas; rodapé com os links | h1; `nav` do índice; `footer` |
| WebReal (W15) | `/real` (e `/real/carteira`, que redireciona) | B4 | h1 "Carteira do bot · Visão geral" e selo REAL; cartão de saldo 44/700 com os botões "Depósito e saque" e "Ordens" e quatro caixas; cartões "Modo" e "Teto de operação"; cartão "P&L REAL (com taxas)" | h1; h2 por cartão |
| WebRealAtivacao (W16 e W17) | `/real/ativacao` | B4 | h1 "Carteira do bot"; etapas em pílulas; cartão "Consentimento" com aviso, teto inicial e os botões; cartão tracejado "Pronto" com o endereço e o botão para depósito | h1; etapa atual com `aria-current` |
| WebRealSaque (W18) | `/real/deposito-saque` | B4 | h1 "Depósito e saque"; cartão "Depositar" com endereço e Copiar; cartão "Sacar" com destino, saldos, valor e os botões Sacar, Sacar tudo e Vender tudo e sacar | h1; rótulos visíveis |
| WebRealModo (W19) | `/real/modo` | B4 | h1 "Modo do REAL"; formulário com as três opções em cartão e "Salvar modo"; diálogo de confirmação com sombra | h1; `fieldset` com `legend`; diálogo com nome acessível |
| WebRealOrdens (W20) | `/real/ordens` | B4 | h1 "Ordens"; abas "Ordens" e "Condicionais"; cartão com a tabela Data e hora, Lado, Token, Valor, Estado (selos) | h1; `tablist`; tabela |

## Telas e estados sem prancheta própria (Q2)

| Tela ou estado | Segue |
|---|---|
| Carregando, vazio e erro de qualquer tela | Os cartões, os avisos e os selos da prancheta da própria tela |
| Página não encontrada | O cabeçalho simples e o cartão da prancheta WebConvite |
| Aba "Condicionais" de `/real/ordens` | A tabela e o cartão de WebRealOrdens |
| `/privacidade` | WebTermos (a prancheta mostra só os termos) |

## Larguras (Q3)

A partir de 1280 px, cada tela segue a sua prancheta. Abaixo disso, o menu vira painel lateral e as colunas e cartões empilham, com os mesmos cartões, tipografia e cores. Em 360 px a página nunca rola para o lado; tabela larga rola na própria região.

## Acessibilidade (Q4)

Navegação por teclado, foco visível, rótulos visíveis, contraste de texto de 4,5:1 e de borda de campo e anel de foco de 3:1 nos dois temas, um h1 por tela e cor nunca como único sinal.

## Assumptions & Open Questions

- A prancheta Entrar mostra a frase "Ao entrar, você aceita os Termos de uso e a Política de privacidade"; o intent anterior tirou essa frase da entrada e manteve o aceite explícito. Decidir nos requisitos se a frase volta [assumption].
- A prancheta do scanner mostra no topo só "Tema escuro" e a carteira, sem "Enviar feedback" e "Sair", ao contrário do WebTop; decidir nos requisitos se o topo muda por tela [assumption].
- O painel mostra os selos "PAPER" e "REAL" no topo, e o WebTop mostra "MODO PAPER (simulado)"; decidir nos requisitos qual texto vale em cada tela [assumption].
