# Resumo da geração de código — textos legais v4 (`261221-textos-legais`)

Trabalho sem Units (escopo `express`, Test Strategy Minimal). Nada foi commitado ainda.

## Arquivos

**Criados**
- `apps/api/src/main/resources/terms/v4/`:
  - `version.properties`: `current=true`, `effectiveAt=2027-06-01T00:00:00Z`, revisada pelo fundador;
  - `terms.txt`;
  - `terms-summary.txt` (7 tópicos);
  - `risk-notice.txt`;
  - `privacy.txt`;
  - `privacy-summary.txt` (7 tópicos);
  - `retention.tsv` (as mesmas 22 linhas da v3).
- `apps/api/src/test/java/com/memetrade/identity/infra/TermsV4ActivationTest.java` (8 casos).
- `apps/api/src/test/java/com/memetrade/identity/infra/TermsV4ContentTest.java` (10 casos).

**Alterados**
- `apps/api/src/main/resources/terms/v3/version.properties`: só `current=false` e um comentário; os textos da v3 não mudaram.
- `apps/api/src/test/java/com/memetrade/identity/infra/TermsV3ContentTest.java`: um caso ajustado (abaixo).
- `apps/api/src/test/java/com/memetrade/privacy/RetentionConformanceTest.java`: um caso ajustado (abaixo).
- `apps/web/src/features/legal/LegalDocument.tsx` e `messages.ts`; `apps/admin/src/features/legal/LegalDocument.tsx` e `messages.ts`: a faixa `legal-paper-notice` saiu, com o texto `paperNotice`.
- `apps/web/src/features/legal/LegalDocument.test.tsx` (dois casos) e `apps/admin/src/features/legal/LegalDocument.test.tsx` (um caso): passam a conferir que a faixa não aparece.
- `apps/web/e2e/legal-documents/smoke.spec.ts`: confere que a faixa não aparece (`toHaveCount(0)`). O `verify.sh` não mudou.
- `infra/terraform/environments/mainnet.tfvars.example`: os três campos legais com os valores reais.

## Decisões

- A troca da v3 pela v4 usa a lógica que já existe (`LegalActivation`): a v4 fica marcada como vigente e, até 2027-06-01, vale a v3. Na data, todos aceitam de novo, exceto na leitura da carteira do bot e no saque.
- Seções novas nos termos:
  - controladora (Cubo Tecnologia, CNPJ e endereço);
  - quem pode usar (18 anos);
  - limitação de responsabilidade;
  - suspensão e encerramento (com o saque sempre disponível);
  - propriedade intelectual;
  - mudanças nos termos;
  - lei e foro do domicílio do usuário;
  - contato.
- Seções novas na política:
  - quem é a controladora;
  - encarregado;
  - direitos do art. 18 da LGPD, com a portabilidade pelo tipo "outro" e a reclamação à ANPD;
  - operadores pelo nome (AWS, CoinGecko, Jupiter, Helius, QuickNode);
  - transferência internacional, com estas salvaguardas: criptografia, acesso restrito e o contrato da AWS;
  - armazenamento no navegador;
  - menores de idade.
- No aviso de risco: uma seção "Serviços de terceiros".
- Marca "MemeTrade" em todos os textos legais.

## Testes

- **Primeiro vermelhos, antes dos textos:**
  - `TermsV4ActivationTest`: 8 de 8 em erro ("version v4 has no terms.txt");
  - `TermsV4ContentTest`: 10 de 10 vermelhos.
- **Depois dos textos**, rodado de dentro de `apps/api` com `./mvnw -q test -Dtest=... -Djacoco.skip=true`: 131 casos, 0 falhas, nas classes TermsV4Activation (8), TermsV4Content (10), TermsV3Content (13), LegalTextContent (6), RetentionConformance (16), TermsProhibitedTerms (2), CurrentTermsActivation (5), TermsCatalogActivation (21), TermsV3Reacceptance (14), TermsV3RealRoutes (13), LegalDocumentsControllerView (5), PrivacyRetentionConformance (4), TermsCatalog (9), LegalDocumentsHealthIndicator (2) e IdentityProperties (3). O `spotless:check` passou limpo.
- **Apps web:**
  - Jest `apps/web` em `src/features/legal`: 55 de 55; em `src/content` e `src/lib/i18n`: 13 de 13;
  - Jest `apps/admin` em `src/features/legal`: 39 de 39;
  - `tsc --noEmit`, ESLint e Prettier limpos nos arquivos tocados.
- **Testes ajustados** (nenhum caso apagado):
  - `TermsV3ContentTest.v3IsTheOnlyVersionMarkedCurrentAndV2IsNoLongerMarked`: confere que a v4 é a única marcada e que a v3 deixou de ser marcada, mantendo a vigência de 2026-11-20;
  - `RetentionConformanceTest.theRetentionTableOfEveryNonLegacyVersionEqualsTheCatalogOrIsAnEarlierPrefixOfIt`: a versão marcada passou a ser a v4, e a v2 e a v3 ficam como anteriores;
  - os três casos Jest e o spec da faixa, como descrito acima.

## Testes que não rodaram aqui

O `mvnw verify` completo (com os ITs e o JaCoCo), o `scripts/verify.sh` e o spec `e2e/legal-documents` não rodaram, porque a máquina local não tem memória para eles. A prova é a CI depois do commit (jobs `backend`, `frontend`, `admin`, `smoke` e `e2e`).

## Desvios do plano

