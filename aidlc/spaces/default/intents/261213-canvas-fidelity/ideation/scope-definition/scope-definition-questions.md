# Scope Definition — Perguntas

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

Base: `ideation/intent-capture/intent-statement.md` e `intent-capture-questions.md` (Q1 a Q8 da captura, todas com A), `ideation/feasibility/feasibility-assessment.md`, `constraint-register.md`, `raid-log.md`, `feasibility-questions.md` (Q1 a Q6 da viabilidade, todas com A) e `investigation-notes.md`, no commit de partida `0367a99` [desc] [scope].

**Já decidido nas etapas anteriores (não é perguntado de novo):**

- **Régua:** todas as telas dos dois apps ficam iguais à sua prancheta do canvas, inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes (Q1, Q2 e Q8 da captura) [desc].
- **Funções novas:** entram a busca de token, no servidor, e o botão "Criar bot PAPER com este token", só no app. O intervalo de 5 min fica de fora (Q3 da captura; Q1 da viabilidade).
- **Fora do intent:** "Variação 24h" no "Ordenar por", "Conta criada em" e a coluna "Decisão" (Q2 da viabilidade). Também ficam fora qualquer regra de negócio nova além da busca e do botão, pacote novo de produção, CSP afrouxada, `style`, soma de PAPER e REAL, promessa de lucro, dados de exemplo do canvas como texto real e implantação (Q6 da captura).
- **Cinco partes, nesta ordem:**
  1. base comum nos dois apps, que é o esqueleto;
  2. scanner e painel, com a busca e o botão;
  3. o resto do PAPER;
  4. as 5 telas do REAL do web;
  5. o admin.

  A parte 1 vem antes das outras porque todas usam a moldura, as fontes e o login dela (Q6 da viabilidade).
- **Prova de cada parte:** CI verde no commit, um run do `captures` nos dois temas e a comparação lado a lado das suas pranchetas. Há mais um run do `captures` antes da publicação (Q8 da captura; Q6 da viabilidade).
- **Prazo:** nenhuma parte tem data própria. Tudo fica pronto antes da publicação na AWS e dos convites, que esperam o fim do intent (Q1 da captura).
- **Lista de desvios do fundador:** 20 itens, no `feasibility-assessment.md`.
- **Base de casos:** 110 casos em 31 arquivos no `verify.sh`, no commit `0367a99`.

## Q1. [Prioridade] O que é obrigatório (Must) e o que pode esperar?

A. As cinco partes são Must. A régua é "exatamente igual" para os dois apps, e a publicação espera o intent inteiro. Ficam como Won't neste intent o intervalo de 5 min, "Variação 24h", "Conta criada em" e a coluna "Decisão". Não há Should nem Could: o que não era necessário já ficou fora nas etapas anteriores (Recommended)
B. Must: partes 1, 2 e 3, que é o que os convidados veem na primeira leva, só PAPER. Should: partes 4 (as telas do REAL, que os convidados só veem depois do rollout do REAL) e 5 (o admin, que só o fundador usa). A publicação pode sair sem as partes 4 e 5. Isso muda a Q1 da captura, que pedia tudo antes da publicação
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Pronto] Quando uma parte está pronta?

A. Uma parte está pronta quando:
   - o run do `ci` do commit está verde (jobs `smoke` e `e2e`), com a árvore limpa fora dos registros do AI-DLC e o commit no remoto;
   - o `verify.sh` tem pelo menos os 110 casos da base, sem caso apagado, e a cobertura fica em pelo menos 80% em cada app e no backend;
   - cada teste ajustado está listado no resumo da Unit;
   - a comparação lado a lado das pranchetas da parte termina vazia ou só com desvios da lista do fundador;
   - o fundador aprovou o run do `captures` da parte nos dois temas.

   Na parte 2, também entra o código do cenário de carga ampliado com a busca, com o seu teste `node:test`, e o texto pronto para o fundador pôr no `load-test.yml`. O run verde do cenário fica para a publicação, porque depende do fundador (I-01) (Recommended)
