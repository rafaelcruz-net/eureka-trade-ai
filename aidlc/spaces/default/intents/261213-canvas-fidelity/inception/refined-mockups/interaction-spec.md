# Especificação de interação — Fidelidade ao canvas

Respostas Q1 a Q5 com A e resumo confirmado em 2026-12-13 [Q1] [Q5].

Base: `mockups.md` desta pasta, `refined-mockups-questions.md` (Q1 a Q5, todas com A, e o resumo confirmado) [Q1] [Q2] [Q3] [Q4] [Q5], `inception/requirements-analysis/requirements.md` (FR4 a FR10, FR20, FR23; NFR11, NFR12), `inception/user-stories/stories.md`, `ideation/rough-mockups/wireframes.md` e `user-flow.md` (Q2 a Q5 dos esboços), `inception/practices-discovery/team-practices.md` (Code Style e Testing Posture) e o canvas (`docs/design/reestilizacao-v2/canvas/*.dc.html`) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q5]: as perguntas de `refined-mockups-questions.md`, nesta pasta.
- As etapas anteriores são citadas em texto ("Qn dos esboços", "Qn dos requisitos", decisões do fundador de 2026-12-13 registradas em `wireframes.md`).

Formato dos componentes: `.claude/knowledge/aidlc-design-agent/component-spec-template.md`. Os breakpoints deste projeto não são os do modelo: a moldura muda em 1280 px (menu em painel abaixo, menu lateral fixo a partir), a entrada empilha quando o painel e o cartão não cabem lado a lado e fica compacta abaixo de 768 px [Q3] [Q4]. Todo texto citado vem do catálogo do app (`lib/i18n/messages.ts` e os `messages.ts` de feature), inclusive os `aria-label`, e nenhum componente usa `style` (`team.md`, "Textos só no catálogo" e "Sem estilo inline").

## Fluxos

### Buscar um token (US2.1)

```
Fluxo: buscar um token no scanner
Persona: Clara (P1), convidada do beta
Gatilho: "Aplicar" ou Enter dentro do formulário de filtros
Passos:
  1. Digita no campo "Buscar token" o começo do símbolo ou o mint exato
     -> nada acontece enquanto digita
  2. Aplica -> o app apara o termo; vazio = sem busca (o parâmetro search não vai)
     -> o endereço da página ganha ?search=<termo> junto com os outros filtros
  3. Carregando -> "Carregando a lista…" no lugar das linhas (aria-live="polite");
     o detalhe continua com o último token escolhido
  4. Com resultado -> a tabela mostra os tokens; o foco fica onde estava
  5. Escolhe uma linha -> o detalhe mostra o token; o foco não se move
Resultado: a lista com a busca e os filtros, guardada no endereço da página
Caminhos de erro:
  - termo longo demais ou com caractere fora do formato -> erro abaixo do campo,
    aria-invalid="true", foco no campo, nenhum pedido enviado (FR7.7)
  - sem resultado -> "Nenhum token encontrado para "<termo>"." e "Limpar busca";
    o detalhe mostra "Escolha um token na lista."
  - "Limpar busca" -> campo vazio, lista sem busca, foco no campo "Buscar token"
  - a API responde 400 ou falha -> o estado de erro de hoje da lista, com a ação
    de recuperação de hoje
```

### Criar um bot PAPER a partir do token (US2.2)

```
Fluxo: do detalhe do token ao assistente
Persona: Clara (P1)
Gatilho: ativar o link "Criar bot PAPER com este token" no fim do detalhe
Passos:
  1. Ativa o link -> navega para o assistente com ?chain=&mint= do token
  2. Etapa 1 abre com Simulado e "Escolher tokens" marcados; o foco vai para o
     primeiro rádio do grupo "Modo", como em qualquer abertura do assistente
  3. Dá o "Nome do bot" e clica em "Criar rascunho" -> a etapa 2 traz o token,
     sem repetir um mint que já esteja na seleção
Resultado: um rascunho de bot PAPER com o token escolhido
Caminhos de erro:
  - sai da etapa 1 sem "Criar rascunho" -> nenhum bot é criado (FR9.3)
  - REAL desligado -> o cartão Real aparece indisponível, como hoje
```

