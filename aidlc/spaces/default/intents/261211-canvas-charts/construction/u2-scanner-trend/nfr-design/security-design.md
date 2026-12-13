# Desenho de segurança — U2 `u2-scanner-trend`

Base:
- `nfr-requirements/security-requirements.md` (NFR4.1 a NFR4.5, NFR11.1 a NFR11.3, NFR13.1), na versão revisada (lista e tendência iguais com termos pendentes, só pedido autenticado conta no limite, mint Base58 de 32 a 44 caracteres);
- `functional-design/rules.md` (BR3.1 a BR3.4, BR4.4, BR4.5);
- `inception/contract-design/contract-summary.md` (C2, C3, C6);
- `nfr-design-questions.md` (as decisões e a confirmação do resumo);
- no código: o `ScannerRateLimitFilter`, o `tenancy/route-registry.yml`, o padrão de validação do mint do `AssessmentController` e as regras ArchUnit de fronteiras.

## Cadeia da rota da tendência (NFR4.1, NFR4.3)

A rota `GET /api/v1/scanner/trends` passa pelos mesmos filtros e na mesma ordem que a lista `GET /api/v1/scanner/tokens`:

1. **Correlação:** o `correlationId` da requisição entra no MDC, como hoje.
2. **Autenticação:** sem token de acesso de convidado válido, `401` em `ProblemDetail`.
3. **Novo aceite dos termos:** com termos pendentes, `403 TERMS_REACCEPTANCE_REQUIRED`. A rota fica fora da exceção da carteira do bot e do saque, como a lista; as duas rotas do grupo `scanner` se comportam igual.
4. **Limite do scanner:** o `ScannerRateLimitFilter` (`FilterOrder.RATE_LIMIT`, depois da autenticação) passa a mapear o caminho normalizado `/api/v1/scanner/trends` para o grupo `scanner`, por igualdade exata, como `/api/v1/scanner/tokens`. A chave do limitador é a pessoa (`userId`) e o grupo, então a lista e a tendência dividem as mesmas 60 leituras por minuto. Acima disso, `429 RATE_LIMITED` com `Retry-After`, sem contagem no corpo. Sem grupo novo e sem mudar o número.
5. **Validação e leitura,** no controlador.

- **Só pedido autenticado conta:** o filtro já deixa passar sem contar quem não tem `Principal`, e a autenticação responde `401` antes dele. Um `401` nunca gasta o limite.
- **`401` fora do C3:** a rota responde `401` sem sessão, como toda rota do convidado com `security: accessToken`, embora o C3 não liste essa resposta. O comportamento vem do requisito NFR4.1 e não muda o contrato: o `openapi-guest.yaml` fica como o C3 o descreve, e a diferença fica registrada aqui. O teste de integração confere as três respostas (`401`, `403`, `200`).
- **Teste do limitador:** a soma de lista e tendência acima de 60 em 60 s dá `429`, e pedidos sem sessão não entram na contagem.
- **Regra de papel:** entre a autenticação e o limite, a rota passa pela mesma regra de papel da lista (`FilterOrder.ADMIN_ROUTE` e a separação do token de administrador): ela é rota de convidado, fora de `/api/v1/admin/**`, e um token de administrador é recusado nela exatamente como na lista. O teste de integração das respostas cobre também o token de administrador, com a mesma resposta que a lista dá hoje.
- **`429` da tendência no contador:** o limitador continua contando pelo grupo `scanner` (a lista e a tendência dividem as mesmas 60 leituras), mas o rótulo da métrica sai do caminho normalizado: só quando o caminho é igual a `/api/v1/scanner/trends` o filtro soma `scanner_trend_reads_total{result="rate_limited"}`. O `scanner_rate_limited_total{route}` e o log de hoje ficam como estão; um `429` da lista nunca entra no contador da tendência.

## Validação da entrada (NFR4.4)

A validação roda no controlador, antes de qualquer acesso ao banco, nesta ordem:

1. O texto inteiro de `tokens` tem no máximo 8 000 caracteres (`maxLength` do C3); a conferência vem antes da separação, para um texto enorme nunca ser dividido.
2. O texto é separado por vírgula; cada item tem a forma `chain:mint`, com `chain` conhecida (hoje só `solana`) e `mint` em Base58 com 32 a 44 caracteres, o mesmo padrão do `AssessmentController`.
3. Os repetidos contam uma vez, na ordem da primeira ocorrência; a lista distinta tem de 1 a 100 itens.

