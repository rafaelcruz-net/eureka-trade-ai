# Registro de Restrições — Excluir bot e descoberta automática pelo scanner

Base: `ideation/intent-capture/intent-statement.md`, `feasibility-questions.md` e as regras de `aidlc/spaces/default/memory/`.

## Técnicas

| ID | Restrição | Origem |
|---|---|---|
| CT-1 | O ledger é append-only: excluir um bot nunca faz UPDATE nem DELETE em lançamento; correção só por lançamento compensatório. | project.md, Mandated |
| CT-2 | REAL e PAPER continuam separados em fundos, ordens, ledger, posições e P&L; nenhum total soma os dois modos. | project.md, Mandated e Forbidden |
| CT-3 | Dado de mercado ausente é `unknown`, nunca zero; token com campo do filtro `unknown` fica fora da descoberta. | project.md, Mandated |
| CT-4 | Toda leitura e escrita valida o tenant no servidor; excluir, desfazer e listar bots de outra conta respondem 404 (ou 403), nunca o dado. | project.md, Mandated; team.md, Testing Posture |
| CT-5 | No máximo 10 tokens por ciclo, por liquidez decrescente (`TokenSelectionResolver`). | Código atual e intent-statement |
| CT-6 | Valores monetários e de token em decimal exato ou inteiros; filtros de liquidez e volume em decimal. | project.md, Forbidden |
| CT-7 | Toda ordem continua passando pela deduplicação por chave de idempotência e pelos limites e controles de risco, também nos bots de descoberta. | project.md, Mandated |
| CT-8 | O TxSigner continua assinando só dentro da política de conteúdo (programas, destinos, saída mínima, teto); ele não confere qual token é comprado. | project.md, Forbidden; ADR-004 |
| CT-9 | Fronteiras de módulos verificadas por ArchUnit; módulo novo ganha a sua regra. | team.md, Code Style |
| CT-10 | Tipos do frontend gerados do OpenAPI; uma quebra de contrato falha a CI. | team.md, Code Style |

## Organizacionais

| ID | Restrição | Origem |
|---|---|---|
| CO-1 | O fundador decide escopo e prioridade, sozinho. | Captura, Q6 |
| CO-2 | Tudo entra antes dos convites, inclusive as partes do REAL, o ajuste pelo administrador e o desfazer. | Captura, Q8 e Q9 |
| CO-3 | Sem data fixa para os convites. | Viabilidade, Q4 |
| CO-4 | Implantação na mainnet exige `ci` e `security` verdes, aprovação do fundador e, como a mudança toca o REAL, um `load-test` verde do mesmo SHA. | project.md, Mandated |
| CO-5 | Testes antes do código no núcleo financeiro (P&L) e na lógica da carteira e das ordens REAL; piso de 80% de cobertura. | team.md, Testing Posture |

## Regulatórias e de privacidade

| ID | Restrição | Origem |
|---|---|---|
| CR-1 | Excluir bot não é exclusão de dados pessoais; esses seguem no fluxo de privacidade existente (anonimização, exclusão de conta). | Viabilidade, Q3 |
| CR-2 | A primeira leva de convites é só PAPER; o REAL chega aos convidados só pelo rollout aprovado pelo fundador. | project.md, Mandated e Forbidden |
| CR-3 | Nenhuma tela promete lucro; a descoberta automática não pode ser apresentada como garantia de bons tokens. | project.md, Forbidden |

## Assumptions & Open Questions

None.
