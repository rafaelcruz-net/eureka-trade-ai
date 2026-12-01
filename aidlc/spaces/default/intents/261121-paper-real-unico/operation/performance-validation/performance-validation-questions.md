# Perguntas da Performance Validation — intent `261121-paper-real-unico`

Conversa: português (Brasil). As respostas seguem a instrução do responsável "Responda todos com os recomendados"; os pontos críticos continuam com ele.

Fontes:
- `construction/u1-mode-skeleton/`, `u2-real-bot-pnl/`, `u3-pnl-views/` e `u4-own-quantity-cycle/`: os arquivos `nfr-requirements/performance-requirements.md`, `scalability-requirements.md`, `nfr-design/performance-design.md` e `scalability-design.md`.
- `construction/build-and-test/test-results.md`, seção 6: os alvos cujo dono é `performance-validation` são U2-NFR1.1, 1.2, 1.3, 1.6, 1.9, 1.24 e 1.25 e U3-NFR1.6. Os alvos da U4 ficam com o Build and Test: a falha foi aceita pelo fundador, e a flag continua desligada.
- `construction/u2-real-bot-pnl/code-generation/code-generation-plan.md`, Etapas 34 a 39: o Loop-back 2, com as medidas e as decisões do fundador.
- `operation/observability-setup/dashboards.md`, `slo-config.md` e `alarms.md`.
- `.github/workflows/load-test.yml` (com a opção `pnl-by-mode`), `scripts/load-test.sh`, `scripts/load/pnl-by-mode.mjs` e `scripts/load/load-test.mjs`.
- As execuções do `load-test` de 2026-11-30 e 2026-12-01, da `46447431671` (`5f18a57`) à `46555212466` (`533ceb1`), esta com a CI `46549726315` verde, e os relatórios `docs/perf/u2-real-bot-pnl-2026-12-01.md` e `docs/perf/u3-pnl-views-2026-12-01.md`.

Situação: ainda não há ambiente na nuvem. O `load-test.yml` já tem a opção `pnl-by-mode`, aplicada pelo responsável. A execução oficial do `533ceb1` foi aprovada nos grupos U2 e U3, e pela regra R-04 nenhuma Unit ficou pendente.

## Q1. [Qualidade] Onde a carga roda e qual execução vale

Qual execução fecha as metas de desempenho deste intent?

A. A execução `46555212466` do workflow manual `load-test`, cenário `pnl-by-mode`, no commit `533ceb1`, com a CI `46549726315` verde. Ela roda no GitHub Actions, com Docker Compose e os perfis `test,loadtest`, e fica registrada como "ambiente de CI, não produção". As seis execuções anteriores, do `5f18a57` ao `71bbdfd`, ficam no histórico do Loop-back 2 como evidência das correções. A repetição de C4 na devnet (U2-NFR1.24) continua `Unverified` até haver ambiente, com o comando de medição pronto. (recomendado)
B. Repetir a execução oficial mais uma vez antes de fechar
C. Esperar a devnet para fechar todas as metas
X. Other (please specify)

[Answer]: A

## Q2. [Qualidade] Padrão de tráfego

Que tráfego a carga simula?

A. O do NFR1.6 da U2, ampliado pelo NFR1.6 da U3, sem mudança:
   - semente: 20 pessoas, cada uma com 5 bots PAPER e 5 REAL, 730 dias de ordens e 4 ordens por bot por dia;
   - tráfego: 20 pessoas, cada uma com um ciclo de 9 leituras e uma leitura a cada 2 s;
   - duração: 600 s medidos, depois de 60 s de aquecimento.

   O P&L só lê e não tem pico nem rajada próprios; um burst de escrita fica para os cenários do 261113. (recomendado)
B. Acrescentar um pico de 40 pessoas por 5 minutos
X. Other (please specify)

[Answer]: A

## Q3. [Qualidade] Metas de latência e de erro

Quais metas valem, e como elas são lidas?

