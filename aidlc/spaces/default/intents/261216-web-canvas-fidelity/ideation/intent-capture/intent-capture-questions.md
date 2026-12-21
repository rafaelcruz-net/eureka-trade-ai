# Perguntas da Captura do Intent

## Sources

- [desc] Initial description: "As telas do apps/web estão bem diferentes do protótipo aprovado (canvas em docs/design/reestilizacao-v2/canvas/*.dc.html: Main, Entrar, Estilo, Scanner, ScannerEscuro, PainelEscuro, WebNav, WebBots, WebBot, WebBotNovo, WebPnl, WebConta, WebConvite, WebNovoAceite e as telas WebReal*): os links, as fontes e os quadros (cartões e layout) não seguem o canvas. O app precisa seguir o canvas de forma fiel, tela por tela, nos dois temas. O apps/admin já está correto (fontes e telas) e não muda. O intent anterior 261213-canvas-fidelity entregou a fidelidade no admin, mas não no app."
- [scope] Workflow-selected scope: `mvp`.
- [memory:M1] `aidlc/spaces/default/memory/project.md#Forbidden`: "NEVER afrouxar a CSP do `apps/web` (por exemplo, `'unsafe-inline'` em `style-src`) sem uma decisão registrada do fundador. (origem: Q2 do Feasibility, C-03 e Q10 da descoberta de práticas do intent 261206-frontend-redesign) (affirmed 2026-12-06)"
- [memory:M2] `aidlc/spaces/default/memory/project.md#Code Style`: "Em 360 px, uma tabela larga rola dentro de uma região própria (`TableScroll`: `role=\"region\"`, `aria-label` e `tabIndex=0`), e a página nunca rola para o lado; o spec de ponta a ponta confere a largura de 360 px de cada tela nova. (learned 2026-11-22) <!-- cid:261121-paper-real-unico:code-generation:69f1b8574d4c0c6531685caf4f11e7508fadcc0ec0de542f36eca325e035f075 -->"

## Q1. [Produto] Qual é o problema que este intent resolve?

O fundador abriu o app no ambiente local depois do fim do intent anterior e viu que as telas não seguem o protótipo.

A. O `apps/web` não segue o canvas aprovado: os links, as fontes e os quadros (cartões e layout) das telas estão diferentes das pranchetas, e por isso a reestilização do app não pode ser dada como entregue
B. Só a tipografia do app está diferente do canvas
C. Só o layout das telas está diferente do canvas
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Quem sente o problema?

A. Os convidados do beta, que vão usar o app com o visual que não é o aprovado, e o fundador, que aprovou o canvas e não reconhece o app nele
B. Só o fundador, que revisa o visual
C. Só os convidados do beta
D. Not identified
X. Other (please specify)

[Answer]: A

## Q3. [Produto] Como sabemos que o problema foi resolvido?

A. Cada tela do `apps/web` listada no canvas fica igual à prancheta correspondente, nos dois temas, na comparação lado a lado aprovada pelo fundador, sem perder nenhum caso dos testes de ponta a ponta nem baixar a cobertura
B. O fundador aprova as telas no ambiente local, sem comparação formal com as pranchetas
C. Só as telas da entrada, do painel e do scanner ficam iguais ao canvas
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Produto] Por que agora?

A. O intent `261213-canvas-fidelity` terminou e, na revisão do fundador em 2026-12-16, o app continuou diferente do canvas; a publicação na AWS e os convites esperam o fim da reestilização
B. Há uma data de lançamento marcada
C. Not identified
X. Other (please specify)

[Answer]: A

## Q5. [Produto] Quem decide e quem influencia?

A. O fundador é o responsável único: decide o escopo, aprova o visual e cada etapa; os convidados do beta só influenciam pelo uso futuro, sem decidir
B. O fundador decide e um designer externo aprova o visual
C. Not identified
X. Other (please specify)

[Answer]: A

## Q6. [Produto] Como o andamento é comunicado?

A. Pelas aprovações do fundador em cada etapa e, no fim, pelo run do `captures` nos dois temas com a comparação lado a lado com as pranchetas
B. Por um relatório semanal
C. None
X. Other (please specify)

[Answer]: A

## Q7. [Produto] O que fica fora deste intent?

A. O `apps/admin`, a API, o backend, o banco, os contratos e as regras de negócio; o intent muda só o visual do `apps/web` (todas as telas do canvas, inclusive as do REAL)
B. Além do item A, as telas do REAL também ficam fora
C. None
X. Other (please specify)

[Answer]: A

## Q8. [Produto] O que fazer quando o canvas muda um texto ou rótulo que um teste lê?

A. Seguir o canvas e ajustar o teste junto, sem apagar caso nem baixar a cobertura, como manda a prática "Troca de visual que segue um canvas aprovado"
B. Manter o texto atual quando um teste o lê, mesmo que o canvas diga outro
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q9. [Produto] Por que o intent anterior não entregou a fidelidade no app?

Pergunta acrescentada a pedido do fundador na aprovação. A apuração leu o registro do intent `261213-canvas-fidelity`, o canvas e o código do `apps/web` e do `apps/admin`.

A. Três causas somadas: (1) o visual do app nunca foi comparado com as pranchetas durante o intent: o run do `captures` e a revisão lado a lado ficaram para o fim e não aconteceram, e cada parte fechou só com os testes verdes; (2) no app o trabalho partiu de uma lista de diferenças (entrada, menu, painel, scanner e bots, só conteúdo e estrutura) e manteve partes "de hoje" do visual anterior, em vez de refazer cada tela a partir da prancheta, como foi feito no admin; (3) as regras de base do `globals.css` do app, que o admin não tem, sublinham todo link (inclusive os que parecem botões), dão margem a parágrafos, listas e tabelas e peso 700 ao negrito, e mudam o visual sem ninguém notar
B. Só a falta da comparação visual com as pranchetas
C. Só as regras de base do `globals.css` do app
D. Not identified
X. Other (please specify)

[Answer]: A

## Q10. [Produto] Como evitar que a diferença se repita neste intent?

A. Cada tela do app é refeita a partir da sua prancheta, e cada parte só fecha depois da comparação lado a lado com as pranchetas, nos dois temas, aprovada pelo fundador
B. Manter a comparação só no fim do intent, como no anterior
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
