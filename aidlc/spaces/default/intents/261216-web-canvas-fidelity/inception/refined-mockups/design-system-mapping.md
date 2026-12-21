# Mapeamento para o tema e o kit

Entradas: `ideation/rough-mockups/wireframes.md` (valores comuns do canvas), `inception/requirements-analysis/requirements.md` (FR1, NFR1, NFR2, NFR6), `inception/user-stories/stories.md` (US1.1 a US1.4), `inception/practices-discovery/team-practices.md` (Code Style e paridade com o admin) e a base de conhecimento do código (`codekb/eureka-trader-ai/code-quality-assessment.md`, diferenças do kit para o canvas).

Regras de paridade (práticas da equipe): toda variável nova entra com a mesma linha no `theme.css` do admin; nenhuma variável que o admin usa muda de valor; quando o app precisa de outro valor, cria-se uma variável nova; variante só do app fica em arquivo só do app, numa lista fechada do teste de paridade.

## Cores

| Papel no canvas | Claro | Escuro | No tema do app |
|---|---|---|---|
| Fundo (bg) | #F6F7F9 | #0A0B0D | `--background` (confere) |
| Superfície | #FFFFFF | #141519 | `--card` (confere) |
| Linha | #E6E8EE | #26282E | `--border` (confere) |
| Divisória (line2) | #EEF0F4 | #1E2025 | variável nova `--divider` |
| Texto | #0B0D12 | #F2F3F5 | `--foreground` |
| Apoio (text2) | #3D4350 | #C5C9D2 | variável nova `--foreground-2` |
| Muted | #5B6170 | #9399A5 | `--muted-foreground` |
| Chip | #F1F3F7 | #1E2025 | `--muted` no claro; no escuro o app usa hoje #1E2025 (confere) |
| Borda de botão | #D5D9E2 | #33363D | variável nova `--btn-border` |
| Destaque (accent) | #3B5BFD | #6F86FF | `--primary` (confere) |
| Link | #3047D9 | #A9B8FF | variável nova `--link`, com hover #1F33B0 no claro |
| Menu ativo e selo PAPER | #EEF1FF / #1F33B0 | #1B2240 / #A9B8FF | variáveis do selo PAPER (conferir) |
| REAL | #F1EBFF / #5B21B6 | #2A2045 / #C9B8FF | variáveis do selo REAL (conferir) |
| Aviso | #FFF8E6, #F3DDA6, #5C4300 | #2A2108, #4A3A10, #F5D27A | variáveis de atenção (conferir) |
| Sucesso | #E3F7EE / #065F43 | #123323 / #86EFAC | variáveis de sucesso (conferir) |
| Erro | #FDECEA / #8F1D12 | #3A1512 / #FFB4A9 | variáveis de erro (conferir) |
| Alta, baixa, parado | #067A55, #B42318, #9AA0AD | #3DD68C, #FF7A6B, #6B7180 | variáveis de variação (conferir) |
| Hero da entrada | #EEF1FF | #11131A | variável nova `--hero` |
| Linha selecionada | #F7F8FF | #181B24 | variável nova `--row-selected` |
| Opção marcada | #F5F7FF, borda #3B5BFD | #161B2E, borda #6F86FF | variáveis novas `--option-selected` e `--option-selected-border` |

"Conferir" quer dizer que a variável já existe e o valor é comparado com o canvas na B1; se o valor do app for diferente e o admin usar a variável, cria-se uma variável nova só para o app.

## Tipografia

