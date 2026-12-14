# Avaliação de viabilidade — Fidelidade ao canvas

Base: `ideation/intent-capture/intent-statement.md` (Q1 a Q8 da captura), `feasibility-questions.md` (Q1 a Q6 desta pasta, todas com A, e o resumo confirmado em 2026-12-13), `investigation-notes.md` (nesta pasta, commit de partida `0367a99`), `constraint-register.md` e `raid-log.md` [desc] [Q1] [Q6].

## Veredito

**Viável, com risco médio.** A base técnica já existe: os dois apps passaram pela reestilização v2 e já usam as famílias de fonte, o tema, as cores e boa parte dos textos do canvas. O trabalho é sobretudo de layout, tipografia e texto, com os testes que leem esses textos mudando junto [desc] [Q6].

O intent deixa de ser "só visual" num ponto: a busca de token entra no servidor, como parâmetro novo da lista do scanner. Por isso a publicação passa a exigir um run verde do `load-test` do scanner no mesmo SHA [Q1].

O botão "Criar bot PAPER com este token" e o novo assistente de bot não mudam o servidor. O resto do servidor também fica igual: os três dados do canvas que a API não entrega ficam fora [Q2] [Q5].

O risco médio vem do volume, não da técnica. São 41 pranchetas, de 9 a 11 arquivos de spec e de 25 a 35 arquivos Jest com ajuste, sem apagar caso. Some-se a isso a dependência do portão de carga, que hoje não tem como rodar o cenário do scanner (R-01, I-01) [Q1] [Q6].

## Viabilidade técnica

| Parte | Como fazer | Avaliação |
|---|---|---|
| Tipografia | h1 com peso 700 e espaçamento −0,02em; texto-base de 15 px; o arquivo da JetBrains Mono 500 servido pelos dois apps (fonte com licença OFL, não é pacote), com a lista do `font-guard.test.ts` mudando junto (C-05) [Q6] | baixo esforço; a mudança de tamanho alcança todas as telas, e a revisão das capturas a confere |
| Moldura comum | h1 da tela no topo, com o selo do modo; ícones no menu; marca "MemeTrade"; "desconhecido" na tela, e o código continua com o tipo `unknown` (Q5 da captura) [desc] [Q6] | baixo a médio; muitos testes Jest leem "unknown", "◆" e "MemeTrade Analytics" |
| Login | painel de apresentação do canvas e os links de Termos de uso e de Política de privacidade, sem a frase "Ao entrar, você aceita…" (Q7 da captura) [desc] [Q6] | baixo esforço; só layout, sem `style` |
| Busca de token | parâmetro novo na lista do scanner (começo do símbolo ou mint exato), contrato `openapi-guest.yaml`, tipos do web gerados de novo e testes de contrato, de lista fechada, de isolamento e de `unknown` (C-08) [Q1] | médio; é a única mudança no servidor e aciona o portão do `load-test` (R-01) |
| Scanner | 7 colunas; 3 filtros à vista e 6 em "Mais filtros" (Idade máxima, Volume 24h mínimo, Holders mínimo, Risco máximo, Fonte e Ordem; Q2 dos esboços); detalhe fixo com Holders, Idade e Risco; ordenação só pelas ordens que a API já tem (Q5 da captura) [Q2] [Q6] | médio; os specs `u1-walking-skeleton`, `u4-discovery` e a ordem do Tab mudam junto |
| "Criar bot PAPER com este token" | link do detalhe do token para o assistente, que já recebe `?chain=&mint=` e já começa em "Escolher tokens" com o token [desc] [Q6] | baixo esforço; só app |
| Painel | aviso "Fonte simulada ativa", cartões "desde o início", "Do scanner", "Seus bots" e gráfico do P&L abrindo em 7D (Q4 da captura) [Q6] | baixo a médio; os specs `zz-pnl-chart`, `u9-dashboard` e `u7-ledger-pnl` mudam junto |
| Assistente de bot | as 5 etapas e os nomes do canvas; "Como o bot escolhe os tokens" na etapa 1, guardado no app até o rascunho existir; a escolha entre Simulado e Real e a estratégia modelo continuam na etapa 1 [Q5] | médio; os specs `u5-bots-decision`, `zz-discovery-paper` e `zz-paper-real-unico` mudam junto |
| Resto do PAPER | lista "Bots PAPER" com PAPER e REAL, detalhe do bot, P&L, Conta, convite, novo aceite, termos e privacidade no layout do canvas; caixas de aceite como hoje [Q3] [Q6] | médio; o spec `u3-identity-access` muda ("Modo REAL: indisponível no beta" sai) |
| Telas do REAL do web | as 24 frases conferidas já estão no catálogo; muda só o layout das 5 telas [Q6] | baixo a médio |
| Admin | moldura com o h1 no topo e a nota fixa junto dele; entrada com os dois botões de carteira à vista; layouts de Estado, Feedback e Kill switch REAL; "Vigente"; páginas legais públicas com abas; rodapé legal [Q4] [Q6] | médio; os textos de menu, colunas e diálogos já conferem um a um |
| CSP | o canvas não tem tamanho calculado em estilo; ícones, minigráficos, painel do login e detalhe fixo cabem em classes e atributos SVG (C-03) [desc] [Q6] | baixo risco; os specs de CSP e o ESLint seguram |
| Capturas | a suíte ganha a captura do detalhe do token na parte do scanner (C-17) [Q6] | baixo esforço, mas depende do limite de 180 min do job (I-03) |

## Riscos principais

Os riscos estão no `raid-log.md`. Os maiores são cinco [Q1] [Q6]:

