# Histórias de usuário — Fidelidade ao canvas

Respostas Q1 a Q3 com A e resumo confirmado em 2026-12-13 [Q1] [Q3].

Base: a descrição inicial do intent [desc], o escopo `mvp` [scope], `inception/requirements-analysis/requirements.md` (FR1 a FR23, NFR1 a NFR15 e a tabela das 41 pranchetas), `personas.md`, `user-stories-questions.md` (Q1 a Q3, todas com A, e o resumo confirmado) [Q1] [Q2] [Q3], `ideation/scope-definition/intent-backlog.md` (B1 a B5), `ideation/rough-mockups/wireframes.md` e `user-flow.md`, `ideation/feasibility/feasibility-assessment.md` (desvios nº 1 a nº 20) e `inception/practices-discovery/team-practices.md`, no commit de partida `0367a99`.

As histórias seguem as partes do backlog, um grupo por parte (US1 a US5 para B1 a B5) [Q1]. Uma história por grupo de telas com o mesmo objetivo, com um critério por prancheta; a busca de token e o botão "Criar bot PAPER com este token" têm histórias próprias, e a base da B1 tem uma história por capacidade [Q2]. Todas são Must, como as cinco partes (`intent-backlog.md`).

Dois termos valem em todos os critérios de tela [Q3]:
- **"igual à prancheta"**: na captura de 1280 px de cada tema, a tela confere os cinco itens do FR1.1 (textos, rótulos, links e títulos letra por letra; os mesmos elementos na mesma ordem e hierarquia; cada cor do mesmo papel do tema; a mesma família, peso e tamanho de fonte; espaçamentos dentro de ±4 px), sem contar os dados de exemplo nem os marcadores entre colchetes do canvas (FR1.2); a lista de diferenças fica vazia ou só com os desvios da lista do fundador citados no critério; em 360 px, os três primeiros itens conferem e a página não rola para o lado (FR1.3, NFR11).
- **"testes da tela verdes"**: os specs do `verify.sh` e os testes Jest que leem a tela continuam verdes; os textos que eles leem mudam junto com o canvas, cada ajuste confere o mesmo comportamento, é listado no resumo da Unit e nenhum caso é apagado; `data-testid`, `data-status`, `data-state`, `data-deleted`, os `id` procurados, os papéis e a estrutura continuam iguais (NFR1).

As regras comuns (cobertura, contraste, CSP, teclado, termos proibidos, contagem de casos e o `captures`) ficam na história transversal US1.6, conferida no fim de cada parte, e não se repetem nas histórias de tela [Q3].

## Grupo 1 — Base comum, o esqueleto (B1, Must)

### US1.1 — Ler os dois apps na tipografia do canvas

Como **Clara (P1)**, quero títulos, textos e números com as fontes, pesos e tamanhos do canvas, para o produto parecer acabado e fácil de ler.

- **AC1.1.1** — Given qualquer tela do `apps/web` ou do `apps/admin`, When ela carrega, Then todo h1 usa peso 700 e espaçamento −0,02em e o texto-base é de 15 px, nos dois temas (FR3.1).
- **AC1.1.2** — Given os números da tela, When ela carrega, Then eles usam a JetBrains Mono 500, servida como arquivo WOFF2 de `src/app/fonts/` por `next/font/local`, com a licença `OFL.txt`, sem pacote novo e sem pedido à rede (FR3.2, NFR13).
- **AC1.1.3** — Given os testes de fonte, When a CI roda, Then o `font-guard.test.ts` dos dois apps aceita a lista fechada nova com a JetBrains Mono 500, as cópias do admin continuam iguais às do web e o `layout.test.tsx` espera os pesos novos; essas mudanças são de comportamento decidido no canvas e ficam listadas no resumo da Unit (FR3.2; `team-practices.md`, "Fontes nos testes").

Prioridade: Must. Depende de: nada. INVEST: independente, pequena, testável no Jest e nas capturas.

### US1.2 — Navegar pela moldura do canvas

Como **Clara (P1)**, quero o título da tela no topo com o selo do modo, o menu com ícones e a marca "MemeTrade", para saber sempre onde estou e em que modo.

