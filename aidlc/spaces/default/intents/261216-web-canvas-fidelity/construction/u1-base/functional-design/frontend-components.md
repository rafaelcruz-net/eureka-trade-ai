# Componentes do app na U1 (u1-base)

Entradas: `inception/units-generation/unit-of-work.md`, `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md`, `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md`, `inception/refined-mockups/design-system-mapping.md` e a comparação das pranchetas Entrar, Estilo, WebNav e WebTop com o código.

## Tema (`src/app/theme.css`, igual no admin)

| Variável | Claro | Escuro | Situação |
|---|---|---|---|
| Paleta (fundo, superfície, texto, apoio, muted, primária, alta, baixa, REAL, linha, chip, hero, pill, link, menu ativo, selos) | conferem com o canvas | conferem | sem mudança |
| `--link-hover` | #1F33B0 | #C9D2FF | nova; o canvas só define o hover claro; no escuro, a cor `pill` da paleta escura do canvas, mais clara que o link #A9B8FF |
| `--btn-border` | #D5D9E2 | #33363D | nova; usada pelos campos e botões do kit só do app (Q1) |
| `--input` | #868C9C | #666C7A | sem mudança; continua no kit compartilhado e no admin |
| `--shadow-card-lg` | 0 12px 32px rgb(11 13 18 / 6%) | o mesmo valor | nova; o canvas escreve a sombra como valor fixo, igual nos dois temas |
| `--shadow-dialog` | 0 24px 48px rgb(11 13 18 / 14%) | o mesmo valor | nova; idem |
| `--radius-inner` | 14px | — | nova (aviso, caixas internas) |
| `--radius-option` | 16px | — | nova |
| Escala | título 40/700/−0,03em/1,1; seção 24/700/−0,02em; subtítulo 17/600; h2 de cartão 17/700; apoio 13/400; rótulo de seção 12/600/maiúsculas/0,05em | — | tokens novos `--text-*` |
| Medidas | menu 232 px; topo 73 px com 16 px 32 px; conteúdo 1180 px; formulário 880 px; conta 960 px | — | tokens novos onde se repetem |

As sombras usam variáveis do tema (sem cor solta numa classe, como o teste de tema exige).

## Base (`src/app/globals.css`)

Ficam `html`, `body`, `:focus-visible` e o `h1` só com peso 700 e o espaçamento do título (`font-bold tracking-title`), como no admin; o tamanho, a altura de linha e a margem do h1 passam às classes das telas (`PageHeading` e `pageTitleClasses`), conforme a prática Q11. Saem h2, h3, `p`/`dl`/`ul`/`ol`/`table` com margem, `ul`/`ol` com recuo e marcador, `dd`, `strong`/`b`/`th`, `a`, `select`/`textarea` sem classe e `fieldset`/`fieldset label` (BR1.1).

Antes de tirar as regras, a geração de código faz o inventário dos elementos que dependem delas em `src/features` e `src/components` (h2 e h3 sem classe de tamanho, links de texto sem `text-link`, listas, tabelas e `fieldset` sem classe) e dá a cada um as classes da prancheta da tela; o inventário entra no resumo da Unit. O run completo do `captures` é a segunda conferência.

## Kit só do app (`src/components/ui/canvas/`)

O kit de `src/components/ui` é idêntico nos dois apps e não muda nesta Unit: mudar um arquivo compartilhado mudaria o admin, o que a regra do projeto proíbe (BR1.5). Os componentes no visual do canvas ficam em arquivos só do app, numa pasta própria, listados na lista fechada do teste de paridade do admin, e as telas do app passam a usá-los.

| Componente (só do app) | Canvas |
|---|---|
| Botão | pílula, `no-underline` em toda variante; base 44 px, 0 20 px, 15 px; principal destaque e 700; secundário com borda `--btn-border`, superfície e 600; discreto transparente, cor de apoio e 600; dinheiro #B42318 e 700; tamanhos 40 px (topo e linhas, 0 16 px; Tema escuro 0 14 px), 44 px e 52 px (16/700) |
| Cartão | borda, raio 20, 24 px (a partir de 768 px; 20 px abaixo) |
| Cartão grande | raio 24, 36 px, `--shadow-card-lg` |
| Rótulo | 13/600, cor de apoio, 6 px até o campo |
| Campo | 44 px, raio 12, borda `--btn-border`, superfície, 0 14 px, 15/400 |
| Aviso | flex, 12 px de espaço, chip, raio 14, 14 px, 14 px, cor de apoio, ícone 20 com traço 1,8, sem borda |
| Selo | o do kit compartilhado, que já confere com o canvas (12/600, raio 6, 2×8) |

