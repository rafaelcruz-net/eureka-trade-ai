## Review

**Verdict:** READY
**Reviewer:** aidlc-product-lead-agent
**Date:** 2026-12-11T23:20:35Z
**Iteration:** 1
**Verdict Dictated:** no

A revisão corrigiu os pontos principais. US4.1 agora cobre só os retratos do P&L (B1), US4.5 cobre o preço horário (B3), e o grupo 4 diz qual parte entra em cada entrega. Os casos de conta sem bot PAPER e de conta anonimizada têm critério (AC1.3.4, AC4.1.2). A direção do gráfico tem regra, o buraco de 5 min tem regra e AC4.4.3 deixa a decisão do fundador antes da geração de código. Sobra uma lacuna menor, no selo neutro do `unknown` no meio da série do P&L.

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261211-canvas-charts/inception/user-stories/stories.md > US4.1 (AC4.1.1 a AC4.1.6) e Dependências | US4.1 junta o job de retratos do P&L (B1), o job de preço horário (B3) e as duas limpezas numa só história, que US1.1 e US3.1 exigem como base. A história não fecha na fatia B1 e não é independente nem pequena: AC4.1.2 e a limpeza de 7 dias só valem no B3. A frase "o grupo 4 acompanha cada grupo" não diz qual parte de US4.1, US4.2 e US4.3 entra em cada entrega. | Dividir US4.1 em retratos do P&L (B1) e preço horário (B3), ou dizer em cada história de grupo 4 quais AC entram em B1, B2 e B3, e ajustar as dependências de US1.1 e US3.1. | Resolved (reviewer) |
| R-02 | Major | aidlc/spaces/default/intents/261211-canvas-charts/inception/user-stories/stories.md > US1.3 AC1.3.1 e US1.2 AC1.2.6 | FR1.3 diz que só conta com bot PAPER atual ou passado ganha retrato, e que conta anonimizada não ganha. Nenhum critério cobre esses casos. O convidado sem nenhum bot veria "O primeiro ponto aparece em até 1 hora", que é falso, e fica indefinido se o gráfico some ou mostra o estado vazio. | Acrescentar um critério para conta sem bot PAPER (o que a tela mostra, sem promessa de ponto) e outro para conta anonimizada que não recebe retrato. | Resolved (reviewer) |
| R-03 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/user-stories/stories.md > AC1.5.1 e AC3.1.5 | A direção ("em alta", "em baixa") do gráfico do P&L e do preço não tem regra. FR2.5 define o limite de 1% só para a tendência do scanner. QA não escreve o teste do nome acessível sem saber como a direção é calculada. | Dizer como a direção é calculada nos dois gráficos (primeiro contra último ponto conhecido, com o mesmo limite de 1% ou outro) e o que vale quando há pontos `UNKNOWN`. | Resolved (reviewer) |
| R-04 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/user-stories/stories.md > US1.2 (AC1.2.1 a AC1.2.6) | FR4.1 e FR1.12 pedem que o ponto `unknown` no meio apareça com o selo neutro e o texto de hoje. Nenhum AC de US1.2 diz isso: só se lê "sem linha". Só US2.2 (AC2.2.4) cita o selo neutro. | Acrescentar um AC com o selo neutro e o texto `unknown` no trecho sem dado do gráfico do P&L, e o equivalente em US3.2. | Unresolved |
| R-05 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/user-stories/stories.md > US3.1 AC3.1.2 | As janelas 1h e 4h (pontos de 5 min das amostras) não têm critério para amostra faltante: o buraco vira `UNKNOWN`, fica sem ponto, ou a janela encolhe? O 1D tem a regra de hora sem amostra, mas o 1h e o 4h não. | Escrever o comportamento de ponto de 5 min sem amostra nas janelas 1h e 4h, com um exemplo numérico. | Resolved (reviewer) |
| R-06 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/user-stories/stories.md > US4.3 AC4.3.1 | O critério mede rotas dos grupos 2 e 3 (lista do scanner, tendência de 100 tokens, preço), mas a dependência só cita US1.1. Ele não pode ser aceito na entrega B1. | Separar o critério por entrega (B1: série do P&L; B2: scanner e tendência; B3: preço) ou ligar a história a US2.2 e US3.1. | Resolved (reviewer) |
| R-07 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/user-stories/stories.md > AC4.4.3 e Assumptions & Open Questions | Mover os retratos para `PAPER_HISTORY` com prazo de 31 dias pode mudar o texto da política de privacidade e exigir nova versão dos termos com novo aceite. As histórias deixam a conferência para o desenho de domínio, sem dizer que é uma decisão do fundador antes da geração de código, como o `requirements.md` afirma. | Registrar na seção de premissas que esse ponto é decisão do fundador antes da geração de código e que AC4.4.3 só fecha depois dela. | Resolved (reviewer) |
| R-08 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/user-stories/stories.md > AC1.3.2, AC2.3.3, AC4.2.1 e AC4.2.2 | "O texto de carregamento de hoje", "as métricas de hoje" e "o log de hoje" referem-se ao estado atual do código, não a um valor fixo. O teste depende de quem lê o código para saber o texto ou a métrica esperada. | Citar a chave do catálogo de texto e o nome da família de métricas já existentes, ou dizer que os nomes são fixados no desenho não funcional. | Resolved (reviewer) |
| R-09 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/inception/user-stories/stories.md > US1.3 (ordem de AC1.3.4 antes de AC1.3.3) | A numeração de US1.3 está fora de ordem: AC1.3.4 aparece antes de AC1.3.3. Isso pode confundir a rastreabilidade e o `traceability.json`. | Reordenar os critérios, ou renumerar e conferir o `traceability.json`. | New |

> R-01 Reviewer note: US4.1 ficou só com os retratos (B1) e US4.5 só com o preço (B3). A lista de entrega por grupo e as dependências de US1.1 e US3.1 estão coerentes.

> R-02 Reviewer note: AC1.3.4 cobre a conta que nunca teve bot PAPER, sem a promessa de um ponto em até 1 hora. AC4.1.2 cobre a conta anonimizada, que não recebe retrato.

> R-03 Reviewer note: AC1.5.1 e AC3.1.5 definem a direção (primeiro contra último ponto `KNOWN`, sem limite no P&L e com 1% no preço) e o caso com menos de dois pontos.

> R-04 Reviewer note: AC1.2.6 cobre o selo neutro só para as horas antes do primeiro retrato. O `unknown` no meio da série do P&L (AC1.2.1, AC1.2.4, AC1.2.5) segue com "sem linha" e sem selo ou texto. O mesmo vale para o `unknown` no meio do 1h, 4h e 1D do preço (AC3.1.2, AC3.1.3).

> R-05 Reviewer note: AC3.1.2 diz que um balde de 5 min sem amostra válida no 1h ou no 4h é `UNKNOWN`, sem linha naquele trecho.

> R-06 Reviewer note: AC4.3.1 mede só "cada rota já entregue". A dependência e a entrega por parte estão descritas.

> R-07 Reviewer note: AC4.4.3 diz que o fundador decide antes da geração de código se a política de privacidade muda.

> R-08 Reviewer note: AC1.3.2 e AC2.3.3 citam o catálogo `lib/i18n/messages.ts`. AC4.2.1 cita `audit_job_duration` e diz que os nomes finais saem do desenho não funcional.

### Summary

Os dois Majors anteriores foram resolvidos e as histórias dão para a engenharia começar sem voltar com perguntas. Resta uma lacuna menor (R-04) e uma ordem de numeração, nenhuma delas bloqueante.