- **AC1.2.1** — Given as pranchetas `WebNav` e `WebTop`, When abro uma tela com sessão, Then o menu e o topo ficam iguais à prancheta, com os desvios nº 1 e nº 2 (FR4).
- **AC1.2.2** — Given uma tela com sessão, When ela abre, Then o h1 aparece no `header`, com o selo do modo ao lado, e não mais dentro do conteúdo; a tela tem um único h1 (FR4.1).
- **AC1.2.3** — Given o menu, When ele aparece, Then cada item leva um ícone do `lucide-react` antes do texto, com `aria-hidden`, e a marca é "MemeTrade" (FR4.2, FR4.3).
- **AC1.2.4** — Given o REAL ligado no servidor, When o menu aparece, Then mostra "Carteira do bot" com o selo "REAL" à direita do item; Given o REAL desligado (o padrão), When o menu aparece, Then nem o item nem o selo aparecem (FR4.4, desvio nº 1).
- **AC1.2.5** — Given uma tela com sessão, When rolo até o fim, Then o rodapé legal (Termos de uso, Política de privacidade, a versão aceita e a marca "MemeTrade Analytics") fica dentro de `<footer>`, no fim do conteúdo (FR4.5, desvio nº 2).
- **AC1.2.6** — Given nenhuma carteira do bot ativa (e sempre com o REAL desligado), When o topo aparece, Then o selo mostra "MODO PAPER (simulado)"; Given uma carteira do bot ativa, When o topo aparece, Then mostra "PAPER" ao lado do selo "REAL" (FR4.6).
- **AC1.2.7** — Given a moldura nova, When navego pelo teclado, Then "Pular para o conteúdo" é a primeira parada do Tab nos dois apps; os testes que contam paradas (`keyboard.spec.ts`, `LoginScreen.test.tsx`) passam a esperar o número medido na B1, listado no resumo da Unit, e um número maior que o de hoje aparece ao fundador como linha da comparação da B1 (NFR10.1, NFR10.2, NFR10.3).

Prioridade: Must. Depende de: US1.1. INVEST: pequena (só a moldura do web), testável no Jest, no spec da fatia e nas capturas.

### US1.3 — Ler "desconhecido" quando falta dado

Como **Clara (P1)**, quero ver "desconhecido" em português quando um dado de mercado falta, para entender a tela sem palavras em inglês e sem confundir falta de dado com zero.

- **AC1.3.1** — Given um token com um campo de mercado ausente, When ele aparece em qualquer tela dos dois apps, Then o texto é "desconhecido", no selo neutro, e nunca um zero (FR5).
- **AC1.3.2** — Given o código dos dois apps, When os testes rodam, Then o dado ausente continua no tipo `unknown` explícito; só o texto da tela muda, e os testes que liam `unknown` na tela passam a ler "desconhecido", listados no resumo da Unit (FR5, NFR1).

Prioridade: Must. Depende de: nada. INVEST: pequena, testável no Jest e no spec da fatia.

### US1.4 — Entrar pela tela com o painel de apresentação

Como **Clara (P1)**, quero que a entrada explique o que é o MemeTrade e leve aos termos, para saber onde estou antes de conectar a carteira.

- **AC1.4.1** — Given a prancheta `Entrar`, When abro a entrada, Then ela fica igual à prancheta, com os desvios nº 7 e nº 8 (FR6).
- **AC1.4.2** — Given a entrada, When ela carrega, Then mostra o painel "Sobre o MemeTrade", com as frases e as pílulas da prancheta, e a marca "MemeTrade" (FR6.1).
- **AC1.4.3** — Given a entrada sem sessão, When ativo "Termos de uso" ou "Política de privacidade", Then abre a página pública correspondente, sem pedir sessão (FR6.2).
- **AC1.4.4** — Given a entrada, When ela carrega, Then a frase "Ao entrar, você aceita…" não aparece e "Conectar Phantom" fica sempre visível; o aceite explícito continua no convite e no novo aceite (FR6.3, FR6.4).

Prioridade: Must. Depende de: US1.1. INVEST: pequena, testável no Jest, no spec da fatia e nas capturas.

### US1.5 — Provar a fatia de ponta a ponta

Como **Rafael (P2)**, quero uma fatia que atravesse entrada, moldura e scanner nos dois temas, provada pela CI, para aprovar o esqueleto antes das demais partes.

- **AC1.5.1** — Given o spec de ponta a ponta novo, só de leitura e sem o prefixo `zz-`, que eu acrescento ao `verify.sh`, When ele roda nos dois temas, Then abre a entrada, confere o painel e que os dois links abrem as páginas públicas, entra, confere o h1 no topo com o selo do modo e a marca "MemeTrade", confere "desconhecido" no scanner e falha em qualquer violação de CSP (NFR3).
- **AC1.5.2** — Given o commit da B1 no remoto, com a árvore limpa fora dos registros do AI-DLC, When o `ci` termina, Then os jobs `smoke` e `e2e` estão verdes, e esse run é a prova do ponto de controle (NFR3).
- **AC1.5.3** — Given a B1, When ela fecha, Then a causa da diferença entre os 125 casos do commit `6dab7e7` e os 110 do `0367a99` está no resumo da Unit e foi levada a mim; até lá vale a medida de 110 (NFR1.2).
- **AC1.5.4** — Given o `captures.yml`, When a B1 vai fechar, Then o `timeout-minutes` do job já está em 180 (passo meu), e o tempo do primeiro run nos dois temas fica no resumo da Unit; se passar de 180 minutos, a forma de dividir o run volta a mim com o tempo medido (NFR4.1, NFR4.2).