1. O `RetentionConformanceTest` também lia a marca de vigente e foi ajustado, como o Step 6 permite. Ele não estava na lista nominal.
2. O plano dizia que, sem os campos de implantação, valeria a v3. O código, na verdade, cai na v1, porque nessa situação a v3 também não é publicável. O teste confere o comportamento real (a v4 ignorada como `NOT_PUBLISHABLE`) e ganhou um caso com os campos preenchidos, em que a v4 vale.

## Pontos de atenção para o fundador

- **REAL e a versão exigida:** a configuração `memetrade.real.required-terms-version` está em `v3` (`apps/api/src/main/resources/application.yml:143`). A partir da vigência da v4, quem aceitar só a v4 não consegue ativar o REAL. Trocar para `v4` agora bloquearia o REAL até a vigência. A troca tem de ser feita junto com a data real de vigência, e os ITs do REAL que gravam o aceite da v3 mudam junto.
- **Rótulo das páginas legais:** "MemeTrade Analytics" ainda aparece no rótulo em volta das páginas legais (`legalMessages.brand`), fora dos textos.
- **Questões abertas:** a data real de vigência; a revisão por advogado.

## Revisão pedida pelo fundador (Step 10)

O fundador pediu: "Segue os dados: São Paulo, SP, 04282000". O endereço da Cubo Tecnologia em `terms/v4/terms.txt` e `terms/v4/privacy.txt` passou a ser "Rua dos Macaxas, 130, São Paulo, SP, CEP 04282-000". Os resumos não trazem o endereço e não mudaram.

O teste `TermsV4ContentTest.theTermsAndThePolicyNameTheControllerWithItsCnpjAndAddress` passou a conferir também "sao paulo, sp" e "04282-000". O texto fica sem acento porque o `normalize()` do teste tira os acentos antes de comparar.

Esse teste falhou primeiro com o texto antigo, como esperado: 1 falha. Depois da mudança, todos ficaram verdes: `TermsV4ContentTest` 10, `TermsV4ActivationTest` 8, `LegalTextContentTest` 6 e `TermsProhibitedTermsTest` 2. O `spotless:check` passou limpo.
- **Novo aceite:** publicar a v4, ou seja, chegar a data de vigência, pede novo aceite a todos os convidados.

## Mudança pedida pelo fundador depois do Build and Test (2026-12-21)

O fundador pediu: "Faça a v4, virar a vigente, coloque a data de lancamento para 01/01/2027, retire o historico de versões pois o v4 se tornará a versão oficial". Nas perguntas de esclarecimento, escolheu "Tirar só da tela" e "Trocar para v4".

- **Data:** `terms/v4/version.properties` passou a `effectiveAt=2027-01-01T00:00:00Z`. Até essa data vale a v3. O `TermsV4ActivationTest` e o comentário do `TermsV3ContentTest` acompanham a nova data.
- **REAL:** `memetrade.real.required-terms-version` passou de `v3` para `v4` (`application.yml`). Os quatro ITs do REAL que gravavam só o aceite da v3 (`AbstractRealIT`, `AbstractRealCloseRoutesIT`, `RealRoutesIT`, `SigningSessionServerTimeIT`) passam a gravar o aceite da v3 e da v4.
- **Histórico de versões fora da tela, nos dois apps:**
  - a seção "Histórico de versões" e o componente `VersionHistory` saíram;
  - as páginas `/termos` e `/privacidade` ignoram o `?versao=` e mostram sempre a versão vigente;
  - saíram também a faixa de versão antiga e a tela "Versão não encontrada";
  - o carregador `loadLegalPage` lê só `/current`.

  As versões antigas continuam no catálogo da API, como registro interno, e as rotas `/api/v1/legal/versions` não mudaram.
- **Testes ajustados:**
  - os casos que conferiam o histórico, a faixa de versão antiga e o `?versao=` passaram a conferir que nada disso aparece;
  - os dois casos do `VersionHistory` no `legal-parts.test.tsx` do web e o caso do histórico no `LegalPage.test.tsx` do admin saíram junto com o componente; ficou o caso da data inválida;
  - os casos do carregador para versão antiga, versão inexistente e versão inválida viraram dois: "lê só a vigente" e "falha da vigente é erro";
  - o spec `e2e/legal-documents/smoke.spec.ts` confere que `?versao=v1` e `?versao=v9` mostram a versão vigente, sem histórico.
- **Rodado localmente:**
  - API, 139 casos sem falha (as classes legais e os testes do seed do REAL);
  - Jest do `apps/web` (`features/legal` e `content`), 56 de 56;
  - Jest do `apps/admin` (`features/legal` e `content`), 39 de 39;
  - `tsc`, ESLint, Prettier e `spotless:apply` limpos.

  Os ITs do REAL rodam só na CI.

## Rótulo de versão fora das páginas legais (2026-12-21)

O fundador pediu: "Tire o label dos termos - Versão v4 · vigente desde 01/12/2026 (UTC)".

- **O que saiu:** a linha `legal-version` embaixo do título das páginas `/termos` e `/privacidade` dos dois apps, com a versão, a data e "(versão provisória)". Saíram também os textos `version` e `provisional` e a função `formatEffectiveDate`, que não tem mais uso.
- **Testes:**
  - os casos que liam o rótulo passaram a conferir que ele não aparece;
  - os dois casos da função `formatEffectiveDate`, um no web e um no admin, saíram junto com ela;
  - o `zz-u2-screen-width` e a suíte de capturas esperam agora o título (`legal-title`), não o rótulo.
- **Rodado localmente:** Jest do web, 55 de 55; Jest do admin, 38 de 38; `tsc`, ESLint e Prettier limpos.
