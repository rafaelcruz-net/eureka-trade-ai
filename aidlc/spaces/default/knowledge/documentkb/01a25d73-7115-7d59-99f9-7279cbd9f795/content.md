# Reestilização v2 — decisões do canvas

Fonte: o canvas "Reestilização MemeTrade" (Claude Design, privado do fundador): https://claude.ai/artifact/DVzCAtDTW1cVKD7zoa5iph. Este documento registra no repositório o que o canvas decidiu, para os estágios do AI-DLC lerem sem acesso ao canvas. Os fontes do canvas (as 41 pranchetas `.dc.html` e o `canvas.json`) estão copiados em `docs/design/reestilizacao-v2/canvas/`. Data: 2026-12-09.

Inspiração: Coinbase (superfícies claras, espaço, cartões arredondados, botões em pílula). A inspiração guia o estilo; marca, cores e telas da Coinbase não são copiadas.

## Princípios

- **Tema claro em todo o site**, com **tema escuro opcional** por um botão "Tema escuro" no topo de cada tela. As duas paletas têm os mesmos papéis de cor, então cada tela troca de tema sem mudar de layout.
- **Mesmo framework de hoje:** Tailwind CSS v4 e shadcn/ui (Radix). A mudança é de visual, não de biblioteca.
- **Nada muda além do visual:** textos, rotas, `data-testid`, papéis e estrutura que os specs leem continuam (team.md, "Troca de visual nos apps web: o que não muda"). Regras de negócio continuam: PAPER e REAL nunca somados, `unknown` nunca vira zero, aviso de fonte simulada, saque sempre disponível.

## Tipografia

| Uso | Fonte | Tamanhos e pesos |
|---|---|---|
| Textos | Plus Jakarta Sans (servida pelo app via `next/font`) | título 40/700; seção 24/700; subtítulo 17/600; texto 15/400 com altura de linha 1,5; apoio 13/400 |
| Números (preços, saldos, variações) | JetBrains Mono | 13 a 26 px; variação sempre com seta e sinal (▲ +, ▼ −) além da cor |

Plus Jakarta Sans troca a Inter de hoje (mais arredondada, "suave").

## Cores

### Tema claro (app do usuário)

| Papel | Hex |
|---|---|
| Fundo | `#F6F7F9` |
| Superfície | `#FFFFFF` |
| Linha | `#E6E8EE` (divisória interna `#EEF0F4`) |
| Texto | `#0B0D12` |
| Texto secundário | `#3D4350` |
| Apoio | `#5B6170` |
| Chip / campo neutro | `#F1F3F7` |
| Borda de botão e campo | `#D5D9E2` |
| Primária | `#3B5BFD` (texto sobre ela `#FFFFFF`) |
| Link | `#3047D9` |
| Alta | `#067A55` |
| Baixa / perigo | `#B42318` |
| Aviso (fundo, borda, texto) | `#FFF8E6`, `#F3DDA6`, `#5C4300` |

### Tema escuro

| Papel | Hex |
|---|---|
| Fundo | `#0A0B0D` |
| Superfície | `#141519` |
| Linha | `#26282E` (divisória `#1E2025`) |
| Texto | `#F2F3F5` |
| Texto secundário | `#C5C9D2` |
| Apoio | `#9399A5` |
| Chip / campo neutro | `#1E2025` |
| Borda de botão e campo | `#33363D` |
| Primária | `#6F86FF` (texto sobre ela `#0A0B0D`) |
| Link | `#A9B8FF` |
| Alta | `#3DD68C` |
| Baixa / perigo | `#FF7A6B` |
| Aviso (fundo, borda, texto) | `#2A2108`, `#4A3A10`, `#F5D27A` |

### Admin

Mesmas paletas, com a cor de marca **grafite** em vez do azul, para não confundir com o app: `#0B0D12` no tema claro (texto `#FFFFFF`) e `#F2F3F5` no escuro (texto `#0A0B0D`). Item ativo do menu em cinza (`#F1F3F7` / `#24262C`).

Todas as combinações precisam passar no `theme.test.ts` dos dois apps (texto 4,5:1; borda e anel 3:1) nos dois temas antes de entrar.

