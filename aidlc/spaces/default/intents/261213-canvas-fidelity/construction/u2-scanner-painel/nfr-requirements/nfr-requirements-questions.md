# Requisitos não funcionais — U2 `u2-scanner-painel` — Perguntas

Base: `construction/u2-scanner-painel/functional-design/` (`rules.md` BR1.1 a BR7.3, `functional-spec.md` F1 a F5, `entities.md`, `functional-design-questions.md` Q1 a Q7), `inception/requirements-analysis/requirements.md` (NFR1 a NFR15, com NFR5 a NFR8 próprios desta Unit), `inception/contract-design/contract-summary.md` (C1, C2, C6), `aidlc/spaces/default/codekb/eureka-trader-ai/technology-stack.md` e o código de hoje (`ScannerQueryParser.java`, `ScannerRateLimitFilter.java`, `ScannerMetrics.java`, `application.yml` e `application-loadtest.yml` com o histograma de `http.server.requests`, `scripts/load/charts.mjs`, `apps/web/src/middleware.ts` com `Referrer-Policy: no-referrer`, `apps/web/src/features/auth/origin.ts` e `infra/terraform/modules/services/alb.tf` com os logs de acesso do balanceador por 90 dias) [desc] [scope].

As respostas das perguntas Q1, Q2 e Q4 seguem a opção recomendada, por pedido do fundador de 2026-12-14 ("Faça sempre todas as recomendadas") [desc]. A Q3 toca segurança e foi respondida pelo próprio fundador em 2026-12-14 (B, "Tirar search da URL"), depois de a revisão 1 corrigir a premissa da pergunta (R-02). A confirmação do resumo está desligada neste intent.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As perguntas das etapas anteriores são citadas como "Qn do desenho funcional", "Qn dos contratos" e "Qn das práticas", todas respondidas.

## Assumptions & Open Questions

- A Q3 (rastro de um texto Base58 colado por engano no campo de busca) foi respondida pelo fundador em 2026-12-14 com B ("Tirar search da URL"): o termo não vai ao endereço da página nem ao histórico do navegador; o pedido à API continua com `?search=` (C1 sem mudança), e o log de acesso do balanceador continua gravando o termo, risco que sobra registrado em `security-requirements.md`. É um desvio do FR7.5 e da AC2.1.4 de `requirements.md` decidido pelo fundador.

## Já decidido

- As metas de carga vêm dos requisitos e do desenho funcional e não voltam a ser perguntadas: p95 de até 1 s para a lista com busca, a lista sem busca e a leitura do painel, com 20 pessoas; cada contêiner (`api` e `worker`) abaixo de 900 MB; pausas do GC e heap no relatório, sem portão (NFR5; BR7.1, BR7.2; `project.md`).
- Nenhum índice, tabela ou migração; uma meta não cumprida volta ao fundador com os números (NFR5.2; BR1.10).
- O limite de 60 leituras por pessoa em 60 s do grupo `scanner` não muda, e a leitura do painel cai nesse balde (NFR6; BR5.8).
- A validação do termo (aparar, 1 a 44 caracteres, `^[A-Za-z0-9$._-]+$`, `400 VALIDATION_FAILED`) e o `safeOrigin` com `/bots/new` (Q7 do desenho funcional, decisão do fundador) já estão decididos (C1; BR1.2; BR4.5).
- A CSP do `apps/web` não muda, nenhum componente usa `style` e nenhum pacote novo de produção entra (NFR12, NFR13).

## Q1. [Desempenho da tela] A U2 ganha um teto numérico para o tamanho do JavaScript entregue ao navegador?

A U2 não acrescenta pacote nem arquivo de fonte. O código novo é o campo de busca, o bloco "Mais filtros", o detalhe fixo e o cartão "Do scanner", todos com os componentes do kit. Hoje nenhuma ferramenta da CI mede o tamanho do JavaScript por página.

A. Sem teto numérico nesta Unit. O controle é estrutural: nenhum pacote novo de produção (a lista fechada do `real-lint.test.ts` não muda), nenhum arquivo de fonte novo (o teto de 107 520 bytes do `font-guard.test.ts` da U1 continua) e o `guest-bundle-test.mjs` sem mudança (Recomendada: sem ferramenta nova na CI, que é do fundador; o crescimento fica limitado ao código da própria Unit)
B. Um teto em KB por página, medido com uma ferramenta nova na CI
X. Other (please specify)

[Answer]: A

## Q2. [Observabilidade] A busca ganha uma métrica ou um alerta próprio na API?

A rota da lista já é medida pela métrica `http.server.requests` do Spring Boot (histograma ligado no `application.yml`), com o rótulo `uri` no modelo da rota (`/api/v1/scanner/tokens`, sem a query) e o rótulo `status`. As leituras com e sem busca caem no mesmo modelo de rota.

