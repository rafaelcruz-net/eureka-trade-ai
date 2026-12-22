# Desenho do domínio: perguntas

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `requirements.md` (estágio `requirements-analysis/`), com as questões abertas para o desenho; `stories.md` (estágio `user-stories/`); `architecture.md` e `component-inventory.md` em `aidlc/spaces/default/codekb/eureka-trader-ai/`; `team-practices.md` (estágio `practices-discovery/`).

## Contexto

- A API é um monólito modular por pacote (`identity`, `privacy`, `feedback`, `administration` e outros), com fronteiras conferidas por ArchUnit; um módulo fala com outro só pela interface pública ou por evento.
- Os convites são do módulo `identity` (`IdentityAdministration`): emitir exige conta ativa e validade, e o convite não guarda e-mail.
- O `IdempotencyKeyFilter` exige `Idempotency-Key` em todo `POST` sob `/api/v1/`.
- O `RetentionConformanceTest` exige que o `retention.tsv` de cada versão não legacy dos textos (v2, v3, v4) seja igual ao `RetentionCatalog`, linha a linha, e as pastas das versões não mudam.
- O módulo `feedback` é o modelo mais próximo: envio público idempotente com limite, listagem no admin e expurgo por prazo.

## Q1. [Arquitetura] Pedido de convite e contagem de visitas ficam no mesmo módulo?

A. Dois módulos novos: um da lista de espera (pedidos, total diário de pedidos, limpeza, trava da rota) e um da contagem de visitas (total diário de visitas, sem dado pessoal). O resumo de conversão do admin lê os dois pelas interfaces públicas (Recomendado)
B. Um módulo só do site, com os pedidos e as visitas
X. Other (please specify)

[Answer]: A

## Q2. [Arquitetura] Quem coordena "emitir o convite e apagar o pedido juntos"?

A. A lista de espera: numa transação dela, chama a emissão de convite pela interface pública do `identity` e apaga o pedido; se a emissão falha, nada muda. O `identity` não conhece a lista de espera (Recomendado)
B. O `identity`: emite o convite e chama uma porta da lista de espera para apagar o pedido
C. Por evento: o `identity` publica "convite emitido" e a lista de espera apaga o pedido depois. Por um instante, o pedido sobrevive ao convite
X. Other (please specify)

[Answer]: A

## Q3. [Segurança] Como a chamada da contagem de visitas chega à API?

A. Um `POST` com `Idempotency-Key` gerada no navegador, como as demais escritas, com preflight de CORS; nenhuma isenção nova no filtro de idempotência (Recomendado)
B. Um `POST` sem a chave, por `sendBeacon`, com uma isenção registrada no filtro de idempotência só para essa rota
C. Um `GET` que conta a visita
X. Other (please specify)

[Answer]: A

## Q4. [Arquitetura] Como a conformidade de retenção aceita a linha nova do pedido de convite?

A. Cada linha do `RetentionCatalog` passa a dizer a partir de qual versão dos textos ela vale, e o teste compara cada versão só com as linhas que valem para ela. As pastas v2 e v3 não mudam (Recomendado)
B. O teste passa a comparar só a versão vigente e a próxima; as versões antigas deixam de ser conferidas
C. A linha nova entra também nos `retention.tsv` de v2 e v3, que hoje não mudam
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Dois módulos novos na API: a lista de espera (pedidos, total diário de pedidos, limpeza de 90 dias, trava da rota) e a contagem de visitas (total diário de visitas, sem dado pessoal); o resumo de conversão do admin lê os dois pelas interfaces públicas [Q1].
- A lista de espera coordena a emissão: numa transação dela, pede ao `identity` a emissão pela interface pública e apaga o pedido; se a emissão falha, nada muda; o `identity` não depende da lista de espera [Q2].
- A contagem de visitas é um `POST` com `Idempotency-Key` gerada no navegador, com preflight de CORS, sem isenção nova no filtro de idempotência [Q3].
- Cada linha do `RetentionCatalog` diz a partir de qual versão dos textos vale, e o teste de conformidade compara cada versão só com as linhas dela; as pastas v2 e v3 não mudam [Q4].

- Looks correct
- Request changes

[Answer]: Looks correct
