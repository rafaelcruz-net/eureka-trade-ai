# L1 — Documentos legais públicos (U1 do intent `261109-termos-lgpd`)

Contrato da U1 `u1-legal-documents` (histórias US1.1 a US1.3, US2.1, US2.2 e US2.4 a US2.6). As rotas são públicas, só de leitura, e servem os termos de uso, a política de privacidade e o aviso de risco do catálogo versionado. A especificação gerada do código fica em [`apps/api/openapi/openapi-guest.yaml`](../../apps/api/openapi/openapi-guest.yaml) e também em [`openapi-admin.yaml`](../../apps/api/openapi/openapi-admin.yaml), porque o app do administrador lê as mesmas rotas. O bloco L1 de `contract-summary.md` foi atualizado junto com o código.

## Rotas

| Rota | Resposta | Regras |
|---|---|---|
| `GET /api/v1/legal/current` | `LegalDocuments` da versão vigente efetiva | BR1.1, BR1.7, BR1.8 |
| `GET /api/v1/legal/versions` | `LegalVersionRef[]`: vigente e anteriores, mais nova primeiro; legacy com `provisional: true` | BR1.9 |
| `GET /api/v1/legal/versions/{version}` | `LegalDocuments` de uma versão do histórico; fora dele, `404 NOT_FOUND` | BR1.10 |

- **Sem sessão:** `GET` e `HEAD` não pedem token. Outro método sem sessão recebe `401 UNAUTHENTICATED`, como as demais rotas; com sessão, `405`.
- **CORS:** as origens dos dois apps (`GUEST_APP_ORIGIN` e `ADMIN_APP_ORIGIN`), só `GET` e `HEAD`, sem credenciais, expondo só `ETag`.
- **Cache:** respostas `200` e `304` levam `Cache-Control: public, max-age=300` e um `ETag` forte (SHA-256 do corpo, montado na subida). `If-None-Match` igual responde `304` sem corpo. `404`, `429` e erros mantêm `no-store`.
- **Nulos explícitos:** `privacy` e os `summary` vão como `null` numa versão legacy; um campo de implantação ausente vai como `null` ("a definir"). Os campos nunca são omitidos.
- **Limite:** 60 requisições por minuto por IP do cliente (`memetrade.legal.rate-limit-per-minute`), com contadores próprios. Excedeu: `429 RATE_LIMITED` com `Retry-After`. A lista `MEMETRADE_LEGAL_RATE_LIMIT_INTERNAL_NETWORKS` isenta só o par direto da conexão (os contêineres `web` e `admin`), nunca o `X-Forwarded-For` nem o gateway da ponte. O perfil `loadtest` eleva o limite em `application-loadtest.yml`.
- **Saúde:** o componente `legalDocuments` fica sempre `UP`, com os detalhes `currentVersion` e `publishable`. Quando falta algum dos três campos de implantação, ele mostra `publishable=false`, e o alerta `LEGAL_NOT_PUBLISHABLE` lê esse detalhe. Ele não fica `DEGRADED` porque a ordem de status do actuator põe `DEGRADED` antes de `UP`, o que derrubaria a saúde geral (NFR7.3). Ele não entra nos grupos de liveness e readiness.

## Catálogo e ativação

Cada versão é uma pasta em `apps/api/src/main/resources/terms/<versão>/`:

| Arquivo | Conteúdo | Obrigatório |
|---|---|---|
| `version.properties` | `version`, `current`, `legacy`, `effectiveAt` (instante UTC), `legalReviewedAt` (data), `legalReviewedBy` | sempre (`effectiveAt` inclusive) |
| `terms.txt`, `risk-notice.txt` | texto simples; uma linha `## Título` abre uma seção | sempre |
| `privacy.txt` | política de privacidade, com as seções exigidas | versão não legacy |
| `terms-summary.txt`, `privacy-summary.txt` | 5 a 7 tópicos, um por linha | versão não legacy |
| `retention.tsv` | `dataItem`, `purpose`, `period`, `endAction`, separados por tabulação | versão não legacy |

Na subida, a API lê o catálogo uma vez. A versão marcada (`current=true`) é a vigente se for **ativável**:
- revisada (data e responsável da revisão jurídica) ou legacy;
- com `effectiveAt` não posterior ao relógio;
- publicável (três campos de implantação) quando `MEMETRADE_LEGAL_REQUIRE_PUBLISHABLE=true`; a legacy é isenta disso.

Se a marcada não for ativável, vale a ativável de vigência mais recente **anterior** a ela, pela data e nunca pelo nome, e o log traz `WARN Legal version <v> ignored: <motivo>`. Sem nenhuma ativável, a API não sobe e diz o motivo. Arquivo acima de 200 KB, mais de 100 seções por versão, resumo fora de 5 a 7 tópicos ou arquivo obrigatório ausente também impedem a subida.

