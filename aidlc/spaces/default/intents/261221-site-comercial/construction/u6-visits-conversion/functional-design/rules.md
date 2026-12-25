# Regras de negócio: U6 `u6-visits-conversion`

Fontes: `requirements.md` (FR5.1 a FR5.5, FR8.3, NFR3 a NFR10), `stories.md` (US2.4, US5.1, US5.2, US8.3), `contract-summary.md` (C2, C4, C5, C7, C10), as regras da U1 e `functional-design-questions.md` ([Q1], [Q2]).

```yaml
rules:
  # BR1 Contagem
  - id: BR1.1
    statement: Cada chamada aceita soma 1 no total do dia em UTC.
    category: calculation
    applies_to: SiteVisitDay
    trigger: chamada que passou por todas as verificações e não é de robô declarado
    logic: Somar 1 ao dia UTC do relógio do servidor, criando a linha se for a primeira do dia. Chamadas simultâneas contam todas. Recarregar a página conta de novo.
    violation: SE a gravação falha ou não consegue vaga em 2 segundos, ENTÃO nada conta e a resposta é 503 SERVICE_UNAVAILABLE
    source: [FR5.1]
  - id: BR1.2
    statement: A contagem guarda só o dia e o total.
    category: constraint
    applies_to: SiteVisitDay
    trigger: qualquer chamada
    logic: Não gravar cookie na resposta. Não guardar IP, cabeçalho do navegador, chave de repetição, endereço de origem nem qualquer identificador, em tabela, log, métrica, auditoria ou resposta de erro. O log tem só o modelo da rota, o resultado, a duração e o identificador de correlação.
    violation: teste que procura esses dados na tabela, na resposta e no log falha
    source: [FR5.1, FR5.2, NFR3, Q1]
  - id: BR1.3
    statement: Uma chamada de robô declarado não conta.
    category: policy
    applies_to: SiteVisitDay
    trigger: chamada que passou por todas as verificações
    logic: >
      Ler o cabeçalho do navegador sem diferença entre maiúsculas e minúsculas. SE ele contém "crawler", "spider",
      "slurp", "headless", "lighthouse", "facebookexternalhit", "inspectiontool" ou "mediapartners-google", ou "bot"
      que não faça parte de "cubot" (marca de celular), ENTÃO não conta. SENÃO conta, também quando o cabeçalho falta,
      porque só o robô que se declara fica de fora. A resposta é a mesma dos dois casos. A lista é fixa no código.
    violation: não se aplica
    source: [FR5.2, Q2]
  - id: BR1.4
    statement: A chave de repetição é obrigatória e nunca é guardada.
    category: validation
    applies_to: SiteVisitDay
    trigger: chegada da chamada
    logic: SE a chave falta ou não é um UUID, ENTÃO recusa. SENÃO segue, sem gravá-la. A mesma chave mandada de novo conta de novo; o site manda uma chave nova por abertura e nunca repete a chamada (BR3.2).
    violation: 400 VALIDATION_FAILED, como nas demais escritas
    source: [FR5.1, Q1]
  - id: BR1.5
    statement: A chamada não tem corpo.
    category: validation
    applies_to: SiteVisitDay
    trigger: chegada da chamada
    logic: SE o tamanho declarado é maior que zero, ENTÃO recusa sem ler. SE ele não é declarado e chega um byte, ENTÃO recusa ao ler esse byte. SE a chamada anuncia um formulário em partes (multipart) ou o corpo se quebra antes do primeiro byte, ENTÃO recusa do mesmo jeito, para nenhum visitante conseguir provocar uma falha da API. A recusa vem antes da guarda de modo, que lê o corpo inteiro (BR2.3).
    violation: 400 VALIDATION_FAILED, sem repetir o conteúdo
    source: [FR5.1, NFR4]
  - id: BR1.6
    statement: Os totais por dia são lidos por uma interface do módulo.
    category: policy
    applies_to: SiteVisitDay
    trigger: consulta feita por outra parte da API
    logic: Receber o primeiro e o último dia UTC, os dois incluídos, e devolver um item por dia com visita, em ordem de dia. Dia sem visita não aparece. SE o primeiro dia é depois do último, ENTÃO recusa. SE quem chama não tem transação aberta, ENTÃO recusa.
    violation: erro de validação
    source: [FR5.4]

  # BR2 Proteção da rota
  - id: BR2.1
    statement: Cada IP faz no máximo 60 chamadas por minuto.
    category: constraint
    applies_to: VisitAttemptWindow
    trigger: chamada da contagem
    logic: SE a origem já tem 60 chamadas no último minuto, ENTÃO recusa; SENÃO conta esta, válida ou não, de robô ou não. A recusa não conta. O valor fica na configuração. O IP e o bloco do IPv6 seguem as regras do pedido de convite. A peça que faz a janela e lê o IP passa a ser comum às duas rotas, sem cópia, e o pedido de convite continua igual. Cada rota tem janelas próprias, então visitar a página nunca gasta o limite do pedido.
    violation: 429 RATE_LIMITED com Retry-After em segundos inteiros, no mínimo 1
    source: [NFR4]
  - id: BR2.2
    statement: Só a origem do site chama a rota pelo navegador.
    category: authorization
    applies_to: SiteVisitDay
    trigger: requisição com origem, inclusive a de verificação prévia do navegador
    logic: Aceitar só a origem do site, só POST e a verificação prévia, só o cabeçalho Idempotency-Key, sem credenciais. Expor Retry-After e X-Correlation-Id. A verificação prévia vale por 10 minutos e não gasta o limite. Nenhuma outra rota passa a aceitar a origem do site. Uma chamada sem origem segue para as outras verificações.
    violation: 403 para outra origem
    source: [NFR5]
  - id: BR2.3
    statement: As verificações têm uma ordem fixa.
    category: policy
    applies_to: SiteVisitDay
    trigger: POST da contagem
    logic: Origem, forma do endereço (uma grafia diferente é 404), limite por IP, corpo vazio, guarda de modo, chave de repetição, robô declarado, gravação. A primeira que recusa encerra a chamada, e o motivo na métrica é o dela. Como o corpo já é vazio na guarda de modo, ela só recusaria um modo declarado no endereço; a rota faz essa recusa antes dela, com a mesma resposta, sem gravar auditoria no banco. A rota não pede sessão e ignora uma sessão enviada.
    violation: a da verificação que recusou
    source: [NFR4, NFR5]
  - id: BR2.4
    statement: A contagem não depende da trava do pedido de convite.
    category: policy
    applies_to: SiteVisitDay
    trigger: chamada com a trava ligada ou desligada
    logic: A resposta e a contagem são as mesmas nos dois casos.
    violation: teste com a trava desligada falha
    source: [FR5.1, FR6.4]
  - id: BR2.5
    statement: A rota nova entra no contrato e em todas as listas fechadas de rotas.
    category: constraint
    applies_to: SiteVisitDay
    trigger: testes da API
    logic: A contagem entra no contrato do convidado, no registro de rotas como GLOBAL e nas três listas fechadas dos testes. O resumo entra no contrato do admin e no registro de rotas.
    violation: os testes de contrato e de rotas falham
    source: [NFR6]
  - id: BR2.6
    statement: A API mede cada resultado e avisa sobre abuso e falha.
    category: policy
    applies_to: SiteVisitDay
    trigger: resultado final de uma chamada
    logic: Contar uma vez cada chamada, com um de sete resultados (contada, robô, limite, modo, chave, corpo, falha), todos com zero desde a partida. Duas regras de alerta usam a métrica, recusas por limite em 1 hora e falhas em 1 hora, com os limiares só nas regras de alerta.
    violation: não se aplica
    source: [NFR8]

  # BR3 Site
  - id: BR3.1
    statement: Cada abertura da página faz uma chamada, com uma chave nova.
    category: policy
    applies_to: SiteVisitDay
    trigger: página mostrada com JavaScript
    logic: >
      Chamar uma vez, sem cookie, sem corpo e sem endereço de origem além do que o CORS exige. SE o navegador preparou
      a página antes de ela ser mostrada, ENTÃO esperar ela aparecer. Voltar para a página que o navegador manteve
      pronta não é uma abertura nova. Sem JavaScript a visita não conta.
    violation: não se aplica
    source: [FR5.1]
  - id: BR3.2
    statement: A contagem nunca muda a página, nem quando falha.
    category: constraint
    applies_to: SiteVisitDay
    trigger: recusa, falha, falta de rede ou 10 segundos sem resposta
    logic: A página não espera a chamada. O resultado é ignorado, sem nova tentativa, sem mensagem na tela e sem registro no console feito pelo site. Uma falha ao ativar o formulário não impede a contagem, e uma falha da contagem não impede o formulário.
    violation: teste com a contagem falhando falha
    source: [FR5.3]
  - id: BR3.3
    statement: A chamada não muda a política de segurança da página.
    category: constraint
    applies_to: SiteVisitDay
    trigger: build e página aberta no navegador
    logic: A chamada vai para a origem da API que a política já libera. Nenhuma origem, script de terceiro ou liberação nova entra.
    violation: a guarda da CSP ou o teste no navegador falha
    source: [NFR1]

  # BR4 Resumo
  - id: BR4.1
    statement: Só o papel ADMIN lê o resumo.
    category: authorization
    applies_to: SummaryPeriod
    trigger: leitura do resumo
    logic: SE não há sessão ou o papel não é ADMIN, ENTÃO recusa e audita como as outras rotas do admin. O papel é conferido na regra das rotas do admin e de novo na operação. A resposta nunca fica em cache.
    violation: 401 UNAUTHENTICATED ou 403 FORBIDDEN_ROLE, sem dado
    source: [FR5.4]
  - id: BR4.2
    statement: Os períodos são dias inteiros em UTC e incluem hoje.
    category: calculation
    applies_to: SummaryPeriod
    trigger: leitura do resumo
    logic: Ler o relógio uma vez. TODAY é o dia UTC de agora; LAST_7_DAYS é hoje e os 6 dias anteriores; LAST_28_DAYS é hoje e os 27 anteriores. Somar visitas e pedidos novos de cada período; dia sem linha soma zero. Os pedidos vêm do total diário, então os já apagados continuam contados.
    violation: SE um dos dois totais não pode ser lido, ENTÃO a leitura inteira falha com 503; nunca sai um zero no lugar
    source: [FR5.4, FR5.5]
  - id: BR4.3
    statement: A conversão é pedidos dividido por visitas, em decimal exato.
    category: calculation
    applies_to: SummaryPeriod
    trigger: montagem de um período
    logic: SE visitas é zero, ENTÃO a conversão é ausente, mesmo com pedidos. SENÃO é pedidos ÷ visitas, cortada na 4.ª casa, mandada como texto. O valor não é limitado a 1.
    violation: não se aplica
    source: [FR5.4]
  - id: BR4.4
    statement: A tela mostra a conversão em porcentagem com uma casa.
    category: policy
    applies_to: SummaryPeriod
    trigger: resumo carregado
    logic: >
      SE a conversão é ausente, ENTÃO "sem dados". SENÃO multiplicar por 100 e arredondar para uma casa, meio para
      cima, com contas sobre o texto e nunca com ponto flutuante. SE há pedidos e o resultado seria 0,0%, ENTÃO
      "menos de 0,1%". Acima de 100% aparece o valor real. Números no formato do Brasil ("1.204", "7,1%", "120,0%").
    violation: não se aplica
    source: [FR5.4]
  - id: BR4.5
    statement: O resumo fica no topo da "Lista de espera", com três linhas e uma nota.
    category: policy
    applies_to: SummaryPeriod
    trigger: resumo carregado
    logic: >
      Tabela "Resumo do site" com as colunas Período, Visitas, Pedidos e Conversão, e as linhas "Hoje", "Últimos 7
      dias" e "Últimos 28 dias". Embaixo, "Números indicativos. Dias contados em UTC.". Em 360 px a tabela rola na
      própria região e a página não rola para o lado. A tabela tem o título "Resumo do site" ligado
      a ela, e o leitor de tela lê os cabeçalhos das colunas e o período de cada linha. Só peças do kit do admin que
      já existem, sem mudar nenhuma, e todo texto vem do catálogo.
    violation: teste ou comparação das capturas falha
    source: [FR5.4, NFR9]
  - id: BR4.6
    statement: O resumo e a lista carregam e falham cada um por si.
    category: policy
    applies_to: SummaryPeriod
    trigger: abertura da tela; "Tentar de novo"
    logic: >
      SE carrega, ENTÃO mostra o carregamento no bloco do resumo. SE falha, ENTÃO mostra "Não foi possível carregar o
      resumo." e "Tentar de novo", que lê só o resumo e mantém o foco no bloco; o erro é
      anunciado por leitor de tela sem interromper (role="status"). Uma sessão encerrada segue o caminho
      das outras telas do admin. A lista funciona igual em qualquer caso. O resumo é lido ao abrir a tela; emitir ou
      apagar um pedido não o lê de novo, porque não muda os totais.
    violation: não se aplica
    source: [FR5.4]

  # BR5 Entrega
  - id: BR5.1
    statement: O cenário de carga mede as duas rotas públicas.
    category: policy
    applies_to: SiteVisitDay
    trigger: disparo manual, antes da publicação da API
    logic: 20 usuários ao mesmo tempo no pedido de convite e na contagem, com os limites por IP aumentados só no ambiente de carga e um cabeçalho de navegador que não é de robô. SE o p95 de uma das rotas passa de 1 segundo, ENTÃO o cenário falha. No fim, a métrica de visitas contadas cresceu exatamente o número de respostas 204. O relatório registra as pausas da coleta de memória e a memória usada, sem portão. O cenário tem teste próprio e sai com o texto pronto.
    violation: publicação da API não sai
    source: [FR8.3, NFR7]
  - id: BR5.2
    statement: Nenhum caso dos testes de ponta a ponta se perde.
    category: constraint
    applies_to: SiteVisitDay
    trigger: fechamento da Unit
    logic: Contar os casos do script de verificação no commit de partida e no fim. SE algum caso de antes sumiu, ENTÃO a Unit não fecha.
    violation: ponto de controle não é aprovado
    source: [NFR10]
```
