# Requisitos de observabilidade: U1 `u1-registration-skeleton`

Fontes: `requirements.md` NFR2 e NFR10, `functional-spec.md` F2, F3 e F8, `rules.md` BR3.4 e BR6.1 a BR6.3, `contract-summary.md` C11 e C13 e `nfr-requirements-questions.md`.

| ID | Requisito | Como se confere |
|---|---|---|
| NFR10.1 | `memetrade_registrations_completed_total{path="invite"}` sobe 1 só depois de a criação gravar | teste com sucesso e com falha na gravação |
| NFR10.2 | `memetrade_registrations_refused_total{reason}` sobe nas recusas das duas rotas que têm um dos quatro motivos do C11. Limite, convite sem valor, assinatura, carteira e termos não contam aqui: já aparecem nas métricas de login e de limite; todas as séries existem com zero desde a subida | teste de cada motivo |
| NFR10.3 | `memetrade_registration_cpf_decrypt_failures_total` sobe em toda falha de leitura do CPF e existe com zero | teste de cada falha de NFR1.2 |
| NFR10.4 | O log de uma recusa tem o modelo da rota, o código do motivo e o identificador de correlação | teste da saída |
| NFR10.5 | O `429` das duas rotas conta nas métricas de limite, com o alvo (IP ou convite), sem o valor | teste |
| NFR10.6 | A auditoria tem o evento de conta criada, o de cadastro concluído ou o de login recusado, um por tentativa | teste de cada linha da tabela de F3 |

## Alertas

O alarme da falha ao decifrar entra na U3, com as regras de `infra/observability/`: qualquer aumento, gravidade alta. Nesta Unit nenhuma rota lê o CPF, então ele não teria o que medir antes. As contas pendentes entram na U4, e as bloqueadas, na U7.

## Indicadores

| Indicador | Meta | Janela |
|---|---|---|
| Conferência e criação sem 5xx (NFR8.7) | 99,5% | 30 dias corridos |
| Leitura do CPF sem falha (NFR10.3) | 100% | 30 dias corridos |