O aceite no convite só aceita a versão vigente efetiva, e a Conta só acha versões do histórico. Uma versão ignorada ou futura nunca é aceita nem exibida (BR1.16).

## Situação das versões

- **v1 (legacy):** textos provisórios do beta PAPER. Vigente até 2026-11-20 e mantida no histórico.
- **v2 (rascunho, nunca publicado):** redigida a partir do que o sistema fazia no beta PAPER. Foi **substituída pela v3** e ficou com `current=false`, sem `legalReviewedAt` nem `legalReviewedBy`. Ela nunca é ativada nem listada, e cada subida registra `Legal version v2 ignored: not legally reviewed`. A pasta continua porque uma versão nunca é apagada nem reescrita como outro texto.
- **v3 (vigente até 2026-12-22, quando a v5 passou a valer, intent `261113-trading-real-bot`, U6, etapa 19):** termos, aviso de risco e política de privacidade com o REAL. Os textos descrevem a carteira do bot com a chave no KMS, o teto, o saque só para a carteira principal, os três modos, a Jupiter, as taxas da rede, os limites e o kill switch. Eles trazem as três frases do AC1.1.3: perda de todo o valor depositado, responsabilidade compartilhada da carteira do bot e nenhuma promessa de lucro. A tabela de retenção mantém as 13 linhas da v2 e acrescenta 9 linhas dos dados do REAL (revisão 03, R-12): carteira do bot, ledger, ordens, pedidos de decisão, saídas condicionais, liberações, conferências, divergências e comandos ao TxSigner. Os prazos são os das purgas e dos gatilhos das migrações 0019, 0021 e 0022, e o ledger e os depósitos nunca são apagados. O `RetentionCatalog` tem as mesmas 22 linhas para a v3 e a v4, e cada tabela das purgas do REAL declara o seu prazo (J7). O `RetentionConformanceTest` compara o catálogo com a versão vigente linha por linha e confere que a tabela da v2, nunca editada, é o começo do catálogo. O responsável do projeto autorizou a ativação em 2026-11-20, depois da autorização do advogado: `effectiveAt=2026-11-20T00:00:00Z`, `legalReviewedAt=2026-11-20` e `legalReviewedBy=Assessoria jurídica do projeto`. Esses campos são genéricos por escolha do responsável.
- **v4 (nunca entra em vigor, intent `261221-textos-legais`):** termos, aviso de risco e política do lançamento do beta, com data de `2027-01-01T00:00:00Z`. A v5 passou a valer antes e traz tudo o que ela tem, por isso a v4 está com `current=false`. Ela não aparece no app nem no histórico e não pode ser aceita, nem depois de 2027-01-01. A pasta continua porque uma versão nunca é apagada nem reescrita.
- **v5 (marcada como atual, intent `261221-site-comercial`):** a v4 com o pedido de convite do site na política. Mudam só a política, o resumo dela e a tabela de retenção, que ganha a linha 23. Os termos e o aviso de risco são os da v4. O advogado aprovou o texto como está, e o fundador escolheu a data, os dois em 2026-12-22: `effectiveAt=2026-12-22T00:00:00Z`, `legalReviewedAt=2026-12-22` e `legalReviewedBy=Assessoria jurídica do projeto`, genérico como na v3. É a versão que o REAL exige (`memetrade.real.required-terms-version`).
- **v6 (em preparação, intent `261229-cadastro-usuario`):** a v5 com o cadastro na política. Mudam só a política, o resumo dela e a tabela de retenção, que ganha as linhas 24 a 28. Os termos e o aviso de risco são os da v5. Ela espera a resposta do advogado ao [rascunho](../../aidlc/spaces/default/intents/261229-cadastro-usuario/inception/delivery-planning/rascunho-politica-v6.md), por isso está com `current=false` e **sem campos de revisão**. A API a ignora em qualquer data: ela não aparece, não entra no histórico e não pode ser aceita. A data `2027-06-01` é só provisória, porque o campo é obrigatório.

A tabela de retenção da página é a da versão em vigor: 22 linhas com a v3, 23 com a v5, 28 com a v6. O texto e a tabela são montados juntos na subida.

### Pôr a v5 em vigor

O código já está pronto: a v5 está marcada, com a revisão e a data, e o REAL a exige. Ela passa a valer na primeira implantação feita a partir de 2026-12-22. A API escolhe a versão só na subida.

1. Implante. Durante a troca, a API antiga e a nova convivem por alguns minutos, e cada uma mostra a versão dela.
2. Confira em `/privacidade` que a versão mostrada é a v5.
3. O app pede o novo aceite a quem só aceitou uma versão anterior, e o REAL passa a exigir a v5. A leitura da carteira do bot e o saque continuam disponíveis.
4. Só depois do passo 2, ligue o pedido de convite, numa implantação própria, e publique o site. As outras condições estão em [`apps/site/README.md`](../../apps/site/README.md).