### Entrar (US1.4)

```
Fluxo: entrar pela tela com o painel de apresentação
Persona: Clara (P1)
Gatilho: abrir /entrar
Passos:
  1. "Pular para o conteúdo" é a primeira parada do Tab e leva ao <main>
  2. Dentro do painel: "Tema escuro" (a única parada do painel)
  3. No cartão: "Conectar Phantom", depois "Termos de uso" e "Política de privacidade"
  4. "Conectar Phantom" -> o fluxo de assinatura de hoje, sem mudança
  5. Um dos links -> abre a página pública correspondente, sem sessão (FR6.2)
Resultado: a sessão começa como hoje
Caminhos de erro: os de hoje (carteira ausente, assinatura recusada, nonce
expirado), com os textos de hoje no cartão
```

### Tema

O fluxo do tema não muda: botão "Tema escuro" com texto fixo, `aria-pressed`, troca imediata, escolha no `localStorage` e aplicada antes da primeira pintura pelo `ThemeScript` (intent `261210-restyle-v2`) [Q5]. Neste intent, o botão também aparece no alto do painel da entrada, à direita da marca, e na entrada do admin, com o mesmo componente.

## Componentes

### Menu com ícones (`PrimaryNav` no web, `AdminNav` no admin)

| Campo | Valor |
|---|---|
| Componente | `PrimaryNav` (`components/shell`) e `AdminNav` (`features/layout`) |
| Descrição | os itens de navegação, cada um com o ícone do `lucide-react` antes do texto |
| Categoria | navegação |

| Estado | Descrição | Gatilho |
|---|---|---|
| padrão | ícone de 20 px e traço 1,8, texto secundário, peso 400 | carga |
| ativo | fundo e texto do item ativo (azul claro no web, cinza no admin), peso 600, `aria-current="page"` | rota atual |
| hover | fundo do chip neutro, texto principal, troca de cor de 150 ms como hoje | mouse em cima |
| foco | anel de 2 px na cor primária (grafite no admin), 2 px de afastamento | Tab |

| Item (web) | Ícone | Observação |
|---|---|---|
| Painel | `House` | — |
| Scanner | `Search` | — |
| Bots PAPER | `Bot` | — |
| P&L PAPER | `ChartLine` | — |
| Carteira do bot | `Wallet` | só com o REAL ligado; selo "REAL" à direita |
| Conta | `User` | — |

Os ícones do admin continuam os de hoje e passam ao traço 1,8 [Q1]. Cada ícone leva `aria-hidden="true"`, `className="size-5 shrink-0"` e `strokeWidth={1.8}`, que o `lucide-react` escreve como atributo do SVG, sem `style` [Q1]. O nome do link é o texto do item.

| Breakpoint | Comportamento |
|---|---|
| < 1280 px | os itens dentro do `Sheet` aberto pelo botão de menu, com os mesmos ícones e o selo |
| ≥ 1280 px | menu lateral fixo de 232 px |

### Campo "Buscar token" (scanner)

| Campo | Valor |
|---|---|
| Componente | campo do formulário de filtros do `ScannerScreen` |
| Descrição | busca pelo começo do símbolo ou pelo mint exato |
| Categoria | entrada |

| Estado | Descrição | Gatilho |
|---|---|---|
| padrão | `<input type="search">` nativo, 44 px, raio 12 px, rótulo visível "Buscar token" acima | carga |
| com valor | o termo que veio do endereço da página (`?search=`) | carga com busca |
| foco | anel de foco do tema | Tab ou clique |
| erro | borda e mensagem de erro do tema abaixo do campo, `aria-invalid="true"`, `aria-describedby` apontando para a mensagem | termo inválido ao aplicar |