| Uso | Canvas | Hoje no app | Mudança |
|---|---|---|---|
| h1 do topo | 24/700, −0,02em | 700 no topo; 600 fora da moldura | todo h1 de tela em 24/700 |
| h2 de cartão | 17/700 | 18/600 | 17/700 |
| Texto | 15/400, altura 1,5 | 15 px | confere |
| Apoio | 13/400 | — | classe do tema |
| Rótulo de campo | 13/600, cor de apoio | 14/500 | 13/600 |
| Cabeçalho de tabela | 12/600, maiúsculas, 0,04em (o scanner sem maiúsculas) | — | classe do tema |
| Números | JetBrains Mono 500 | JetBrains Mono 500 | confere |
| Peso 500 de texto | Plus Jakarta Sans 500 | não existe (cai em 400) | arquivo novo (US1.3) |

## Raios, sombras e medidas

| Item | Canvas | Hoje no app | Variável |
|---|---|---|---|
| Cartão | 20 px | 20 px | confere |
| Cartão da entrada e do convite | 24 px | — | `--radius-card-lg` |
| Campo, item do menu | 12 px | — | `--radius-field` |
| Caixa interna, aviso | 14 px | aviso com 20 e faixa lateral | `--radius-inner` |
| Opção em cartão | 16 px | — | `--radius-option` |
| Selo | 6 px | conferir | `--radius-badge` |
| Botão | 999 px | conferir | pílula |
| Sombra do cartão da entrada | 0 12px 32px rgba(11,13,18,0.06) | nenhuma | `--shadow-card-lg` |
| Sombra do diálogo | 0 24px 48px rgba(11,13,18,0.14) | nenhuma | `--shadow-dialog` |
| Sombra do segmento ativo | 0 1px 2px rgba(11,13,18,0.08) | nenhuma | `--shadow-segment` |
| Conteúdo | máx. 1180 px, 28/32/48 px | 1200 px | `--content-max` |
| Formulário | máx. 880 px | — | `--form-max` |
| Conta | máx. 960 px | — | `--account-max` |
| Topo | 73 px, 16 px 32 px | 64 px | `--topbar-h` |
| Menu | 232 px, 24 px 16 px | conferir | `--nav-w` |

## Kit de componentes

| Componente | Canvas | Mudança | Arquivo |
|---|---|---|---|
| Botão | pílula; principal 700; secundário com borda 600; discreto transparente; 44 px (40 no topo e nas linhas; 48 e 52 nos grandes); link com aparência de botão nunca sublinhado | peso 700 no principal, `no-underline` em toda variante, alturas | `button.tsx` nos dois apps (o admin não sublinha links hoje, então não muda); alturas novas como variante só do app se o admin mudar |
| Cartão | raio 20, borda 1 px, sem sombra; 24 px (28 nos formulários) | espaçamento | `card.tsx` (conferir paridade) |
| Cartão grande | raio 24, sombra | novo | arquivo só do app |
| Selo | 12/600, raio 6, 2 px 8 px, seis variantes | conferir | `badge.tsx` |
| Campo | 44 px, raio 12, borda `--btn-border`, 15 px | de 14 para 15 px; rótulo 13/600 | `input.tsx` e o rótulo; variante só do app se o admin mudar |
| Tabela | cabeçalho 12/600; células 14/12 px (scanner 14/16) | espaçamentos | `table.tsx` |
| Aviso | raio 14, 12 px 16 px, 14 px, sem faixa lateral | raio e faixa | variante só do app |
| Segmentado | pílulas de 32 a 40 px, ativo com sombra | novo ou ajuste | arquivo só do app |
| Diálogo | raio 24, 28 px, sombra do diálogo, título 20/700, botões à direita | raio, sombra, título | `dialog.tsx` ou variante só do app |

## Base do `globals.css`

Ficam só a entrada do Tailwind, o tema e a base de `html`, `body` e `:focus-visible`. Saem as regras de `a`, `p`, `dl`, `dd`, `ul`, `ol`, `table`, `th`, `strong`, `b`, `fieldset`, `fieldset label`, h2 e h3; o h1 só entra se as classes das telas não bastarem.

## Assumptions & Open Questions

- Os valores marcados "conferir" são comparados com o canvas na B1, a partir das pranchetas `.dc.html`.