Prioridade: Must. Depende de: US1.1, US1.2, US1.3, US1.4. INVEST: é a fatia do esqueleto; testável no `ci`.

### US1.6 — Fechar cada parte com a régua e as provas comuns

Como **Rafael (P2)**, quero que cada parte só feche com a comparação lado a lado limpa e com as regras comuns de qualidade conferidas, para publicar sem diferença escondida nem regressão.

- **AC1.6.1** — Given uma parte pronta para fechar, When a comparação lado a lado das suas pranchetas termina, Then cada item reprovado do FR1.1 é uma linha da lista de diferenças, e a lista está vazia ou só tem os desvios da parte (B1 nº 1, 2, 7 e 8; B2 nº 3, 6, 9 e 10; B3 nº 4, 5, 7, 11, 12, 13, 14, 19 e 20; B4 nenhum; B5 nº 15, 16, 17 e 18); senão a parte não fecha (FR1.1, FR1.2, FR1.3, FR1.4, FR1.6).
- **AC1.6.2** — Given uma diferença nova, fora da lista, When ela aparece, Then volta a mim como pergunta antes do código e só fica com a minha decisão, que entra na lista (FR1.5).
- **AC1.6.3** — Given uma tela ou um estado que o canvas não desenha (carregando, vazio, erro, não encontrado, aviso, o menu em painel e o aviso "feita para computador" em 360 px), When ele aparece, Then mantém os textos e a estrutura de hoje com os cartões, as tabelas e os avisos de `Estilo`, nos dois temas, e nenhum estado novo é inventado além dos dois estados da busca (FR2).
- **AC1.6.4** — Given o fim de qualquer parte, When os casos do `verify.sh` são contados com `playwright test --list`, Then há pelo menos 110 casos e nenhum caso da base do `0367a99` foi apagado (NFR1.1).
- **AC1.6.5** — Given o fim de qualquer parte, When a CI roda, Then o Jest dos dois apps e o JaCoCo da API ficam com pelo menos 80% de cobertura de linhas, com os componentes de `src/components/ui` contando (NFR2).
- **AC1.6.6** — Given o fim de cada parte e uma vez antes da publicação, When o `captures` roda, Then fotografa num só run todas as telas dos dois apps nos dois temas, em 1280 e 360 px, no Chromium, no Firefox e no WebKit, inclusive o detalhe do token (esperado pelo `data-testid`) e a entrada do admin, e eu aprovo o run (NFR4).
- **AC1.6.7** — Given as duas paletas, When o teste de contraste roda, Then texto passa de 4,5:1 e borda de campo e anel de foco de 3:1, com os pares das seis variantes do selo e a cor grafite do admin; uma cor reprovada é ajustada só no arquivo de tema e vem a mim (NFR9).
- **AC1.6.8** — Given qualquer tela, When a uso só pelo teclado, Then toda ação funciona, o foco fica visível, os rótulos ficam visíveis, a cor sempre vem com texto e os grupos de campos são `fieldset` com `legend`, nos dois temas (NFR10).
- **AC1.6.9** — Given qualquer tela em 360 px, When ela carrega, Then a página não rola para o lado nos dois temas, tabelas largas rolam dentro de `TableScroll` e os specs de 320 px e 360 px continuam verdes (NFR11).
- **AC1.6.10** — Given o `apps/web` no navegador, When qualquer página abre, Then nenhuma violação de CSP é registrada; a CSP continua sem `'unsafe-inline'`, nenhum componente usa ou gera `style` e nenhum `<style>` entra sem o nonce (NFR12).
- **AC1.6.11** — Given as dependências dos dois apps, When o `real-lint.test.ts` roda, Then a lista fechada não muda e nenhum pacote novo de produção entrou (NFR13).
- **AC1.6.12** — Given os catálogos de texto, When o `prohibited-terms.test.ts` roda, Then no `apps/web` ele lê todos os catálogos (inclusive os sete que hoje ficam fora), o `apps/admin` tem o mesmo teste com a mesma lista, os dois falham com um termo plantado e nenhum texto de interface, inclusive `aria-label`, fica escrito direto no código (NFR14).
- **AC1.6.13** — Given os testes de guarda que leem o código, When a CI roda, Then `real-lint.test.ts`, `lint-rules.test.ts` e `guest-bundle-test.mjs` continuam verdes e sem mudança (NFR15).

