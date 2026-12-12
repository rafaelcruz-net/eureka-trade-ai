# Captura do intent — Gráficos do canvas — Perguntas

## Sources

- [desc] Initial description: "Gráficos do canvas: série do P&L PAPER no servidor (retratos periódicos por conta, períodos 1D/7D/30D, pontos KNOWN/UNKNOWN, PAPER e REAL nunca somados), histórico de preço por token no scanner (tendência e variação de 24h) e os gráficos desenhados nos apps sem pacote novo nem estilo inline, com ponto ausente como unknown. Ponto de partida: construction/u5-canvas-charts/functional-design/functional-spec.md do intent 261210-restyle-v2."
- [scope] Workflow-selected scope: `feature`.
- [memory:M1] `aidlc/spaces/default/memory/project.md#Forbidden`: "NEVER somar os modos PAPER e REAL num total geral, em tela, API ou relatório. (origem: Q8) (affirmed 2026-11-21)"
- [memory:M2] `aidlc/spaces/default/memory/project.md#Mandated`: "ALWAYS representar dado de mercado ausente como `unknown`, nunca como zero, exibindo fonte, timestamp, frescor e cobertura. (origem: C-05, PRD §4) (affirmed 2026-10-26)"
- [memory:M3] `aidlc/spaces/default/memory/project.md#Forbidden`: "NEVER usar ponto flutuante para valores monetários, quantidades de token ou P&L; usar decimal exato ou inteiros em unidades base. (origem: PRD §10 e métricas do beta) (affirmed 2026-10-26)"

## Q1. [Produto] Qual problema os gráficos resolvem para o convidado?

No intent `261210-restyle-v2`, os gráficos do canvas ficaram de fora porque a API não entrega série de dados. Hoje o painel mostra só o resultado somado do período, e o scanner mostra só o valor atual de cada token.

A. O convidado não vê a evolução do próprio resultado nem a tendência dos tokens; precisa ler número por número e não sabe se o bot vai bem ou mal ao longo do tempo
B. Só a evolução do resultado PAPER importa agora; a tendência dos tokens é secundária
C. Só a tendência dos tokens importa agora (para escolher o que operar); o gráfico do resultado é secundário
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Quem usa os gráficos nesta primeira versão?

A. Os convidados do beta, no `apps/web` (painel e scanner)
B. Os convidados no `apps/web` e o fundador no `apps/admin`
C. Só o fundador, para acompanhar antes de abrir aos convidados
D. Not yet defined
X. Other (please specify)

[Answer]: B

## Q3. [Produto] Como saber que os gráficos deram certo?

A. O painel e o scanner mostram os gráficos do canvas com dados reais da API, o ponto ausente aparece como `unknown` e o fundador aprova nas capturas; sem meta de uso medida por enquanto
B. O que está em A, mais uma meta de uso medida depois do lançamento (por exemplo, quantos convidados abrem o período 7D ou 30D)
C. O que está em A, mais um tempo máximo de resposta da rota da série, medido no `load-test`
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Produto] Por que fazer agora, e em que ordem com a publicação na AWS e os convites?

A. Os gráficos entram antes dos convites do beta, para o primeiro contato dos convidados já ter a evolução do resultado; a publicação espera este intent
B. Os convites saem sem os gráficos, e este intent entra logo depois, sem segurar o lançamento
C. Sem data: este intent anda em paralelo e entra quando ficar pronto
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q5. [Produto] Quem decide escopo e prioridade, e quem influencia?

A. O fundador decide tudo sozinho, como nos intents anteriores; ninguém mais influencia
B. O fundador decide, e o retorno dos convidados do beta influencia as próximas versões
C. Not identified
X. Other (please specify)

[Answer]: A

## Q6. [Produto] Como o andamento é acompanhado?

A. Como na reestilização: as aprovações de cada etapa e as capturas no fim de cada parte, sem outro relatório
B. As aprovações de cada etapa, mais um resumo curto ao fim de cada Unit
C. Not applicable
X. Other (please specify)

[Answer]: A

## Q7. [Produto] O que esta primeira versão deixa de fora? (select all that apply)

O pedido inicial cita o P&L PAPER, a tendência e a variação de 24h no scanner. O canvas também tem o gráfico de preço do token no painel de detalhe do scanner (intervalos 5m, 1h, 4h, 1D).

A. O gráfico do P&L REAL (em SOL) no painel; o canvas só desenha o PAPER
B. O gráfico de preço do token no painel de detalhe do scanner (5m, 1h, 4h, 1D)
C. Gráficos no `apps/admin`
D. None (tudo o que o canvas desenha entra)
X. Other (please specify)

[Answer]: D

## Q8. [Produto] O que o fundador vê de gráfico no `apps/admin`?

Na Q2 o fundador usa os gráficos no `apps/admin`, e na Q7 entra tudo o que o canvas desenha. Nenhuma prancheta do admin tem gráfico: os três gráficos do canvas (o P&L PAPER, a tendência por token e o preço no detalhe) ficam no painel e no scanner do `apps/web`.

A. Nada novo no admin nesta versão: o fundador vê os gráficos no `apps/web`, como qualquer convidado; o admin fica para uma versão seguinte
B. O admin ganha gráficos próprios de operação (por exemplo, convites e bots ao longo do tempo), desenhados a partir do guia de estilo, sem prancheta
C. O admin mostra os mesmos gráficos do web para uma conta escolhida pelo fundador
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: o problema é que o convidado não vê a evolução do próprio resultado nem a tendência dos tokens e lê número por número.
- Q2: os convidados do beta usam os gráficos no `apps/web`, e o fundador também os acompanha.
- Q3: o sucesso é o painel e o scanner com os gráficos do canvas, dados reais da API e ponto ausente como `unknown`, aprovados pelo fundador nas capturas; sem meta de uso por enquanto.
- Q4: os gráficos entram antes dos convites do beta, e a publicação na AWS espera este intent.
- Q5: o fundador decide escopo e prioridade sozinho.
- Q6: o andamento é acompanhado pelas aprovações de cada etapa e pelas capturas no fim de cada parte.
- Q7: entra tudo o que o canvas desenha: o P&L PAPER no painel, a tendência por token e a variação de 24h no scanner, e o preço do token no detalhe do scanner.
- Q8: nada novo no `apps/admin` nesta versão; o fundador vê os gráficos no `apps/web`.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
