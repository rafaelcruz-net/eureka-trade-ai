# Perguntas de Viabilidade e Restrições

Contexto: a declaração do intent (`ideation/intent-capture/intent-statement.md`) decide refazer cada tela do `apps/web` a partir da sua prancheta e fechar cada parte com a comparação lado a lado aprovada pelo fundador. A revisão deixou em aberto a lista fechada de telas, o formato da comparação por parte e os números de referência dos testes.

## Q1. [Arquitetura] Quais pranchetas entram, e em que temas?

O canvas tem 21 pranchetas do app: Entrar, Estilo (guia de estilo), WebNav e WebTop (moldura), Main e PainelEscuro (painel), Scanner e ScannerEscuro, WebBots, WebBot, WebBotNovo, WebPnl, WebConta, WebConvite, WebNovoAceite, WebTermos, WebReal, WebRealAtivacao, WebRealModo, WebRealOrdens e WebRealSaque. A maioria traz a paleta escura no próprio arquivo, mas só o painel e o scanner têm uma prancheta escura separada.

A. As 21 pranchetas, cada tela nos dois temas: o tema claro segue a prancheta, o escuro segue a prancheta escura quando existe (painel e scanner) e, nas demais, a mesma prancheta com a paleta escura do canvas
B. Só as telas com prancheta escura separada ficam nos dois temas; as demais só no claro
C. Só as telas do PAPER; as do REAL ficam para depois
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Arquitetura] O que fazer com as regras de base do `globals.css` do app?

Elas sublinham todo link, inclusive os que parecem botões, dão margem a parágrafos, listas e tabelas, peso 700 ao negrito e borda ao `fieldset`. O admin não tem essas regras e está certo.

A. Tirar as regras de base que mudam o visual (link, margens, listas, negrito, `fieldset`, tamanhos de h2 e h3), como no admin, e cada tela recebe as classes da sua prancheta; o foco visível continua
B. Manter as regras de base e anular cada uma nas telas onde a prancheta é diferente
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q3. [Arquitetura] O kit de componentes é copiado igual nos dois apps. Como mudar o do app sem mudar o admin?

Os componentes de `src/components/ui` têm o mesmo código no app e no admin, e testes de paridade conferem isso. O admin não pode mudar.

A. Mudar o kit nos dois apps só onde o admin continua com o mesmo visual (por exemplo, tirar o sublinhado dos botões que são links, o que no admin já não aparece); onde o canvas do app pede um visual diferente do admin, o app ganha uma variante própria e o teste de paridade lista essa diferença
B. Deixar o kit do app divergir do admin e tirar o app dos testes de paridade
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Qualidade] Como é a comparação lado a lado no fim de cada parte?

Um run completo do `captures` nos dois temas leva de 1,5 a 2 h (limite de 180 min no job). A regra de adiar o `captures` para o fim valia só para o intent anterior.

A. No fim de cada parte, um run do `captures` só com as telas da parte, nos dois temas, comparado com as pranchetas e aprovado pelo fundador; no fim do intent, um run completo
B. Um run completo do `captures` no fim de cada parte
C. Só no fim do intent, como no anterior
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q5. [Qualidade] O que os testes mantêm?

A. Continuam os `data-testid`, os `id`, os papéis e a estrutura que os specs leem (um h1 por tela, tabelas com `tbody`, `tr` e `td`, diálogos com nome acessível); textos e rótulos seguem o canvas e os testes mudam junto; nenhum caso se perde contra a referência medida no commit de partida, e o piso de 80% de cobertura continua
B. Os specs de ponta a ponta não mudam; onde o canvas muda um texto lido por spec, o texto atual fica
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q6. [Arquitetura] O que fazer quando a prancheta pede algo que a CSP estrita ou as regras do projeto não permitem?

Por exemplo, estilo inline, uma fonte de fora do site ou um texto proibido.

A. A CSP e as regras do projeto continuam: o visual da prancheta é feito com classes do Tailwind e variáveis do tema, sem estilo inline e sem afrouxar a CSP; o que não der para fazer assim vai para a lista de desvios do fundador
B. Afrouxar a CSP quando a prancheta pedir
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q7. [Qualidade] Como as telas do REAL são vistas e comparadas?

O ambiente local no modo PAPER não mostra as telas do REAL.

A. Pelo `captures`, que já fotografa as telas do REAL (W15 a W20) com respostas simuladas das leituras do REAL no próprio navegador; o fundador pode também subir o ambiente local completo (`bash scripts/local-test.sh up`)
B. Só no ambiente local completo, à mão
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q8. [Produto] Há prazo ou limite de custo?

A. Sem data marcada; a publicação na AWS e os convites esperam o fim do intent; os minutos do Actions dos runs do `captures` ficam por conta do fundador
B. Há uma data limite
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