A. Valem as metas dos requisitos, com as decisões do fundador já registradas no Loop-back 2:
   - **Grupo U2:** p95 do C4 ALL de no máximo 1 s; p95 da atribuição no caminho `PNL` de no máximo 0,5 s, medindo o que a leitura espera (decisão depois do `c5b3a66`); nenhuma divergência; `TIMEOUT` em até 0,5% das leituras do C4 e nenhuma outra causa de `UNAVAILABLE`; nenhuma resposta diferente de 200; espera do pool; memória de até 900 MB; índice da `0023`.
   - **Grupo U3:** p95 de no máximo 1 s em cada uma das 7 leituras novas e nenhuma resposta diferente de 200. As leituras C4 RANGE têm a mesma tolerância de `TIMEOUT` da U2 (decisão depois do `71bbdfd`).
   - **Prazo do bloco:** `block-timeout` de 1,2 s (decisão depois do `be19e3b`).

   O relatório mostra p50, p95 e p99 de cada leitura. O p99 é só registrado, não é portão. Uma meta não atingida volta para o NFR Design, como no Build and Test. (recomendado)
B. Acrescentar um portão de p99
X. Other (please specify)

[Answer]: A

## Q4. [Operações] Gargalos e capacidade

Que gargalos e que capacidade registrar?

A. Registrar o que as medidas mostraram:
   - A causa das quedas foi a passada REAL refeita a cada leitura (fila e pool, até o `a9cf4d3`) e, depois, as pausas do GC serial com cerca de 1 milhão de eventos guardados (até o `be19e3b`).
   - Na execução oficial, a API chegou a 776 MB, abaixo do limite de 900 MB do cenário e do `mem_limit` de 1 GB. O heap chegou a 482 MB, de 512 MB. O cache guarda 1.043.620 eventos, de um máximo de 2.000.000. A maior pausa do G1 foi de 0,22 s. O Postgres chegou a 370 MB.
   - Capacidade: uma tarefa da API comporta as 20 pessoas da semente com folga de latência, mas pouca folga de heap. Antes de passar de 20 pessoas com esse volume, é preciso rever o heap, o `max-events` e o `mem_limit`, e isso fica como recomendação para o Feedback & Optimization.
   - Os alarmes e painéis do Observability Setup não mudam. O medidor `pnl.real.pass.build` e as métricas do GC entram só no relatório.

   (recomendado)
B. Medir agora 40 pessoas para achar o limite
X. Other (please specify)

[Answer]: A

## Q5. [Qualidade] Defeitos vistos durante a validação

O que fazer com as instabilidades vistas na CI durante o Loop-back 2?

A. Registrá-las como defeitos no `test-results.md` desta etapa, sem esconder nenhuma (`team.md`: teste instável é defeito):
   1. **Empate do planner no `RealOpenSellsPlanIT`.** Foi corrigido no `0a3e933` aceitando qualquer um dos dois índices parciais. Fica registrado como resolvido, com a causa.
   2. **429 do Maven Central.** Aconteceu no `mvnw` do build do Docker e no plugin do `backend`, que o cache do wrapper do `ci.yml` não cobre; derrubou a CI duas vezes. O dono da correção é o responsável: o Dockerfile e os workflows são dele. A correção candidata é um cache ou espelho das dependências no build da imagem.
   3. **TGT-E2E-FLAKY.** Continua como já está registrado no Build and Test.

   (recomendado)
B. Só registrar o que não foi corrigido
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **Execução que vale:** a `46555212466` do `533ceb1`, com a CI verde, registrada como "ambiente de CI, não produção". As seis anteriores ficam como histórico do Loop-back 2, e a repetição na devnet (U2-NFR1.24) continua `Unverified` [Q1].
- **Tráfego:** o do NFR1.6 da U2 e da U3. São 20 pessoas com 5 bots PAPER e 5 REAL, 730 dias de ordens e um ciclo de 9 leituras a cada 2 s, por 600 s depois de 60 s de aquecimento [Q2].
- **Metas:** as dos requisitos, com as três decisões suas do Loop-back 2: atribuição medida no que a leitura espera, `block-timeout` de 1,2 s e tolerância de `TIMEOUT` no C4 RANGE. O p99 é só registrado, e uma meta não atingida volta para o NFR Design [Q3].
- **Gargalos e capacidade:** a passada refeita a cada leitura e depois as pausas do GC serial. Na execução oficial: API com 776 MB de 900 MB, heap com 482 MB de 512 MB, cache com 1,04 milhão de eventos de 2 milhões e maior pausa do G1 de 0,22 s. Antes de passar de 20 pessoas, é preciso rever o heap, o `max-events` e o `mem_limit` (recomendação para o Feedback & Optimization) [Q4].
- **Defeitos:** o empate do planner no `RealOpenSellsPlanIT` (resolvido no `0a3e933`), o 429 do Maven Central no build (correção com você, no Dockerfile ou no `ci.yml`) e o TGT-E2E-FLAKY, que continua aberto [Q5].

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