A. Sem métrica nem alerta novos. A latência e os códigos 400, 429 e 503 da lista com busca aparecem na `http.server.requests` de hoje; a separação entre lista com busca, lista sem busca e leitura do painel fica no relatório do cenário de carga; as regras de alerta de `infra/observability/` não mudam. O termo nunca vira rótulo de métrica (Recomendada: a busca não cria job, fila nem recurso novo, a fase de operação fica fora do escopo `mvp`, e um rótulo com o tipo de busca daria pouca informação além do relatório de carga)
B. Um contador novo `scanner.list.reads` com o rótulo `search` (`none`, `prefix`, `mint`) e o resultado
X. Other (please specify)

[Answer]: A

## Q3. [Segurança] Como tratar um texto Base58 colado por engano no campo de busca? (fica com o fundador)

O app valida o termo antes de enviar: uma frase com espaços (como uma frase mnemônica) e um texto com mais de 44 caracteres (como a chave de 64 bytes exportada por uma carteira, com cerca de 88 caracteres Base58) são recusados no navegador e nunca saem dele. Um texto Base58 de 32 a 44 caracteres passa, porque é o formato de um mint.

Premissa corrigida na revisão 1 (R-02): a validação **não** protege toda chave exportada. Uma chave secreta de 32 bytes (a semente) em Base58 tem 43 ou 44 caracteres, exatamente o formato de um mint, e é indistinguível dele; ela passa pela validação de 1 a 44 caracteres. Só as frases com espaço e as chaves de 64 bytes (cerca de 88 caracteres) são recusadas. Esse texto vai para o endereço da página (e para o histórico do navegador) e para o pedido à API, e o log de acesso do balanceador na AWS (`alb.tf`, 90 dias) grava a URL do pedido com a query. A API não grava o valor em log, métrica nem trilha (a resposta 400 cita só o nome do campo). O `Referrer-Policy: no-referrer` do `apps/web` impede que o endereço vá a outro site.

A. Aceitar o risco que sobra e registrá-lo no modelo de ameaças desta Unit: o formato aceito é o de um mint, que é dado público; as frases mnemônicas e as chaves exportadas pelas carteiras são recusadas no navegador; a API nunca grava o valor; o log do balanceador expira em 90 dias. Nenhuma mudança de desenho (Recomendada: o campo diz "Símbolo ou endereço", o projeto nunca pede chave nem frase, e as outras opções mudam o FR7.5 ou a infraestrutura)
B. Tirar o `search` do endereço da página e mandá-lo só no pedido (muda o FR7.5 e a BR2.4: a busca deixa de sobreviver à recarga e ao link)
C. Mascarar a query string nos logs de acesso do balanceador (mudança de infraestrutura, fora deste intent)
X. Other (please specify)

[Answer]: B

Decisão do fundador (2026-12-14, escolha "Tirar search da URL"), tomada com a premissa corrigida acima: o termo da busca não é escrito no endereço da página nem no histórico do navegador; ele vive só no estado do app, se perde ao recarregar a página e não entra em link compartilhado. O pedido à API continua com `?search=` (C1 sem mudança), então o log de acesso do balanceador (`alb.tf`, 90 dias) continua gravando o termo; esse risco que sobra fica registrado na tabela de ameaças de `security-requirements.md`. Os demais filtros do scanner continuam no endereço da página, como hoje. É um desvio do FR7.5 e da AC2.1.4 ("fica no endereço da página") decidido pelo fundador, levado ao desenho funcional (BR2.4).

## Q4. [Carga] Onde roda o teste `node:test` do cenário de carga?

O NFR5.1 de `requirements.md` pede o `load-test-charts.test.mjs` "verde na CI". Conferido no código: nenhum job do `ci.yml` roda hoje os testes de `scripts/load/` (o `load-test.yml` só roda o `load-test.mjs`, à mão), e só o fundador altera `.github/workflows/`.

A. O teste roda com `node --test scripts/load/load-test-charts.test.mjs` antes do push, como os testes de lista fechada, e o resultado entra no resumo da Unit. O texto pronto da U2 traz, além de `charts` nas opções do `load-test.yml`, uma proposta de passo do `ci.yml` que rode `node --test scripts/load/`, que o fundador aplica se quiser (Recomendada: não muda workflow pelas mãos do AI-DLC e deixa a prova registrada; a proposta resolve a lacuna para todos os cenários de carga de uma vez)
B. Esperar o fundador pôr o passo no `ci.yml` antes de fechar a U2
X. Other (please specify)

[Answer]: A
