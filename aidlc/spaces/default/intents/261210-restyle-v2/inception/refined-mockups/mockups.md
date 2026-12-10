# Esboços refinados — Reestilização v2

Base: `ideation/rough-mockups/wireframes.md` e `user-flow.md`, `inception/user-stories/stories.md` (US1.1 a US5.1), `inception/requirements-analysis/requirements.md`, `inception/practices-discovery/team-practices.md`, `refined-mockups-questions.md` (Q1 a Q4) e o canvas: decisões em `aidlc/spaces/default/knowledge/documents/reestilizacao-v2-canvas.md`, pranchetas em `docs/design/reestilizacao-v2/canvas/`.

O canvas é o esboço de alta fidelidade de cada tela desenhada. Esta página não redesenha as telas. Ela fixa:
- como cada história aparece na tela;
- as medidas e os estados que o canvas não mostra;
- o tratamento das telas e dos estados sem prancheta.

Os títulos h1, as regiões e o primeiro foco de cada tela estão nas tabelas de `wireframes.md`, que valem sem mudança (FR9).

## 1. Moldura com sessão (US1.5)

### 1280 px ou mais

```
+------------------+------------------------------------------------------------------+
| [M] MemeTrade    | h1 da tela [selo do modo]   [☾ Tema escuro] [Enviar feedback]    |
|                  |                             [A1b2…c3D4]  [Sair]                  |
| ▸ Painel         +------------------------------------------------------------------+
|   Scanner        | aviso da fonte simulada (selo Atenção, quando houver)            |
|   Bots PAPER     |                                                                  |
|   P&L PAPER      | +----------------------+  +----------------------+               |
|   Carteira do bot| | cartão (raio 20 px,  |  | cartão               |               |
|     [REAL]       | | borda 1 px, sem      |  |                      |               |
|   Conta          | | sombra)              |  |                      |               |
+------------------+ +----------------------+  +----------------------+---------------+
  232 px, superfície   fundo da página; espaçamento de 24 px entre cartões
```

Em texto:
- **Menu**: 232 px, na superfície, com ícone e texto. O item ativo fica em azul claro no web e em cinza no admin. O item "Carteira do bot" leva o selo Modo REAL.
- **Topo**: o h1 da tela (seção 24/700), o selo do modo quando a tela tem um, e os botões "Tema escuro" e "Enviar feedback", a carteira abreviada em JetBrains Mono e "Sair".
- **Conteúdo**: fica sobre o fundo da página, e os cartões ficam sobre a superfície.

Pranchetas: `WebNav.dc.html`, `WebTop.dc.html`, `AdminNav.dc.html`, `AdminTop.dc.html`.

### Abaixo de 1280 px (Q3)

```
+---------------------------------------------+
| [≡ Menu]  h1 da tela        [☾ Tema escuro] |
+---------------------------------------------+
| ⚠ Esta versão é feita para computador. ...  |  ← aviso de hoje, selo/caixa Atenção
+---------------------------------------------+
| conteúdo na largura toda; tabelas largas    |
| rolam dentro da própria região              |
+---------------------------------------------+
```

Em texto: a estrutura de hoje não muda. O menu vira um painel lateral (Sheet), aberto pelo botão de menu. O aviso "feita para computador" (`DesktopOnlyNotice`) usa as cores de aviso do tema, com o mesmo texto e o mesmo `data-testid`. Nada rola para o lado em 320 e 360 px (NFR7). Os demais botões do topo vão para o painel ou continuam no topo como hoje; quem decide é a estrutura atual.

## 2. Telas sem sessão (US1.2, US2.3)

```
+--------------------------------------------------------------+
| [M] MemeTrade Analytics                      [☾ Tema escuro] |
+--------------------------------------------------------------+
|                                                              |
|          +--------------------------------------+            |
|          |  cartão central (raio 24 px)         |            |
|          |  h1 (título 40/700 ou seção 24/700)  |            |
|          |  texto 15/400                        |            |
|          |  [aviso, quando houver]              |            |
|          |  ( Conectar Phantom )  ← pílula, 44px|            |
|          +--------------------------------------+            |
+--------------------------------------------------------------+
```

Em texto: um cabeçalho com a marca e o botão "Tema escuro", e um cartão central com o h1, o texto e as ações em botões de pílula. Vale para entrar (W1), convite (W10 e W11), novo aceite (W12), termos e privacidade (W13, W14, A16 e A17, que usam o leiaute de documento) e a entrada do admin. Pranchetas: `Entrar`, `WebConvite`, `WebNovoAceite`, `WebTermos`, `AdminEntrar`, `AdminTermos`.

## 3. Histórias por tela

