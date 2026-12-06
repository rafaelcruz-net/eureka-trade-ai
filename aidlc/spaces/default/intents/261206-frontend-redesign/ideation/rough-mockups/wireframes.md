# Esboços das telas — Novo visual do frontend

Base: `rough-mockups-questions.md` (Q1 a Q7), `ideation/intent-capture/intent-statement.md`, `ideation/scope-definition/scope-document.md` e `intent-backlog.md`.

São esboços de baixa fidelidade: mostram a estrutura, a hierarquia e os padrões, não o desenho final. Os textos, as rotas, os `data-testid` e o conteúdo de cada tela são os de hoje (scope-document, "Limites que não mudam"). Só muda a forma.

## 1. Direção visual

### Paleta (tema escuro, neutros frios) — Q3

Os valores são o ponto de partida e são confirmados pelo teste de contraste do tema (Q6): pelo menos 4,5:1 para texto e 3:1 para bordas de campos e para o anel de foco.

| Papel | Uso | Valor inicial |
|---|---|---|
| `background` | fundo da página | `#0b0f17` |
| `surface` | cartões, barra lateral | `#111827` |
| `surface-raised` | diálogos, menus, linha em foco | `#1a2231` |
| `border` | bordas e divisórias | `#2a3444` |
| `input-border` | borda de campo (3:1 contra `surface`) | `#5b6678` |
| `text` | texto principal | `#e6e9ef` |
| `text-muted` | texto secundário, legendas | `#a3acba` |
| `primary` | botões principais, links, item ativo | `#6ea8fe` |
| `focus` | anel de foco | `#ffd166` |
| `gain` | ganho, sempre com "+" e texto | `#4ade80` |
| `loss` / `danger` | perda (sempre com "−" e texto) e ações perigosas | `#f87171` |
| `real` | selo e destaque do REAL, sempre com texto e ícone | `#f59e0b` |
| `unknown` | valor `unknown`, sempre com texto e ícone | `#c4b5fd` |

Cor nunca é o único sinal: ganho e perda levam sinal e texto, e REAL e `unknown` levam texto e ícone.

### Tipografia — Q4

- **Textos:** Inter, em 400, 500 e 600.
- **Números:** valores e colunas de tabela com `tabular-nums`.
- **Endereços:** carteira, token e transação em JetBrains Mono, encurtados no meio (`7xKX…9fQa`) e com botão de copiar.
- **Hospedagem:** as duas fontes ficam no próprio app, por `next/font`.
- **Escala:** título da tela 24 px, seção 18 px, texto 14 px, legenda 12 px.

### Marca — Q7

- **Logotipo:** só texto, "MemeTrade" em 600 seguido de "Analytics" em 400 e `text-muted`.
- **Ícone da aba:** um "M" sobre o `primary`.

### Componentes base (shadcn/ui)

Button, Card, Table, Badge, Dialog e AlertDialog, Input, Select, Checkbox, Switch, Tabs, Tooltip, DropdownMenu, Sheet (o menu em telas estreitas), Skeleton, Alert, Separator e Toast.

## 2. Layout dos apps — Q1, Q2

### `apps/web`, a partir de 1280 px

```
+--------------------------------------------------------------------------------------+
| [Pular para o conteúdo]                                                              |
+------------------+-------------------------------------------------------------------+
| MemeTrade        |  [Simulado: dinheiro fictício]                [Carteira 7xKX…9fQa v]|
| Analytics        +-------------------------------------------------------------------+
|                  |  [avisos do sistema: termos, pausa, REAL desligado]               |
|  > Painel        |                                                                   |
|    Scanner       |  Título da tela (h1)                                              |
|    Bots PAPER    |  Descrição curta                                                  |
|    P&L PAPER     |                                                                   |
|    Carteira do   |  [ conteúdo da tela ]                                             |
|    bot  [REAL]   |                                                                   |
|    Conta         |                                                                   |
|                  |                                                                   |
|  -------------   |                                                                   |
|  Termos          |                                                                   |
|  Privacidade     |                                                                   |
+------------------+-------------------------------------------------------------------+
```

- **Barra lateral:** fixa, com 240 px. O item atual leva `aria-current="page"` e um destaque no `primary`. "Carteira do bot" só aparece com o REAL ligado, como hoje.
- **Topo:** o selo "Simulado" fica sempre visível no PAPER. O menu da carteira traz conta e sair.

### `apps/web` abaixo de 1280 px (até 360 px)

```
+------------------------------------+
| [=] MemeTrade         [Simulado]   |
+------------------------------------+
| ! Melhor no computador (1280 px+)  |
+------------------------------------+
| Título da tela                     |
| [ conteúdo, uma coluna ]           |
| [ tabela rola dentro da região ]   |
+------------------------------------+
```

