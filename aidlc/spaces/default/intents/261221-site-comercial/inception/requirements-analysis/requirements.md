# Requisitos: site comercial público do MemeTrade

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- Ideação: `intent-statement.md` (estágio `intent-capture/`), `constraint-register.md` (C-01 a C-25) e `raid-log.md` (estágio `feasibility/`), `scope-document.md` e `intent-backlog.md` (estágio `scope-definition/`), `wireframes.md`, `user-flow.md`, `rough-mockups-questions.md` e `reviews/review-01.md` (estágio `rough-mockups/`).
- Código existente (base de conhecimento do código, commit `cbb6f99`): `business-overview.md`, `architecture.md` e `code-structure.md` em `aidlc/spaces/default/codekb/eureka-trader-ai/`, e `developer-scan.md` (estágio `reverse-engineering/`).
- Práticas: `team-practices.md` (estágio `practices-discovery/`) e as regras de `team.md` e `project.md`.
- Respostas desta etapa: `requirements-analysis-questions.md`, Q1 a Q9, e o resumo confirmado pelo fundador.
- Etiquetas usadas abaixo: `[Qn]` é a resposta n desta etapa; `[RM-Qn]` é a resposta n dos esboços (`rough-mockups-questions.md`); `[SD-Qn]` é a da definição de escopo; `[F-Qn]` é a da viabilidade; `C-nn`, `R-nn`, `A-nn`, `I-nn` e `D-nn` são os IDs do `constraint-register.md` e do `raid-log.md`; `RV-nn` é um achado de `rough-mockups/reviews/review-01.md`.

## Análise da intenção

O MemeTrade ainda não tem uma página pública. O fundador quer pôr no ar, no domínio raiz, a página única do canvas aprovado, nos temas claro e escuro, para explicar o produto a quem não o conhece e receber pedidos de convite para o beta [`intent-statement.md`]. O objetivo não é abrir o produto: a primeira leva de convites vai a no máximo 20 pessoas, só no PAPER, e nenhum convite sai antes da fatia verde na mainnet e das pendências SP-09, SP-10, SP-16, SP-17 e SP-18 (C-16, C-17). O site junta uma lista de espera que o fundador trata no admin e mede quantas visitas viram pedidos, sem ferramenta de terceiro e sem cookie [F-Q4].

- **Tipo**: funcionalidade nova, em várias partes (um app estático novo, rotas públicas e uma tabela na API, uma tela no admin, o texto da política e a infraestrutura na AWS).
- **Complexidade**: padrão. O risco principal é técnico: a CSP por hash numa página gerada (R-01); o segundo é jurídico: a política aprovada a tempo (R-02, R-03).
- **Medidas de sucesso**: pedidos de convite por semana e conversão de visitantes (pedidos ÷ visitas), sem meta até as 4 primeiras semanas de dados (R-07) [`intent-statement.md`].

## Requisitos funcionais

### FR1. Página do site (P1, Must)

- **FR1.1** A página única segue as pranchetas "Site · tema claro" e "Site · tema escuro" do canvas (`docs/design/site-comercial/canvas`): topo, chamada principal com o formulário, "Em resumo", funcionalidades, como funciona, simulado e real, segurança, facilidades, perguntas, chamada final e rodapé [`scope-document.md` P1]. Cada seção tem um título h2, menos "Em resumo", que fica sem título visível e com nome acessível, como no canvas; a página tem um único h1 [RV-08, Q6].
  - Dado o build do site, quando a página é aberta em 1440 px nos dois temas, então cada seção do canvas aparece na ordem do canvas, e a comparação com a prancheta, numa tabela por prancheta no resumo da Unit, só lista desvios aprovados pelo fundador.
- **FR1.2** O tema claro vale na primeira visita. O botão "Tema escuro" troca o tema e guarda a escolha no aparelho, com a mesma chave do app (`memetrade.theme`); na próxima visita, o tema guardado vale antes da primeira pintura, sem piscar o outro tema. Se a escolha guardada estiver ausente, inválida ou ilegível (armazenamento bloqueado), vale o tema claro, sem erro na tela (C-05).
  - Dado o tema escuro escolhido, quando a página é recarregada, então ela pinta já no tema escuro, sem nenhuma violação de CSP.
