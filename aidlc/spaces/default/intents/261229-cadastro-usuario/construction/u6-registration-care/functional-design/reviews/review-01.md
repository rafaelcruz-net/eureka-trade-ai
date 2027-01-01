## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Iteration:** 1
**Date:** 2026-12-31T21:26:01Z
**Verdict Dictated:** no

O desenho está coerente com os requisitos, e a rastreabilidade passa. Há um ponto para decidir antes do plano de código: como o CPF aparece na cópia dos dados com o cadastro desligado, porque o código de hoje não lê a chave da cifra nesse estado. Os outros três pontos são menores e afetam testes que são escritos antes do código.

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/functional-design/rules.md > BR5.1 e BR4.3 (resposta Q7 em functional-design-questions.md) | O desenho diz que, com o cadastro desligado, a cópia traz o cadastro e o CPF só sai com a máscara inteira "sem a chave da cifra". No código de hoje, com a chave desligada a API nem lê as chaves do CPF (`RegistrationKeys.read` devolve vazio) e o `CpfVault` não existe. Assim, a máscara seria sempre inteira, mesmo com a chave configurada, como na volta que só desliga o cadastro. Isso contraria o AC7.2.1 (CPF mascarado). O desenho também não diz se cada leitura dessas conta na métrica de falha ao decifrar, cujo alarme dispara com qualquer aumento. | Decidir e escrever uma das duas: (a) a leitura mascarada existe sempre que a chave da cifra estiver configurada, mesmo com o cadastro desligado, sem impedir a subida quando ela faltar; ou (b) desligado, a máscara é sempre inteira. Dizer também que a falta da chave com o cadastro desligado não conta na métrica do alarme. Registrar a mudança em relação ao desenho da U1. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/functional-design/functional-spec.md > F4 passos g, h e j (rules.md BR2.2, BR3.2, BR3.4, BR3.5) | A correção atravessa dois módulos: `identity` altera o cadastro e `administration` guarda o motivo, na mesma transação, aberta por quem chama (C8). O desenho não diz quem grava o evento de recusa numa transação à parte depois de desfeita a principal. Também não diz quais resultados `correct` devolve. `administration` precisa saber "nada mudou" para não guardar motivo, e menor de idade e CPF repetido para gravar o evento. O C8 não lista esses resultados. | Escrever quem abre a transação, quem grava o evento de recusa e os resultados de `correct`: gravado com os campos mudados, sem mudança, campos errados, menor de idade, CPF em uso, versão antiga e não encontrado. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/functional-design/rules.md > BR5.3 | Os motivos são do módulo `administration` e a exclusão é do `privacy`, que só pode usar a API pública de outro módulo. `administration.api` hoje está vazio, e os contratos C8 e C12 não definem a porta para apagar os motivos. | Nomear a porta em `administration.api` que a exclusão chama, na transação dela e também na repetição, e registrá-la como acréscimo ao contrato. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/functional-design/rules.md > BR3.5 | "Um motivo que contenha um CPF válido, com ou sem pontuação" não diz quais separadores valem (por exemplo, espaços ou barra) nem se 11 dígitos dentro de uma sequência maior contam. O teste é escrito antes do código e, do jeito que está, duas implementações diferentes passam. | Definir a regra de extração (separadores aceitos e limites do trecho) e dar exemplos aceitos e recusados. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| sensor-traceability (functional-design) | PASS: `{"pass":true,"gaps":[],"orphans":[],"missing_from_table":[],"missing_from_upstream_ids":[],"invalid_entries":[],"invalid_targets":[],"findings_count":0}` | Todos os critérios da Unit têm destino. A ferramenta não confere o conteúdo das regras. |

### Summary

Pronto para o plano de código. Vale decidir antes o CPF na cópia com o cadastro desligado; os três pontos menores cabem no próprio plano.
