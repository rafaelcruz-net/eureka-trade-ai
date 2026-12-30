# Monitoramento: U3 `u3-publication-readiness`

Fontes: `security-design.md` SD-7, `components.md`, `functional-spec.md` da U1, `contract-summary.md` C12 e `infrastructure-design-questions.md`.

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| `memetrade_registration_cpf_decrypt_failures_total` | API | qualquer aumento | chave errada ou dado adulterado |
| `memetrade_registrations_completed_total{path}` | API | — | quantos cadastros entram |
| `memetrade_registrations_refused_total{reason}` | API | — | por que são recusados |

Todas existem em zero desde a subida da API. `memetrade_accounts{state}` já fica autorizada no agente e aparece quando a U4 e a U7 a publicarem.

## Alerts

| Alert | Condition | Severity | Routes to |
|---|---|---|---|
| `RegistrationCpfUnreadable`, local | aumento em 15 minutos | alta | só conferência: o ambiente local não envia avisos |
| `registration-cpf-unreadable`, AWS | soma maior que zero em 15 minutos [Q2] | alta | tópico de alarmes de hoje |

O agente lê a cada 2 minutos, então o aviso chega em até 20 minutos. Sem dado, o alarme não dispara: a API parada já é avisada por `metrics-absent-api`. O teste de paridade compara nome, janela e limite. O runbook do cadastro diz o que fazer, e a tabela de alarmes do `site-publication.md` fica como está, com a contagem conferida.

## SLIs / SLOs

| SLI | SLO target | Measurement window |
|---|---|---|
| Leituras de CPF sem falha | 100% | 30 dias corridos |

## Logs & Tracing

A falha já sai no log da API com o identificador de correlação, sem conta e sem valor. Sem painel novo.