Prioridade: Must. Depende de: nada (vale em cada parte). INVEST: transversal por decisão do fundador [Q3]; cada critério é conferido por uma prova automática ou pela revisão dele.

## Grupo 2 — Scanner e painel, com a busca e o botão (B2, Must)

### US2.1 — Buscar um token pelo símbolo ou pelo mint

Como **Clara (P1)**, quero buscar um token pelo começo do símbolo ou pelo mint exato, para achar rápido o token de que ouvi falar sem rolar a lista.

- **AC2.1.1** — Given a lista do scanner, When busco `bo` e existe o token `BONK`, Then ele aparece; When busco `onk`, Then ele não aparece; a busca não diferencia maiúsculas e minúsculas no símbolo (FR7.3).
- **AC2.1.2** — Given um mint conhecido, When busco o mint inteiro, Then o token aparece; When busco o mesmo mint com uma letra trocada de caixa, Then ele não aparece pelo mint (FR7.4).
- **AC2.1.3** — Given os símbolos `A_B` e `AXB`, When busco `a_`, Then só `A_B` aparece; Given `W.IF` e `WXIF`, When busco `w.`, Then só `W.IF` aparece; um `$` no começo só casa com símbolo que comece por `$` (FR7.9).
- **AC2.1.4** — Given filtros já aplicados, When busco, Then a busca se soma a eles, fica no endereço da página e a página seguinte não mistura buscas (o termo entra no `filtersDigest`) (FR7.5).
- **AC2.1.5** — Given o campo "Buscar token" vazio ou só com espaços, When aplico, Then o app não envia `search` e mostra a lista sem busca; Given um termo que, aparado, passa de 44 caracteres ou tem caractere fora do formato, When aplico, Then o erro aparece junto do campo, com texto do catálogo, e nada é enviado (FR7.2, FR7.7).
- **AC2.1.6** — Given a API, When recebe o pedido sem `search`, Then responde a lista sem busca, como hoje; When recebe `search` vazio depois de aparar, longo demais ou fora do formato, Then responde 400 no `ProblemDetail` de hoje (FR7.8).
- **AC2.1.7** — Given um token com símbolo `unknown`, When busco, Then ele nunca casa pelo símbolo, e casar com a busca não faz de nenhum token com campo `unknown` um achado (FR7.6).
- **AC2.1.8** — Given a tela do scanner, When digito, Then nada é buscado; When clico em "Aplicar" ou aperto Enter, Then sai uma só leitura da lista, e o limite de 60 leituras por minuto do `ScannerRateLimitFilter` não muda (FR8.1, NFR6).
- **AC2.1.9** — Given uma busca enviada, When a lista carrega, Then a tabela fica no lugar com "Carregando a lista…", anunciado por `aria-live="polite"`, e o detalhe mostra o último token escolhido (FR8.2).
- **AC2.1.10** — Given uma busca sem resultado, When a resposta chega, Then a tabela mostra "Nenhum token encontrado para "<termo>"." e "Limpar busca", e o detalhe mostra "Escolha um token na lista."; When ativo "Limpar busca", Then o campo fica vazio, a lista volta sem `search` e o foco volta ao campo "Buscar token" (FR8.3).
- **AC2.1.11** — Given a rota `GET /api/v1/scanner/tokens`, When a CI roda, Then `search` está na lista fechada de parâmetros, no `openapi-guest.yaml` e nos tipos gerados do `apps/web` (`check:api`), o tenant vem do contexto de autenticação, a rota continua isolada entre contas e os testes obrigatórios da busca (NFR8) passam; antes do push, rodam `U7ContractsTest`, `RouteRegistryTest`, `GuestOpenApiContractTest` e os testes de paridade entre os apps (FR7.1, NFR8, NFR1.3).

Prioridade: Must. Depende de: US1.5. INVEST: história própria por ter comportamento novo [Q2]; testável nos testes da API, no Jest e no contrato.

### US2.2 — Criar um bot PAPER a partir do token que achei

Como **Clara (P1)**, quero um botão "Criar bot PAPER com este token" no detalhe do token, para testar no simulado um token que achei sem copiar o mint à mão.

