# Segurança — U3 `u3-token-price-chart`

Base:
- `inception/requirements-analysis/requirements.md` (NFR4, NFR11, NFR13);
- `construction/u3-token-price-chart/functional-design/rules.md` (BR1.7, BR2.3, BR4.1 a BR4.5, BR5.6, BR6.1, BR6.4) e `entities.md` (`HourlyTokenPrice`);
- `inception/contract-design/contract-summary.md` (C4, C6 e as regras de propriedade dos contratos);
- `apps/api/src/main/resources/tenancy/route-registry.yml` (as regras dos escopos `CLIENT`, `SESSION`, `GLOBAL` e `ADMIN`);
- o `ScannerRateLimitFilter` de hoje (60 leituras por minuto por pessoa no grupo do scanner, `429 RATE_LIMITED` com `Retry-After`) e a validação de `chain` e `mint` do `AssessmentController`;
- `construction/u2-scanner-trend/nfr-requirements/security-requirements.md` (o padrão de uma rota `GLOBAL` de dado de mercado);
- `project.md` e `team.md` (Forbidden, Mandated, Code Style);
- `nfr-requirements-questions.md` ("Já decidido").

## Autenticação e autorização

| ID | Requisito | Como se confere |
|---|---|---|
| NFR4.1 | A rota da série de preço exige o token de acesso de convidado (sem sessão, `401`) e segue o novo aceite dos termos (`403 TERMS_REACCEPTANCE_REQUIRED`), como a lista e a tendência do scanner; ela não está na exceção da carteira e do saque (`team.md`, Testing Posture) (BR4.3) | teste de integração das três respostas (`401`, `403`, `200`) |
| NFR4.2 | A rota entra em `tenancy/route-registry.yml` com escopo `GLOBAL`, ao lado da avaliação e da tendência: é dado de mercado comum a todos e não traz dado de conta (BR4.3, C4). Pelas regras do registro, `negativeTest` é obrigatório só em `CLIENT` e `ADMIN`; no lugar dele, um teste de integração confere que duas contas recebem a mesma resposta para o mesmo token, a mesma janela e o mesmo instante, e que a resposta não tem campo de conta. As listas fechadas de rotas (`RouteRegistryTest`, `U7ContractsTest`) ganham a rota nova | `RouteRegistryTest`, `U7ContractsTest` e o teste de integração das duas contas |
| NFR4.3 | A rota conta no mesmo grupo do limite do scanner: 60 leituras por minuto por pessoa, em memória, com `429 RATE_LIMITED` e `Retry-After`, sem contagem no corpo. O `ScannerRateLimitFilter` passa a reconhecer o caminho normalizado da série de preço no grupo `scanner`, sem grupo novo e sem mudar o número; o filtro continua depois da autenticação, então um `401` nunca conta no limite (BR4.3) | teste de integração do limitador: a soma de lista, tendência e série de preço acima de 60 em 60 s dá `429`, e pedidos sem sessão não entram na contagem |
| NFR4.4 | Validação da entrada: `window` é obrigatória e só aceita `1h`, `4h` e `1D`; `chain` conhecida (hoje só `solana`), conferida pela mesma lista de chains conhecidas que a rota da tendência da U2 usa (e não só pelo padrão `[a-z0-9]{1,64}` do `AssessmentController`, que deixaria `ethereum` com mint válido chegar a `404`), e `mint` em Base58 com 32 a 44 caracteres, o mesmo padrão do `AssessmentController` de hoje. Fora disso, `400 VALIDATION_FAILED` em `ProblemDetail`, com o campo violado e o `correlationId`, sem ecoar o valor recebido e sem stack trace (BR4.1). Um token válido e sem registro é `404 TOKEN_NOT_FOUND`, código novo do catálogo de erros do convidado, distinto do `NOT_FOUND` de recurso de conta (BR4.2) | testes de integração: `window` ausente, `5m`, `1d` em minúscula, `chain` desconhecida, `mint` com 31 e 45 caracteres e com caractere fora do Base58; a resposta não contém o valor enviado; teste do catálogo de códigos de erro |
| NFR4.5 | Fronteira de módulos: o `scanner` monta a rota só pelo método aditivo `PriceHistoryQuery.series` do `marketdata.api` (C6), nunca pelas tabelas ou repositórios de amostras e de pontos horários; a passada `HourlyPricePass` fica no pacote `infra` do `marketdata` e não depende de nenhum adaptador de fonte (`MarketSourceAdapter`) nem de cliente HTTP (BR1.7, BR4.5) | ArchUnit de fronteiras de hoje, com o método novo na interface pública do `marketdata` e a regra nova da passada sem adaptador de fonte |

