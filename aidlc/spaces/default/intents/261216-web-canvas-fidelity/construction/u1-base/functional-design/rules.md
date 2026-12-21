# Regras da U1 (u1-base)

Entradas: `inception/units-generation/unit-of-work.md`, `inception/user-stories/stories.md` (US1.1 a US1.6), `inception/requirements-analysis/requirements.md`, `inception/domain-design/components.md` e `inception/contract-design/contract-summary.md`, mais as respostas de `functional-design-questions.md`. Regras de interface: cada uma diz o que a tela ou o teste confere.

```yaml
rules:
  - id: BR1.1
    statement: O globals.css do app traz só a entrada do Tailwind, o tema e a base de html, body, :focus-visible e h1 (só peso 700 e o espaçamento do título).
    category: constraint
    applies_to: apps/web/src/app/globals.css
    trigger: build e teste de estilos
    logic: IF existir regra de elemento para a, p, dl, dd, ul, ol, table, th, strong, b, h2, h3, select, textarea, fieldset ou fieldset label, ou a regra do h1 tiver tamanho, altura de linha ou margem THEN o teste de estilos falha
    violation: teste de estilos vermelho
    source: FR1.1
  - id: BR1.2
    statement: Link com aparência de botão nunca é sublinhado; link de texto usa a cor de link e o sublinhado.
    category: constraint
    applies_to: buttonVariants e links de texto
    trigger: renderização
    logic: IF um Link usa buttonVariants THEN tem no-underline; IF é link de texto THEN usa text-link, underline e hover na cor de hover do link
    violation: teste do botão e spec da fatia vermelhos
    source: FR1.3
  - id: BR1.3
    statement: O tema traz os valores do canvas nas duas paletas, e toda variável nova entra igual no tema do admin.
    category: constraint
    applies_to: apps/web/src/app/theme.css e apps/admin/src/app/theme.css
    trigger: teste de tema e de paridade
    logic: IF uma variável nova existe só num dos apps THEN o teste de paridade falha; IF uma variável usada pelo admin muda de valor THEN o teste de paridade falha
    violation: teste de tema vermelho
    source: FR1.2, NFR2
  - id: BR1.4
    statement: Os campos e botões do kit do app usam a borda do canvas (--btn-border, #D5D9E2 claro, #33363D escuro); --input continua no kit compartilhado e no admin; o anel de foco mantém contraste de 3:1.
    category: constraint
    applies_to: kit do app (campo, botão secundário, Tema escuro)
    trigger: teste de contraste
    logic: IF o anel de foco não atinge 3:1 nas duas paletas THEN o teste de contraste falha; a borda de campo do kit do app não tem exigência de 3:1 (decisão do fundador)
    violation: teste de contraste vermelho
    source: FR1.2, NFR3
  - id: BR1.5
    statement: O kit compartilhado não muda; os componentes no visual do canvas ficam em arquivos só do app, em src/components/ui/canvas/, listados na paridade do admin.
    category: constraint
    applies_to: apps/web/src/components/ui
    trigger: teste de paridade do admin
    logic: IF um arquivo compartilhado difere entre os apps THEN a paridade falha; IF um arquivo só do app está fora da lista fechada THEN a paridade falha
    violation: teste de paridade vermelho
    source: FR1.4, NFR2
  - id: BR1.6
    statement: A Plus Jakarta Sans 500 é servida pelo app a partir de arquivo WOFF2 local; o admin tem a cópia e não carrega o peso.
    category: constraint
    applies_to: fontes dos dois apps
    trigger: teste de fontes
    logic: IF faltar o arquivo, a licença ou a cópia no admin, ou a soma passar de 122880 bytes THEN o teste de fontes falha
    violation: teste de fontes vermelho
    source: FR1.5, NFR9
  - id: BR1.7
    statement: O menu e o topo seguem WebNav e WebTop, e o item "Carteira do bot" aparece sempre.
    category: policy
    applies_to: moldura
    trigger: renderização da moldura
    logic: IF a moldura é mostrada THEN o menu tem os seis itens com o selo REAL na Carteira do bot, e o topo tem o h1 com o selo do modo da tela e as quatro ações
    violation: teste da moldura vermelho
    source: FR2.1, FR2.2, FR2.3
  - id: BR1.11
    statement: O topo mostra o selo da prancheta de cada tela.
    category: policy
    applies_to: moldura de todas as telas com login
    trigger: renderização do topo
    logic: IF painel THEN PAPER e REAL lado a lado; IF bots, novo bot, bot ou P&L THEN "MODO PAPER (simulado)"; IF tela do REAL THEN "REAL"; IF scanner ou conta THEN nenhum selo
    violation: teste da moldura vermelho
    source: FR2.3
  - id: BR1.8
    statement: A entrada segue Entrar, com a frase de aceite só informativa; o login não registra aceite.
    category: policy
    applies_to: /entrar
    trigger: renderização e login
    logic: IF a entrada é mostrada THEN traz "Ao entrar, você aceita os Termos de uso e a Política de privacidade." com os dois links; IF o login termina THEN nenhum aceite é gravado
    violation: teste da entrada ou spec da fatia vermelhos
    source: FR3.1, FR3.2, FR3.3
  - id: BR1.9
    statement: A suíte do captures aceita a lista de telas e grava no registro do intent; o run da U1 é completo.
    category: policy
    applies_to: apps/web/e2e-captures
    trigger: run do captures
    logic: IF CAPTURE_SCREENS tem nomes THEN só essas capturas rodam; IF um nome não existe THEN o run falha antes de começar; IF vazio THEN todas
    violation: run do captures falha
    source: FR10.1, FR10.2
  - id: BR1.10
    statement: Cada parte fecha com a tabela por tela, a lista de conferência e a contagem de casos sem perda.
    category: policy
    applies_to: resumo da Unit
    trigger: fim da Unit
    logic: IF faltar a tabela, a comparação aprovada ou a contagem THEN a Unit não fecha
    violation: ponto de controle recusado
    source: FR10.3, FR10.4, NFR5
```

## Resumo

| Regra | Assunto |
|---|---|
| BR1.1 | Base mínima do globals.css |
| BR1.2 | Links e botões sem sublinhado |
| BR1.3 | Tema com os valores do canvas e paridade |
| BR1.4 | Borda do canvas; foco com 3:1 |
| BR1.5 | Kit e variantes só do app |
| BR1.6 | Plus Jakarta Sans 500 |
| BR1.7 | Menu e topo |
| BR1.8 | Entrada e frase de aceite |
| BR1.9 | Filtro do captures |
| BR1.10 | Fechamento da parte |
| BR1.11 | Selo do topo por tela |