- **FR1.3** A partir de 1120 px, a página segue o arranjo das pranchetas; abaixo disso, vira coluna única, adaptada a partir delas [RM-Q1, corrigida no desenho funcional da U4, Q1]. Em tela pequena, o topo mostra a marca, o botão de tema, "Entrar" e "Pedir convite", sem os links das seções [RM-Q2]. De 320 px a 1439 px, a página nunca rola para o lado; a prévia do app e o bloco "Resultado por modo" empilham ou rolam dentro de uma região própria, com nome acessível [Q6; RV-02].
  - Dada a página em 320 px, 360 px e numa largura intermediária (por exemplo, 768 px), nos dois temas, quando ela é medida, então a largura do documento não passa a da janela.
- **FR1.4** Os acréscimos ao canvas são três, cada um na lista de desvios para a aprovação do fundador nas capturas: um rótulo visível "Exemplo ilustrativo" na prévia do app; o link "Pular para o conteúdo", o primeiro item focável da página; e o comportamento de 320 px a 1439 px do FR1.3 [Q6; RV-06, RV-08].
- **FR1.5** Os destinos dos links: "Entrar" abre a entrada do app; "Termos de uso", "Política de privacidade" e "Aviso de risco" (no rodapé e na frase do formulário) abrem as páginas públicas que o app já tem; "Pedir convite", no topo e na chamada final, leva ao formulário (`#convite`), e o foco vai ao campo de e-mail (C-11) [`intent-statement.md`].
- **FR1.6** Todos os textos da página, inclusive os `aria-label`, vêm de um catálogo do site em português do Brasil, coberto pela varredura de termos proibidos (C-07, C-15). A chamada final fica como no canvas, "Peça o seu convite e receba o acesso por e-mail", porque o fundador manda o link do convite para o e-mail do pedido [Q2]. O texto de maiores de 18 anos e o aviso de risco ficam junto do formulário, só como frase, sem caixa de confirmação [RM-Q7]. O cartão "P&L por bot e por modo" é a única troca de texto do canvas, para dizer só o que o app faz [desenho funcional da U4, Q2].
- **FR1.7** Cada pergunta da seção de perguntas abre e fecha no lugar, pelo teclado e pelo toque, e anuncia se está aberta ou fechada.
- **FR1.8** Sem JavaScript, a página mostra todo o conteúdo e, no lugar do formulário, a frase "Para pedir o convite, ative o JavaScript no navegador" [Q7; RV-07].

### FR2. Pedido de convite (P2, Must)

- **FR2.1** O formulário tem um campo de e-mail, o botão "Pedir convite" e a frase com o link da política de privacidade (C-13). Antes de enviar, o navegador confere o formato do e-mail e o tamanho (até 254 caracteres, depois de tirar os espaços das pontas); se falhar, a mensagem aparece junto do campo, em texto, nada é enviado e o foco vai ao campo [RM-Q4, Q7].
- **FR2.2** Com o e-mail válido, o navegador envia o pedido à rota pública nova da API, com uma `Idempotency-Key` gerada no navegador [`team-practices.md` Q11]. O botão mostra que o envio está em andamento e não aceita um segundo clique. Quando a API aceita o pedido, ou quando o e-mail já tinha pedido, o formulário dá lugar à mesma mensagem: "Pedido recebido. Os convites saem aos poucos, sem data marcada."; a mensagem recebe o foco e é anunciada [RM-Q3, Q7].
- **FR2.3** Quando a API recusa por limite (`429`) ou falha (erro 5xx, sem resposta, tempo esgotado), a mensagem aparece acima do botão, em texto e não só em cor, com "tente de novo mais tarde"; ela é anunciada, o e-mail continua no campo e o foco fica no botão [RM-Q4, Q7].
- **FR2.4** A API recusa com `400` (formato `ProblemDetail` de hoje) um e-mail ausente, fora do formato ou com mais de 254 caracteres. Antes de guardar, a API normaliza o e-mail: tira os espaços das pontas e passa tudo para minúsculas; pontos e o trecho depois de "+" não mudam.
- **FR2.5** O mesmo e-mail normalizado nunca gera um segundo pedido, nem com dois envios ao mesmo tempo. A resposta a um segundo pedido é igual à do primeiro, para o site não revelar quem já pediu [RM-Q3].
  - Dado um pedido guardado para `pessoa@exemplo.com`, quando chega um pedido de ` Pessoa@Exemplo.com `, então nenhum pedido novo é guardado e a resposta é a mesma do primeiro.
- **FR2.6** O `POST` sem `Idempotency-Key` é recusado como as demais escritas; repetido com a mesma chave, ele não gera um segundo pedido [`team-practices.md` Q11].
- **FR2.7** O pedido guarda só o e-mail normalizado e o instante em que foi feito, em UTC. Nada guarda o IP, o navegador ou outro dado de quem pediu.

