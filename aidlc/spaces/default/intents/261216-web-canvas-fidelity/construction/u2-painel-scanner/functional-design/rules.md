# Regras da U2 (u2-painel-scanner)

Entradas: `inception/units-generation/unit-of-work.md`, `inception/user-stories/stories.md` (US2.1 a US2.4), `inception/requirements-analysis/requirements.md`, `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md` (C1 e C3), as pranchetas `Main`, `PainelEscuro`, `Scanner` e `ScannerEscuro`, mais as respostas de `functional-design-questions.md` (Q1 a Q6).

A U2 tem três leituras novas na API: a última ordem de cada bot (C1 e C3), o patrimônio PAPER da conta (Q1 e Q5) e o uso do saldo REAL que a API já lê. As demais regras são de interface, conferidas por testes.

```yaml
rules:
  - id: BR2.1
    statement: A última ordem de um bot PAPER é o instante da última execução PAPER dele; a de um bot REAL é o instante em que a última ordem REAL dele foi confirmada. Ordens pendentes, ambíguas, com falha ou canceladas não contam.
    category: calculation
    applies_to: campo lastOrder de BotSummary em GET /api/v1/bots
    trigger: leitura da lista de bots
    logic: IF o bot é PAPER THEN lastOrder vem da maior hora de execução (fill.filled_at, modo PAPER) do bot; IF o bot é REAL THEN vem da maior hora de atualização das ordens do bot no estado CONFIRMED; cada bot só no próprio modo
    violation: teste de resultado conhecido do ledger e da execução REAL vermelho
    source: FR9, C1
  - id: BR2.2
    statement: lastOrder é a união NONE, AT ou UNKNOWN. NONE quando o bot nunca operou; AT com o instante em UTC; UNKNOWN quando a leitura do modo falhou. Uma falha ao ler um modo não derruba a lista; o erro vai para o log.
    category: policy
    applies_to: BotSummary.lastOrder
    trigger: leitura da lista de bots
    logic: IF a leitura em lote do modo falhar THEN todos os bots desse modo na página vêm UNKNOWN, a lista responde 200 e o erro é registrado com o correlationId; IF o bot não está no mapa devolvido THEN NONE
    violation: teste da lista com a leitura em falha vermelho
    source: C1, NFR8
  - id: BR2.3
    statement: As leituras da última ordem são em lote, uma consulta por modo para a página inteira, filtradas pelo tenant e pela pessoa do contexto de autenticação, pelas interfaces públicas do ledger e da execução REAL.
    category: constraint
    applies_to: módulo bots, ledger.api e realexecution.api
    trigger: leitura da lista de bots
    logic: IF a lista consultar por bot (N+1), ler tabela de outro módulo ou usar leitura entre tenants (PaperFirstOrder) THEN os testes de arquitetura ou de consultas falham; IF um bot de outra conta for pedido THEN ele não aparece
    violation: ArchUnit, teste de isolamento ou contagem de consultas vermelhos
    source: C3, NFR8
  - id: BR2.4
    statement: Só GET /api/v1/bots preenche lastOrder. As demais respostas que trazem BotSummary (comandos, exclusão, repetição idempotente e canal ao vivo) o omitem; o campo é opcional e fica fora de required.
    category: constraint
    applies_to: BotSummaryView e openapi-guest.yaml
    trigger: teste de contrato
    logic: IF lastOrder estiver em required ou outra rota o exigir THEN o teste de contrato falha; o app mantém o último lastOrder lido quando um evento ao vivo traz o bot sem o campo
    violation: GuestOpenApiContractTest vermelho
    source: C1
  - id: BR2.5
    statement: O patrimônio PAPER da conta é a soma do último patrimônio marcado (equity_peak.last_equity, que o EquityMarkingJob grava por bot a cada rodada) das contas virtuais PAPER da pessoa ainda abertas ou em fechamento (OPEN e CLOSING), inclusive as de bots excluídos que não fecharam; contas CLOSED ficam fora; em decimal exato e em US$, filtrado pelo tenant e pela pessoa, sem recálculo por bot.
    category: calculation
    applies_to: leitura nova do módulo pnl (patrimônio PAPER)
    trigger: abertura do painel
    logic: IF todas as contas têm last_equity preenchido e marcado há no máximo 5 minutos THEN o valor é a soma e asOf é a marcação mais antiga; IF alguma conta tem last_equity vazio (sem preço confiável), não tem marcação ainda ou a marcação passou de 5 minutos THEN o resultado é UNKNOWN com o motivo, nunca o valor parcial nem zero; IF a pessoa não tem conta PAPER THEN o valor é US$ 0,00
    violation: teste de resultado conhecido do patrimônio vermelho (escrito antes do código)
    source: Q1, Q5, FR9
  - id: BR2.6
    statement: O patrimônio PAPER é só PAPER e o saldo REAL é só REAL; os dois cartões nunca são somados, e nenhuma rota, tela ou teste soma os dois.
    category: constraint
    applies_to: painel e leitura do patrimônio PAPER
    trigger: renderização e testes de arquitetura
    logic: IF um tipo da leitura nova depender de tipos REAL ou um componente somar os dois valores THEN NeverSumModesArchitectureTest ou o teste do painel falham
    violation: teste de arquitetura ou do painel vermelho
    source: AC2.1.2, Mandated REAL/PAPER
  - id: BR2.7
    statement: O cartão "Real · carteira do bot" mostra o saldo total da carteira do bot que a API já lê; sem o REAL disponível ou sem carteira, o cartão mostra o estado da prancheta sem valor inventado.
    category: policy
    applies_to: cartão REAL do painel
    trigger: abertura do painel
    logic: IF o REAL não está disponível para a pessoa ou a carteira não existe THEN o cartão mostra "desconhecido" e o motivo do catálogo, nunca 0 SOL; IF a leitura falhar THEN mostra o erro com "Tentar de novo"
    violation: teste do cartão REAL vermelho
    source: Q1, Mandated unknown
  - id: BR2.8
    statement: "Seus bots" é a tabela da prancheta com os bots dos dois modos (Nome, Modo, Estado, P&L, Última ordem) e o botão "Novo bot"; o P&L de cada bot é o P&L desde o início, da resposta do P&L por modo (período ALL) que o painel já carrega, no próprio modo e na própria unidade.
    category: policy
    applies_to: cartão Seus bots
    trigger: abertura do painel
    logic: IF o bloco do modo vier indisponível ou o bot não estiver na resposta THEN a célula mostra "desconhecido"; a tabela não tem "Pausar", contagem nem "Última operação"; os modos nunca são somados
    violation: teste do painel vermelho
    source: Q2, AC2.1.1
  - id: BR2.14
    statement: O "P&L do período" de cada cartão de saldo segue o período escolhido no seletor 1D/7D/30D do gráfico (7D ao abrir), pela rota de P&L por modo que já existe (período RANGE), uma leitura por troca de período; os dois modos chegam separados e nunca são somados.
    category: policy
    applies_to: cartões de saldo do painel
    trigger: abertura do painel e troca do período
    logic: IF o bloco do modo vier indisponível ou a leitura falhar THEN o valor do cartão mostra "desconhecido" sem apagar o saldo; IF o período muda THEN só a linha "P&L do período" recarrega
    violation: teste dos cartões de saldo vermelho
    source: Q1, AC2.1.1, AC2.1.2
  - id: BR2.9
    statement: A coluna Última ordem mostra tempo relativo ("há 4 min", "ontem"), com o instante completo no fuso da pessoa no elemento time; NONE mostra "Nenhuma ordem" e UNKNOWN mostra "desconhecido".
    category: policy
    applies_to: célula Última ordem
    trigger: renderização
    logic: IF kind = AT THEN time com dateTime em UTC, texto relativo e o instante no fuso da pessoa no nome acessível e no title; IF NONE THEN "Nenhuma ordem"; IF UNKNOWN THEN "desconhecido"
    violation: teste da célula vermelho
    source: Q4, AC2.2.1, C1
  - id: BR2.10
    statement: O scanner mostra só o que a prancheta desenha. Saem "Mais filtros", paginação, "Exibindo x–y de z", os avisos de fonte com falha e de tokens excluídos e o bloco de avaliação do detalhe (validação, score, fatores e Risco); os casos de teste dessas funções são apagados por decisão do fundador.
    category: policy
    applies_to: tela do scanner
    trigger: renderização
    logic: IF uma dessas funções voltar à tela THEN o teste do scanner falha; a lista mostra a primeira página da API; a busca, os filtros da prancheta e "desconhecido" funcionam como hoje
    violation: teste do scanner vermelho
    source: Q3, Q6
  - id: BR2.11
    statement: O scanner não mostra "5m" no intervalo do gráfico nem ordena por "Variação 24h", porque a API não os tem; a ordenação oferece as opções da prancheta que a API aceita.
    category: constraint
    applies_to: filtros e detalhe do scanner
    trigger: renderização
    logic: IF o seletor oferecer opção que a API não aceita THEN o teste do filtro falha
    violation: teste do filtro vermelho
    source: Q3
  - id: BR2.12
    statement: Dado de mercado ausente continua "desconhecido", nunca zero, no painel e no scanner; a cobertura vira o selo "Completa" ou "Parcial" e a fonte e a hora continuam na linha do token.
    category: constraint
    applies_to: painel e scanner
    trigger: renderização
    logic: IF um valor é unknown THEN o texto é "desconhecido" ("sem dado" na variação do cartão Do scanner, como na prancheta), nunca 0; IF a cobertura é total THEN "Completa", senão "Parcial"
    violation: teste das células vermelho
    source: Mandated unknown, AC2.3.3
  - id: BR2.13
    statement: A hora de atualização fica no topo, ao lado do h1, no scanner e no painel, para manter a fonte, a hora e o frescor visíveis.
    category: policy
    applies_to: topo do painel e do scanner
    trigger: renderização
    logic: IF a hora sair da tela THEN o teste de frescor falha
    violation: teste do topo vermelho
    source: AC2.3.1, Mandated unknown (frescor)
```

## Resumo

| Regra | Assunto | Teste |
|---|---|---|
| BR2.1 | Última ordem por modo | resultado conhecido no ledger e na execução REAL |
| BR2.2 | União NONE, AT, UNKNOWN; falha não derruba a lista | lista com leitura em falha |
| BR2.3 | Leitura em lote, por tenant, pelas interfaces públicas | ArchUnit, isolamento e contagem de consultas |
| BR2.4 | Só a lista preenche lastOrder | contrato |
| BR2.5 | Patrimônio PAPER | resultado conhecido, antes do código |
| BR2.6 | Modos nunca somados | arquitetura e painel |
| BR2.7 | Saldo REAL da carteira | cartão REAL |
| BR2.8 | Tabela "Seus bots" | painel |
| BR2.9 | Tempo relativo com instante completo | célula |
| BR2.10 | Scanner só com o que a prancheta desenha | scanner |
| BR2.11 | Sem "5m" e sem "Variação 24h" | filtro |
| BR2.12 | "desconhecido" e selo de cobertura | células |
| BR2.13 | Hora de atualização no topo | topo |
| BR2.14 | "P&L do período" segue o seletor do gráfico | cartões de saldo |