| Requisito | Implementação |
|---|---|
| Nome | o rótulo visível "Buscar token" (`<label htmlFor>`); o placeholder nunca é o nome |
| Texto de ajuda | placeholder "Símbolo ou endereço", do catálogo, no lugar do "Nome ou endereço" da prancheta, porque a busca não casa por nome (desvio nº 21, decisão do fundador de 2026-12-13) [desc] |
| Teclado | Enter aplica o formulário inteiro; nada roda enquanto a pessoa digita |
| Erro | a mensagem fica abaixo do campo, ligada por `aria-describedby`; ao aplicar com erro, o foco vai para o campo |
| Atributos | `name="search"`, `autoComplete="off"`, `spellCheck={false}`; sem `maxLength`, porque os espaços das pontas são aparados antes da conferência dos 44 caracteres (FR7.2) |

### Bloco "Mais filtros"

| Estado | Descrição | Gatilho |
|---|---|---|
| fechado | botão nativo "Mais filtros" com `aria-expanded="false"` e `aria-controls` para o bloco; o bloco fica com `hidden` | carga sem valor nos 6 campos |
| aberto | `aria-expanded="true"`; o bloco aparece logo abaixo da linha, dentro do mesmo `<form>`, com Idade máxima, Volume 24h mínimo, Holders mínimo, Risco máximo, Fonte e Ordem | clique, Enter ou Espaço; ou carga com algum desses campos preenchido |

O foco fica no botão ao abrir e ao fechar; na ordem do Tab o bloco vem logo depois do botão (Q2 dos esboços). O bloco é um `div` com `role="group"` e nome acessível do catálogo, e aparece e some sem animação [Q5]. Em 360 px os 6 campos ficam numa coluna. Os campos que os testes dirigem continuam nativos.

### Tabela e detalhe do token (`ScannerTable`, `AssessmentPanel`)

| Estado | Descrição | Gatilho |
|---|---|---|
| sem escolha | "Escolha um token na lista." no detalhe | carga sem linha escolhida; busca sem resultado |
| escolhido | a linha com `aria-selected="true"` e o fundo de linha escolhida; o detalhe com h2 do token | clique ou Enter na linha, como hoje |
| carregando a lista | o detalhe continua com o último token escolhido | aplicar filtros ou busca |
| dado ausente | "desconhecido" no selo neutro em cada célula; Risco sem número quando a cobertura é insuficiente | dado `unknown` |

| Breakpoint | Comportamento |
|---|---|
| < 1280 px | o detalhe vai para baixo da tabela, na largura toda, sem acompanhar a rolagem [Q4] |
| ≥ 1280 px | o detalhe fica ao lado da tabela, com base de 20rem, e acompanha a rolagem logo abaixo do topo (`xl:sticky`) [Q4] |

Escolher uma linha não move o foco nem rola a página, nas duas larguras [Q4]. O detalhe é um `aside` com `aria-labelledby` no h2 do token e não é região viva. O seletor 1h, 4h e 1D é um grupo de botões com `aria-pressed`, como o `PeriodToggle` de hoje.

### Link "Criar bot PAPER com este token"

| Campo | Valor |
|---|---|
| Componente | `<a>` do Next (`Link`) no fim do detalhe, com o visual de botão principal |
| Descrição | abre o assistente com o token escolhido |
| Categoria | navegação |

| Estado | Descrição | Gatilho |
|---|---|---|
| padrão | pílula de 48 px, cor primária, texto 700 | detalhe com um token |
| hover | primária mais escura do tema | mouse em cima |
| foco | anel de foco do tema | Tab |
| ausente | não aparece | nenhum token escolhido |

É um link, não um botão: Enter ativa, e o leitor de tela anuncia "link". Aparece para qualquer token mostrado, inclusive com campos "desconhecido", e não classifica o token (FR9.5). Em 360 px ocupa a largura toda.

### Entrada (`LoginScreen`)

| Campo | Valor |
|---|---|
| Componente | `LoginScreen` (`features/auth`) |
| Descrição | painel "Sobre o MemeTrade" e cartão "Entrar" |
| Categoria | layout |

| Região | Estrutura |
|---|---|
| painel | `<section aria-label="Sobre o MemeTrade">` (rótulo do catálogo) com a marca, o botão "Tema escuro", a frase em `<p>`, o texto e a lista das pílulas (`<ul>`) |
| cartão | `<main id>` com o h1 "Entrar", o texto, a caixa do escudo (`ShieldCheck` com `aria-hidden`), a lista "Carteiras disponíveis" (rótulo do catálogo) e a linha dos dois links |

