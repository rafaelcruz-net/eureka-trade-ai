## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-22T00:40:20Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/infrastructure-design/infrastructure-specification.md > Configuração da API (e Serviço `site`) | O desenho não cita duas listas fixas que o serviço novo alcança. O `ComposeFilesTest` exige que toda variável lida pelo `docker-compose.yml` ou pela composição de teste esteja no `.env.example` ou na lista de variáveis só de teste, e o desenho traz `SITE_ORIGIN`, `MEMETRADE_WAITLIST_ENABLED`, `LOADTEST_WAITLIST_SEED` e as do build do site. Os testes de imagem base fixada por digest e de usuário sem privilégio leem só os Dockerfiles de `api`, `web` e `admin`, então o `apps/site/Dockerfile` ficaria sem essas duas conferências. | Registrar que o `.env.example` (e, para a semeadura, a lista de variáveis só de teste) muda, e que `apps/site/Dockerfile` entra nos testes de digest e de usuário sem privilégio. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/infrastructure-design/infrastructure-specification.md > Serviço `site`, linha "Argumentos do build" | Os três argumentos do build (origem da API, endereço do app, SHA) não têm nome, variável de origem nem padrão no compose. O build falha sem as origens (SD-8), e três lugares precisam dos mesmos nomes: o compose, o Dockerfile e o job `site`. | Dar o nome de cada argumento, a variável do compose que o alimenta e o padrão local, com o SHA vazio aceito fora da CI. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/infrastructure-design/infrastructure-specification.md > Configuração da API, parágrafo do perfil de carga | "O cenário só começa a enviar quando a semeadura termina" não diz como o programa de carga sabe que terminou; o contêiner da API fica saudável sem isso estar garantido. Além disso, `performance-design.md` PD-6 ainda diz que a limpeza da partida apaga os 1.200 vencidos, o que este parágrafo substitui sem dizer. | Dizer o sinal de fim da semeadura (por exemplo, uma contagem no banco que o programa espera, ou uma linha no log) e que o parágrafo substitui a frase de PD-6. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/infrastructure-design/monitoring-design.md > Alerts, `WaitlistPurgeStale` | A segunda parte do alerta compara com "uma métrica que toda API tem", sem nomeá-la. O worker roda a mesma imagem e também expõe métricas, então a escolha errada faz o alerta disparar ou calar. | Escrever a expressão, com a métrica e o rótulo que identificam só a API (as regras de hoje usam `up{job="..."}`). | New |
| R-05 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/infrastructure-design/cicd-pipeline.md > Publicação e volta | A imagem nova da API recusa a partida com `SCHEDULER_POOL_SIZE` abaixo de 25, e a definição de tarefa de hoje no Terraform diz 23. A seção não diz que o valor precisa estar aplicado antes, ou junto, da primeira implantação dessa imagem. | Acrescentar essa ordem à publicação: aplicar o valor 25 antes de pôr a imagem nova (a imagem anterior aceita 25, então a volta continua válida). | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| sensor-traceability (infrastructure-design) | PASS: sem lacunas, órfãos ou alvos inválidos | Todos os NFR da Unit estão declarados. O sensor não confere se a solução funciona. |

### Summary

O desenho bate com o código de hoje (composições, verify.sh, workflows, limites de tarefas agendadas, proxies com faixas de rede) e absorve os três ajustes pendentes do desenho não funcional. Restam cinco ajustes pequenos, que a geração de código pode resolver e que não impedem a construção.
