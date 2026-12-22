# Telas refinadas: perguntas

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- Canvas `docs/design/site-comercial/canvas/Main.dc.html` (pranchetas "Site · tema claro" e "Site · tema escuro", 1440 px), `wireframes.md` e `user-flow.md` (estágio `rough-mockups/`), `stories.md` (estágio `user-stories/`), `requirements.md` (estágio `requirements-analysis/`) e `team-practices.md` (estágio `practices-discovery/`).
- Tema do app: `apps/web/src/app/theme.css`.

## Contexto

- As cores do canvas são quase todas as do tema do app. O canvas tem a mais a faixa escura da seção de segurança (`band`, `bandText`, `bandText2`, `bandLine`, `bandAccent`), o fundo das etiquetas (`chip`) e o fundo da chamada principal no tema escuro.
- O acordeão de perguntas do canvas deixa uma pergunta aberta por vez, e a primeira começa aberta.
- A prévia do app na chamada principal mostra números fictícios.
- O resumo de visitas da "Lista de espera" (US5.2) não está desenhado nos esboços.

## Q1. [Design] Onde ficam as cores que só o site usa?

A. Num arquivo de tema só do site, ao lado da cópia do `theme.css` do app. A cópia continua igual à do app, linha a linha, e o teste de paridade compara só ela (Recomendado)
B. As variáveis novas entram no `theme.css` dos três apps, para os arquivos continuarem iguais
C. A cópia do `theme.css` do site ganha as variáveis novas, e o teste de paridade lista essas linhas como diferenças aceitas
X. Other (please specify)

[Answer]: A

## Q2. [Design] Como funciona o acordeão de perguntas?

A. Com o elemento nativo de detalhes do HTML: funciona sem JavaScript e sem script novo na CSP, a primeira pergunta começa aberta e mais de uma pode ficar aberta ao mesmo tempo, o que é um desvio do canvas registrado para a sua aprovação (Recomendado)
B. Como no canvas, uma pergunta aberta por vez, com um botão e um script do site. Sem JavaScript, todas as respostas aparecem abertas
X. Other (please specify)

[Answer]: B

## Q3. [Design] Como o leitor de tela trata a prévia do app?

A. Como uma imagem só: o leitor anuncia "Prévia do app, exemplo ilustrativo" e não lê os números fictícios, que ficam escondidos dele. O rótulo visível "Exemplo ilustrativo" continua (Recomendado)
B. Como conteúdo legível: o leitor lê a tabela fictícia, precedida do rótulo "Exemplo ilustrativo"
X. Other (please specify)

[Answer]: A

## Q4. [Design] Como é o resumo de visitas no topo da "Lista de espera"?

A. Uma tabela pequena com uma linha por período (Hoje, Últimos 7 dias, Últimos 28 dias) e as colunas Visitas, Pedidos e Conversão, com a nota de número indicativo e dias em UTC embaixo. Usa a tabela do kit do admin e cabe em 360 px (Recomendado)
B. Três cartões lado a lado, um por período, que empilham em 360 px
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- As cores que só o site usa (faixa de segurança, fundo das etiquetas, fundo da chamada principal no tema escuro) ficam num arquivo de tema só do site; a cópia do `theme.css` continua igual à do app, e o teste de paridade compara só ela [Q1].
- O acordeão de perguntas segue o canvas: uma pergunta aberta por vez, a primeira aberta, com botão e `aria-expanded`, por um script do próprio site servido como arquivo da mesma origem (ou pelo hash da CSP); sem JavaScript, todas as respostas aparecem abertas [Q2].
- A prévia do app é anunciada como uma imagem só, "Prévia do app, exemplo ilustrativo"; os números fictícios ficam escondidos do leitor de tela, e o rótulo visível "Exemplo ilustrativo" continua [Q3].
- O resumo de visitas no topo da "Lista de espera" é uma tabela pequena do kit do admin: Hoje, Últimos 7 dias e Últimos 28 dias, com Visitas, Pedidos e Conversão, e a nota de número indicativo e dias em UTC embaixo [Q4].

- Looks correct
- Request changes

[Answer]: Looks correct