## Dados pessoais

| ID | Requisito | Como se confere |
|---|---|---|
| NFR13.1 | A tabela horária guarda só token (`chain`, `mint`), início da hora, status, preço e instante de gravação: nenhum identificador de conta, endereço de carteira nem outro dado pessoal. A limpeza de 7 dias é limpeza de dado de mercado e fica fora do catálogo de retenção de dados pessoais, como a limpeza de 24 h das amostras; a política de privacidade não muda e a lista fechada do `RetentionEnforcerDeclarationTest` não ganha entrada (BR2.3) | teste das colunas da tabela (lista fechada das colunas); `RetentionEnforcerDeclarationTest` sem mudança |
| NFR13.2 | Nenhuma resposta, log ou rótulo de métrica da Unit leva identificador de conta, endereço de carteira, token de sessão, nonce ou assinatura. O log da falha da passada leva só o nome da passada e a classe da exceção (BR6.1); os rótulos das métricas novas são só enums, nunca o token nem a conta (ver `observability-requirements.md`) | teste de integração da resposta, teste das métricas e revisão |

## Navegador

| ID | Requisito | Como se confere |
|---|---|---|
| NFR11.1 | Nenhuma violação de CSP com o painel de detalhe aberto. O `TokenPriceSummary`, o `TokenDetailPriceChart` e as props novas do `LineChart` não usam `style` nem `<style>`: o SVG usa só atributos (`viewBox`, `d`, `x`, `y`, `cx`, `cy`, `r`) e classes do tema (BR5.6, BR5.8) | ESLint `react/forbid-dom-props` e `react/forbid-component-props`; teste Jest da ausência do atributo `style`; o spec `u4-discovery` ampliado falha em qualquer violação de CSP |
| NFR11.2 | Nenhum pacote novo de produção nos dois lados: a lista fechada do `real-lint.test.ts` não muda, e o `pom.xml` da API não ganha dependência | `real-lint.test.ts` e revisão do `pom.xml` |
| NFR11.3 | Os textos novos ("Intervalo", "Carregando o gráfico…", as duas frases do vazio por janela, "histórico desde", as legendas da lacuna, o aviso de falha, "Tentar de novo" e os nomes acessíveis com as quatro direções) vêm do catálogo do scanner em português do Brasil, nenhum dentro dos componentes, passam na varredura de termos proibidos e não prometem lucro; a direção descreve o passado e nunca recomenda compra | `prohibited-terms.test.ts` |

## Ameaças consideradas

- **Varredura do histórico de preço por script:** barrada pelo limite comum do scanner (NFR4.3) e pelo tempo máximo da consulta (NFR1.11, em `reliability-requirements.md`). A série é dado de mercado público, então a varredura não expõe dado de conta.
- **Enumeração de tokens pelo `404 TOKEN_NOT_FOUND`:** aceita, porque o registro de tokens é dado de mercado e não de conta; o código diz só que nenhuma coleta trouxe o token e é contado no mesmo limite (NFR4.3).
- **Consulta lenta segurando o pool de conexões da API:** barrada pelo `statement_timeout` de 2 s (NFR1.11).
- **Reflexão de entrada (XSS) pela mensagem de erro:** barrada porque o `400` nunca ecoa o valor recebido (NFR4.4).
- **Vazamento de dado de conta por uma rota `GLOBAL`:** barrado por NFR4.2 e NFR13.2.
- **Leitura das tabelas do `marketdata` fora do dono:** barrada por NFR4.5.
- **Custo ou chamada de rede escondida na passada:** barrados pela regra ArchUnit da passada sem adaptador de fonte (NFR4.5, NFR6.1).
- **Injeção de estilo:** barrada por NFR11.1.
- **Explosão de rótulos nas métricas (custo e vazamento de dado):** barrada pelos rótulos só de enum (NFR13.2, NFR8.1 a NFR8.6).

## Assumptions & Open Questions

- [assumption] O `negativeTest` que o `team.md` pede para cada rota nova vale como o teste que o escopo do registro exige; para uma rota `GLOBAL`, o registro não exige `negativeTest`, e o teste das duas contas de NFR4.2 cumpre o mesmo papel de provar que nenhum dado de conta sai pela rota, como na U2.