As variáveis novas do tema entram com a mesma linha no tema do admin, mas só o kit do app as usa; nenhuma variável que o admin usa muda de valor. O run completo do `captures` confere que o admin ficou igual.

## Moldura

- **Menu (WebNav)**: 232 px, 24 px 16 px, 28 px de espaço, superfície; logo "M" 32 px com raio 10 e 15/700, "MemeTrade" 16/700/−0,01em; itens 44 px, 0 12 px, raio 12, 15 px, ícone 20 com traço 1,8; ativo com o fundo e o texto do menu ativo e 600; "Carteira do bot" sempre, com o selo REAL à direita (Q2).
- **Topo (WebTop)**: 16 px 32 px; h1 24/700/−0,02em com o selo do modo dentro do h1 (os specs leem assim); à direita, com 12 px: "Tema escuro" (40 px, 0 14 px, borda `--btn-border`, ícone 18 com traço 1,8), "Enviar feedback" (40 px, 0 16 px, borda), a carteira (fonte mono 13, cor de apoio, chip, 8 px 14 px, sem altura mínima de 40) e "Sair" (40 px, transparente, cor de apoio).
- Abaixo de 1280 px continuam o botão "Menu" e o painel lateral; o topo só gruda a partir de 1280 px.
- **Selo por tela (nesta Unit)**: a moldura recebe da tela qual selo mostrar: `both` no painel (PAPER e REAL lado a lado), `paper` nas telas do PAPER (bots, novo bot, bot, P&L), `real` nas telas do REAL e `none` no scanner e na conta. A U1 aplica o selo certo em todas as telas que já existem; as Units seguintes só mudam o corpo das telas.

## Entrada (Entrar)

- **Painel**: hero, 56 px, 48 px de espaço; marca 36 px com raio 11 e "MemeTrade Analytics" 18/700; "Tema escuro"; frase 44/700/1,12/−0,03em (28 px no celular); texto 17 px de apoio; duas pílulas 13 px com borda pill.
- **Cartão**: 420 px, raio 24, 36 px, 20 px de espaço, borda e `--shadow-card-lg`; h1 "Entrar" 28/700/−0,02em; texto de apoio; aviso do canvas com o escudo; "Conectar Phantom" em largura total, 52 px, 16/700, ícone 20; linha 13 px centralizada: "Ao entrar, você aceita os Termos de uso e a Política de privacidade.", com os dois links na cor de link.
- Toda a tela com altura de linha 1,55.
- A ordem do Tab continua: pular → Tema escuro → Conectar Phantom → Termos de uso → Política de privacidade.

## Suíte do captures

- Variável `CAPTURE_SCREENS` com os nomes das capturas separados por vírgula (por exemplo `W01-entrar,W02-painel`); vazia, roda tudo; um nome inexistente faz a suíte falhar antes de começar.
- Variável `CAPTURES_RECORD_DIR` com a pasta do registro do intent onde as capturas são gravadas.
- Texto pronto para o fundador: o campo `screens` no disparo manual do `captures.yml`, repassado como `CAPTURE_SCREENS`, e a coleta lendo `CAPTURES_RECORD_DIR`.

## Testes que mudam junto (decisão registrada)

- Estilos: o teste deixa de exigir os seletores de base e passa a exigir a ausência deles.
- Tema e contraste: variáveis novas nas duas paletas; a borda de campo do kit do app (`--btn-border`) sai da exigência de 3:1 (Q1); o anel de foco fica; o comentário do `theme.css` sobre `--input` passa a dizer que `--input` continua com 3:1 para o kit compartilhado e o admin, e que o app usa `--btn-border` por decisão do fundador. A prática "Contraste nos dois temas" do `team.md` é atualizada pela nota de aprendizado no fim da Unit.
- Paridade do admin: a lista fechada de arquivos só do app passa a incluir a pasta `src/components/ui/canvas/`.
- Fontes: sete arquivos, teto de 122.880 bytes, cópia no admin, licença.
- Botão, rótulo, campo, aviso, cartão: classes novas.
- Moldura: "Carteira do bot" sempre presente (Q2); carteira sem altura mínima.
- Entrada: o painel passa a ter "MemeTrade Analytics"; a frase de aceite passa a existir (os testes e o spec da fatia que exigiam a ausência mudam).
- Spec `canvas-fidelity-slice`: casos novos (botão que é link sem sublinhado e nenhuma violação de CSP, nos dois temas).
