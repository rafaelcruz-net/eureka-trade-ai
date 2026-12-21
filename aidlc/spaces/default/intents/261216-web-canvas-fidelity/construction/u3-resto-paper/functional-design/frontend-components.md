# Componentes do app na U3 (u3-resto-paper)

Valores das pranchetas WebBots, WebBotNovo, WebBot, WebPnl, WebConta, WebConvite, WebNovoAceite, WebTermos e do diálogo de WebRealModo. As regras de sempre continuam:
- cores, raios e sombras vêm do tema;
- nada usa `style`;
- todo texto vem do catálogo;
- os componentes do kit do canvas (`src/components/ui/canvas/`) são reaproveitados e ganham o que faltar, sempre só no app.

Os `data-testid`, os `id`, os papéis e a estrutura que os specs leem continuam (um h1 por tela, tabelas com `tbody`, `tr` e `td`, diálogos com nome acessível). Só mudam os textos e rótulos que a prancheta muda, e os testes mudam junto.

## Medidas comuns das telas logadas

- `main`: 28×32×48 px de respiro, `max-w-content` (1180 px), gap de 24 px.
- Cartão: fundo `surface`, borda 1 px `line`, raio 20, 24 px de respiro.
- h2 do cartão: 17/700.
- Cabeçalho de tabela: 12 px, maiúsculas, espaçamento 0,04em, cor `muted`, peso 600.
- Linhas da tabela: borda superior `line2`; células com 12 a 16 px de respiro.
- Números: JetBrains Mono 13 px, alinhados à direita.
- Números grandes: grade `auto-fit` de 220 px com 16 px de gap; cartão com raio 20 e 20 px de respiro; rótulo 13 px `muted`; valor 26/700 com espaçamento −0,02em e números tabulares; cor de ganho ou perda do tema, sempre com o sinal no texto.
- Botão de borda: 44 px de altura (40 px nas linhas de tabela), pílula, borda `btn-border`, 600.
- Botão principal: pílula, cor de destaque, 700.
- Link com aparência de botão: sem sublinhado (`buttonVariants`).

## Kit do canvas: o que entra

| Componente | Valores | Onde |
|---|---|---|
| `OptionCard` | cartão de rádio nativo: raio 16, borda 1 px `line`, 16 px de respiro; o escolhido com borda de 2 px na cor de destaque e fundo `paper-background`; título 15/700 e descrição 13 px `muted`; o `input` nativo continua focável e dirigível por `check()` | modo, estratégia e seleção no novo bot |
| `StepPills` | lista ordenada de pílulas numeradas (círculo de 24 px com o número, rótulo 13/600); a etapa atual com `aria-current="step"` e a cor de destaque; as feitas com a cor de sucesso | as cinco etapas do assistente |
| `SegmentedRadioGroup` | o visual do `SegmentedControl` da U2 (fundo `chip`, pílula, 4 px de respiro, botões de 36 px, 0 16 px, 14/600, o escolhido em `segment-active` com a sombra do tema) sobre rádios nativos escondidos à vista e focáveis, num `fieldset` com legenda só para leitor de tela | períodos do P&L |
| `StatCard` | o cartão de número grande das medidas comuns, com uma linha opcional abaixo (13 px `muted`) | quatro números do detalhe e do P&L; "Período anterior (até a última hora cheia):" |
| `RuleChip` | item de lista com fundo `chip`, raio 12, 10×12 px, 14 px | "Filtros em uso" |
| `CanvasDialog` (só do web) | o diálogo de WebRealModo: raio 24, 28 px de respiro, sombra `--shadow-dialog` do tema (variável nova, com a mesma linha no tema do admin), título 20/700, descrição 15 px `text2`, botões à direita com 10 px de gap; a sobreposição do tema | excluir, encerrar, confirmação REAL do novo bot e os demais diálogos da Unit |
| `SimpleHeader` | cabeçalho das telas sem login: marca à esquerda, "Tema escuro" e, quando pedido, "Entrar" à direita; 1 px de borda inferior `line` | convite, página não encontrada, termos e privacidade |

`CanvasDialog` fica num arquivo só do web em `src/components/ui` e entra na lista fechada do `parity.test.ts` do admin. O `dialog.tsx` compartilhado não muda.

## Lista de bots (`features/bots`)

| Bloco | Conteúdo |
|---|---|
| Barra | "Filtrar por estado" (select nativo de 44 px, raio 12), o filtro por modo (rádios nativos no `SegmentedRadioGroup`), a contagem "N de 3 bots ativos" (14 px `muted`) e "Criar bot" (link principal, à direita) |
| Cartão "Lista de bots" | 8×12 px de respiro; a região rolável "Tabela de bots" (`TableScroll`); a tabela tem no mínimo 720 px |
| Colunas | Nome (600), Modo (selo PAPER ou REAL), Estado (selo e nota 12 px `muted`), Seleção (`text2`), P&L (mono, à direita), Ações ("Abrir" ou "Retomar", link de borda de 40 px) |
| Avisos | os avisos de hoje (aviso simulado, quantidade própria, P&L indisponível, depois de excluir com "Desfazer") usam o `CanvasNotice` |

## Novo bot (`features/bots/create`)

| Etapa | Conteúdo |
|---|---|
| Todas | `StepPills` no topo do cartão; cartão de no máximo 880 px (`max-w-form`); "Voltar" (borda) e o botão principal da etapa à direita |
| 1 | "Modo do bot" (dois `OptionCard`), "Estratégia modelo" (um `OptionCard` por modelo da API), "Como o bot escolhe os tokens" (três `OptionCard`), "Nome do bot" com a ajuda "De 1 a 60 caracteres."; botão "Criar rascunho" |
| 2 a 5 | os campos de hoje, cada grupo num cartão; "Continuar" e, na última, o botão de iniciar de hoje |