- **AC2.2.1** — Given o detalhe de um token, When ativo "Criar bot PAPER com este token", Then abre o assistente com `?chain=&mint=` na etapa 1, com Simulado e "Escolher tokens" marcados e, com o REAL desligado, o modo Real indisponível, como hoje (FR9.1).
- **AC2.2.2** — Given um rascunho por terminar ou o assistente aberto em outra aba, When ativo o botão, Then abre um assistente novo e os rascunhos que já existem não mudam (FR9.2).
- **AC2.2.3** — Given o assistente aberto pelo botão, When saio da etapa 1 sem clicar em "Criar rascunho", Then nenhum bot é criado (FR9.3).
- **AC2.2.4** — Given "Criar rascunho", When chego à etapa 2, Then o token escolhido aparece uma vez só na seleção, sem repetir um mint que já esteja nela (FR9.4).
- **AC2.2.5** — Given um token com campos "desconhecido", When abro o detalhe, Then o botão aparece mesmo assim, não classifica o token, e a etapa 2 mostra "desconhecido" onde faltar dado (FR9.5).

Prioridade: Must. Depende de: US2.3 (o detalhe do token); o assistente da B3 já aceita o token pelo endereço (`intent-backlog.md`). INVEST: história própria [Q2]; só no app, sem mudar o servidor; testável no Jest.

### US2.3 — Consultar o scanner no layout do canvas

Como **Clara (P1)**, quero o scanner com as colunas, os filtros e o detalhe fixo do canvas, para comparar tokens e ver o detalhe sem sair da lista.

- **AC2.3.1** — Given as pranchetas `Scanner` (claro) e `ScannerEscuro` (escuro), When abro o scanner, Then ele fica igual à prancheta de cada tema, com os desvios nº 6, nº 9 e nº 10, e os testes da tela verdes (FR10).
- **AC2.3.2** — Given a tabela, When ela carrega, Then fica na região "Tabela de tokens" sob o h2 "Tokens", com as 7 colunas Token, Preço, 24h, Tendência, Volume 24h, Liquidez e Cobertura, e a nota sobre "desconhecido" (FR10.1).
- **AC2.3.3** — Given os filtros, When a tela carrega, Then ficam à vista "Buscar token", "Liquidez mínima (US$)", "Ordenar por", "Mais filtros" e "Aplicar"; "Mais filtros" é um botão nativo com `aria-expanded`, começa fechado e abre sozinho quando Idade máxima, Volume 24h mínimo, Holders mínimo, Risco máximo, Fonte ou Ordem já tem valor (FR10.2, desvio nº 9).
- **AC2.3.4** — Given "Ordenar por", When abro a lista, Then só aparecem as cinco ordens que a API já tem (`AGE`, `LIQUIDITY`, `VOLUME_24H`, `HOLDERS`, `RISK_SCORE`), com os rótulos do catálogo, sem "Variação 24h" (FR10.3, desvio nº 10).
- **AC2.3.5** — Given um token escolhido, When o detalhe fixo aparece, Then mostra Liquidez, Volume 24h, Holders, Idade e Risco e o seletor do gráfico com 1h, 4h e 1D, sem 5 min (FR10.4, desvios nº 6 e nº 9).

Prioridade: Must. Depende de: US1.5. INVEST: uma tela com duas pranchetas (os dois temas); testável no Jest, nos specs e nas capturas.

### US2.4 — Ver o painel no layout do canvas

Como **Clara (P1)**, quero o painel com o aviso da fonte, os cartões por modo, os meus bots e o gráfico do P&L PAPER, para ter o resumo da minha conta numa olhada.

- **AC2.4.1** — Given as pranchetas `Main` (claro) e `PainelEscuro` (escuro), When abro o painel, Then ele fica igual à prancheta de cada tema, com o desvio nº 3, e os testes da tela verdes (FR11).
- **AC2.4.2** — Given a fonte simulada, When abro o painel, Then aparece "Fonte simulada ativa. Os dados de mercado não são reais." (FR11.1).
- **AC2.4.3** — Given os cartões "Simulado · PAPER" e "Real · carteira do bot", When aparecem, Then cada um mostra o resultado "desde o início" só do próprio modo, e nenhum total soma os dois (FR11.2, desvio nº 3).
- **AC2.4.4** — Given o painel, When ele carrega, Then mostra o cartão "Do scanner", "Seus bots" com o link "Novo bot" e o gráfico do P&L PAPER aberto em 7D (FR11.3).

Prioridade: Must. Depende de: US1.5. INVEST: uma tela com duas pranchetas; testável no Jest, nos specs e nas capturas.

### US2.5 — Publicar a busca com o desempenho medido

