# Registro de restrições — Fidelidade ao canvas

Base: `ideation/intent-capture/intent-statement.md` (Q1 a Q8 da captura), `feasibility-questions.md` (Q1 a Q6 desta pasta, todas com A, e o resumo confirmado em 2026-12-13), `investigation-notes.md` e as regras do projeto (`team.md`, `project.md`) [desc] [Q1] [Q6].

## Técnicas

| ID | Restrição | Origem |
|---|---|---|
| C-01 | Os dois apps continuam com Tailwind CSS v4, shadcn/ui e `lucide-react`, com o tema no arquivo de tema de cada app. A mudança é de layout, tipografia e texto, não de biblioteca nem de paleta [desc] [Q6] | intent-statement; `team.md` Code Style |
| C-02 | Nenhum pacote novo de produção. A lista fechada do `real-lint.test.ts` não muda (Q6 da captura) [desc] [Q6] | intent-statement; `team.md` Testing Posture |
| C-03 | A CSP do `apps/web` continua estrita, sem `'unsafe-inline'`. Nenhum componente usa `style`, e ícones, minigráficos, o painel do login e o detalhe fixo ficam em classes e atributos SVG (Q6 da captura) [desc] [Q6] | `project.md` Forbidden; `team.md` Code Style |
| C-04 | O dado ausente continua com o tipo `unknown` explícito no código. Só o texto da tela passa a "desconhecido", no mesmo selo neutro (Q5 da captura) [desc] | intent-statement; `project.md` Mandated |
| C-05 | As fontes seguem o canvas: h1 com peso 700 e espaçamento −0,02em, texto-base de 15 px e a JetBrains Mono 500 servida pelos dois apps. O arquivo de fonte (licença OFL) não é pacote, e a lista do `font-guard.test.ts` muda junto [Q6] | resumo confirmado desta pasta; `investigation-notes.md` §5 |
| C-06 | Os testes mudam só para ler o texto e a estrutura novos, sem baixar a cobertura nem apagar caso, e cada ajuste é listado. A base é de 110 casos em 31 arquivos (29 pastas) no `verify.sh`, no commit de partida `0367a99` (Q6 da captura) [desc] [Q6] | intent-statement; resumo confirmado desta pasta |
| C-07 | O piso de 80% continua em cada app web e no backend. Os testes de guarda (`prohibited-terms`, `real-lint`, `lint-rules`, `guest-bundle-test`) não mudam e passam a ler o texto novo [desc] [Q6] | `team.md` Testing Posture |
| C-08 | A busca de token é um parâmetro novo da lista do scanner, que aceita o começo do símbolo ou o mint exato. Ela entra no `openapi-guest.yaml`, com os tipos do web gerados de novo e os testes de contrato, de lista fechada, de isolamento e de `unknown`. A rota não é nova, e o tenant continua vindo do contexto de autenticação [Q1] | Q1 desta pasta; `team.md` Code Style; `project.md` Testing Posture |
| C-09 | O botão "Criar bot PAPER com este token" e o novo assistente de bot não mudam o servidor. A escolha da seleção fica no app até o rascunho existir [Q5] [desc] | Q5 desta pasta; `investigation-notes.md` §3.1 |
| C-10 | Nenhuma outra mudança no servidor: "Variação 24h", "Conta criada em" e a coluna "Decisão" ficam fora [Q2] | Q2 desta pasta |
| C-11 | PAPER e REAL nunca somados, em nenhuma tela. A lista de bots e a tela de P&L mantêm os dois modos separados (Q4 da captura) [desc] [Q5] | `project.md` Forbidden |
| C-12 | Nenhuma tela promete lucro, e os dados de exemplo e os marcadores entre colchetes do canvas não entram como texto real (Q6 da captura) [desc] | `project.md` Forbidden; intent-statement |
| C-13 | Em 360 px nenhuma tela rola para o lado, nos dois temas. A tabela larga rola dentro da própria região [desc] [Q6] | `project.md` Code Style; `team.md` Testing Posture |

