# Requisitos de segurança — U3 `u3-real-discovery`

A U3 deixa um bot REAL escolher sozinho o que compra. O risco R1, aceito pelo fundador, é limitado pelo aceite explícito, pela lista de bloqueio e pelos controles do REAL, que não mudam. O REAL continua desligado por padrão.

## Autenticação e autorização

| ID | Requisito | Critério de aceite mensurável |
|---|---|---|
| NFR3.1 | O tenant e a pessoa do aceite vêm do contexto de autenticação, nunca do corpo nem do caminho (BR1.3). | Um teste de integração manda um corpo com outro tenant ou outra pessoa e confere que o aceite gravado tem o tenant e a pessoa do token. |
| NFR3.2 | Validar o rascunho, editar a seleção ou ativar um bot de outra conta responde 404 e não grava aceite. | Um teste de integração por rota com bot de outra conta: 404 `BOT_NOT_FOUND`, nenhuma linha nova de aceite e o 404 auditado pelo caminho atual da U2. |
| NFR3.3 | Toda leitura de aceite filtra pelo tenant. | A regra ArchUnit do módulo `bots` cobre o repositório novo. Um teste de integração lê com o tenant errado e não encontra o aceite. |

## Aceite, auditoria e proteção contra excesso

| ID | Requisito | Critério de aceite mensurável |
|---|---|---|
| NFR3.4 | Nenhum bot REAL em descoberta sai de `DRAFT` ou recebe uma seleção DISCOVERY sem um aceite gravado na mesma transação (BR1.1, BR1.2, BR1.9). | Testes escritos antes do código: validação, edição e ativação sem aceite respondem 422 `REAL_DISCOVERY_ACCEPTANCE_REQUIRED`, com o bot sem mudança. Com o aceite, aparece exatamente uma linha nova. Um rollback forçado depois da gravação do bot não deixa aceite. |
| NFR3.5 | O aceite é append-only no banco, no padrão das migrações 0005, 0007 e 0018: um gatilho recusa UPDATE e TRUNCATE, e o papel da aplicação recebe só INSERT e SELECT. O DELETE só acontece pela cascata do apagamento do bot (BR1.5). | Um teste de integração tenta UPDATE, DELETE direto e TRUNCATE e recebe erro nos três. O apagamento de verdade de um rascunho leva os aceites junto. |
| NFR3.6 | Todo aceite gravado gera `REAL_DISCOVERY_ACCEPTED` na transação do comando, sem limite (BR1.8). | Um teste de integração conta um evento por aceite, inclusive no "Salvar" sem mudança (BR1.4). |
| NFR3.7 | A recusa `REAL_DISCOVERY_ACCEPTANCE_MISSING` é gravada no máximo uma vez por hora para a mesma pessoa, bot e rota, pela interface `audit.api.RateLimitedAuditPublisher.publishOncePerHour`. As demais só contam na métrica (NFR5.3) [Q4]. | Um teste de integração repete a recusa 5 vezes em 1 minuto: 1 evento de auditoria e 5 na métrica. Com outra rota, outra pessoa ou outro bot, grava de novo. |
| NFR3.8 | Os eventos e os logs do aceite e da lista levam só ids, a origem, a rota, o instante e contagens. Nunca levam o texto do aviso, o motivo nem o autor de um bloqueio, nem o mint de um token bloqueado. | Um teste confere os campos dos eventos. O teste de log da U1 passa a procurar também o motivo de bloqueio semeado e não o encontra. |

## Integridade e separação

| ID | Requisito | Critério de aceite mensurável |
|---|---|---|
| NFR3.9 | Nenhuma compra de bot REAL em descoberta sai sem a lista de bloqueio lida (BR2.4). A barreira do REAL continua recusando a compra de token bloqueado (BR2.7). | Testes escritos antes do código: com a leitura da lista falhando, o ciclo registra `BLOCKLIST_UNAVAILABLE` e não gera ordem. Um token bloqueado que passa no filtro nunca aparece entre os selecionados. Com a lista furada à força, a barreira ainda recusa com `TOKEN_NOT_ELIGIBLE`/`BLOCKED`. |
| NFR3.10 | Com a configuração padrão (flags do REAL desligadas), um bot REAL em descoberta não cria carteira, não assina, não envia transação e não pede assinatura ao KMS (BR2.9). | O teste obrigatório "REAL desligado por padrão" ganha um bot REAL em descoberta e continua verde. |
| NFR2.1 | O bot PAPER nunca lê a lista de bloqueio do REAL, e as métricas e o registro do ciclo separam os modos (BR2.5). | Um teste de integração do ciclo PAPER confere que a lista não é lida e que `blockedRemoved` é 0. As métricas levam a etiqueta `mode`. |

## Sources

- `nfr-requirements-questions.md`, Q4 [Q4].
- `construction/u3-real-discovery/functional-design/rules.md`: BR1.1 a BR1.9, BR2.4, BR2.5, BR2.7 e BR2.9.
- `inception/requirements-analysis/requirements.md`: NFR2 e NFR3.
- `aidlc/spaces/default/memory/team.md`: Testing Posture (testes obrigatórios por risco) e Code Style (tenant no código).
- `aidlc/spaces/default/memory/project.md`: REAL desligado por padrão, nenhum segredo nem dado sensível em log.

## Assumptions & Open Questions

None.
