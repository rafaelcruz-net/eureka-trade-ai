# Desenho dos contratos — Fidelidade ao canvas — Perguntas

Base: a descrição inicial do intent [desc], o escopo `mvp` [scope], `inception/units-generation/unit-of-work.md` e `unit-of-work-dependency.md` (U1 a U5; U2 a U5 dependem só da U1), `inception/domain-design/components.md` e `decisions.md` (ADR-001 a ADR-007), `inception/requirements-analysis/requirements.md` (FR7, FR8, FR9; NFR5), conferidos no código de hoje (`apps/api/openapi/openapi-guest.yaml`, rota `GET /api/v1/scanner/tokens` com `cursor`, `limit`, `sort`, `order` e os seis filtros; `ScannerQueryParser`, que devolve `400 VALIDATION_FAILED` listando todos os campos inválidos). O modelo de formato é a etapa de contratos do intent `261211-canvas-charts`.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As perguntas das etapas anteriores são citadas como "Qn dos requisitos", "Qn do desenho do domínio" e "Qn das Units", todas respondidas e com o resumo confirmado.

## Assumptions & Open Questions

None.

## Já decidido

- **Busca:** parâmetro `search` na rota que já existe; 1 a 44 caracteres ASCII (letras, dígitos e `$ . _ -`); começo do símbolo sem diferenciar caixa; mint exato só para 32 a 44 caracteres Base58; campo vazio é "sem busca"; termo inválido é 400; o termo entra no cursor (FR7; Q2 dos requisitos; Q1 e Q2 do desenho do domínio).
- **Dentro do servidor:** `TokenSearch` na interface pública `MarketListingQuery` do `marketdata`, como `Optional<TokenSearch>` no `ListingRequest` (com construtor secundário que mantém a assinatura de hoje), consumido pelo `scanner` (ADR-001). Neste monólito, as interfaces Java públicas entre módulos são contratos de esquema compartilhado (`project.md`, Corrections).
- **Botão do detalhe:** link para o assistente que já existe com `?chain=&mint=`, sem mudança no servidor (FR9; revisão das Units).
- **Tipos do web:** gerados do `openapi-guest.yaml`, nunca escritos à mão, com `check:api` na CI (`team.md`, Code Style).

## Q1. [Versão] Como o parâmetro novo entra no contrato da rota?

A. Como mudança aditiva na `v1`: um parâmetro opcional `search` (`schema: string`, `minLength: 1`, `maxLength: 44`, `pattern: ^[A-Za-z0-9$._-]+$`) na rota de hoje, sem versão nova. Sem o parâmetro, a resposta é a mesma de hoje, inclusive o cursor (o resumo do cursor só ganha `|search=` quando há busca). O `GuestOpenApiContractTest`, o `U7ContractsTest` e o `RouteRegistryTest` ganham o parâmetro, e os tipos do web são gerados de novo (Recomendada: o único consumidor é o `apps/web`, que sai na mesma imagem; quem já pagina continua com o cursor válido)
B. Uma rota nova (`GET /api/v1/scanner/tokens/search`), separada da lista
C. Uma versão nova da rota (`/api/v2/scanner/tokens`)
X. Other (please specify)

[Answer]: A

## Q2. [Erros] Como o termo inválido volta para o app?

O `ScannerQueryParser` de hoje responde `400 VALIDATION_FAILED` no `ProblemDetail`, listando todos os campos inválidos de uma vez, inclusive parâmetro desconhecido ou repetido.

A. O mesmo `400 VALIDATION_FAILED` de hoje, com `search` na lista de campos inválidos (longo demais, caractere fora do formato ou parâmetro repetido) ao lado dos outros campos do mesmo pedido. O campo vazio não é erro: o app nem manda o parâmetro. O app mostra a mensagem do catálogo abaixo do campo, que diz o formato aceito, sem repetir o texto do servidor (Recomendada: nenhum código de erro novo para o app tratar; o formato de erro da rota não muda)
B. Um código próprio, `400 INVALID_SEARCH_TERM`, só para a busca
X. Other (please specify)

[Answer]: A

## Q3. [Entre Units] Como ficam escritos os contratos de código que a U1 entrega para a U2, a U3, a U4 e a U5?

As Units seguintes usam a moldura com o h1 por propriedade (`AppShell` com `title`, `titleTag`, `titleId` e o foco ao abrir; `AdminShell` com `title`), as peças `PageHeading` e `NavItem`, as seções dos catálogos de texto com a lista fechada da varredura e as seis variáveis novas do tema.

A. Num bloco de esquema compartilhado no `contract-summary.md`, com as assinaturas TypeScript das propriedades e os nomes das variáveis do tema, dono U1. Mudança aditiva (propriedade opcional nova, variável nova) é livre; mudar ou tirar uma propriedade é decidido no ponto de controle da Unit que muda, e os testes de paridade e de um h1 por tela pegam a quebra (Recomendada: as Units seguintes leem um contrato só, e a quebra é pega pelos testes que já estão no plano)
B. Sem contrato escrito: cada Unit lê o código da U1 quando começar
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **Rota:** `search` entra como parâmetro opcional da `v1` em `GET /api/v1/scanner/tokens` (1 a 44 caracteres, `^[A-Za-z0-9$._-]+$`), sem rota nem versão nova. Sem o parâmetro, a resposta e o cursor são os de hoje. Os testes de contrato e de lista fechada ganham o parâmetro, e os tipos do web são gerados de novo.
- **Erro:** o termo inválido volta no `400 VALIDATION_FAILED` de hoje, com `search` na lista de campos inválidos. O campo vazio não é enviado. O app mostra a mensagem do catálogo com o formato aceito.
- **Entre Units:** as assinaturas TypeScript da moldura (`AppShell`, `AdminShell`), de `PageHeading` e `NavItem`, as seções dos catálogos e as seis variáveis novas do tema ficam num bloco de esquema compartilhado no `contract-summary.md`, com dono U1. Acrescentar é livre; mudar ou tirar é decidido no ponto de controle da Unit que muda.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