**Rollback:** desligue antes o pedido de convite. Depois volte a implantação anterior: ela mostra a versão que valia nela, com a exigência dela no REAL.

A v5 tem revisão registrada, por isso um texto novo é uma pasta nova.

### Pôr a v6 em vigor

A v6 promete coisas que o produto só faz com o cadastro inteiro. Por isso, antes de marcar a v6, confira as quatro condições:

1. **O advogado respondeu**, inclusive à pergunta 9, sobre contas de menores: o texto diz que a conta "é encerrada", e o cadastro recusado ainda deixa vender e sacar. Se ele mudou uma frase, mude primeiro o `TermsV6ContentTest` e depois a pasta `terms/v6/`. A v6 ainda não valeu, então pode mudar.
2. **As partes U4, U5, U6 e U7 estão prontas.** Elas fazem o que o texto diz: barrar quem não tem cadastro válido (U4), dar as telas para completar o cadastro, vender e sacar (U5), mostrar os dados na Conta, levá-los para a cópia e aceitar a correção (U6) e bloquear a conta com motivo (U7).
3. **A data chegou.** O commit só entra em `main` no dia da vigência ou depois.
4. **A v4 está resolvida.** A v4 tem revisão e a data 2027-01-01. Hoje só a marca na v5, que tem data anterior, a deixa de fora. Quando a marca passar para a v6, a v4 volta a contar: ela aparece no histórico, embora ninguém a tenha usado, e vale no lugar da v5 se a v6 for marcada antes da data dela. O fundador decide antes se ela pode aparecer no histórico ou se a regra de ativação muda. O `TermsV6ActivationTest` mostra esse comportamento.

Depois, num commit só da v6, siga a lista de "Pôr uma versão nova em vigor", com `v6` no lugar da versão nova e `v5` no lugar da marcada, e implante. Mude também o `TermsV6ActivationTest`, a conta dos testes que hoje esperam a v6 sem revisão (`RetentionTableSourceTest` de `identity/infra`) e a seção "Situação das versões" deste documento.

Com a v6 em vigor, o app pede o novo aceite a todos. A leitura da carteira do bot e o saque continuam disponíveis sem ele. Só então o cadastro pode ser ligado: fora do ambiente de teste, a API não sobe com `MEMETRADE_REGISTRATION_ENABLED=true` enquanto a v6 não valer. O roteiro completo está em [`cadastro-publicacao.md`](../runbooks/cadastro-publicacao.md).

### Pôr uma versão nova em vigor

Só depois da confirmação do advogado. Nunca preencha a revisão antes dela. Faça tudo numa só mudança:

- em `version.properties` da versão nova: `legalReviewedAt`, `legalReviewedBy`, `effectiveAt` e `current=true`;
- em `version.properties` da versão marcada até então: `current=false`. Os textos dela não mudam;
- em `application.yml`: `memetrade.real.required-terms-version` com a versão nova. O `RequiredTermsVersionTest` falha se só uma das duas mudar;
- nos testes de `apps/api/src/test/java/com/memetrade/` que fixam a versão atual: `identity/infra/TermsV3ContentTest`, `identity/infra/TermsV5ActivationTest`, `privacy/RetentionConformanceTest` e as contas do REAL em `botwallet/AbstractRealIT`, `bots/web/AbstractRealCloseRoutesIT`, `realexecution/web/RealRoutesIT` e `realexecution/web/SigningSessionServerTimeIT`.

**Essa mudança só entra em `main` na data da versão nova ou depois dela.** Qualquer implantação sai de `main`: se a mudança entrasse antes, o REAL já exigiria a versão nova enquanto a API ainda oferece a anterior para o aceite, e ninguém conseguiria operar no REAL até a data.

### Campos de revisão e testes

Os campos de revisão são **internos**. Só o `LegalCatalogReader` e o `LegalVersion` os leem, para decidir a ativação (BR1.1). Nenhuma resposta da API (`LegalDtos`) e nenhuma tela os mostra, e o `TermsV3ReacceptanceTest` confere isso. Em `version.properties`, os acentos vão como escape Unicode (`í`), porque o arquivo é lido em ISO-8859-1.

Os textos da v3 dizem o que o código faz (revisão 03): os limites valem antes de cada compra, e as vendas não passam por eles. O bot nunca compra token com dado `unknown`, mas uma posição aberta pode ser vendida. A venda total para com o kill switch, uma divergência ou uma restauração, e só o saque do SOL livre fica garantido. A taxa da rede sai da carteira principal no modo Assinada e da carteira do bot quando ela executa a ordem.

