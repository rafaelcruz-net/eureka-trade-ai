# Desenho de observabilidade: U1 `u1-registration-skeleton`

Fontes: `observability-requirements.md`, `functional-spec.md` F2, F3 e F8, `contract-summary.md` C11 e C13, `tech-stack-decisions.md` e `nfr-design-questions.md`.

## OD-1. Métricas

`RegistrationMetrics` registra as séries na subida, todas com zero, com o cadastro ligado ou não.

| Métrica | Quando sobe |
|---|---|
| `memetrade_registrations_completed_total{path="invite"}` | depois de a transação confirmar |
| `memetrade_registrations_refused_total{reason}` | na recusa da conferência e na da criação, só pelos quatro motivos do C11 |
| `memetrade_registration_cpf_decrypt_failures_total` | a cada leitura que falha |

As recusas que não têm um dos quatro motivos já contam nas métricas de login e de limite. O limite novo usa a métrica de limite de hoje com os alvos `registration_check_ip` e `registration_invite`.

## OD-2. Log

Uma linha por chamada da conferência: modelo da rota, resultado, duração e correlação. Na criação, o login de hoje não registra a recusa em log. `AuthController` passa a escrever uma linha quando a recusa acontece numa entrada por convite: modelo da rota, código do motivo e correlação. O login sem convite continua como hoje. Nenhum valor nem código de convite.

## OD-3. Auditoria

`ACCOUNT_CREATED` e `REGISTRATION_COMPLETED` saem na transação da criação. As recusas depois da assinatura saem como `LOGIN_REJECTED` com o motivo. Erro de campo e limite não geram evento.

## OD-4. Rastreio

O identificador de correlação de hoje cobre as duas rotas e chega ao evento. A tela não o mostra.

## OD-5. Indicadores e alertas

| Indicador | Fonte | Meta |
|---|---|---|
| Rotas sem 5xx | métrica HTTP de hoje, pelas duas rotas | 99,5% em 30 dias corridos |
| Leitura do CPF sem falha | OD-1 | 100% em 30 dias corridos |

O alerta da falha ao decifrar e o painel entram na U3. A métrica já existe desde esta Unit para o alerta ter o que ler.