| História | Telas | Prancheta | O que muda na tela |
|---|---|---|---|
| US1.1, US1.2, US1.3 | todas | `Estilo.dc.html`, `WebTop`, `AdminTop` | paletas clara e escura; botão "Tema escuro" no topo ou no cabeçalho; primeira pintura sem piscar |
| US1.4 | todas | `Estilo.dc.html` | Plus Jakarta Sans nos textos e JetBrains Mono nos números; selo de seis variantes |
| US1.5 | moldura | `WebNav`, `WebTop` | menu, topo, botões, campos, cartões, abas e diálogos do canvas |
| US1.6 | W1, W2, W3 | `Entrar`, `Main`, `PainelEscuro`, `Scanner`, `ScannerEscuro` | entrada no cartão central; painel em cartões; scanner com filtros em campos de 44 px e tabela em cartão |
| US2.1 | W4 a W7 | `WebBots`, `WebBotNovo`, `WebBot` | lista em tabela dentro de cartão; estados do bot em selos; assistente em etapas (W6 pela base de `WebBotNovo`) |
| US2.2 | W8, W9 | `WebPnl`, `WebConta` | blocos Simulado (US$) e Real (SOL) em cartões separados, sem total geral; grupo de períodos em trilho |
| US2.3 | W10 a W14 | `WebConvite`, `WebNovoAceite`, `WebTermos` | cartão central; documento com índice "Nesta página" |
| US3.1 | W15, W16, W18 a W20 | `WebReal`, `WebRealAtivacao`, `WebRealSaque`, `WebRealModo`, `WebRealOrdens` | selo Modo REAL no h1; valores em SOL na JetBrains Mono; ordens em abas |
| US4.1 a US4.3 | entrada, 403, A1 a A17 | `AdminEntrar` e as pranchetas `Admin*` | marca grafite; abas do REAL (`AdminRealTabs`); kill switch com o selo de destaque em 16 px |
| US5.1 | W2, W3 | `Main`, `Scanner` | gráfico do P&L e tendência, só onde a API de hoje entrega a série (FR11) |

## 4. Medidas do canvas usadas em todas as telas

| Elemento | Medida |
|---|---|
| Título da página (telas sem sessão) | 40/700 |
| h1 nas telas com sessão, títulos de seção | 24/700 |
| Subtítulo | 17/600 |
| Texto | 15/400, altura de linha 1,5 |
| Apoio | 13/400 |
| Números | JetBrains Mono, 13 a 26 px; variação com seta e sinal (▲ +, ▼ −) além da cor |
| Botão | pílula, altura mínima 44 px |
| Campo | raio 12 px, altura 44 px, rótulo visível acima |
| Cartão | raio 20 px, borda de 1 px, sem sombra; cartão central das telas sem sessão com raio 24 px |
| Diálogo | raio 20 px, sombra suave, sobreposição na cor do tema |
| Selo | raio 6 px, 12/600; destaque 16 px com raio 8 px |
| Espaçamento | escala de 4, 8, 12, 16, 24, 32 e 48 px |

## 5. Estados sem prancheta (FR10)

As pranchetas mostram o estado com dados. Os demais estados mantêm a estrutura, os textos e os `data-testid` de hoje e recebem o guia de estilo nos dois temas:

```
Carregando                Vazio                         Erro
+---------------------+   +-------------------------+   +--------------------------------+
| ░░░░░░░░░░░░░       |   | Nenhum bot ainda.       |   | [Erro] Não foi possível        |
| ░░░░░░░░            |   | texto de apoio 13/400   |   | carregar. texto de hoje        |
| status "Carregando…"|   | ( ação de hoje )        |   | ( Tentar de novo ) se já existe|
+---------------------+   +-------------------------+   +--------------------------------+
```

| Estado | Tratamento |
|---|---|
| Carregando | o status de hoje (por exemplo, "Carregando…"), no texto de apoio, dentro do cartão da região; nada novo é anunciado |
| Vazio | o texto de hoje no cartão, com o texto de apoio e a ação de hoje, quando existe |
| Erro | selo Erro com o texto de hoje e a ação de recuperação de hoje; nunca só cor |
| Não encontrado | o h1 de hoje (por exemplo, "Versão não encontrada") no leiaute da tela |
| `unknown` | selo Neutro com o texto "desconhecido" ou o de hoje; nunca zero |
| Acesso restrito (admin) | o h1 de hoje, "Acesso restrito", no cartão central, com o ⛔ `aria-hidden` |

## 6. Telas parciais ou sem prancheta

| Tela | Tratamento |
|---|---|
| W6 assistente do bot | a base de `WebBotNovo`; cada etapa num cartão, a lista "Etapa N de 5" como hoje |
| W11 convite com código | o mesmo leiaute de W10 |
| W14 privacidade, A17 | o mesmo leiaute de W13 e A16 |
| W17 `/real/carteira` | só redireciona; não tem tela |
| Acesso restrito do admin | o cartão central (seção 5) |

## Assumptions & Open Questions

None.