- O botão `[=]` abre a navegação num painel lateral (Sheet), com o foco preso nele enquanto estiver aberto.
- A página nunca rola para o lado. A tabela rola dentro do `TableScroll`.

### `apps/admin`

Usa o mesmo layout. A barra lateral traz:

- Início, Convites, Feedback e Pedidos de dados;
- Filtro padrão, Metas e Kill switch;
- REAL, com os próprios subitens;
- Termos e Privacidade.

O topo mostra "Administração" e a carteira de administrador.

## 3. Telas da parte B1 (base e fatia)

### Entrar (`/entrar`)

```
+--------------------------------------------------+
|              MemeTrade Analytics                 |
|   Entre com a sua carteira Solana                |
|  +--------------------------------------------+  |
|  |  [Phantom]                     [Conectar]  |  |
|  |  [Solflare]                    [Conectar]  |  |
|  +--------------------------------------------+  |
|  A assinatura serve só para entrar e não         |
|  autoriza operações.                             |
|  Tem um convite? [Usar convite]                  |
+--------------------------------------------------+
```

É um cartão centralizado, sem barra lateral, porque a pessoa ainda não entrou.

*Acessibilidade:* h1 "Entrar"; regiões `header` e `main`; o teclado começa no primeiro botão "Conectar".

### Painel (`/`)

```
+--------------------------------------------------------------------+
| Painel (h1)                                                        |
| +------------------------------+ +-------------------------------+ |
| | Simulado (US$)   [Simulado]  | | Real (SOL)   [REAL]           | |
| | Saldo      US$ 1.000,00      | | Saldo        0,000 SOL        | |
| | P&L        +US$ 12,40 (+1,2%)| | P&L          −0,010 SOL       | |
| | Bots ativos  2               | | Bots ativos  0                | |
| | Dinheiro fictício; não é     | |                               | |
| | resultado real.              | |                               | |
| +------------------------------+ +-------------------------------+ |
| (os dois blocos nunca são somados)                                 |
|                                                                    |
| Bots (h2)                                     [Criar bot]          |
| +----------------------------------------------------------------+ |
| | Nome      | Modo  | Estado  | P&L        | Última ação       | |
| | Descob. 1 | PAPER | Ativo   | +US$ 3,10  | há 2 min          | |
| +----------------------------------------------------------------+ |
| Atividade ao vivo (h2)  [ lista com o horário de cada evento ]     |
+--------------------------------------------------------------------+
```

O bloco "Real (SOL)" só aparece com o REAL ligado, como hoje.

*Acessibilidade:* h1 "Painel" e h2 por bloco; regiões `nav`, `main` e `footer`; o teclado começa no link de pular para o conteúdo.

### Scanner (`/scanner`)

```
+--------------------------------------------------------------------+
| Scanner (h1)                                                       |
| Fonte: coingecko · atualizado 12:41 · cobertura 78%  (i)          |
| [Buscar token____]  [Liquidez mín v] [Volume mín v] [Limpar]       |
| +----------------------------------------------------------------+ |
| | Token     | Preço      | Liquidez   | Volume 24h | Holders     | |
| | BONK      | US$ 0,0000 | US$ 1,2 mi | US$ 3,4 mi | 52.364      | |
| | XYZ       | US$ 0,0001 | ? unknown  | US$ 12 mil | ? unknown   | |
| +----------------------------------------------------------------+ |
| (i) Tooltip: o que é "unknown" e de onde vem cada dado             |
+--------------------------------------------------------------------+
```

- `unknown` é um selo roxo, com ícone e o texto "unknown", e nunca aparece como zero.
- A fonte, o horário e a cobertura ficam sempre visíveis.
- Os filtros (Select) e os tooltips são os componentes que provam a CSP (`raid-log.md`, R-1).

*Acessibilidade:* h1 "Scanner"; a tabela tem cabeçalhos de coluna e legenda; o teclado começa no campo de busca; o tooltip abre com o foco.

## 4. Telas da parte B2 (PAPER no `apps/web`)

### Bots: lista (`/bots`)

Uma tabela com nome, modo (selo PAPER ou REAL), estado (selo com texto), seleção de tokens (descoberta ou lista), P&L e ações (pausar, retomar, excluir). Excluir abre um AlertDialog com a regra de exclusão e o desfazer.

*Acessibilidade:* h1 "Bots"; o botão "Criar bot" é o primeiro foco do conteúdo.

### Bots: criação (`/bots/new`, `/bots/new/[botId]`)