## Detalhe do bot (`features/bots/detail`)

| Bloco | Conteúdo |
|---|---|
| Cartão "Estado do bot" | selo do estado; "Seleção · ciclo a cada N min" em `text2`; à direita, Pausar ou Retomar, Encerrar, "Editar limites" e "Editar seleção" (borda) e Excluir (texto na cor de erro, sem borda) |
| Números | Saldo virtual, P&L (com ▲ ou ▼ e o sinal), Posições abertas, Ordens PAPER (ou REAL) |
| "Filtros em uso" | linha do tipo e da versão (13 px `muted`); todas as regras em `RuleChip` |
| "Tokens do último ciclo" | linha "Ciclo das HH:MM · no máximo 10 por ciclo, nunca com dado desconhecido"; tabela de no mínimo 480 px com Token (600), Liquidez e Holders (mono, à direita; "desconhecido" no selo neutro); sem a coluna "Decisão" (Q13) |
| Disposição | os dois cartões lado a lado em 1280 px (300 px e o resto), um embaixo do outro em 360 px |

## P&L (`features/pnl`)

| Bloco | Conteúdo |
|---|---|
| Barra | `SegmentedRadioGroup` "Período" (Hoje, 7 dias, 30 dias, Tudo) e a caixa "Comparar com o período anterior" (caixa nativa de 18 px, 14 px `text2`), com a explicação ao lado quando desabilitada |
| Números | Realizado, Não realizado, Total do período (com "Período anterior:" quando pedido) e Ordens PAPER |
| "P&L por bot" | h2 e a nota "Simulado: não é dinheiro real." à direita; tabela de no mínimo 640 px com Bot, Realizado, Não realizado e Total |
| "Ledger e conciliação" | h2 e o selo da conciliação à direita; lista com quando (no mínimo 120 px, `muted`), o que ("Compra PAPER · SÍMBOLO · Nome do bot") e valor (mono); "Ver mais" de borda no fim |

## Conta (`features/account` e `features/data-requests`)

| Bloco | Conteúdo |
|---|---|
| "Seus dados" | três caixas lado a lado (fundo `chip`, raio 14, 14×16 px de respiro, rótulo 13 px `muted`, valor 15/600): Carteira (mono), Conta criada em, Termos aceitos ("Versão N, em data"); a frase com os dois links de texto |
| "Pedidos sobre os seus dados (LGPD)" | "Tipo de pedido" (select nativo), "Texto do pedido" (área de texto com o contador), "Fazer um pedido" (principal); a lista "Tipo · Recebido em data · Situação" com "Abrir" de borda |
| Detalhe do pedido | o mesmo cartão, com a situação, o prazo e a resposta |

Largura: 960 px (`max-w-account`).

## Telas sem login (`features/auth`, `features/reacceptance`, `features/legal` e `app/not-found.tsx`)

| Tela | Conteúdo |
|---|---|
| Convite | `SimpleHeader`; cartão de 480 px no centro (raio 24, a sombra do cartão de entrada); h1 28/700; o texto da prancheta; campo do código ou os links, as duas caixas nativas, "Conectar Phantom" (principal, largura total) e a frase de segurança (13 px `muted`) |
| Página não encontrada | `SimpleHeader`; o mesmo cartão com h1 "Página não encontrada", a frase e o link "Ir para a entrada" |
| Novo aceite | coluna de 720 px sem cartão externo; h1 32/700 e a frase; dois cartões de resumo (h2 17/700, lista e link de texto); as duas caixas nativas; a frase de bloqueio e "Aceitar e continuar" (principal) |
| Termos e privacidade | `SimpleHeader` com "Entrar"; índice "Nesta página" de 220 px, fixo ao rolar em 1280 px e com o botão de mostrar em 360 px; artigo de 760 px com h1 36/700 e a linha da versão; cada seção numa caixa (raio 20, 24 px, h2 20/700); rodapé com a marca e os dois links |

## Fluxos de interação

| De | Ação | Para |
|---|---|---|
| Lista de bots | "Abrir" | detalhe do bot |
| Lista de bots | "Retomar" (rascunho) | `/bots/new/[botId]` |
| Detalhe | Excluir e confirmar | lista com "Desfazer" |
| Detalhe | Encerrar e confirmar | detalhe encerrado |
| Novo bot | "Criar rascunho" | `/bots/new/[botId]`, etapa 2 |
| P&L | período ou caixa | o endereço muda e as leituras voltam |
| P&L | "Ver mais" | a página seguinte do ledger, abaixo |
| Conta | "Fazer um pedido" | o pedido aparece na lista |
| Convite | "Continuar" com código | estado com código |
| Novo aceite | "Aceitar e continuar" | a rota de origem |

## Validação de formulários

Nenhuma regra muda:
- nome do bot com 1 a 60 caracteres depois de tirar os espaços;
- texto do pedido com até 1.000 caracteres;
- código do convite no formato de hoje.

Os erros aparecem abaixo do campo (13 px na cor de erro, com `aria-describedby`).

## Integração com a API

| Tela | Leitura | Mudança |
|---|---|---|
| `/pnl` | `GET /api/v1/pnl` com `from`, `to`, `previousFrom` e `previousTo` | nova para a tela (comparação) |
| `/pnl` | `GET /api/v1/pnl/by-mode` | `paperOrders` no bloco PAPER |
| `/pnl` | `GET /api/v1/ledger` | `tokenSymbol` opcional |
| `/pnl` | `GET /api/v1/bots` | o nome dos bots no ledger (já lida) |
| `/bots/[botId]` | `GET /api/v1/bots/{botId}/selection/last-cycle` | nenhuma |
| `/conta` | `GET /api/v1/account` | `createdAt` |