Com a v3 vigente, todo convidado que aceitou só a v1 recebe `403 TERMS_REACCEPTANCE_REQUIRED` com `currentVersion=v3` em todas as rotas fora dos prefixos permitidos. As exceções são a leitura da carteira do bot (`GET /api/v1/real/bot-wallet`) e as rotas de saque. Com `MEMETRADE_LEGAL_REQUIRE_PUBLISHABLE=true` e algum campo de implantação ausente, a v3 é ignorada como não publicável e a v1 continua vigente.

Os testes de integração usam o relógio fixo 2026-10-28. Nesse instante a v3 é futura e a v1 é a vigente do catálogo real, o que mantém esses testes determinísticos. A v3 como vigente é provada com o relógio em 2026-11-20 no `TermsV3ContentTest` e no `TermsV3ReacceptanceTest`.

Os testes, o smoke e o ponta a ponta usam o catálogo de teste `apps/api/src/test/resources/terms-test/reviewed/`, com uma v2 marcada como revisada só para teste. O `infra/docker-compose.test.yml` monta esse catálogo, só para leitura, e ele nunca vai para a imagem.

## Checklist de abertura do beta

Antes de abrir o beta aos convidados:

1. **Texto final:** feito na v5 (2026-12-22). Um texto novo vira uma pasta nova (a `terms/v6/` já existe, em preparação), nunca uma edição da v5.
2. **Revisão registrada:** feita em `terms/v5/version.properties`, com `legalReviewedAt`, `legalReviewedBy` e `effectiveAt`.
3. **Campos de implantação:** definir `MEMETRADE_LEGAL_STORAGE_LOCATION`, `MEMETRADE_LEGAL_INTERNATIONAL_TRANSFER` e `MEMETRADE_LEGAL_DPO_EMAIL` no ambiente (Parameter Store na nuvem) e ligar `MEMETRADE_LEGAL_REQUIRE_PUBLISHABLE=true` em produção.
4. **Conferência:** o componente de saúde `legalDocuments` mostra `UP`, `currentVersion=v5` e `publishable=true`. `/privacidade` não mostra "a definir" nem o aviso de versão não publicada, e o log de subida só traz o `WARN ... ignored: not legally reviewed` da v2 (o rascunho substituído) e o da v6 (em preparação). Uma subida antes de 2027-01-01 traz também o da v4, `effective in the future`; a partir dessa data ela some do log, e a v5 continua a atual.
5. **Banco novo:** os dados de desenvolvimento e teste são descartados antes da abertura (ambiente novo, FR3.3 do intent).
6. **Rede interna da nuvem:** `MEMETRADE_LEGAL_RATE_LIMIT_INTERNAL_NETWORKS` recebe só as sub-redes privadas dos apps `web` e `admin`, nunca a do balanceador.
7. **Retenção e auditoria (U2):** cumprir o checklist de `docs/privacy/u2-retencao-e-auditoria.md`: chave HMAC da auditoria no gerenciador de segredos e as duas consultas de conferência vazias. A tabela de retenção de `/privacidade` vem do catálogo do Privacy.
8. **Novo aceite (U3):** a partir da U3, toda versão nova que passa a ser a vigente efetiva ativa a trava de novo aceite para todos os convidados. Siga "Publicar uma versão nova dos termos" em [`u3-reacceptance.md`](u3-reacceptance.md).

## Páginas dos apps

- `/termos` e `/privacidade` existem nos dois apps, sem sessão e fora da entrada do administrador. São montadas no servidor do app, que lê a API pela origem interna `API_INTERNAL_ORIGIN` (no Compose, `http://api:8080`). Essa origem nunca vai para o navegador nem para uma variável `NEXT_PUBLIC_*`.
- O servidor de cada app guarda uma resposta de sucesso por 300 s por URL. Erros e `404` nunca são guardados, e a página mostra "Tentar de novo".
- `?versao=vN` mostra uma versão do histórico com a faixa "Esta não é a versão vigente". Uma versão inexistente mostra "Versão não encontrada".
- O rodapé (`SiteFooter`) aparece em todas as telas dos dois apps e nas páginas legais. No app do convidado, com sessão, ele mostra também "Versão aceita: vX", lida da Conta uma vez por sessão.
- "Fazer um pedido" leva à Conta com sessão e à entrada sem sessão. No app do administrador, leva à entrada do app do convidado.

## Carga

`LOAD_SCENARIO=legal scripts/load-test.sh` (perfis `test,loadtest`) roda 20 usuários por 5 minutos: metade nas páginas e metade na API. O cenário reprova com p95 de página acima de 2 s, p95 da API acima de 300 ms ou qualquer 5xx. O relatório fica em `docs/perf/u1-legal-documents-<data>.md`. A opção `legal` do workflow `load-test.yml` é acrescentada pelo responsável do projeto.