Como **Rafael (P2)**, quero o cenário de carga do scanner ampliado com a busca, para publicar sabendo que a lista aguenta os convidados.

- **AC2.5.1** — Given o cenário de carga do scanner com 20 pessoas, misturando começo de símbolo e mint exato, com e sem os demais filtros, When ele roda, Then o p95 da lista com busca é de até 1 s, o contêiner fica abaixo de 900 MB e o relatório registra as pausas do GC e o heap usado, sem portão (NFR5).
- **AC2.5.2** — Given a B2, When ela fecha, Then o código do cenário está em `scripts/load/`, ao lado do `charts`, com o seu teste `node:test` verde na CI, e o texto pronto para eu pôr no `load-test.yml` foi entregue (NFR5.1).
- **AC2.5.3** — Given a meta não passa, When o cenário termina, Then nenhum índice, tabela nem migração entra neste intent e a decisão volta a mim com os números medidos (NFR5.2).
- **AC2.5.4** — Given a publicação, fora deste intent, When eu for implantar, Then exijo `ci` e `security` verdes no SHA, a minha aprovação e um run verde desse cenário no mesmo SHA; o intent em si não implanta nada (NFR7).

Prioridade: Must. Depende de: US2.1. INVEST: pequena, testável no `node:test` e no run do `load-test`.

## Grupo 3 — O resto do PAPER (B3, Must)

### US3.1 — Criar e acompanhar meus bots PAPER

Como **Clara (P1)**, quero a lista de bots, o assistente e o detalhe do bot no layout do canvas, para criar e acompanhar meus bots com os mesmos passos e textos do protótipo.

- **AC3.1.1** — Given a prancheta `WebBots`, When abro a lista de bots, Then ela fica igual à prancheta, com o desvio nº 4: título "Bots PAPER", "Filtrar por estado" e "Criar bot", mantendo PAPER e REAL, o filtro e a coluna Modo, e a coluna nova "Seleção"; os testes da tela verdes (FR12).
- **AC3.1.2** — Given a prancheta `WebBotNovo`, When abro o assistente, Then ele fica igual à prancheta, com os desvios nº 19 e nº 20, nas etapas 1 Estratégia, 2 Seleção de tokens, 3 Saldo virtual, 4 Limites e 5 Revisão e com os textos "Meus filtros" e "Criar rascunho"; a etapa 1 mantém a escolha entre Simulado e Real e a estratégia modelo (FR13.1).
- **AC3.1.3** — Given a etapa 1 sem "Criar rascunho", When recarrego ou saio da página, Then nenhum rascunho é criado e "Como o bot escolhe os tokens" volta ao padrão: "Escolher tokens" quando o endereço traz `?chain=&mint=`, "Descoberta automática" nos demais casos; nada fica guardado no navegador (FR13.2).
- **AC3.1.4** — Given "Criar rascunho", When o rascunho é criado, Then a escolha chega ao assistente e é gravada no servidor com a seleção de tokens, como hoje, e o "Nome do bot" aceita de 1 a 60 caracteres (FR13.2).
- **AC3.1.5** — Given a prancheta `WebBot`, When abro o detalhe de um bot, Then ele fica igual à prancheta, com o desvio nº 12: "Tokens do último ciclo" sem a coluna "Decisão"; os testes da tela verdes (FR14).

Prioridade: Must. Depende de: US1.5. INVEST: grupo de telas com o mesmo objetivo [Q2]; o comportamento de hoje não muda; testável no Jest, nos specs e nas capturas.

### US3.2 — Ver o P&L com PAPER e REAL separados

Como **Clara (P1)**, quero o P&L no layout do canvas com um bloco por modo, para ver o resultado do simulado sem confundi-lo com dinheiro real.

- **AC3.2.1** — Given a prancheta `WebPnl`, When abro o P&L, Then ele fica igual à prancheta, com o desvio nº 5: h1 "P&L PAPER" e os blocos PAPER e REAL, cada um com h2 e selo próprios; os testes da tela verdes (FR15).
- **AC3.2.2** — Given os dois blocos, When aparecem, Then cada um mostra só o próprio modo, e nenhum total soma PAPER e REAL (FR15; C-11).

Prioridade: Must. Depende de: US1.5. INVEST: pequena, testável no Jest e no spec `zz-paper-real-unico`.

### US3.3 — Cuidar da conta, do convite e dos textos legais

Como **Clara (P1)**, quero a conta, o convite, o novo aceite e as páginas de termos no layout do canvas, para entender meus dados e o que aceito sem estranhar o visual.

