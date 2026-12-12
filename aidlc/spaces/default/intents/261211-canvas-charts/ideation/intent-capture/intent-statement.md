# Declaração do intent — Gráficos do canvas

## Problem Statement

O pedido é trazer aos apps os gráficos do canvas da reestilização, a partir da série do P&L PAPER no servidor e do histórico de preço por token no scanner [desc].

Hoje o convidado não vê a evolução do próprio resultado nem a tendência dos tokens. Ele lê número por número e não sabe se o bot vai bem ou mal ao longo do tempo [Q1].

## Target Customer

Os convidados do beta usam os gráficos no `apps/web`, no painel e no scanner [Q2].

O fundador também acompanha os gráficos, pelo `apps/web`, como qualquer convidado [Q2][Q8].

## Success Metrics

O painel e o scanner mostram os gráficos do canvas com dados reais da API [Q3].

O ponto sem dado aparece como `unknown`, nunca como zero [Q3][memory:M2].

O fundador aprova os gráficos nas capturas do fim de cada parte [Q3][Q6].

Nesta versão não há meta de uso medida [Q3].

## Initiative Trigger

Os gráficos entram antes dos convites do beta, para o primeiro contato dos convidados já ter a evolução do resultado; a publicação na AWS espera este intent [Q4].

## Initial Scope Signal

**Escopo do fluxo (workflow-selected):** `feature` [scope].

**Limite do produto confirmado pelo fundador:**
- Entra tudo o que o canvas desenha: o gráfico do P&L PAPER no painel; a tendência por token e a variação de 24h no scanner; o gráfico de preço do token no painel de detalhe do scanner [Q7].
- Nada novo no `apps/admin` nesta versão [Q8].

**Regras do projeto que valem para os gráficos:**
- Os modos PAPER e REAL nunca são somados num total geral [memory:M1].
- Valores de P&L nunca usam ponto flutuante [memory:M3].

## Assumptions & Open Questions

None.