B. O mesmo de A, mas a parte 2 só fica pronta com o run verde do `load-test` do scanner no SHA dela. Isso trava as partes 3 a 5 até o fundador pôr o cenário no workflow
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q3. [Desvios] Os dois desvios que a viabilidade acrescentou entram na lista?

A viabilidade pôs na lista dois desvios que a captura não listou um a um:

- **nº 5, P&L:** a prancheta mostra só o PAPER. A tela mantém os dois blocos, PAPER e REAL, sem soma, pela regra da visão única;
- **nº 9, scanner:** a prancheta tem 3 filtros e não mostra Holders, Idade e Risco. A tela mostra os 3 filtros à vista e os outros 5 em "Mais filtros", e Holders, Idade e Risco aparecem no detalhe fixo do token.

A. Os dois entram como estão, e a lista fica com 20 desvios. Ela é fechada: uma diferença nova que a comparação ache volta ao fundador como pergunta antes do código, e só entra na lista com a decisão dele (Recommended)
B. O nº 9 entra. No nº 5, a tela de P&L segue a prancheta só com o PAPER, e o bloco REAL vai para uma tela própria. Isso muda a regra da visão única e pede decisão registrada do fundador
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Revisão] O que acontece se a revisão visual de uma parte reprovar?

A. A parte não fecha e a seguinte não começa. As correções entram em commits da mesma parte, e um novo run do `captures` volta ao fundador. Se ele preferir aceitar uma diferença em vez de corrigi-la, ela entra na lista de desvios com a decisão dele. Uma cor reprovada no contraste é ajustada no arquivo de tema e também vai a ele (Recommended)
B. A parte seguinte começa logo. As correções entram junto com ela e são conferidas no `captures` dela. Há menos runs, mas uma diferença pode passar por mais de uma parte
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q5. [Dependências] O que fazer com as pendências do fundador que este intent usa?

Três itens dependem do fundador:

- subir o `timeout-minutes` do `captures.yml` de 90 para 180 (I-03, D-02);
- pôr o cenário do scanner no `load-test.yml` (I-01, D-01);
- explicar a diferença entre os 125 casos do `team.md` e os 110 medidos agora (I-04).

A. O limite de 180 minutos é pré-requisito do fim da parte 1, porque o primeiro run do `captures` vem dela. O cenário no `load-test.yml` é pré-requisito só da publicação. A diferença de 125 para 110 é explicada na parte 1, antes de a prática do `team.md` ganhar a referência nova; até lá vale a medida de 110 (Recommended)
B. Os três são pré-requisito do início da parte 1
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **Prioridade:** as cinco partes são Must, e a publicação espera o intent inteiro. São Won't neste intent: o intervalo de 5 min, "Variação 24h", "Conta criada em" e a coluna "Decisão". Não há Should nem Could.
- **Pronto por parte:**
  - CI verde no commit, com a árvore limpa e o commit no remoto;
  - pelo menos 110 casos no `verify.sh`, sem caso apagado;
  - cobertura de pelo menos 80%;
  - cada teste ajustado listado no resumo da Unit;
  - a comparação lado a lado vazia ou só com desvios da lista;
  - o run do `captures` da parte aprovado pelo fundador.

  Na parte 2 entra também o cenário de carga ampliado com a busca, com o seu `node:test` e o texto pronto do `load-test.yml`. O run verde do cenário fica para a publicação.
- **Desvios:** o nº 5 (P&L com os blocos PAPER e REAL) e o nº 9 ("Mais filtros", com Holders, Idade e Risco no detalhe) entram na lista. A lista fica fechada em 20 itens, e qualquer diferença nova volta ao fundador como pergunta antes do código.
- **Revisão reprovada:** a parte não fecha, e a seguinte não começa. As correções entram em commits da mesma parte, com um novo `captures`. Uma diferença que o fundador aceite entra na lista com a decisão dele.
- **Pendências do fundador:**
  - o limite de 180 minutos do `captures` é pré-requisito do fim da parte 1;
  - o cenário no `load-test.yml` só é pré-requisito da publicação;
  - a diferença de 125 para 110 casos é explicada na parte 1, e até lá vale a medida de 110.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
