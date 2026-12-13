# Segurança — U2 `u2-scanner-trend`

Base:
- `inception/requirements-analysis/requirements.md` (NFR4, NFR11, NFR13);
- `construction/u2-scanner-trend/functional-design/rules.md` (BR3.1 a BR3.4, BR4.4, BR4.5);
- `inception/contract-design/contract-summary.md` (C2, C3, C6);
- `apps/api/src/main/resources/tenancy/route-registry.yml` (as regras dos escopos `CLIENT`, `SESSION`, `GLOBAL` e `ADMIN`);
- o `ScannerRateLimitFilter` de hoje (60 leituras por minuto por pessoa no grupo do scanner, `429 RATE_LIMITED` com `Retry-After`);
- `project.md` e `team.md` (Forbidden, Mandated, Code Style);
- `nfr-requirements-questions.md` (Q2, Q3).

## Autenticação e autorização

| ID | Requisito | Como se confere |
|---|---|---|
| NFR4.1 | A rota da tendência exige o token de acesso de convidado (sem sessão, `401`) e segue o novo aceite dos termos (`403 TERMS_REACCEPTANCE_REQUIRED`), como a lista (BR3.3). A lista já faz hoje o mesmo: sem sessão `401`, e com termos pendentes `403 TERMS_REACCEPTANCE_REQUIRED`, porque o novo aceite vale para toda rota fora da exceção da carteira e do saque (`team.md`, Testing Posture); as duas rotas do grupo `scanner` se comportam igual, sem diferença intencional | teste de integração das três respostas (`401`, `403`, `200`) |
| NFR4.2 | A rota entra em `tenancy/route-registry.yml` com escopo `GLOBAL`, ao lado de `GET /api/v1/scanner/tokens`: é dado de mercado comum a todos e não traz dado de conta (BR3.3, C3). Pelas regras do registro, `negativeTest` é obrigatório só em `CLIENT` e `ADMIN`; no lugar dele, um teste de integração confere que duas contas recebem a mesma resposta para os mesmos tokens e no mesmo instante, e que a resposta não tem campo de conta. As listas fechadas de rotas (`RouteRegistryTest`, `U7ContractsTest`) ganham a rota nova | `RouteRegistryTest`, `U7ContractsTest` e o teste de integração das duas contas |
| NFR4.3 | A rota da tendência conta no mesmo grupo do limite do scanner que a lista: 60 leituras por minuto por pessoa, em memória, com `429 RATE_LIMITED` e `Retry-After`, sem contagem no corpo. O `ScannerRateLimitFilter` passa a reconhecer o caminho normalizado `/api/v1/scanner/trends` no grupo `scanner`, sem grupo novo e sem mudar o número (BR3.3). O filtro continua depois da autenticação na cadeia, então só um pedido autenticado conta: um `401` nunca conta no limite, como na lista hoje | teste de integração do limitador: a soma de lista e tendência acima de 60 em 60 s dá `429`, e pedidos sem sessão (`401`) não entram na contagem |
| NFR4.4 | Validação da entrada: `tokens` tem de 1 a 100 itens distintos, cada um `chain:mint`, com `chain` conhecida (hoje só `solana`) e `mint` em Base58 com 32 a 44 caracteres (o mesmo padrão do `AssessmentController` de hoje); o texto inteiro respeita o `maxLength` de 8 000 do C3. Fora disso, `400 VALIDATION_FAILED` em `ProblemDetail`, com `correlationId`, sem ecoar o valor recebido nem o item inválido, sem stack trace (BR3.1). Um token desconhecido não é erro (BR3.2) | testes de integração: lista vazia, 101 distintos, item mal formado, mint com menos de 32 ou mais de 44 caracteres, texto acima de 8 000; a resposta não contém o valor enviado |
| NFR4.5 | Fronteira de módulos: o `scanner` lê a variação e a tendência só pela interface pública `PriceHistoryQuery` do `marketdata.api` (C6), nunca pelas tabelas ou repositórios de amostras; o cálculo vive no `marketdata` (`MarketPriceHistory`) (BR3.4) | ArchUnit de fronteiras de hoje, com a interface nova na lista pública do `marketdata` |

## Dados pessoais

| ID | Requisito | Como se confere |
|---|---|---|
| NFR13.1 | A Unit não grava nada e não lê dado de conta: a variação e a tendência saem só das amostras de mercado. Nenhuma resposta, log ou rótulo de métrica da Unit leva identificador de conta, endereço de carteira, token de sessão, nonce ou assinatura; os rótulos das métricas novas são só enums (ver `observability-requirements.md`) | teste de integração da resposta, teste das métricas e revisão |

## Navegador

| ID | Requisito | Como se confere |
|---|---|---|
| NFR11.1 | Nenhuma violação de CSP no scanner. As células "24h" e "Tendência" e a `Sparkline` não usam `style` nem `<style>`: o SVG usa só atributos (`viewBox`, `d`, `cx`, `cy`, `r`) e classes do tema (BR4.5) | ESLint `react/forbid-dom-props` e `react/forbid-component-props`; teste Jest da ausência do atributo `style`; spec de CSP de hoje continua verde |
| NFR11.2 | Nenhum pacote novo de produção nos dois lados: a lista fechada do `real-lint.test.ts` não muda, e o `pom.xml` da API não ganha dependência | `real-lint.test.ts` e revisão do `pom.xml` |
| NFR11.3 | Os textos novos ("24h", "Tendência", "em alta", "em baixa", "estável", "sem dados suficientes", o aviso de falha e "Tentar de novo") vêm do catálogo em português do Brasil, passam na varredura de termos proibidos e não prometem lucro; a direção descreve o passado e nunca recomenda compra | `prohibited-terms.test.ts` |

## Ameaças consideradas

- **Varredura do mercado por script com listas grandes:** barrada pelo limite comum do scanner (NFR4.3), pelo teto de 100 tokens e de 8 000 caracteres (NFR4.4) e pelo tempo máximo da consulta (NFR1.12, em `reliability-requirements.md`).
- **Consulta lenta segurando o pool de conexões da API:** barrada pelo `statement_timeout` de 2 s (NFR1.12) [Q2].
- **Reflexão de entrada (XSS) pela mensagem de erro:** barrada porque o `400` nunca ecoa o valor recebido (NFR4.4).
- **Vazamento de dado de conta por uma rota GLOBAL:** barrado por NFR4.2 e NFR13.1.
- **Leitura das tabelas do `marketdata` fora do dono:** barrada por NFR4.5.
- **Injeção de estilo:** barrada por NFR11.1.
- **Explosão de rótulos nas métricas (custo e vazamento de dado):** barrada pelos rótulos só de enum (NFR8.1 a NFR8.3) [Q3].

## Assumptions & Open Questions

- [assumption] O `negativeTest` que o `team.md` pede para cada rota nova vale como o teste que o escopo do registro exige; para uma rota `GLOBAL`, o registro não exige `negativeTest`, e o teste das duas contas de NFR4.2 cumpre o mesmo papel de provar que nenhum dado de conta sai pela rota.