### FR3. Guarda e apagamento do pedido (dado pessoal)

- **FR3.1** O pedido é apagado 90 dias depois de feito, ou quando vira convite, o que vier primeiro (C-14) [`project.md#Mandated`]. Uma limpeza agendada apaga em lotes só os pedidos que passaram do prazo, com relógio injetável.
  - Dado um pedido feito há 90 dias menos 1 minuto e outro há 90 dias mais 1 minuto, quando a limpeza roda, então só o segundo é apagado.
- **FR3.2** Emitir o convite a partir de um pedido e apagar o pedido acontecem juntos: se a emissão falha, o pedido fica; se o convite sai, o pedido não existe mais [Q3].
- **FR3.3** O fundador pode apagar um pedido à mão, com confirmação [SD-Q2].
- **FR3.4** O pedido entra no catálogo de retenção e na declaração da limpeza, com o prazo de 90 dias, conferidos pelos testes de conformidade de retenção (`RetentionConformanceTest`, `RetentionEnforcerDeclarationTest`) [`team-practices.md` Q6].

### FR4. Lista de espera no admin (P3, Must)

- **FR4.1** Uma tela nova "Lista de espera", com rota e rótulo próprios, separada de "Pedidos" (pedidos de titular), num item do menu do admin com ícone, só para o papel ADMIN [RM-Q5; `team.md#Code Style`].
- **FR4.2** A tabela mostra o e-mail, a data do pedido e "Apagado em" (data do pedido mais 90 dias), as datas com dia, mês e ano no fuso do fundador; não há coluna de situação, porque o pedido sai da lista quando vira convite ou é apagado. Os pedidos mais antigos vêm primeiro, com paginação como as outras listas do admin [Q4; RV-04].
- **FR4.3** Sem pedidos, a tela explica que os pedidos feitos no site aparecem ali [RM-Q5].
- **FR4.4** "Emitir convite" abre o diálogo de convite de hoje: o fundador escolhe o tenant ativo e a validade (de 1 hora a 30 dias), com as mesmas recusas; o link do convite aparece uma vez, com "Copiar link". Quando o convite sai, o pedido é apagado (FR3.2). O convite continua sem guardar o e-mail. Se o fundador fechar o diálogo sem copiar o link, ele revoga o convite na tela "Convites" e emite outro por lá, com o e-mail que ainda tem [Q3; RV-03].
- **FR4.5** "Apagar" pede confirmação; cancelar deixa a lista como estava [SD-Q2].
- **FR4.6** Enquanto uma ação roda, o botão mostra que está em andamento e não aceita um segundo clique; se ela falhar, uma mensagem em texto diz o que houve e a linha fica. Se o pedido já tiver saído (por outra aba ou pela limpeza), a tela avisa em texto e atualiza a lista. Depois que uma linha sai, o foco vai para a linha seguinte ou, se a lista ficar vazia, para o título da tela [Q4; RV-04].
- **FR4.7** Em 360 px, a tabela rola dentro de uma região própria (`TableScroll`, com nome acessível) e a página não rola para o lado [Q4; RV-05; `project.md#Code Style`].
- **FR4.8** A emissão de convite a partir de um pedido e o apagamento à mão são auditados, com o identificador do pedido e nunca o e-mail.
- **FR4.9** O e-mail aparece na tela como texto: marcação ou caracteres de controle num e-mail guardado nunca são interpretados.

### FR5. Contagem de visitas (P4, Should)

- **FR5.1** Cada abertura da página conta uma visita no dia (UTC), por uma chamada à rota pública nova da contagem. Recarregar conta de novo, porque nada identifica a pessoa [Q5]. A chamada e a rota nunca gravam cookie nem guardam IP, navegador ou identificador (C-10) [`project.md#Forbidden`].
- **FR5.2** Uma abertura feita por um robô que se declara como robô no cabeçalho do navegador não conta; o cabeçalho é lido e nunca guardado [Q5; R-05].
- **FR5.3** Uma falha da contagem nunca muda a página nem o formulário, e o navegador não repete a chamada.
- **FR5.4** No topo da "Lista de espera", um resumo mostra visitas, pedidos e conversão (pedidos ÷ visitas) de hoje, dos últimos 7 dias e dos últimos 28 dias, com a indicação de que o número é indicativo. Com zero visitas no período, a conversão aparece como "sem dados", nunca como erro ou zero [Q5].
- **FR5.5** A contagem de pedidos por dia, usada na conversão, vem de um total diário que não guarda e-mail, para continuar certa depois que os pedidos são apagados.

