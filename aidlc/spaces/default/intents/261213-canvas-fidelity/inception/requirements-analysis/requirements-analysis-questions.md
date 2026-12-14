# Análise de requisitos — Perguntas

Base: a descrição inicial do intent [desc], o escopo `mvp` [scope], `ideation/intent-capture/intent-statement.md`, `ideation/feasibility/constraint-register.md`, `raid-log.md`, `feasibility-assessment.md` e `investigation-notes.md`, `ideation/scope-definition/scope-document.md` e `intent-backlog.md`, `ideation/rough-mockups/wireframes.md` e `user-flow.md`, `inception/practices-discovery/team-practices.md`, `inception/reverse-engineering/developer-scan.md` e a base de conhecimento do código (`aidlc/spaces/default/codekb/eureka-trader-ai/`, seções de 2026-12-13), no commit de partida `0367a99`.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As perguntas das etapas anteriores são citadas no texto como "Qn da captura" (`ideation/intent-capture/intent-capture-questions.md`), "Qn da viabilidade" (`ideation/feasibility/feasibility-questions.md`), "Qn do escopo" (`ideation/scope-definition/scope-definition-questions.md`) e "Qn dos esboços" (`ideation/rough-mockups/rough-mockups-questions.md`), todas respondidas e com o resumo confirmado. Restrições, riscos e dependências (C-xx, R-xx, I-xx, D-xx): `ideation/feasibility/constraint-register.md` e `raid-log.md`.

## Assumptions & Open Questions

None.

## Já decidido

Estas decisões vêm das etapas anteriores e não voltam a ser perguntadas:

- **Régua:** cada tela dos dois apps fica igual à sua prancheta do canvas, inclusive nos textos que os specs e os testes Jest leem, que mudam junto com os testes; uma diferença só fica se estiver na lista fechada de 20 desvios do fundador (`feasibility-assessment.md`), e uma diferença nova volta ao fundador antes do código (Q2 e Q8 da captura; C-14; R-05) [desc].
- **Entrega:** cinco partes, B1 a B5, nesta ordem, com o critério de pronto comum: CI verde no commit, pelo menos os 110 casos do `verify.sh` sem caso apagado, cobertura de 80%, testes ajustados listados no resumo da Unit, comparação lado a lado vazia ou só com desvios da lista e o run do `captures` nos dois temas aprovado pelo fundador (Q1 e Q2 do escopo) [scope].
- **Funções novas:** a busca de token no servidor, como parâmetro novo da lista do scanner (começo do símbolo ou mint exato), com contrato, tipos gerados e os testes obrigatórios por risco do `team.md`; o botão "Criar bot PAPER com este token", só no app (Q3 da captura; Q1 da viabilidade; C-08, C-09) [desc].
- **Fora:** o intervalo de 5 min, "Variação 24h" no "Ordenar por", "Conta criada em", a coluna "Decisão", qualquer outra mudança no servidor, pacote novo, CSP afrouxada, atributo `style`, soma de PAPER e REAL, a frase "Ao entrar, você aceita…" e a implantação (Q3, Q6 e Q7 da captura; C-02, C-03, C-10, C-11, C-20, C-23) [desc].
- **Comportamento da busca na tela:** roda no "Aplicar" ou no Enter, nunca enquanto a pessoa digita; durante a carga, "Carregando a lista…" com `aria-live="polite"`; sem resultado, "Nenhum token encontrado para "<termo>"." e "Limpar busca", que devolve o foco ao campo, e o detalhe mostra "Escolha um token na lista." (Q3 dos esboços).
- **Botão do detalhe:** é um link para o assistente com `?chain=&mint=`; abre a etapa 1 com Simulado e "Escolher tokens" marcados; a pessoa dá o nome e cria o rascunho, e a etapa 2 já traz o token; com o REAL desligado, o modo Real aparece indisponível (decisão do fundador de 2026-12-13, Q5 dos esboços). O assistente de hoje já não repete na seleção um mint que já está nela (`BotWizard.tsx`).
- **Acessibilidade e contraste:** teclado em toda ação, foco visível, rótulos visíveis, cor sempre com texto, 4,5:1 no texto e 3:1 em bordas e anéis, nas duas paletas; um h1 por tela, no topo; nenhuma tela rola para o lado em 360 px; cor reprovada é ajustada no arquivo de tema e vai ao fundador (`wireframes.md`; R-03; `team.md`, "Contraste nos dois temas").
- **Carga:** a busca entra no cenário de carga do scanner (o `charts` de `scripts/load/`, ampliado na B2), e a publicação exige um run verde dele no mesmo SHA (Q1 da viabilidade; R-01; C-20).