```
+--------------------------------------------------------------------+
| Criar bot (h1)            Passo 2 de 4  [====----]                 |
| +----------------------------------------------------------------+ |
| | Tokens (h2)                                                    | |
| | (o) Descoberta automática   ( ) Escolher tokens                | |
| | Filtro padrão em uso: liquidez ≥ US$ 50 mil · volume ≥ ...     | |
| +----------------------------------------------------------------+ |
| [Voltar]                                          [Continuar]      |
+--------------------------------------------------------------------+
```

São os mesmos passos de hoje, num cartão com indicador de progresso. Os limites autorizados aparecem antes de ativar.

*Acessibilidade:* h1 "Criar bot" e h2 por passo; o progresso é anunciado em texto ("Passo 2 de 4"); o foco vai para o título do passo ao avançar.

### Bot: detalhe (`/bots/[botId]`)

- **Cabeçalho:** nome, selos de modo e estado, e as ações pausar, retomar e excluir.
- **Abas:** Resumo, Ordens, Posições e Filtros em uso.
- **Filtros em uso:** os tokens do último ciclo, até 10, com o horário.

*Acessibilidade:* h1 com o nome do bot; as abas (Tabs) funcionam pelas setas do teclado.

### P&L (`/pnl`)

- **Blocos:** Simulado (US$) e Real (SOL), separados e sem total geral. O aviso fixo fica no simulado.
- **Tabela por bot:** os bots excluídos aparecem marcados.

*Acessibilidade:* h1 "P&L" e h2 por modo; ganho e perda com sinal e texto.

### Conta, convite, novo aceite, termos e privacidade

- **Conta, convite e novo aceite:** formulários e textos em cartões, com o mesmo conteúdo de hoje.
- **Termos e privacidade:** página de leitura com largura de linha limitada (cerca de 70 caracteres) e índice lateral a partir de 1280 px. Elas se adaptam a partir de 320 px e não mostram o aviso de computador.

*Acessibilidade:* h1 por página; nos termos, h2 e h3 seguem as seções do documento.

## 5. Telas da parte B3 (REAL no `apps/web`)

- **Visão geral, carteira, depósito e saque, modo, ordens e ativação:** usam o mesmo layout, com o selo âmbar REAL no título.
- **Valores:** em SOL, pela formatação de `features/real/money.ts`.
- **Diálogo:** toda ação que mexe com dinheiro (saque, ativação, mudança de modo) abre um AlertDialog com o valor, o destino e o que acontece.
- **Saque:** fica sempre visível na carteira, inclusive com o kill switch acionado, como hoje.

*Acessibilidade:* h1 por tela; o diálogo prende o foco e devolve ao botão que o abriu.

## 6. Telas da parte B4 (`apps/admin`)

### Filtro padrão (`/filtro-padrao`)

```
+--------------------------------------------------------------------+
| Filtro padrão (h1)                  Versão vigente: 1              |
| +-----------------------------+  +-------------------------------+ |
| | Nova versão (h2)            |  | Histórico (h2)                | |
| | Liquidez mín (US$) [50000]  |  | v1 · migração · 02/12 00:00   | |
| | Volume 24h mín     [100000] |  |                               | |
| | Holders mín        [200]    |  |                               | |
| | Idade mín (min)    [60]     |  |                               | |
| | Risco máx          [69]     |  |                               | |
| | Pisos: 10 mil / 10 mil /    |  |                               | |
| | 50 / 10 min / risco médio   |  |                               | |
| | [Salvar nova versão]        |  |                               | |
| +-----------------------------+  +-------------------------------+ |
+--------------------------------------------------------------------+
```

As outras 16 telas seguem o mesmo padrão:

- **Listas:** Convites, Feedback, Pedidos, Divergências, Tokens e Usuários, em tabelas.
- **Formulários:** em cartões.
- **Kill switch:** um Switch com confirmação por AlertDialog e o estado atual em texto.

*Acessibilidade:* h1 por tela; os rótulos dos campos ficam sempre visíveis; os pisos aparecem como texto de ajuda ligado ao campo (`aria-describedby`).

## 7. Estados comuns — Q5

| Estado | Como aparece |
|---|---|
| Carregando | esqueleto (Skeleton) na forma do conteúdo, com texto para leitor de tela |
| Erro | Alert vermelho com a mensagem e o `correlationId`, e o botão "Tentar de novo" quando a operação pode ser repetida |
| Vazio | ícone, uma frase e a ação principal (por exemplo, "Criar bot") |
| `unknown` | selo roxo com ícone e o texto "unknown"; nunca zero |
| Simulado | selo "Simulado" no topo e o aviso fixo nos blocos do PAPER |

## Assumptions & Open Questions

- Os valores da paleta são o ponto de partida; o teste de contraste do tema pode pedir ajuste fino na construção, mantendo os papéis acima [assumption].