### FR6. Política de privacidade (P5, Must)

- **FR6.1** O texto da política ganha a finalidade "pedido de convite": o dado é o e-mail; o uso é só mandar o convite, pela caixa de e-mail do fundador; a guarda é de 90 dias ou até o pedido virar convite. Ganha também uma frase sobre a contagem de visitas: por dia, sem cookie, sem IP e sem identificar a pessoa. A linha de retenção do pedido entra no `retention.tsv` da versão. O texto vai ao advogado [Q1, Q2, Q5; C-13].
- **FR6.2** Se o advogado aprovar o texto revisto antes de 2027-01-01, ele entra na própria v4, que passa a valer nessa data. Se a aprovação chegar depois, a v4 vale com o texto aprovado hoje, o texto revisto vira a v5, com o novo aceite que o app já exige (hoje só do fundador), e o site espera essa aprovação [Q1, Q9; R-03].
- **FR6.3** A frase do formulário aponta para a página da política de privacidade no app (FR1.5).
- **FR6.4** O site só é publicado depois de o advogado aprovar a política com a finalidade "pedido de convite" e o prazo de guarda [`project.md#Mandated`; D-01].

### FR7. Infraestrutura do site na AWS (P6, Should)

- **FR7.1** O Terraform do site cria, na conta `mainnet` e na região `us-east-1`: um bucket S3 privado, lido só pelo CloudFront; um CloudFront com a política de cabeçalhos que leva a CSP gerada no build; um certificado para o domínio raiz e o `www`; os registros de DNS; e o redirecionamento do `www` para o domínio raiz (C-01, C-02, C-21) [`team-practices.md` Q10].
- **FR7.2** O Terraform novo ganha testes em `infra/terraform/tests/`; os testes, o `terraform validate` e o Checkov rodam à mão, com o resultado no resumo da Unit; nenhum `plan` contra a conta real e nenhum `apply` neste trabalho [`team-practices.md` Q10].
- **FR7.3** O texto pronto do workflow de publicação: envio ao S3 e invalidação do CloudFront, credencial AWS por OIDC restrita ao bucket e à invalidação, cada publicação marcada com o SHA do commit, rollback publicando de novo a saída do build do SHA anterior, e o smoke do site (a página abre no domínio raiz com a CSP no cabeçalho, o `www` redireciona e o formulário chega à API) [`team.md#Deployment`].

### FR8. Textos prontos para os workflows

- **FR8.1** Saem na primeira fatia, para o fundador aplicar antes do ponto de controle do esqueleto: o job `site` do `ci` (instalação pelo lockfile, lint, formatação, tipos, Jest com o piso de 80%, build estático e a guarda da CSP), o `pnpm audit` do `apps/site` no `security` e a entrada npm de `/apps/site` no Dependabot (C-22) [`team-practices.md` Q1].
- **FR8.2** O texto pronto do workflow manual de capturas do site, que roda a suíte de capturas própria do `apps/site` nos dois temas, em 1280 px e 360 px, nos três motores [`team-practices.md` Q5].
- **FR8.3** O cenário de carga novo das duas rotas públicas em `scripts/load/`, com o seu teste `node:test`, e o texto pronto para o `load-test.yml` [`team-practices.md` Q9].

## Requisitos não funcionais

