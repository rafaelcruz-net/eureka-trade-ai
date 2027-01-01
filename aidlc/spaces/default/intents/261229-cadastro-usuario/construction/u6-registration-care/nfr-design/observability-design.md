# Desenho de observabilidade: U6 `u6-registration-care`

Fontes: `observability-requirements.md`, `functional-spec.md` F2, F3 e F4, `contract-summary.md` C11 e C13, `tech-stack-decisions.md` e `nfr-design-questions.md`.

## OD-1. Auditoria

| Evento | Quem | Detalhe |
|---|---|---|
| `REGISTRATION_CHANGED` | pessoa | nomes dos campos |
| `REGISTRATION_CHANGE_REFUSED` | pessoa | `CPF_IN_USE` |
| `REGISTRATION_CORRECTED` | administrador | nomes dos campos |
| `REGISTRATION_CORRECTION_REFUSED` | administrador | `UNDERAGE` ou `CPF_IN_USE` |

Os nomes saem sempre na mesma ordem: `fullName,email,country,birthDate,cpf`.

## OD-2. Log

Uma linha por chamada das rotas novas: modelo da rota, resultado e duração. Nas do admin, também o id interno de quem consultou, a quantidade de linhas da busca e o id interno da conta aberta ou corrigida (NFR4.6). Uma falha do banco leva só a classe do erro.

## OD-3. Métricas e alertas

Nenhuma métrica nem alerta novo. A leitura de CPF que falha conta em `memetrade_registration_cpf_decrypt_failures_total`, uma vez por leitura; numa lista com um CPF ruim, cada abertura conta de novo, e o alarme já dispara na primeira. Junto da contagem sai uma linha de aviso com o id interno da conta e a versão da chave, sem nada da pessoa, para o runbook achar o caso. Mudança e correção não mexem nas contagens da U1 e da U4.