## Selos

Sem ícone dentro: o texto do selo diz o estado. Raio de 6 px, 12 px com peso 600, fundo suave e texto escuro da mesma cor. Cada cor tem um único sentido em todo o site. O estado de destaque de uma tela (por exemplo, o kill switch) usa o mesmo selo em 16 px com raio de 8 px.

| Variante | Claro (texto / fundo) | Escuro (texto / fundo) | Exemplos | Uso |
|---|---|---|---|---|
| Modo PAPER | `#1F33B0` / `#EEF1FF` | `#A9B8FF` / `#1B2240` | PAPER, MODO PAPER (simulado), US$ | só o modo simulado |
| Modo REAL | `#5B21B6` / `#F1EBFF` | `#C9B8FF` / `#2A2045` | REAL, SOL | só o dinheiro real; violeta para nunca parecer aviso |
| Sucesso | `#065F43` / `#E3F7EE` | `#86EFAC` / `#123323` | Ativo, Confirmada, Concluído | algo funcionando ou terminado |
| Atenção | `#5C4300` / `#FFF8E6` | `#F5D27A` / `#2A2108` | Pausado, Em conferência, Parcial | pede o olhar da pessoa, sem ser erro |
| Erro | `#8F1D12` / `#FDECEA` | `#FFB4A9` / `#3A1512` | Falhou, Vencido, Não atingida | algo deu errado ou passou do prazo |
| Neutro | `#3D4350` / `#F1F3F7` | `#C5C9D2` / `#1E2025` | Rascunho, Encerrado, desconhecido | estados sem urgência e dado ausente |

Hoje alguns selos levam símbolos no texto (◆ REAL, ⚠, ●, ✓). Tirar o símbolo só pode acontecer onde nenhum spec de ponta a ponta ou teste Jest lê esse texto; isso é conferido selo por selo.

## Componentes

- **Botões:** pílula (raio total), altura mínima 44 px; principal na cor primária, secundário com borda, discreto sem fundo, ação de dinheiro em vermelho.
- **Campos:** raio de 12 px, 44 px de altura, rótulo visível acima.
- **Cartões:** raio de 20 px, borda de 1 px, sem sombra (diálogos com sombra suave).
- **Grupo de períodos / abas:** trilho cinza com a opção ativa em superfície branca.
- **Menu lateral** (232 px) com ícone e texto; item ativo em azul claro (app) ou cinza (admin); o item da carteira do bot leva o selo REAL.
- **Topo:** título h1 da tela, selo do modo quando cabe, botão "Tema escuro", "Enviar feedback", carteira abreviada e "Sair".

## Telas desenhadas no canvas

- **App do usuário:** Entrar, Painel (claro e escuro), Scanner (claro e escuro), Bots PAPER, Novo bot, Bot, P&L PAPER, Conta, Convite, Novo aceite, Termos e privacidade, Carteira do bot (REAL), Ativação, Depósito e saque, Modo do REAL e Ordens REAL.
- **Admin:** Entrada do administrador, Estado do sistema, Convites, Feedback, Filtro padrão, Metas do beta, Kill switch, Pedidos LGPD, Registrar pedido, Pedido, e as telas do REAL com abas (Usuários, Detalhe do usuário, Tokens bloqueados, Kill switch REAL, Divergências, Restauração), Termos e privacidade.

Os dados das telas do canvas são de exemplo; onde não havia conteúdo real, o canvas usa marcadores entre colchetes.

## Decisões em aberto para o intent

1. **Tema escuro:** seguir a preferência do sistema ou o claro ser sempre o padrão; onde guardar a escolha. Recomendação: claro por padrão e a escolha salva no navegador.
2. **Script do tema sem piscar a tela:** precisa rodar antes da página aparecer e, sob a CSP estrita, levar o nonce da requisição. Recomendação: script próprio no app, sem o pacote `next-themes` (pacote novo de produção exige decisão do responsável; a CSP não é afrouxada).
3. **Textos dos selos com símbolo:** quais podem perder o símbolo sem mudar specs.
4. **Capturas:** rodar o `captures` nos dois temas.
