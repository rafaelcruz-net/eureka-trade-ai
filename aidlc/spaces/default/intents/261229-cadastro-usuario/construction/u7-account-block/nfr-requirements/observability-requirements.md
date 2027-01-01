# Requisitos de observabilidade: U7 `u7-account-block`

Fontes: `requirements.md` NFR2 e NFR10, `functional-spec.md` F1, F2 e F4, `rules.md` BR1.5, BR2.2, BR2.4 e BR6.3, `contract-summary.md` C11 e C13 e `nfr-requirements-questions.md`.

| ID | Requisito | Como se confere |
|---|---|---|
| NFR10.1 | Dois eventos de auditoria, bloqueio e desbloqueio, com quem, quando e qual conta, sem o motivo; só quando algo mudou | teste do evento, da repetição e do validador |
| NFR10.2 | Cada bot pausado pelo desbloqueio tem o seu evento de pausa, com o motivo da pausa | teste |
| NFR10.3 | O log das duas rotas tem o modelo da rota, o resultado, a duração, quem agiu e o id interno da conta; nunca o motivo | teste da saída |
| NFR10.4 | A contagem de contas bloqueadas vale com o cadastro ligado ou desligado; cada conta conta num estado só | teste nos dois estados |
| NFR10.5 | A falha ao ler a situação conta na métrica da U4 também com o cadastro desligado | teste |

## Alertas

Nenhum novo [Q3]. O alerta de situação ilegível passa a proteger também o produto com o cadastro desligado.

## Indicadores

Nenhum novo. As rotas entram no indicador de disponibilidade de hoje.