As perguntas abaixo tratam só do que ainda falta para que os requisitos tenham critério de aceite verificável.

## Q1. [Critério de aceite] Na comparação lado a lado de uma prancheta com a tela do app, o que conta como "igual"?

As pranchetas são de computador (1280 px) e mostram dados de exemplo; em 360 px não há prancheta. Sem um critério escrito, cada comparação depende de julgamento e o requisito de "exatamente igual" não tem como ser aprovado ou reprovado de forma objetiva.

A. Uma lista de conferência por prancheta, na captura de 1280 px de cada tema: (1) textos, rótulos, links e títulos iguais letra por letra, exceto os dados de exemplo e os marcadores entre colchetes do canvas (C-12); (2) os mesmos elementos, na mesma ordem e hierarquia (h1, h2, regiões, colunas e botões); (3) cada cor vindo do mesmo papel do tema que a prancheta usa, sem cor solta; (4) a mesma família, peso e tamanho de fonte; (5) espaçamentos, larguras e alturas dentro de ±4 px do canvas. Em 360 px conferem-se só os itens 1, 2 e 3 e a ausência de rolagem lateral. Cada item reprovado vira uma linha da lista de diferenças, que precisa terminar vazia ou só com desvios da lista do fundador (Recomendada: dá um critério de aprovado ou reprovado para cada prancheta sem ferramenta nova nem pacote)
B. A mesma lista de A, mas com tolerância zero nos espaçamentos (igual ao pixel do canvas)
C. Uma comparação automática de imagens entre a prancheta e a captura, com um limite de diferença em porcentagem de pixels (exige ferramenta nova na CI, que só o fundador muda)
D. Sem lista: a aprovação visual do fundador sobre as capturas é o único critério
X. Other (please specify)

[Answer]: A

## Q2. [Busca] Qual é o formato do termo de busca e como ele casa com os tokens?

A prancheta só mostra o campo "Buscar token". No banco, o símbolo tem até 32 caracteres e o mint até 44 (Base58, que diferencia maiúsculas). A recusa de um termo fora do formato com 400 no `ProblemDetail` já é teste obrigatório; falta dizer qual é o formato.

A. O termo é aparado nas pontas e tem de 1 a 44 caracteres, só letras e dígitos ASCII e os sinais `$`, `.`, `_` e `-`. Ele casa com o começo do símbolo sem diferenciar maiúsculas e minúsculas; quando tem de 32 a 44 caracteres e todos são Base58, casa também com o mint exato, diferenciando maiúsculas. A busca se soma aos demais filtros (todos valem juntos), fica no endereço da página como os filtros e entra na chave do cursor. Token com símbolo `unknown` nunca casa pelo símbolo. Termo fora do formato: o app mostra o erro junto do campo, com texto do catálogo, e não envia; a API responde 400 no `ProblemDetail` de hoje se receber (Recomendada: cobre símbolo e mint com um formato simples de testar e sem caractere que precise de tratamento especial na consulta)
B. Como A, mas com no mínimo 2 caracteres, para evitar uma busca de uma letra que devolve boa parte da lista
C. Como A, mas o símbolo também diferencia maiúsculas e minúsculas
D. Como A, mas aceitando qualquer caractere imprimível (inclusive acentos e emojis que aparecem em símbolos de memecoin)
X. Other (please specify)

[Answer]: A

## Q3. [Botão] Como o "Criar bot PAPER com este token" se comporta nos casos que os esboços não cobrem?

Os casos em aberto: a pessoa já tem um rascunho por terminar (ou o assistente aberto em outra aba); a pessoa sai da etapa 1 sem criar o rascunho; o token do detalhe tem campos "desconhecido".

A. O botão sempre abre um assistente novo; rascunhos que já existem e o assistente aberto em outra aba não mudam. Se a pessoa sair da etapa 1 sem clicar em "Criar rascunho", nada é criado. O token entra uma vez só na seleção, como o assistente já faz. O botão aparece para qualquer token mostrado no detalhe, inclusive com campos "desconhecido": ele não classifica o token, e a etapa 2 mostra "desconhecido" onde faltar dado (Recomendada: segue o comportamento atual do assistente, sem servidor novo e sem estado novo no app)
B. Como A, mas se houver um rascunho PAPER por terminar, o app pergunta se a pessoa quer acrescentar o token a ele ou criar um bot novo
C. Como A, mas o botão fica desativado, com uma explicação, quando o token tem algum campo "desconhecido"
X. Other (please specify)