## Produto e escopo

| ID | Restrição | Origem |
|---|---|---|
| C-14 | Todas as telas dos dois apps seguem a régua de "exatamente igual" à sua prancheta. Uma diferença só fica se estiver na lista de desvios do fundador (`feasibility-assessment.md`) (Q2 e Q8 da captura) [desc] [Q4] | intent-statement |
| C-15 | Onde o canvas bate numa regra do produto, a regra decide o conteúdo e o canvas decide o visual. No web são quatro casos (Q4 da captura); no admin são as páginas legais públicas, o botão "Compensar", a nota fixa e o rodapé [desc] [Q4] | intent-statement; Q4 desta pasta |
| C-16 | As caixas de aceite do convite e do novo aceite ficam como hoje, e o aviso de risco continua com aceite explícito. Os specs que leem "Marque os dois aceites" e "as duas caixas" não mudam [Q3] | Q3 desta pasta |

## Organizacionais

| ID | Restrição | Origem |
|---|---|---|
| C-17 | Entrega em cinco partes: (1) base comum nos dois apps, que é o esqueleto; (2) scanner e painel, com a busca, o botão e a captura nova do detalhe do token; (3) o resto do PAPER; (4) as 5 telas do REAL do web; (5) o admin. Cada parte termina com a CI verde, um run do `captures` nos dois temas e a comparação lado a lado das suas pranchetas. Há ainda um run do `captures` antes da publicação [Q6] | Q6 desta pasta |
| C-18 | O run do `captures` nos dois temas precisa do limite de 180 minutos no job, e só o fundador muda o `captures.yml`. Hoje o limite está em 90 (Q8 da captura) [Q6] [desc] | `team.md` Way of Working |
| C-19 | Só o fundador altera `.github/workflows/` e as linhas de spec do `scripts/verify.sh`. Isso inclui pôr o cenário do scanner no `load-test.yml` [Q1] [Q6] | `team.md` Way of Working |
| C-20 | Nada é implantado neste intent. A publicação na AWS espera o fim deste trabalho e segue o portão do `team.md`: `ci` e `security` verdes no SHA, a aprovação do fundador e, por causa da busca no servidor, um run verde do `load-test` do scanner no mesmo SHA (Q6 da captura) [Q1] [desc] | `project.md` Mandated; `team.md` Deployment |
| C-21 | Cada ponto de controle usa só o run verde do `ci` do commit, com a árvore limpa fora dos registros do AI-DLC e o commit no remoto [Q6] | `project.md` Walking Skeleton |
| C-22 | A revisão visual é do fundador, sobre as capturas de todas as telas nos dois temas, em 1280 e 360 px, nos três navegadores, no fim de cada parte (Q8 da captura) [desc] [Q6] | intent-statement |

## Regulatórias

| ID | Restrição | Origem |
|---|---|---|
| C-23 | O aceite explícito continua no login, no convite e no novo aceite. O login não ganha a frase "Ao entrar, você aceita…", e as caixas de aceite não mudam sem um parecer jurídico (Q7 da captura) [desc] [Q3] | intent-statement; Q3 desta pasta |
| C-24 | As páginas legais do admin continuam públicas, sem sessão (FR2.1), e o rodapé legal continua nos dois apps (BR1.11) [Q4] | Q4 desta pasta |

Nenhum dado pessoal novo entra. "Conta criada em" fica fora da Conta, e o resumo de acesso LGPD não muda [Q2].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q6]: `feasibility-questions.md`, nesta pasta, todas com a opção A e o resumo confirmado ("Looks correct"). As perguntas da captura são citadas como "Qn da captura" e vêm de `ideation/intent-capture/intent-capture-questions.md`, todas com A [Q1] [Q6].
- Evidência do código e do canvas: `investigation-notes.md`, nesta pasta, no commit de partida `0367a99` [Q1] [Q6].

## Assumptions & Open Questions

None.