- **NFR1. CSP por hash** — A CSP do site autoriza scripts por hash SHA-256 calculado no build, sem `'unsafe-inline'` nem `'unsafe-eval'`, sem origem de terceiro, e nenhum elemento tem o atributo `style` (C-03, C-04) [`project.md#Forbidden`]. A CSP vem de um único arquivo gerado no build, lido pelo servidor local da fatia e pelo Terraform do CloudFront. Passa/falha: um teste sobre a saída do build falha se um script inline não tiver o hash na CSP, se a CSP tiver `'unsafe-inline'`, `'unsafe-eval'` ou outra origem, se houver `style` ou `<style>` sem hash, se a página apontar para script, fonte, imagem ou folha de estilo de outra origem, ou se o texto do script do tema divergir do aprovado; e o spec de ponta a ponta falha em qualquer violação de CSP no navegador [`team-practices.md` Q7].
- **NFR2. Acessibilidade** — O site cumpre WCAG 2.1 AA nos dois temas [RM-Q6]. Passa/falha: o spec de ponta a ponta roda o axe na página nos dois temas e falha em qualquer violação; a rolagem lateral é conferida em 320 px e 360 px; o teste de contraste lê as duas paletas com texto 4,5:1 e borda de campo e anel de foco 3:1, inclusive os pares das mensagens de sucesso e de erro do formulário [`team-practices.md` Q8; RV-07]. A "Lista de espera" segue o nível básico do beta, como o resto do admin [RM-Q6].
- **NFR3. Dados pessoais fora dos logs** — Nenhum log, métrica, auditoria ou resposta de erro leva o e-mail, o IP ou o corpo do pedido; o log das rotas novas só tem o modelo da rota [`team.md#Code Style`]. Passa/falha: um teste confere o log e as respostas das duas rotas com um e-mail e um IP conhecidos.
- **NFR4. Limites contra abuso** — Pedido de convite: 5 por minuto por IP; não há limite por e-mail, porque ele revelaria quem já pediu, e o pedido único (FR2.5) já evita a repetição [desenho funcional da U1, Q3]. Contagem de visitas: 60 por minuto por IP. Acima do limite, `429 RATE_LIMITED` com `Retry-After`, no formato `ProblemDetail`. Os valores ficam na configuração da API, e o contador por IP não grava o IP em disco (C-09) [Q8; R-04]. Passa/falha: testes com o relógio injetável recusam a 6.ª chamada no mesmo minuto e aceitam de novo depois do `Retry-After`.
- **NFR5. CORS** — As duas rotas aceitam só a origem do site (o domínio raiz), só os métodos delas, só os cabeçalhos de que precisam (inclusive `Idempotency-Key`) e nenhuma credencial; nenhuma outra rota passa a aceitar a origem do site (C-08) [`team-practices.md` Q11]. Passa/falha: `GuestCorsPolicyTest` e um teste novo das duas rotas.
- **NFR6. Contrato e listas fechadas** — As rotas novas entram no `openapi-guest.yaml`, no `tenancy/route-registry.yml` como `GLOBAL` e nas listas fechadas (`RouteRegistryTest`, `U7ContractsTest`, `GuestOpenApiContractTest`); a rota da lista de espera entra no `openapi-admin.yaml`, e os tipos do admin são gerados dele (C-12) [`team.md#Code Style`]. A tabela nova entra por uma migração aditiva, com `--rollback` e o seu teste de migração.
- **NFR7. Desempenho das rotas públicas** — Um cenário de carga novo cobre as duas rotas; o relatório registra as pausas do GC e o heap usado, sem portão [`project.md#Testing Posture`]. Meta: p95 de até 1 s para cada rota com 20 usuários simultâneos, como o cenário `charts` [`team.md#Testing Posture`]. A publicação da API com essas rotas só sai com um run verde desse cenário no mesmo SHA [`team-practices.md` Q9].
- **NFR8. Observabilidade** — A API expõe métricas de pedidos aceitos, pedidos recusados por motivo (limite, formato, idempotência), visitas contadas e execuções da limpeza; uma regra de alerta em `infra/observability/` dispara quando as recusas por limite passam de um valor configurado por hora, e o `promtool check rules` a valida [Q8; R-04].
- **NFR9. Admin e app sem mudança de visual** — Nenhum arquivo do `apps/web` nem do `apps/admin` muda de valor por causa do site; a "Lista de espera" usa o kit do admin como está (C-19) [`project.md#Forbidden`]. Passa/falha: os testes de paridade e a captura da "Lista de espera" na suíte `apps/web/e2e-captures/`, nos dois temas.
- **NFR10. Testes** — Os testes do pedido único por e-mail, da guarda de 90 dias e do apagamento ao virar convite são escritos antes do código; o resto segue a ordem das demais camadas. O `apps/site` tem o piso de 80% de linhas no Jest, os testes de contraste, de paridade do tema, das fontes e do script do tema com o `apps/web`, o `font-guard`, os termos proibidos e a lista fechada de `dependencies` [`team-practices.md` Q2, Q6]. A referência de casos do `verify.sh` é medida no commit de partida da primeira parte e conferida no fim de cada parte, sem perda.
- **NFR11. Custo** — O custo novo na AWS cabe no teto de US$ 400 por mês da conta `mainnet` (C-20).

## Constraints