- o portão do `load-test` sem o cenário do scanner no workflow (R-01, I-01) [Q1];
- os 33 alvos `Unverified` do `261211-canvas-charts`, pausado, que este intent herda na mesma `main` (R-02, I-02) [Q1] [desc];
- o contraste dos textos `muted` de 12 a 13 px (R-03) [desc] [Q6];
- o volume de testes ajustados sem apagar caso (R-04) [Q6];
- um desvio que escape da lista do fundador (R-05) [Q2] [Q3] [Q4] [Q5].

## Lista de desvios do fundador

Lista consolidada da captura e desta viabilidade. Em cada item a tela segue o visual do canvas, e a regra do produto ou o limite da API decide o conteúdo. A comparação lado a lado de cada prancheta só termina com diferenças que estejam nesta lista, aceitas pelo fundador (Q8 da captura) [desc] [Q2] [Q3] [Q4] [Q5].

| # | Tela | Canvas | O que fica | Origem |
|---|---|---|---|---|
| 1 | Menu do web | "Carteira do bot" sempre no menu | só aparece com o REAL ligado | Q4 da captura [desc] |
| 2 | Telas logadas do web | sem rodapé legal | o rodapé com Termos, Privacidade e versão aceita fica | Q4 da captura [desc] |
| 3 | Painel | cartões com "P&L do período" | o resultado continua "desde o início" | Q4 da captura [desc] |
| 4 | Lista de bots | "Bots PAPER" só com PAPER, sem a coluna Modo | o título é "Bots PAPER", mas a lista mantém PAPER e REAL, o filtro e a coluna Modo, e ganha a coluna "Seleção" | Q4 da captura [desc] [Q5] |
| 5 | P&L | tela só do PAPER | os dois blocos, PAPER e REAL, ficam, sem soma, pela regra da visão única | Q4 da captura [Q5] |
| 6 | Detalhe do token | seletor do gráfico com 5 min | o seletor mostra 1h, 4h e 1D | Q3 da captura [desc] |
| 7 | Login e convite | marca "MemeTrade Analytics" | marca "MemeTrade" | Q5 da captura [desc] |
| 8 | Login | frase "Ao entrar, você aceita os Termos de uso e a Política de privacidade" | só os dois links, sem a frase; o aceite explícito continua | Q7 da captura [desc] |
| 9 | Scanner | 3 filtros; sem Holders, Idade e Risco | 3 filtros à vista e os outros 6 em "Mais filtros" (Idade máxima, Volume 24h mínimo, Holders mínimo, Risco máximo, Fonte e Ordem; Q2 dos esboços); Holders, Idade e Risco no detalhe fixo | Q5 da captura [desc] |
| 10 | Scanner | "Ordenar por: Variação 24h" | o seletor mostra só as ordens que a API já tem | [Q2] |
| 11 | Conta | "Conta criada em" | o campo fica fora | [Q2] |
| 12 | Detalhe do bot | coluna "Decisão" nos tokens do último ciclo | a tabela mostra as colunas do canvas sem "Decisão" | [Q2] |
| 13 | Convite | uma caixa, "Li e aceito os Termos de uso e a Política de privacidade." | as duas caixas de hoje, com o aceite explícito do aviso de risco | [Q3] |
| 14 | Novo aceite | caixas dos Termos (versão N) e da Política (versão N) | as duas caixas de hoje, com o aceite explícito do aviso de risco | [Q3] |
| 15 | Termos e privacidade do admin | dentro da moldura logada | páginas públicas, fora da moldura, agora com as abas "Termos de uso" e "Política de privacidade" | [Q4] |
| 16 | Divergências do REAL no admin | botão "Resolver" | botão "Compensar" (lançamento compensatório) | [Q4] |
| 17 | Topo do admin | sem a nota fixa | a nota "Sem acesso a ledger, operações ou carteira completa dos convidados…" fica, junto do h1 | [Q4] |
| 18 | Telas do admin | sem rodapé | o rodapé legal fica | [Q4] |
| 19 | Assistente de bot, etapa 1 | sem a escolha entre Simulado e Real | a escolha do modo fica, com o visual do canvas | [Q5] |
| 20 | Assistente de bot, etapa 1 | sem a estratégia modelo | a estratégia modelo fica, com o visual do canvas | [Q5] |
| 21 | Scanner | texto de ajuda "Nome ou endereço" no campo "Buscar token" | o texto de ajuda é "Símbolo ou endereço", porque a busca casa com o começo do símbolo ou com o mint exato, nunca com o nome | decisão do fundador de 2026-12-13, na etapa de esboços refinados [desc] |

Por decisão do fundador de 2026-12-13, a lista fechada passa a ter 21 itens com o nº 21 acima [desc].

Os dados de exemplo e os marcadores entre colchetes do canvas (`[MÍNIMO]`, `[TETO]`, `[META]`, os tópicos de exemplo do novo aceite, o aviso de exemplo da restauração) não são desvios: eles não entram como texto real (Q6 da captura) [desc].

## O que não muda

Regras de negócio além da busca e do botão, o resto do servidor, a CSP e a lista fechada de dependências ficam iguais. PAPER e REAL continuam separados, nunca somados, e o dado ausente continua `unknown` no código. Os testes de guarda (`prohibited-terms`, `real-lint`, `lint-rules`, `guest-bundle-test`) também não mudam, só passam a ler o texto novo (C-04, C-11, C-12) [Q1] [Q2] [Q6].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q6]: `feasibility-questions.md`, nesta pasta, todas com a opção A e o resumo confirmado ("Looks correct"). As perguntas da captura são citadas como "Qn da captura" e vêm de `ideation/intent-capture/intent-capture-questions.md`, todas com A [Q1] [Q6].
- Evidência do código e do canvas: `investigation-notes.md`, nesta pasta, no commit de partida `0367a99` [Q1] [Q6].

## Assumptions & Open Questions

None.
