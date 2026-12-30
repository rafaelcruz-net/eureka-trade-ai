## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-29T20:17:31Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u1-registration-skeleton/nfr-requirements/security-requirements.md > Acesso (NFR6.1) | A conferência aceita 10 chamadas por minuto por IP, e nada diz que esse limite muda no ambiente de carga ou de teste. O cenário `u3` manda 20 pessoas ao mesmo tempo da mesma máquina, então metade recebe `429`, e NFR7.2 e NFR7.3 (em performance-requirements.md) não podem ser atendidos. Os specs de ponta a ponta que passam pelo formulário também saem de um IP só e podem estourar o limite. Hoje os limites de login e de consulta do convite só são elevados por configuração própria (`application-loadtest.yml` e `infra/docker-compose.test.yml`). | Dizer em NFR6.1 que o limite é 10 no perfil padrão e pode ser elevado só no perfil de carga (e, se os specs precisarem, no ambiente de teste, com o nome da variável), com um teste que garante o 10 por padrão. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u1-registration-skeleton/nfr-requirements/security-requirements.md > Acesso (NFR5.1) | A verificação promete o saque e a leitura da carteira para conta com e sem cadastro usando os specs e testes de hoje, sem mudança. Com o cadastro ligado no ambiente de teste, os semeadores e as ajudas passam a dar cadastro às contas (BR8.1), e nenhum teste de hoje exercita uma conta sem cadastro nesse estado. | Pedir um teste próprio, com o cadastro ligado e uma conta sem cadastro, para as rotas de saque e de leitura da carteira do bot. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u1-registration-skeleton/nfr-requirements/observability-requirements.md > NFR10.2 | O contador deve subir em cada recusa das duas rotas, mas só há quatro motivos (`validation`, `underage`, `email_mismatch`, `cpf_in_use`). Limite de tentativas, convite sem valor ou sem e-mail e recusas de assinatura também são recusas e não têm motivo. | Trocar "cada recusa" por "cada recusa por um dos quatro motivos" e dizer que as demais não entram nesse contador. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u1-registration-skeleton/nfr-requirements/performance-requirements.md > NFR7.6 | Só o `u3` aparece como prova antes da publicação. A publicação da API com o cadastro exige também os cenários `charts` e `real` verdes no mesmo SHA, e "não mudam por causa dela" pode ser lido como se não precisassem rodar. | Registrar que a publicação exige `u3`, `charts` e `real` verdes no mesmo SHA, mesmo sem leitura nova nesta Unit. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u1-registration-skeleton/nfr-requirements/security-requirements.md > Dados e ameaças; Acesso (NFR6.4) | Para o link de convite repassado, a resposta é comparar o e-mail no servidor e não mostrá-lo. Quem tem o link ainda pode testar e-mails na conferência: ela responde `INVITE_EMAIL_MISMATCH` ou aceita, e o único limite é o por IP, sem limite por convite. Os riscos aceitos citam a descoberta de CPF, mas não esta. | Registrar como risco aceito em Conformidade ou pedir um limite por convite para a recusa de e-mail. | New |

### Summary

Os alvos são mensuráveis, seguem as regras e os contratos e protegem o CPF de forma verificável. O ponto a corrigir antes do desenho é o limite de 10 por minuto na conferência, que como está escrito reprova o cenário de carga `u3`; os demais são ajustes de redação e de cobertura de teste.
