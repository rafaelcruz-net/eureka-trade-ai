# Especificação funcional: U6 `u6-visits-conversion`

A U6 conta as aberturas da página do site, sem identificar ninguém, e mostra ao fundador quantas visitas viram pedidos de convite. Implementa US5.1 e US5.2 e completa US2.4 e US8.3 para a rota da contagem (`stories.md`).

Fontes: `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `contract-summary.md` (C2, C4, C5, C7, C10), `mockups.md` (T6) e `interaction-spec.md`. As decisões ficam em `rules.md`, e os dados em `entities.md`.

## Fluxos

### F1. Contar uma visita no site

1. A pessoa abre a página. O script do site ativa o formulário e, à parte, chama a contagem com uma chave nova (BR3.1).
2. A página não espera a resposta e ignora o resultado (BR3.2).

### F2. Contar uma visita na API

1. Conferir a origem, a forma do endereço e o limite por IP (BR2.1 a BR2.3).
2. Conferir o corpo vazio, a guarda de modo e a chave (BR1.4, BR1.5).
3. Se o navegador se declara robô, responder 204 sem contar (BR1.3).
4. Senão, somar 1 no dia UTC (BR1.1) e responder 204.
5. Contar o resultado na métrica e escrever a linha de log sem dado de quem visitou (BR1.2, BR2.6).

### F3. Ler o resumo

1. O fundador abre "Lista de espera". A tela pede o resumo e a lista ao mesmo tempo, cada um no próprio bloco (BR4.6).
2. A API confere a sessão e o papel (BR4.1), fixa o instante e soma visitas e pedidos dos três períodos (BR4.2).
3. A API calcula a conversão de cada período (BR4.3) e devolve os três com o instante usado (`asOf`). A tela não mostra esse instante.
4. A tela mostra a tabela e a nota (BR4.4, BR4.5).
5. Se a leitura falha, o bloco do resumo mostra o erro e "Tentar de novo"; a lista segue igual (BR4.6).

## Estados

Um dia tem dois estados: sem linha, que vale zero, e com total, que só cresce.

| Bloco do resumo | Evento | Vai para |
|---|---|---|
| Carregando | Resposta certa | Com dados |
| Carregando | Falha | Com erro |
| Com erro | "Tentar de novo" | Carregando |

## Cenários de conferência

| # | Cenário | Resultado esperado |
|---|---|---|
| S1 | Duas aberturas da página, uma às 23:59:59 e outra às 00:00:00 UTC | 1 em cada dia |
| S2 | 50 chamadas simultâneas no primeiro instante do dia | Total 50 |
| S3 | A mesma chave duas vezes | 204 nas duas; total 2; a chave não está em nenhuma tabela |
| S4 | Navegadores "Googlebot/2.1", "HeadlessChrome" e "bingbot" | 204; total não muda |
| S5 | Navegador "CUBOT NOTE 20", navegador comum e sem o cabeçalho | Contam |
| S6 | 61.ª chamada do mesmo IP no mesmo minuto | 429 com Retry-After; depois dele, aceita; o limite do pedido de convite não mudou |
| S7 | Corpo com 1 byte; chave ausente; chave fora do formato | 400; total não muda |
| S8 | Outra origem; origem do site em outra rota | 403 |
| S9 | Trava do pedido de convite desligada | A contagem funciona |
| S10 | Banco fora do ar | 503; página e formulário iguais |
| S11 | Contagem bloqueada, lenta ou recusada no navegador | Uma chamada só; formulário funciona; nada na tela |
| S12 | Visitas 42 e pedidos 3 | "0.0714" na API e "7,1%" na tela |
| S13 | Visitas 0 e pedidos 2 | Conversão ausente; "sem dados" |
| S14 | Visitas 10 e pedidos 12 | "1.2000"; "120,0%" |
| S15 | Visitas 5.000 e pedidos 1 | "0.0002"; "menos de 0,1%" |
| S16 | Visitas 30.000 e pedidos 1 | "0.0000"; "menos de 0,1%" |
| S17 | Total de 7 dias atrás e de 6 dias atrás | Só o de 6 dias atrás entra em "Últimos 7 dias" |
| S18 | Pedido feito e apagado no mesmo dia | Continua nos pedidos do período |
| S19 | Convidado ou sem sessão no resumo | 403 ou 401, sem dado |
| S20 | Resumo falha e a lista carrega, e o contrário | Cada bloco mostra o próprio estado |

## Entidades (derivado de `entities.md`)

```mermaid
erDiagram
  CONVERSION_SUMMARY ||--|{ SUMMARY_PERIOD : "contém"
  CONVERSION_SUMMARY {
    instant asOf
  }
  SUMMARY_PERIOD }o--o{ SITE_VISIT_DAY : "soma"
  SUMMARY_PERIOD }o--o{ INVITE_REQUEST_DAILY_TOTAL : "soma"
  SITE_VISIT_DAY {
    date day
    integer visits
  }
  INVITE_REQUEST_DAILY_TOTAL {
    date day
    integer newRequests
  }
  SUMMARY_PERIOD {
    text period
    integer visits
    integer requests
    decimal conversion
  }
```

Texto do diagrama: o resumo contém três períodos. Cada período do resumo soma os dias de visita e os dias de pedido que caem nele. Nenhum dos dois totais aponta para uma pessoa ou para um pedido. A janela do limite por IP fica fora do diagrama porque só existe na memória.

## Regras (derivado de `rules.md`)

| Regras | Assunto |
|---|---|
| BR1.1 a BR1.6 | Soma do dia, o que é guardado, robôs, chave, corpo vazio, leitura dos totais |
| BR2.1 a BR2.6 | Limite por IP, origem, ordem, trava, contrato, métricas e alertas |
| BR3.1 a BR3.3 | Chamada do site, falha sem efeito, política de segurança |
| BR4.1 a BR4.6 | Quem lê, períodos, conversão, porcentagem, tabela e nota, estados |
| BR5.1, BR5.2 | Carga e casos de ponta a ponta |

## Diferenças do contrato

| Contrato | Aqui | Motivo |
|---|---|---|
| C2, C7 e ADR-003: a mesma chave não conta duas vezes | A chave não é guardada, e a mesma chave conta de novo | A política aprovada diz que só o total do dia é guardado; o site não repete a chamada [Q1] |
| C7: escopo de idempotência público | Não é criado | Nenhuma rota o usa |
| C2: sem 403, 404 e 503 | Acrescentados | São as respostas de BR1.1, BR2.2, BR2.3 e da guarda de modo |
| C10: tipo do item por dia sem definição | `DailyCount` do próprio módulo, com o total em 64 bits | O do pedido de convite é de 32 bits e é de outro módulo |
| C4: conversão "em decimal exato" | Cortada na 4.ª casa | A divisão pode não ter fim; cortar evita arredondar duas vezes |

O `contract-summary.md`, o `components.md`, o `unit-of-work.md` e a ADR-003 foram corrigidos junto com este desenho.

## Suposições

- O total de visitas por dia não é dado pessoal e fica guardado enquanto o produto existir.
- O número é indicativo: não conta quem está sem JavaScript, e não separa pessoas de robôs que não se declaram.
- Os testes de ponta a ponta usam um navegador que se declara "headless"; o caso que confere a soma manda um cabeçalho de navegador comum.
- A frase da política sobre a contagem já está nos textos em vigor (v5); nenhum texto legal muda.
