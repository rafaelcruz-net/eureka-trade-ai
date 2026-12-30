# Requisitos de observabilidade: U2 `u2-invite-email`

Fontes: `requirements.md` NFR2 e NFR10, `functional-spec.md` F6, `rules.md` BR4.3 e BR6.1, `contract-summary.md` C5 e C12 e `nfr-requirements-questions.md`.

| ID | Requisito | Como se confere |
|---|---|---|
| NFR10.1 | `invite_email_purge_runs_total{result}` conta as rodadas certas e as que falharam, e existe com zero desde a subida | teste de cada resultado |
| NFR10.2 | `invite_email_purged_total` conta os e-mails apagados | teste com dois lotes |
| NFR10.3 | `invite_email_purge_last_success_seconds` guarda a hora do último sucesso, a partir da subida | teste com relógio injetável |
| NFR10.4 | O log da rodada tem contagens, lotes e duração, sem e-mail nem identificador de convite | teste da saída |

## Alertas

| ID | Condição | Gravidade | Como se confere |
|---|---|---|---|
| NFR10.5 | 3 horas sem uma rodada certa, na regra local e no alarme da AWS | média, e-mail ao fundador | teste da regra com o `promtool`; teste do Terraform, à mão |

## Indicadores

| Indicador | Meta | Janela |
|---|---|---|
| E-mail de convite vencido apagado em até 24 horas | 100% | 30 dias corridos |

A meta é acompanhada pelo alerta: sem ele, nenhuma rodada ficou mais de 3 horas sem terminar. Um convite travado numa rodada sai na seguinte. Não há contagem própria de e-mails atrasados.

A regra local entra num arquivo que a CI já confere, para o `ci.yml` não mudar. O teste da regra e o do Terraform rodam à mão, e o resultado fica no resumo da Unit.