- Técnicas: C-01 a C-12 do `constraint-register.md` (site estático em S3 e CloudFront, domínio raiz, CSP sem `'unsafe-inline'`, nada de terceiro, dois temas, fontes locais, catálogo em português, rotas públicas com CORS próprio, limites, contagem sem cookie nem IP, links para o app, contrato e listas fechadas).
- Regulatórias e de produto: C-13 a C-19 (política aprovada antes de publicar, guarda de 90 dias, nenhuma promessa de lucro, pedir convite não envia convite, convites presos à mainnet verde e às pendências, página única em português, admin sem mudança de visual).
- Organizacionais: C-20 a C-25 (teto de custo, só a conta `mainnet` em `us-east-1`, workflows só pelas mãos do fundador, prova do ponto de controle pela CI e pelas capturas, sem data fixa, o fundador decide sozinho).
- Código: cada pasta de versão dos textos legais se declara imutável e o `retention.tsv` das versões não legacy precisa ser igual ao `RetentionCatalog`; o fundador decidiu revisar a v4 antes de ela valer [Q1], e o desenho define como os testes de conformidade aceitam a linha nova [`developer-scan.md`].
- Código: emitir convite exige um tenant ativo e o convite não guarda e-mail [`developer-scan.md`; Q3].
- Código: o `IdempotencyKeyFilter` exige `Idempotency-Key` em todo `POST` sob `/api/v1/` [`developer-scan.md`].

## Assumptions

- [assumption] O domínio raiz fica na mesma zona de DNS do `app` e da `api`, na conta `mainnet`; o nome entra como variável do Terraform, como os outros hosts (A-01).
- [assumption] S3, CloudFront e certificado custam poucos dólares por mês no volume do beta (A-02); o desenho da infraestrutura traz a estimativa.
- [assumption] A normalização do e-mail é só tirar os espaços das pontas e passar para minúsculas: tratar pontos ou "+" como iguais juntaria endereços diferentes em alguns provedores, e o custo de um pedido repetido é baixo.
- [assumption] Os dias da contagem e do resumo são dias em UTC, porque instantes são gravados em UTC [`project.md#Mandated`]; o resumo diz isso.
- [assumption] Os totais diários de visitas e de pedidos não são dado pessoal (não têm e-mail, IP nem identificador) e ficam guardados enquanto o produto existir.
- [assumption] Quem pedir para apagar o próprio pedido de convite escreve ao contato da política, e o fundador apaga o pedido à mão (FR3.3); o pedido de convite não entra na tela de pedidos de titular, que é para quem tem conta.
- [assumption] A emissão de convite a partir de um pedido reaproveita o serviço de convites de hoje, com as mesmas regras de validade e uso único.

## Out of scope

- Outros idiomas e páginas além da página única (blog, preços, imprensa) [`intent-statement.md`].
- CAPTCHA, ferramentas de análise de terceiros, cookies e pixels (C-04) [`scope-document.md`].
- Envio de e-mail pelo produto (confirmação do pedido ou entrega do convite): o fundador manda o link pela caixa de e-mail dele [Q2; `scope-document.md`].
- Guardar o e-mail no convite ou ligar o convite ao pedido depois de emitido [Q3].
- `apply` na AWS, publicação do site e envio dos convites (C-17) [`scope-document.md`].
- Mudança no visual do `apps/admin` (C-19).
- Meta numérica das métricas, definida depois das 4 primeiras semanas de dados (R-07).
- Alterar os workflows; o AI-DLC entrega só o texto pronto (C-22).
- Contar pessoas únicas (marca no aparelho ou identificador) [Q5].

## Open questions

- Qual gerador do site estático cumpre a CSP por hash sem script inline instável (R-01): fica para o desenho; um gerador fora do Next.js é um pacote novo e entra com decisão registrada do fundador [`team.md#Code Style`].
- Como a chamada da contagem chega à API (um `POST` com `Idempotency-Key`, com preflight de CORS, ou outro formato com isenção registrada): fica para o desenho [`team-practices.md` Q11; `developer-scan.md`].
- Como os testes de conformidade de retenção aceitam a linha nova do pedido de convite com as versões v2 e v3, que não mudam: fica para o desenho [`developer-scan.md`].
- Quais marcas de robô no cabeçalho do navegador deixam a visita de fora: fica para o desenho (R-05).
- Valor do alerta de recusas por limite (NFR8): fica para o desenho, com o volume medido no cenário de carga.

## Assumptions & Open Questions

- As premissas e as questões abertas estão nas seções "Assumptions" e "Open questions" acima; nenhuma delas muda uma decisão do fundador desta etapa.
