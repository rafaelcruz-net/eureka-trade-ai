# Requisitos de observabilidade: U4 `u4-account-standing`

Fontes: `requirements.md` NFR2 e NFR10, `functional-spec.md` F1, F2 e F3, `rules.md` BR2.5 e BR7.3, `contract-summary.md` C11 e C13 e `nfr-requirements-questions.md`.

| ID | Requisito | Como se confere |
|---|---|---|
| NFR10.1 | `memetrade_registrations_completed_total{path}` separa quem entrou por convite de quem já tinha conta, desde zero | teste dos dois valores |
| NFR10.2 | `memetrade_registrations_refused_total{reason}` conta também as recusas daqui, com os motivos de hoje | teste de cada motivo |
| NFR10.3 | `memetrade_accounts{state}` mostra as contas pendentes e recusadas, com até 1 minuto de atraso, e zero com o cadastro desligado. Se a contagem falha, fica o último número e o log avisa; é um risco aceito, porque nada depende dele | teste com contas nos três estados |
| NFR10.4 | `memetrade_account_standing_failures_total` conta as leituras que falharam | teste com o banco em falha |
| NFR10.5 | O log da recusa e da conclusão tem só o resultado e o identificador de correlação | teste da saída |
| NFR10.6 | Dois eventos de auditoria, só com o código do motivo | teste do evento e do validador |
| NFR10.7 | Três falhas de leitura ou mais em 15 minutos, somadas na API e no worker, avisam o fundador, localmente e na AWS | teste da regra e do alarme |

As compras recusadas entram nas contagens de recusas que a barreira e as ordens já têm, com o motivo novo.

## Alertas

Um alerta novo, com o seu alarme na AWS (NFR10.7) [Q3]. `memetrade_accounts` já está na lista do agente da AWS desde a U3.

## Indicadores

Não há indicador com janela. "Nenhum saque recusado pela situação" e "nenhuma compra enviada depois da recusa" são garantias, provadas por NFR5.1 e NFR4.4 em cada mudança.
