# Perguntas do Feedback & Optimization — intent `261121-paper-real-unico`

Conversa: português (Brasil). As respostas seguem a instrução do responsável "Responda todos com os recomendados"; os pontos críticos continuam com ele.

Fontes:
- `operation/observability-setup/`: `slo-config.md` (6 SLOs), `alarms.md` (3 alarmes novos, 2 propostos) e `dashboards.md` (a linha "P&L por modo e quantidade própria").
- `operation/performance-validation/`: `test-results.md` (execução oficial `46555212466`, aprovada) e `nfr-validation-matrix.md`.
- `operation/incident-response/incident-plan.md` e `runbooks.md`.
- `construction/u*/infrastructure-design/` e `nfr-design/`, para comparar com o que foi entregue.
- GitHub: 9 execuções do `load-test` desde 2026-11-27 (cerca de 140 minutos de runner) e 10 PRs abertos do Dependabot.

Situação: não há ambiente na nuvem nem usuários reais. O único ambiente é o local, mais a CI. O Deployment Execution foi pulado.

## Q1. [Operações] Os SLOs estão sendo cumpridos?

A. Registrar a conformidade com a evidência que existe e deixar a medição contínua para quando houver ambiente com tráfego. Na execução oficial, SLO-PNL-1 (p95 de 0,13 s), SLO-PNL-2 (0 `TIMEOUT`) e SLO-U2-2 (atribuição com p95 de 0,25 s) ficaram dentro da meta. O SLO-U2-1 tem 0 divergências na carga e a CI verde. O SLO-U2-3 segue o Build and Test. O SLO-U4-1 tem o orçamento esgotado por regra enquanto a medida oficial não cumprir a meta, e a flag continua desligada. Sem tráfego real, não há orçamento de erro sendo consumido. (recomendado)
B. Simular tráfego contínuo localmente para medir o orçamento
X. Other (please specify)

[Answer]: A

## Q2. [Operações] Oportunidades de custo

A. Sem nuvem, não há custo de infraestrutura. O orçamento de US$ 350 por conta não muda: a U2 soma cerca de US$ 0,40 por mês e a U4 cerca de US$ 1,90, quando houver conta. O custo que existe hoje é o de minutos do GitHub Actions no repositório privado: as 9 cargas `pnl-by-mode` usaram cerca de 140 minutos de runner, e as repetições por 429 do Maven Central gastaram jobs inteiros. A recomendação é corrigir o DEF-PV-2 para economizar minutos e continuar disparando a carga só quando o P&L mudar. (recomendado)
B. Estimar já o custo da AWS com as métricas novas
X. Other (please specify)

[Answer]: A

## Q3. [Operações] Desvios de configuração ou de infraestrutura

A. Comparar o desenho das Units com o que foi entregue e registrar cada diferença com o motivo e a decisão:
   - a passada guardada da U2 (decisão F8) diante de "0 caches novos" do NFR1.17;
   - o `block-timeout` de 1,2 s diante dos 800 ms do NFR1.3, do SLO-PNL-2 e do `slo-config.md`;
   - o G1 por `JAVA_TOOL_OPTIONS` no Compose e no Terraform;
   - a tolerância de `TIMEOUT` no C4 RANGE (R-04);
   - o `load-test.yml` com `pnl-by-mode`.

   O texto do `slo-config.md` que ainda cita 800 ms é corrigido aqui. Os PRs do Dependabot (Postgres 19, Temurin 25 e Next 16) ficam registrados como risco de desvio, sem merge nesta etapa. (recomendado)
B. Não registrar
X. Other (please specify)

[Answer]: A

## Q4. [Produto] O que levar para o próximo ciclo de ideação

A. As pendências e lições deste intent:
   - a leitura da quantidade própria da U4 (decisão F7, medida por passo) antes de ligar a flag;
   - a capacidade acima de 20 pessoas (heap, `max-events` e `mem_limit`);
   - a repetição na devnet depois do primeiro apply;
   - os defeitos DEF-PV-2 (429 do Maven) e TGT-E2E-FLAKY;
   - os PRs do Dependabot com mudança de versão principal;
   - as pendências da CI do responsável (Node 24, CodeQL v4 e Terraform na CI);
   - as lições do Loop-back 2: medir o GC e o tempo que a leitura espera.

   (recomendado)
B. Só as pendências com prazo
X. Other (please specify)

[Answer]: A

## Q5. [Operações] Trabalho manual a automatizar

A. Continuam manuais por decisão os passos que dependem do responsável: os workflows, o Dockerfile e a liberação da flag. Os candidatos a automatizar são:
   - o cache das dependências Maven no build da imagem, que fecha o DEF-PV-2;
   - a repetição automática do job que falhou por 429, com o responsável;
   - um resumo do relatório de carga no próprio run, para não precisar baixar o artefato.

   (recomendado)
B. Nada
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **SLOs:** conformidade registrada com a execução oficial (p95 de 0,13 s, 0 `TIMEOUT` e atribuição com p95 de 0,25 s) e com a CI. O SLO-U4-1 continua com o orçamento esgotado e a flag desligada. A medição contínua fica para quando houver ambiente [Q1].
- **Custo:** nenhum custo de nuvem. O orçamento de US$ 350 por conta não muda. O custo real são os minutos do Actions (cerca de 140 nas 9 cargas) e as repetições por 429; corrigir o DEF-PV-2 economiza minutos [Q2].
- **Desvios:** passada guardada (F8), `block-timeout` de 1,2 s, G1, tolerância do C4 RANGE e `load-test.yml`, cada um com o motivo. O `slo-config.md` deixa de citar 800 ms. Os PRs do Dependabot com versão principal nova ficam como risco, sem merge [Q3].
- **Próximo ciclo:** a F7 da U4, a capacidade acima de 20 pessoas, a devnet, os dois defeitos abertos, os PRs do Dependabot, as pendências da CI e as lições do Loop-back 2 [Q4].
- **Automação:** os passos do responsável continuam manuais. Os candidatos são o cache do Maven na imagem, a repetição automática no 429 e o resumo da carga no próprio run [Q5].

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