- **AC3.3.1** — Given a prancheta `WebConta`, When abro a conta, Then ela fica igual à prancheta, com o desvio nº 11: "Seus dados" e "Pedidos sobre os seus dados (LGPD)", sem "Conta criada em" e sem "Modo REAL: indisponível no beta"; os testes da tela verdes (FR16).
- **AC3.3.2** — Given as pranchetas `WebConvite` e `WebNovoAceite`, When abro o convite ou o novo aceite, Then cada tela fica igual à prancheta, com os desvios nº 7, nº 13 e nº 14: as duas caixas de aceite de hoje, o aceite explícito do aviso de risco, a marca "MemeTrade" no convite e "MemeTrade Analytics" no novo aceite; os testes da tela verdes (FR17).
- **AC3.3.3** — Given a prancheta `WebTermos`, When abro os Termos de uso ou a Política de privacidade do web, Then cada página fica igual à prancheta, com o índice "Nesta página", a linha de versão e a marca "MemeTrade Analytics", e o texto legal não muda; os testes da tela verdes (FR18).

Prioridade: Must. Depende de: US1.5. INVEST: grupo de telas de conta e consentimento [Q2]; testável no Jest, nos specs e nas capturas.

## Grupo 4 — As 5 telas do REAL do web (B4, Must)

### US4.1 — Usar as telas do REAL no layout do canvas

Como **Clara (P1)**, quero a carteira do bot, a ativação, o depósito e saque, o modo e as ordens do REAL no layout do canvas, para operar o REAL, quando ele chegar a mim, com o mesmo visual do resto do app.

- **AC4.1.1** — Given as pranchetas `WebReal`, `WebRealAtivacao`, `WebRealSaque`, `WebRealModo` e `WebRealOrdens`, When abro cada tela, Then ela fica igual à prancheta, sem desvio, e os testes da tela verdes (FR19).
- **AC4.1.2** — Given essas telas, When aparecem, Then os textos vêm do catálogo de hoje (`features/real/messages.ts`) e os valores são formatados só por `features/real/money.ts` (FR19).
- **AC4.1.3** — Given a configuração padrão, When abro o app, Then o REAL continua desligado e essas telas não aparecem no menu (FR19, FR4.4).

Prioridade: Must. Depende de: US1.5. INVEST: grupo de telas com o mesmo objetivo [Q2]; testável no Jest, no spec `real-bot-wallet` e nas capturas.

## Grupo 5 — O `apps/admin` (B5, Must)

### US5.1 — Entrar e navegar no admin pela moldura do canvas

Como **Rafael (P2)**, quero a entrada, o menu, o topo e as abas do REAL do admin no layout do canvas, para operar o beta numa ferramenta com o mesmo visual do produto.

- **AC5.1.1** — Given as pranchetas `AdminNav`, `AdminTop` e `AdminRealTabs`, When abro uma tela do admin, Then a moldura fica igual à prancheta, e os testes da tela verdes (FR20).
- **AC5.1.2** — Given uma tela do admin, When ela abre, Then o h1 fica no topo; nas telas do REAL, o selo "REAL" aparece sem símbolo e as abas Usuários, Tokens bloqueados, Kill switch REAL, Divergências e Restauração seguem a prancheta (FR20.1).
- **AC5.1.3** — Given o topo, When ele aparece, Then a nota fixa "Sem acesso a ledger, operações ou carteira completa dos convidados…" fica junto do h1, ligada a ele por `aria-describedby` (FR20.2, desvio nº 17).
- **AC5.1.4** — Given uma tela do admin, When rolo até o fim, Then o rodapé legal fica no fim do conteúdo (FR20.3, desvio nº 18).
- **AC5.1.5** — Given a prancheta `AdminEntrar`, When abro a entrada do admin, Then ela fica igual à prancheta, com "Conectar Phantom" e "Conectar Solflare" sempre à vista (FR21).

Prioridade: Must. Depende de: US1.1. INVEST: pequena, testável no Jest e nas capturas.

### US5.2 — Operar o beta pelas telas do admin

Como **Rafael (P2)**, quero as telas de estado, convites, feedback, filtro padrão, metas, kill switch e pedidos LGPD no layout do canvas, para acompanhar o beta e atender pedidos com o visual aprovado.

