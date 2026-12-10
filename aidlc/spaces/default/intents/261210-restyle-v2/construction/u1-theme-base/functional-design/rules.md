# Regras — U1 `u1-theme-base`

Base: `inception/units-generation/unit-of-work.md` (U1) e `unit-of-work-story-map.md`, `inception/user-stories/stories.md` (US1.1 a US1.7), `inception/requirements-analysis/requirements.md`, `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md` (C1 a C3) e `functional-design-questions.md` (Q1 a Q4).

A U1 é uma Unit de interface: não tem regra de negócio do domínio financeiro. As regras abaixo são as regras de comportamento da interface que os testes conferem.

```yaml
rules:
  - id: BR1.1
    statement: O app abre no tema claro na primeira visita e sempre que não há escolha válida guardada.
    category: policy
    applies_to: ThemeRuntime, ThemeTokens
    trigger: carga de qualquer página
    logic: IF a chave memetrade.theme não vale 'dark' THEN nenhuma classe 'dark' no <html> e vale a paleta clara
    violation: a página aparece escura sem escolha da pessoa
    source: FR1.1, FR3.2
  - id: BR1.2
    statement: As paletas clara e escura declaram o mesmo conjunto de variáveis, cada uma com o próprio color-scheme.
    category: constraint
    applies_to: ThemeTokens (theme.css)
    trigger: teste de paridade
    logic: IF uma variável existe numa paleta THEN existe na outra; color-scheme light no bloco claro e dark no escuro
    violation: o teste de paridade falha
    source: FR1.2, NFR2
  - id: BR1.3
    statement: Todo par de texto passa de 4,5:1 e toda borda de controle e anel de foco passam de 3:1, nas duas paletas, inclusive os 12 pares dos selos.
    category: constraint
    applies_to: ThemeTokens
    trigger: teste de contraste
    logic: IF um par fica abaixo do limite THEN o teste falha
    violation: o build do Jest falha
    source: NFR1
  - id: BR1.4
    statement: Nenhuma cor de tela fica fora do theme.css; a sobreposição dos diálogos usa --overlay e o ícone do app usa cores do tema ou fica neutro.
    category: constraint
    applies_to: UiKit, WebShell, telas W1 a W3
    trigger: teste de estilo e revisão das capturas
    logic: IF uma classe usa valor de cor solto (bg-[#...], bg-black/60) THEN o teste de estilo falha
    violation: cor que não acompanha o tema
    source: FR1.3
  - id: BR1.5
    statement: Uma cor do canvas reprovada no contraste é ajustada só no theme.css e listada para o fundador.
    category: policy
    applies_to: ThemeTokens
    trigger: teste de contraste reprovado
    logic: IF um par reprova THEN o ajuste fica no tema e entra na lista do resumo da Unit
    violation: ajuste espalhado em componente
    source: NFR1
  - id: BR2.1
    statement: O botão "Tema escuro" alterna o tema na hora, sem animação, e mostra o estado em aria-pressed.
    category: policy
    applies_to: ThemeToggle
    trigger: clique, Enter ou Espaço
    logic: IF tema claro THEN aplica escuro e aria-pressed=true; IF escuro THEN aplica claro e aria-pressed=false; o texto fica sempre "Tema escuro"
    violation: o estado do botão não bate com o tema da página
    source: FR2.2, FR2.4
  - id: BR2.2
    statement: A escolha é gravada só pelo ThemeRuntime na chave memetrade.theme, com os valores light ou dark; nada vai à API.
    category: constraint
    applies_to: ThemeRuntime
    trigger: troca pelo botão
    logic: grava o valor novo; IF a gravação falha THEN o tema troca na página atual, sem erro na tela, com aviso só fora de produção
    violation: escolha gravada fora do ThemeRuntime ou enviada ao servidor
    source: FR2.3
  - id: BR2.3
    statement: Outra aba aberta só segue a escolha quando carrega de novo.
    category: policy
    applies_to: ThemeRuntime
    trigger: troca numa aba com outra aba aberta
    logic: o módulo não escuta o evento storage
    violation: troca na outra aba sem recarregar
    source: FR2.5
  - id: BR2.4
    statement: O botão fica no topo das telas com sessão e no cabeçalho das telas sem sessão, alcançável pelo teclado.
    category: policy
    applies_to: WebShell
    trigger: carga da página
    logic: IF tela com sessão THEN no TopBar; ELSE no cabeçalho com a marca
    violation: tela sem o botão
    source: FR2.1
  - id: BR3.1
    statement: Com a escolha 'dark' guardada, a primeira pintura da página já é escura.
    category: policy
    applies_to: ThemeScript
    trigger: carga da página
    logic: o script do <head> roda antes da pintura e põe a classe 'dark' no <html> só quando o valor é 'dark'
    violation: piscar do claro antes do escuro
    source: FR3.1, NFR4
  - id: BR3.2
    statement: Armazenamento bloqueado, valor ausente, inválido ou ilegível deixam o tema claro, sem erro na tela.
    category: validation
    applies_to: ThemeScript, readTheme
    trigger: leitura da escolha
    logic: try/catch em volta da leitura; qualquer falha ou valor diferente de 'dark' vale 'light'
    violation: erro na tela ou tema escuro sem escolha
    source: FR3.2
  - id: BR3.3
    statement: O script leva o nonce da requisição, tem texto fixo e é o único arquivo do app com dangerouslySetInnerHTML.
    category: constraint
    applies_to: ThemeScript, ESLint, teste de guarda
    trigger: lint e teste de guarda
    logic: a exceção da react/no-danger vale só para src/lib/theme/ThemeScript.tsx; o teste compara o texto aprovado
    violation: outro arquivo com dangerouslySetInnerHTML ou texto do script mudado sem decisão
    source: FR3.3, NFR11
  - id: BR3.4
    statement: Sem nonce na requisição, o script não é emitido e o tema fica claro.
    category: validation
    applies_to: ThemeScript, layout raiz
    trigger: requisição sem x-nonce
    logic: IF nonce ausente THEN não renderiza o <script>
    violation: script sem nonce na página
    source: FR3.4, NFR3
  - id: BR3.5
    statement: A CSP do apps/web continua sem 'unsafe-inline' e nenhum pacote novo de produção entra.
    category: constraint
    applies_to: middleware.ts, package.json
    trigger: CI e spec de CSP
    logic: o spec falha em qualquer violação de CSP; o real-lint.test.ts confere a lista fechada
    violation: CSP afrouxada ou pacote novo
    source: NFR3, NFR9
  - id: BR4.1
    statement: Os textos usam Plus Jakarta Sans e os números JetBrains Mono, servidas pelo app; a Inter sai.
    category: constraint
    applies_to: layout raiz, ThemeTokens
    trigger: carga da página e theme.test.ts
    logic: --font-sans aponta para a variável da Plus Jakarta Sans
    violation: Inter ainda carregada
    source: FR4
  - id: BR4.2
    statement: O selo tem seis variantes (paper, real, success, warning, error, neutral), sem ícone, com as cores vindas de --badge-*-fg/bg do tema; o padrão é neutral.
    category: constraint
    applies_to: UiKit (badge.tsx)
    trigger: render do selo
    logic: cada variante usa só as classes do seu par; unknown usa neutral
    violation: selo com hex, com ícone ou sem par no tema
    source: FR5.1
  - id: BR4.3
    statement: Um texto de selo com símbolo que algum spec ou teste Jest lê continua igual; o caso entra na lista do fundador.
    category: policy
    applies_to: selos das telas W1 a W3 e da moldura
    trigger: troca de visual de um selo
    logic: IF um spec ou teste lê o texto THEN o texto fica; ELSE o símbolo pode sair
    violation: spec quebrado
    source: FR5.2
  - id: BR4.4
    statement: Os glifos ◆ e ◇ que ficam no texto continuam aria-hidden.
    category: constraint
    applies_to: SimulatedBadge, RealBadge
    trigger: render
    logic: o glifo fica num span aria-hidden
    violation: leitor de tela lendo o glifo
    source: FR5.3
  - id: BR4.5
    statement: As variantes de hoje viram as novas (simulated→paper, real→real, unknown→neutral, state→pelo sentido do uso), e --real passa a ser cor de texto; bg-real como fundo troca para o par do selo REAL.
    category: policy
    applies_to: usos do selo e de bg-real nos arquivos da U1
    trigger: migração da U1
    logic: tabela de troca no frontend-components.md; os demais usos trocam na Unit dona da tela
    violation: âmbar como fundo ou variante antiga
    source: FR5.1
  - id: BR5.1
    statement: A partir de 1280 px, menu lateral de 232 px fixo e topo com h1, selo do modo, "Tema escuro", "Enviar feedback", carteira e "Sair".
    category: policy
    applies_to: WebShell
    trigger: largura de 1280 px ou mais
    logic: estrutura de hoje, medidas do canvas
    violation: moldura fora do canvas
    source: FR6
  - id: BR5.2
    statement: Abaixo de 1280 px, o menu vira painel e o aviso "feita para computador" aparece com o texto e o data-testid de hoje.
    category: policy
    applies_to: WebShell, DesktopOnlyNotice
    trigger: largura abaixo de 1280 px
    logic: estrutura de hoje com as cores de aviso do tema
    violation: aviso ou painel quebrados
    source: FR10
  - id: BR5.3
    statement: Nenhum componente do kit usa style=, gera <style> sem nonce, tem texto próprio ou difere entre os apps.
    category: constraint
    applies_to: UiKit
    trigger: ESLint e testes do kit
    logic: regras react/forbid-*-props; teste de paridade do kit
    violation: lint ou teste falha
    source: NFR10, NFR13
  - id: BR5.4
    statement: Todo controle tem foco visível com anel de 2 px na cor --ring e 2 px de afastamento, nas duas paletas.
    category: constraint
    applies_to: UiKit, WebShell
    trigger: foco pelo teclado
    logic: classe de foco do kit; contraste do anel a 3:1
    violation: foco invisível
    source: NFR8
  - id: BR6.1
    statement: W1, W2 e W3 seguem o canvas nos dois temas, com o mesmo h1, as mesmas seções e a mesma ordem.
    category: policy
    applies_to: WebPaperScreens (W1 a W3)
    trigger: render das telas
    logic: pranchetas Entrar, Main, PainelEscuro, Scanner e ScannerEscuro
    violation: tela fora do canvas ou estrutura mudada
    source: FR7.1, FR9
  - id: BR6.2
    statement: Todos os specs que o verify.sh roda continuam verdes sem mudança.
    category: constraint
    applies_to: telas e moldura da U1
    trigger: verify.sh e CI
    logic: textos, data-testid, ids, papéis e estrutura lidos pelos specs não mudam
    violation: spec vermelho
    source: NFR5
  - id: BR6.3
    statement: Dado de mercado ausente continua unknown, nunca zero, agora no selo neutral.
    category: constraint
    applies_to: scanner (W3), painel (W2)
    trigger: render de valor ausente
    logic: IF o valor é unknown THEN mostra o texto de hoje no selo neutral
    violation: zero no lugar de unknown
    source: FR5.1, FR9
  - id: BR6.4
    statement: Carregando, vazio, erro e não encontrado seguem o guia de estilo nos dois temas e continuam distintos.
    category: policy
    applies_to: W1 a W3
    trigger: estado da tela
    logic: estrutura, texto e data-testid de hoje com o visual do guia
    violation: estados confundidos
    source: FR10
  - id: BR6.5
    statement: Em 360 px nada rola para o lado nos dois temas; tabelas largas rolam dentro da própria região.
    category: constraint
    applies_to: W1 a W3, moldura
    trigger: specs de largura e capturas em 360 px
    logic: TableScroll continua nas tabelas largas
    violation: rolagem lateral da página
    source: NFR7
  - id: BR7.1
    statement: O workflow captures fotografa todas as telas dos dois apps nos dois temas, em 1280 e 360 px, nos três motores, num só run.
    category: policy
    applies_to: apps/web/e2e-captures
    trigger: fim da parte
    logic: a suíte percorre cada tela uma vez por tema
    violation: tela ou tema sem captura
    source: NFR12
  - id: BR7.2
    statement: O run das capturas termina dentro do limite de 180 minutos; se passar, o caso vai ao fundador antes de dividir o run.
    category: policy
    applies_to: workflow captures
    trigger: fim do run
    logic: o limite é do captures.yml, que o fundador altera
    violation: run interrompido sem aviso
    source: NFR12
  - id: BR7.3
    statement: A aprovação do fundador sobre as capturas é o critério de saída da parte; uma tela quebrada volta para correção.
    category: policy
    applies_to: ponto de controle da U1
    trigger: revisão das capturas
    logic: IF o fundador reprova uma tela THEN ela volta antes da parte seguinte
    violation: parte fechada sem aprovação
    source: NFR12
```

## Resumo

| Grupo | Regras | Assunto |
|---|---|---|
| BR1 | BR1.1 a BR1.5 | paletas, contraste e cor só do tema |
| BR2 | BR2.1 a BR2.4 | botão e escolha guardada |
| BR3 | BR3.1 a BR3.5 | script do tema, nonce e CSP |
| BR4 | BR4.1 a BR4.5 | fontes e selo |
| BR5 | BR5.1 a BR5.4 | moldura e kit |
| BR6 | BR6.1 a BR6.5 | telas W1 a W3 |
| BR7 | BR7.1 a BR7.3 | capturas e aprovação |

## Assumptions & Open Questions

None.
