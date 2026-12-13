# Desenho de segurança — U3 `u3-token-price-chart`

Base:
- `nfr-requirements/security-requirements.md` (NFR4.1 a NFR4.5, NFR11.1 a NFR11.3, NFR13.1, NFR13.2), com NFR4.4 na versão revisada (a `chain` conferida pela mesma lista de chains conhecidas da tendência da U2);
- `functional-design/rules.md` (BR1.7, BR2.3, BR4.1 a BR4.5, BR5.6, BR6.1) e `entities.md` (`HourlyTokenPrice`);
- `inception/contract-design/contract-summary.md` (C4, C6);
- `nfr-design-questions.md` (as decisões de desenho e a confirmação do resumo);
- no código: o `ScannerRateLimitFilter` (lista e tendência por igualdade exata do caminho, avaliação pelo padrão `/api/v1/tokens/[^/]+/[^/]+/assessment`), o `ScannerTrendsController` (`KNOWN_CHAINS` e o padrão do mint), o `tenancy/route-registry.yml` e as regras ArchUnit de fronteiras.

## Cadeia da rota da série de preço (NFR4.1, NFR4.3)

A rota `GET /api/v1/tokens/{chain}/{mint}/price-history` passa pelos mesmos filtros e na mesma ordem que a lista e a tendência do scanner:

1. **Correlação:** o `correlationId` da requisição entra no MDC, como hoje.
2. **Autenticação:** sem token de acesso de convidado válido, `401` em `ProblemDetail`.
3. **Regra de papel:** a rota é de convidado, fora de `/api/v1/admin/**`; um token de administrador é recusado como na lista e na tendência.
4. **Novo aceite dos termos:** com termos pendentes, `403 TERMS_REACCEPTANCE_REQUIRED`. A rota fica fora da exceção da carteira do bot e do saque.
5. **Limite do scanner:** o `ScannerRateLimitFilter` (`FilterOrder.RATE_LIMIT`, depois da autenticação) ganha o padrão `/api/v1/tokens/[^/]+/[^/]+/price-history` no grupo `scanner`, ao lado da igualdade exata da lista e da tendência, na mesma posição da cadeia. O padrão da avaliação não muda. A chave continua sendo a pessoa e o grupo, então lista, tendência e série de preço dividem as mesmas 60 leituras por minuto. Acima disso, `429 RATE_LIMITED` com `Retry-After`, sem contagem no corpo. Sem grupo novo e sem mudar o número. No `429`, o filtro tira o rótulo `window` de `charts_price_reads_total{result="rate_limited"}` da query bruta: só `1h`, `4h` e `1D` exatos viram rótulo, e um `window` ausente, vazio, repetido ou de tamanho absurdo cai em `none`, sem nunca levar o valor recebido ao rótulo. Um teste do limitador confere o `none` nesses quatro casos.
6. **Validação e leitura,** no `TokenPriceHistoryController`.

- **Só pedido autenticado conta:** o filtro já deixa passar sem contar quem não tem `Principal`, e a autenticação responde `401` antes dele.
- **`429` no contador da série:** só quando o caminho casa com o padrão da série de preço o filtro soma `charts_price_reads_total{outcome="rate_limited"}`, com `window` igual ao valor recebido só se ele for exatamente `1h`, `4h` ou `1D`, e `none` em qualquer outro caso; o valor recebido nunca vira rótulo. O `scanner_rate_limited_total` e o log de hoje ficam como estão.
- **`401` fora do C4:** como na U2, a rota responde `401` sem sessão por ter `security: accessToken`, embora o C4 não liste essa resposta. O comportamento vem de NFR4.1 e não muda o contrato; a diferença fica registrada aqui.
- **Testes:** integração das respostas `401`, `403`, `200` e do token de administrador; integração do limitador com a soma de lista, tendência e série acima de 60 em 60 s dando `429`, e pedidos sem sessão fora da contagem.

## Validação da entrada (NFR4.4)

A validação roda no controlador, antes de qualquer acesso ao banco, nesta ordem:

1. `window` presente e igual, com maiúsculas e minúsculas, a `1h`, `4h` ou `1D` (`1d` e `5m` são recusados).
2. `chain` na lista de chains conhecidas (hoje só `solana`).
3. `mint` no padrão Base58 de 32 a 44 caracteres.

- **Uma só regra de entrada:** a lista de chains conhecidas e o padrão do mint saem do `ScannerTrendsController` para uma constante do `scanner.web` (por exemplo, `TokenInput`), usada pela tendência e pela série de preço, sem segunda cópia. O padrão do `AssessmentController` não muda nesta Unit.
- **Erro:** fora disso, `400 VALIDATION_FAILED` em `ProblemDetail`, com o nome do campo violado e o `correlationId`, sem ecoar o valor recebido e sem stack trace (BR4.1). O teste confere que o corpo não contém o valor enviado, nos casos `window` ausente, `5m`, `1d`, `chain` desconhecida, `mint` com 31 e 45 caracteres e com caractere fora do Base58.
- **Token sem registro:** `404 TOKEN_NOT_FOUND`, código novo do catálogo de erros do convidado, com tipo estável próprio, distinto do `NOT_FOUND` de recurso de conta (BR4.2). O teste do catálogo de códigos ganha a entrada.
- **Falha técnica:** um estouro do tempo máximo ou uma falha do banco vira `503 SERVICE_UNAVAILABLE` em `ProblemDetail`, sem SQL nem mensagem do banco (`reliability-design.md`).