- **Erro:** fora disso, `400 VALIDATION_FAILED` em `ProblemDetail`, com `correlationId`, sem ecoar o texto recebido nem o item inválido, sem stack trace (BR3.1). O teste confere que o corpo da resposta não contém o valor enviado.
- **Token desconhecido** não é erro: sai com `points` vazio e `INSUFFICIENT` (BR3.2).
- **Falha técnica:** um estouro do tempo máximo ou uma falha do banco vira `503 SERVICE_UNAVAILABLE` em `ProblemDetail`, sem SQL nem mensagem do banco (`reliability-design.md`).

## Escopo `GLOBAL` e dado de conta (NFR4.2, NFR13.1)

- **Registro:** a rota entra em `tenancy/route-registry.yml` com `scope: GLOBAL`, ao lado de `GET /api/v1/scanner/tokens`: é dado de mercado comum a todos, sem dado de conta.
- **Teste no lugar do `negativeTest`:** o registro exige `negativeTest` só em `CLIENT` e `ADMIN`. Um teste de integração confere que duas contas recebem a mesma resposta para os mesmos tokens e o mesmo instante (relógio fixo) e que a resposta não tem campo de conta.
- **Listas fechadas:** o `RouteRegistryTest` e o `U7ContractsTest` ganham a rota nova; os testes de contrato do OpenAPI ganham a rota e o campo `change24h`. Eles rodam antes do push (`project.md`).
- **Sem dado de conta:** a leitura não recebe o `Principal` além do que a cadeia usa. A resposta, o log e os rótulos das métricas não levam identificador de conta, endereço de carteira, token de sessão, nonce ou assinatura; os rótulos são só enums (`observability-design.md`).

## Fronteira de módulos (NFR4.5)

- O `scanner` lê a variação e a tendência só pela interface pública `PriceHistoryQuery` do `marketdata.api` (C6). A interface entra na lista pública do `marketdata` nas regras ArchUnit de hoje.
- A consulta fica no `marketdata.infra` e o cálculo no domínio do `marketdata` (`MarketPriceHistory`). O `scanner` nunca importa `marketdata.infra` nem lê a tabela `observation_sample`.
- O domínio do `marketdata` continua sem depender de infraestrutura nem de classes web, e o `MarketPriceHistory` não depende de adaptador de fornecedor (NFR6.1).

## Navegador (NFR11.1 a NFR11.3)

- **CSP:** as células "24h" e "Tendência" e a `Sparkline` não usam `style` nem `<style>`. O SVG usa só atributos (`viewBox`, `d`, `cx`, `cy`, `r`) e classes do tema. Conferem isso o ESLint (`react/forbid-dom-props`, `react/forbid-component-props`), o teste Jest da ausência do atributo `style` e o spec de CSP de hoje.
- **Sem pacote novo:** a lista fechada do `real-lint.test.ts` não muda, e o `pom.xml` da API não ganha dependência.
- **Textos:** "24h", "Tendência", "em alta", "em baixa", "estável", "sem dados suficientes", o aviso de falha e "Tentar de novo" ficam no catálogo em português do Brasil e passam no `prohibited-terms.test.ts`. A direção descreve o passado e nunca recomenda compra.
- **Motivo desconhecido:** o `apps/web` decide `KNOWN` ou `UNKNOWN` só pelo `status` e lê o `reason` como texto; um motivo novo nunca quebra a tela (regra de mudança aditiva do contrato).

## Ameaças e controles

| Ameaça | Controle |
|---|---|
| Varredura do mercado por script com listas grandes | limite comum de 60 por minuto, teto de 100 tokens e de 8 000 caracteres, tempo máximo de 2 s |
| Consulta lenta segurando o pool da API | `statement_timeout` de 2 s na tendência (`reliability-design.md`) |
| Texto enorme gastando CPU na separação | conferência do tamanho antes da separação |
| Reflexão de entrada (XSS) pela mensagem de erro | o `400` nunca ecoa o valor recebido |
| Injeção de SQL pela lista de tokens | os tokens vão como parâmetros da consulta, nunca concatenados; só o `statement_timeout` em milissegundos, número validado na subida, entra no texto do `set local` |
| Vazamento de dado de conta por rota `GLOBAL` | teste das duas contas e resposta sem campo de conta |
| Leitura das tabelas do `marketdata` fora do dono | ArchUnit de fronteiras |
| Injeção de estilo | ESLint, teste Jest e spec de CSP |
| Explosão de rótulos nas métricas | rótulos só de enum |

## Assumptions & Open Questions

None.