[Answer]: A

## Q4. [Desempenho] Qual é a meta de tempo da lista do scanner com a busca?

A publicação exige um run verde do cenário de carga do scanner ampliado com a busca, mas o cenário precisa de números para ser verde ou vermelho. O cenário `charts` de hoje usa 20 pessoas, p95 de até 1 s e contêiner abaixo de 900 MB. A coluna `symbol` não tem índice, e este intent não cria tabela nem migração.

A. Os mesmos números do cenário `charts`: 20 pessoas ao mesmo tempo, p95 de até 1 s na lista com busca (mistura de começo de símbolo e mint exato, com e sem os demais filtros) e contêiner abaixo de 900 MB; o relatório registra as pausas do GC e o heap usado, sem portão. Se a meta não passar, a decisão (por exemplo, um índice, que exigiria migração) volta ao fundador com os números medidos (Recomendada: mantém uma meta só para a lista do scanner e não abre migração sem necessidade comprovada)
B. Meta mais apertada para a busca: p95 de até 500 ms, com os demais números de A
C. Sem meta numérica própria: basta a lista com busca não piorar o p95 medido hoje pelo cenário `charts` em mais de 20%
X. Other (please specify)

[Answer]: A

## Q5. [Acessibilidade] Os testes de teclado de hoje contam paradas do Tab (`keyboard.spec.ts`: 10 até conectar e 30 até o primeiro valor do scanner; `LoginScreen.test.tsx`: um Tab do h1 ao botão). A moldura e o login novos mudam esses caminhos. Qual é o critério de aceite?

A. Os testes passam a esperar o número do caminho novo, medido na B1, e o "Pular para o conteúdo" continua sendo a primeira parada do Tab nos dois apps. Se um número novo passar do de hoje, a diferença vai ao fundador como linha da comparação lado a lado da B1, com o caminho medido; cada ajuste é listado no resumo da Unit (Recomendada: segue a prática de teste que muda junto com um canvas aprovado e deixa visível ao fundador qualquer caminho mais longo)
B. Os números de hoje são teto: o caminho novo não pode ser mais longo; se o canvas exigir mais paradas, o layout muda até caber
C. Os testes passam a esperar o número novo, sem teto e sem levar ao fundador
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **"Igual" na comparação lado a lado:** cada prancheta tem uma lista de conferência na captura de 1280 px de cada tema.
  1. Textos, rótulos, links e títulos iguais letra por letra, menos os dados de exemplo e os marcadores.
  2. Os mesmos elementos, na mesma ordem e na mesma hierarquia.
  3. Cada cor vinda do mesmo papel do tema.
  4. A mesma família, o mesmo peso e o mesmo tamanho de fonte.
  5. Espaçamentos, larguras e alturas dentro de ±4 px.

  Em 360 px conferem-se só os itens 1 a 3 e a falta de rolagem lateral. A lista de diferenças termina vazia ou só com desvios da lista do fundador.
- **Busca:**
  - o termo é aparado nas pontas e tem de 1 a 44 caracteres, só ASCII alfanumérico mais `$ . _ -`;
  - casa com o começo do símbolo sem diferenciar maiúsculas;
  - com 32 a 44 caracteres Base58, casa também com o mint exato, diferenciando maiúsculas;
  - soma com os demais filtros, fica no endereço e entra no cursor;
  - um símbolo `unknown` nunca casa;
  - fora do formato, o app mostra o erro junto do campo e não envia, e a API responde 400 em `ProblemDetail`.
- **Botão "Criar bot PAPER com este token":**
  - sempre abre um assistente novo, sem mudar rascunhos que já existem;
  - nada é criado sem "Criar rascunho";
  - o token entra uma vez só na seleção;
  - o botão aparece mesmo com campos "desconhecido".
- **Desempenho da lista com busca:** 20 pessoas, p95 de até 1 s e contêiner abaixo de 900 MB, com GC e heap só no relatório. Se a meta falhar, a decisão do índice (e da migração) volta ao fundador com os números.
- **Teclado:**
  - os testes passam a esperar o número de paradas do caminho novo, medido na B1;
  - "Pular para o conteúdo" continua sendo a primeira parada nos dois apps;
  - um número maior que o de hoje vai ao fundador como linha da comparação da B1, e cada ajuste é listado no resumo.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