## Escopo `GLOBAL` e dado de conta (NFR4.2, NFR13.2)

- **Registro:** a rota entra em `tenancy/route-registry.yml` com `scope: GLOBAL`, ao lado da avaliação e da tendência: é dado de mercado comum a todos.
- **Teste no lugar do `negativeTest`:** o registro exige `negativeTest` só em `CLIENT` e `ADMIN`. Um teste de integração confere que duas contas recebem a mesma resposta para o mesmo token, a mesma janela e o mesmo instante (relógio fixo) e que a resposta não tem campo de conta.
- **Sem dado de conta:** o controlador não passa o `Principal` ao `marketdata`; `series` recebe só o token, a janela e o instante. A resposta, os logs e os rótulos das métricas não levam identificador de conta, endereço de carteira, token de sessão, nonce ou assinatura; o log da falha da passada leva só o nome da passada e a classe da exceção (BR6.1); os rótulos são só enums (`observability-design.md`).
- **Listas fechadas:** `RouteRegistryTest`, `U7ContractsTest`, o catálogo de códigos de erro e os testes de contrato do OpenAPI ganham a rota e o `TOKEN_NOT_FOUND`, e rodam antes do push (`project.md`).

## Fronteira de módulos (NFR4.5, NFR6.1)

- O `scanner` monta a rota só pelo método aditivo `PriceHistoryQuery.series` do `marketdata.api` (C6). Ele nunca importa `marketdata.infra` nem lê `observation_sample` ou a tabela horária (ArchUnit de fronteiras de hoje).
- A `HourlyPricePass` fica no `marketdata.infra`. Uma regra ArchUnit nova confere que ela, a gravação da hora e o domínio do `MarketPriceHistory` não dependem de `MarketSourceAdapter`, de nenhum adaptador de fonte nem de cliente HTTP, então a passada não chama fornecedor (BR1.7).
- O domínio do `marketdata` continua sem infraestrutura, sem classes web e sem `now()`.

## Dados pessoais (NFR13.1)

- A tabela horária tem só `chain`, `mint`, `hour_start`, `status`, `price` e `recorded_at`. Um teste confere a lista fechada das colunas.
- A limpeza de 7 dias é limpeza de dado de mercado, fora do catálogo de retenção de dados pessoais, como a de 24 h das amostras; a lista fechada do `RetentionEnforcerDeclarationTest` não ganha entrada e a política de privacidade não muda.

## Navegador (NFR11.1 a NFR11.3)

- **CSP:** o `TokenPriceSummary`, o `TokenDetailPriceChart` e as props novas do `LineChart` não usam `style` nem `<style>`; o SVG usa só atributos (`viewBox`, `d`, `x`, `y`, `cx`, `cy`, `r`) e classes do tema. Conferem o ESLint (`react/forbid-dom-props`, `react/forbid-component-props`), o teste Jest da ausência do atributo `style` e o spec `u4-discovery` ampliado, que falha em qualquer violação de CSP com o painel aberto.
- **Sem pacote novo:** a lista fechada do `real-lint.test.ts` não muda e o `pom.xml` da API não ganha dependência.
- **Textos:** "Intervalo", os rótulos das janelas, "Carregando o gráfico…", as duas frases do vazio, "histórico desde", as legendas da lacuna, o aviso de falha, "Tentar de novo" e os nomes acessíveis com as quatro direções ficam no catálogo do scanner em português do Brasil e passam no `prohibited-terms.test.ts`. A direção descreve o passado e nunca recomenda compra.
- **Motivo desconhecido:** a tela decide `KNOWN` ou `UNKNOWN` só pelo `status` e lê o `reason` como texto; um motivo novo vira lacuna e nunca quebra a tela (BR5.7).

## Ameaças e controles

| Ameaça | Controle |
|---|---|
| Varredura do histórico de preço por script | limite comum de 60 por minuto por pessoa e tempo máximo de 2 s por pedido |
| Enumeração de tokens pelo `404 TOKEN_NOT_FOUND` | aceita: o registro de tokens é dado de mercado; o `404` conta no mesmo limite |
| Consulta lenta segurando o pool da API | instrução única com `statement_timeout` de 2 s (`reliability-design.md`) |
| Reflexão de entrada (XSS) pela mensagem de erro | o `400` nunca ecoa o valor recebido |
| Injeção de SQL pelo caminho ou pela query | `chain`, `mint` e a janela validados antes do banco e passados como parâmetros; só o tempo máximo em milissegundos, número validado na subida, entra no texto do `set local` |
| Explosão de rótulos pela janela recebida | `window` só vira rótulo quando é um dos três valores; senão, `none` |
| Vazamento de dado de conta por rota `GLOBAL` | teste das duas contas, resposta sem campo de conta, `series` sem `Principal` |
| Leitura das tabelas do `marketdata` fora do dono | ArchUnit de fronteiras |
| Chamada de rede ou custo escondido na passada | regra ArchUnit nova da passada sem adaptador de fonte nem cliente HTTP |
| Injeção de estilo | ESLint, teste Jest e spec com o painel aberto |

## Assumptions & Open Questions

None.