- **AC5.2.1** — Given a prancheta `AdminEstado`, When abro o estado do sistema, Then a tela fica igual à prancheta (4 cartões e depois os grupos), e o elemento com `data-state="known|unknown"` continua fora de componente do Radix, com o teste Jest dele verde (FR22, FR22.2).
- **AC5.2.2** — Given as pranchetas `AdminFeedback` (cartões), `AdminPedidos` (cabeçalho "Ações" visível) e `AdminPedido`, When abro cada tela, Then ela fica igual à prancheta, e os testes da tela verdes (FR22).
- **AC5.2.3** — Given as pranchetas `AdminConvites`, `AdminFiltro`, `AdminMetas`, `AdminKillSwitch` (o geral) e `AdminPedidoNovo`, When abro cada tela, Then ela fica igual à prancheta, com o comportamento de hoje, e os testes da tela verdes (FR22.3).
- **AC5.2.4** — Given o filtro padrão, When eu o mudo, Then a mudança continua auditada e só o papel ADMIN consegue fazê-la (FR22.3).

Prioridade: Must. Depende de: US5.1. INVEST: grupo de telas com o mesmo objetivo [Q2]; testável no Jest e nas capturas.

### US5.3 — Cuidar do REAL pelas telas do admin

Como **Rafael (P2)**, quero as telas do REAL do admin no layout do canvas, para acompanhar usuários, liberações, divergências, restauração e o kill switch REAL com o mesmo visual.

- **AC5.3.1** — Given as pranchetas `AdminRealDivergencias`, `AdminRealKillSwitch` e `AdminRealTokens`, When abro cada tela, Then ela fica igual à prancheta: Divergências com a ordem das colunas e o botão "Compensar" (por lançamento compensatório; desvio nº 16), Kill switch REAL com a linha de estado, "O que muda" e o motivo na tela, e Tokens bloqueados com a frase do efeito na tela; os testes da tela verdes (FR22).
- **AC5.3.2** — Given as pranchetas `AdminRealUsuarios`, `AdminRealUsuario` e `AdminRealRestauracao`, When abro cada tela, Then ela fica igual à prancheta, com o comportamento de hoje, e os testes da tela verdes (FR22.3).
- **AC5.3.3** — Given uma liberação do REAL em vigor, When ela aparece, Then o estado é "Vigente" no lugar de "Ativa" (FR22.1).

Prioridade: Must. Depende de: US5.1. INVEST: grupo de telas com o mesmo objetivo [Q2]; testável no Jest e nas capturas.

### US5.4 — Ler os termos do admin sem sessão

Como **Rafael (P2)**, quero os termos e a política do admin como páginas públicas no layout do canvas, para poder abri-los sem entrar.

- **AC5.4.1** — Given a prancheta `AdminTermos`, When abro os Termos de uso ou a Política de privacidade do admin sem sessão, Then cada página fica igual à prancheta, com o desvio nº 15: fora da moldura, com o cabeçalho "MemeTrade Admin" e as abas "Termos de uso" e "Política de privacidade", e o texto legal não muda; os testes da tela verdes (FR23).

Prioridade: Must. Depende de: US1.1. INVEST: pequena, testável no Jest e nas capturas.

## Dependências

```mermaid
flowchart LR
  US1_1["US1.1"] --> US1_2["US1.2"]
  US1_1 --> US1_4["US1.4"]
  US1_2 --> US1_5["US1.5"]
  US1_3["US1.3"] --> US1_5
  US1_4 --> US1_5
  US1_5 --> US2_1["US2.1"] --> US2_5["US2.5"]
  US1_5 --> US2_3["US2.3"] --> US2_2["US2.2"]
  US1_5 --> US2_4["US2.4"]
  US1_5 --> US3_1["US3.1"]
  US1_5 --> US3_2["US3.2"]
  US1_5 --> US3_3["US3.3"]
  US1_5 --> US4_1["US4.1"]
  US1_1 --> US5_1["US5.1"] --> US5_2["US5.2"]
  US5_1 --> US5_3["US5.3"]
  US1_1 --> US5_4["US5.4"]
  US1_6["US1.6 (fim de cada parte)"]
```

Em texto: a tipografia (US1.1), a moldura (US1.2), "desconhecido" (US1.3) e a entrada (US1.4) formam a fatia do esqueleto (US1.5). A fatia libera o scanner, o painel e a busca (US2.1, US2.3, US2.4); o botão (US2.2) depende do detalhe do token do scanner, e o cenário de carga (US2.5) depende da busca. As telas do PAPER (US3.1 a US3.3) e do REAL (US4.1) dependem da fatia. O admin (US5.1 a US5.4) depende só da tipografia. A US1.6 não tem posição fixa: é conferida no fim de cada parte. A ordem de entrega das partes (B1, B2, B3, B4, B5) vem do backlog e da regra de revisão por parte (Q4 do escopo).

## Assumptions & Open Questions

None.