| Breakpoint | Comportamento |
|---|---|
| < 768 px | empilhados, painel em cima, painel compacto: padding de 24 px, frase de 28 px, texto de 15 px [Q3] |
| 768 px até caber lado a lado | empilhados, painel em cima, com os tamanhos da prancheta [Q3] |
| quando os dois cabem | lado a lado, cada bloco com base de 30rem (`flex-wrap`, `basis-[30rem] grow`) [Q3] |

A frase do painel não é um título: o único h1 da tela é "Entrar". "Conectar Phantom" fica sempre visível no cartão, sem estado escondido (FR6.4). A frase "Ao entrar, você aceita…" não aparece; os dois links ficam numa linha de apoio de 13 px, separados por "·" (desvio nº 8).

### Rodapé legal, nota do admin e abas legais do admin

- **Rodapé legal** (web e admin, telas com sessão): `<footer>` no fim do conteúdo, com a marca "MemeTrade Analytics", os links "Termos de uso" e "Política de privacidade" e "Versão aceita: N" (FR4.5, FR20.3).
- **Nota fixa do admin**: `<p id>` de 13 px logo abaixo do h1, ligado ao h1 por `aria-describedby` (FR20.2).
- **Abas das páginas legais do admin** (A16, A17): como cada aba é uma página própria, as duas ficam num `<nav>` com nome acessível do catálogo, com links e `aria-current="page"` na página atual, no visual de abas da prancheta `AdminTermos`; não usam `role="tab"`, que pediria troca de painel na mesma página. As abas do REAL do admin seguem a mesma regra. As abas de `WebRealOrdens` trocam o painel na mesma página e continuam `tablist` com `aria-selected`.

## Teclado e foco

| Tela | Ordem do Tab |
|---|---|
| Telas com sessão (web e admin) | "Pular para o conteúdo" → itens do menu (ou botão de menu abaixo de 1280 px) → topo ("Tema escuro", "Enviar feedback", "Sair") → conteúdo → rodapé legal |
| `/entrar` | "Pular para o conteúdo" → "Tema escuro" → "Conectar Phantom" → "Termos de uso" → "Política de privacidade" |
| Scanner | conteúdo: "Buscar token" → "Liquidez mínima (US$)" → "Ordenar por" → "Mais filtros" → (6 campos, se aberto) → "Aplicar" → região da tabela (`TableScroll`, `tabIndex=0`) → linhas → detalhe (seletor 1h, 4h, 1D → "Criar bot PAPER com este token") |
| Entrada do admin | "Pular para o conteúdo" → "Tema escuro" → "Conectar Phantom" → "Conectar Solflare" |

Regras de foco:
- o foco nunca se move sozinho ao escolher uma linha do scanner [Q4];
- "Limpar busca" devolve o foco ao campo "Buscar token";
- aplicar com o campo inválido leva o foco ao campo;
- "Mais filtros" mantém o foco no botão ao abrir e ao fechar;
- diálogos e o `Sheet` do menu capturam o foco, fecham com Esc e devolvem o foco ao gatilho, como hoje;
- o anel de foco é o de hoje: 2 px na cor primária (grafite no admin), 2 px de afastamento, a 3:1 nas duas paletas.

## Animações e transições

| Elemento | Movimento |
|---|---|
| Diálogo e AlertDialog | entrada e saída de 150 ms, como hoje [Q5] |
| Menu em painel (`Sheet`) | entrada de 200 ms e saída de 150 ms, como hoje [Q5] |
| Itens do menu | troca de cor de 150 ms no passar do mouse, como hoje [Q5] |
| Troca de tema | imediata [Q5] |
| "Mais filtros", estado de carga e sem resultado da busca, detalhe do token, painel da entrada | aparecem e somem sem animação [Q5] |
| Qualquer elemento com `prefers-reduced-motion: reduce` | nenhuma animação nem transição (regra de hoje no `theme.css`) [Q5] |

Nenhuma animação nova entra; as capturas do `captures` não esperam movimento.

## Assumptions & Open Questions

None.
