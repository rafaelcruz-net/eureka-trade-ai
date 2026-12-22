# Regras de negócio: U1 `u1-site-skeleton`

Fontes: `requirements.md`, `stories.md`, `contract-summary.md` e a revisão dele, `unit-of-work.md` e as respostas de `functional-design-questions.md` ([Q1], [Q2], [Q3] e o resumo confirmado).

```yaml
rules:
  # BR1 Pedido
  - id: BR1.1
    statement: O e-mail do pedido segue um formato único, conferido no navegador e de novo na API.
    category: validation
    applies_to: InviteRequest
    trigger: envio do formulário; chegada do pedido
    logic: >
      Normalizar (BR1.2) e conferir o resultado. SE ele tem de 1 a 254 unidades UTF-16, um só "@", texto antes dele, um
      domínio com pelo menos um ponto e sem parte vazia (nem ponto no começo, no fim ou dobrado), e nenhum caractere
      das categorias Unicode de controle (Cc), formato (Cf), separador (Zs, Zl, Zp), substituto solto (Cs), uso
      privado (Co) ou não atribuído (Cn), ENTÃO é válido; SENÃO é inválido. Os dois lados usam a mesma tabela de
      casos nos testes, com um caso de cada categoria e um que só passa de 254 depois de virar minúsculas.
    violation: No navegador, erro junto do campo e nada é enviado. Na API, 400 VALIDATION_FAILED no campo email, sem repetir o valor.
    source: [FR2.1, FR2.4]
  - id: BR1.2
    statement: O e-mail é normalizado antes de ser comparado, contado ou guardado.
    category: calculation
    applies_to: InviteRequest
    trigger: pedido com formato válido
    logic: Tirar os espaços das pontas e passar para minúsculas, sem depender do idioma do servidor. Pontos e o trecho depois de "+" não mudam.
    violation: não se aplica
    source: [FR2.4]
  - id: BR1.3
    statement: O pedido guarda só o identificador, o e-mail normalizado e o instante em UTC.
    category: constraint
    applies_to: InviteRequest
    trigger: gravação do pedido
    logic: SE um dado não é um desses três, ENTÃO não é gravado, nem em tabela auxiliar.
    violation: teste da estrutura gravada falha
    source: [FR2.7]
  - id: BR1.4
    statement: Um e-mail normalizado tem no máximo um pedido.
    category: constraint
    applies_to: InviteRequest
    trigger: gravação do pedido, inclusive com envios ao mesmo tempo
    logic: SE já existe pedido para o e-mail, ENTÃO nada é gravado e o pedido existente não muda, nem a data dele; SENÃO um pedido é criado. A unicidade é do armazenamento, e a colisão não vira erro.
    violation: não há erro para quem pede; vale BR1.5
    source: [FR2.5]
  - id: BR1.5
    statement: A resposta não revela se o e-mail já estava na lista.
    category: policy
    applies_to: InviteRequest
    trigger: pedido aceito
    logic: Pedido novo e repetido passam pelas mesmas verificações e pelo mesmo limite, e recebem o mesmo status, os mesmos cabeçalhos e o mesmo corpo (202, RECEIVED). Nem log nem métrica pública separa os dois casos por requisição.
    violation: teste que compara as duas respostas falha
    source: [FR2.5]
  - id: BR1.6
    statement: O total do dia conta só o pedido novo.
    category: calculation
    applies_to: InviteRequestDailyTotal
    trigger: criação de um pedido
    logic: SE o pedido foi criado, ENTÃO soma 1 no dia UTC de requestedAt, na mesma transação; SE o e-mail já tinha pedido, ENTÃO não soma. Apagar um pedido não subtrai.
    violation: falha em uma das gravações desfaz as duas
    source: [FR5.5]
  - id: BR1.7
    statement: A chave de repetição é obrigatória e nunca é guardada.
    category: validation
    applies_to: InviteRequest
    trigger: chegada do pedido
    logic: SE falta a Idempotency-Key ou ela não é um UUID, ENTÃO recusa. SENÃO segue, sem gravar a chave nem um código do corpo; quem evita o pedido duplicado é BR1.4. A mesma chave com outro e-mail é outro pedido.
    violation: 400 VALIDATION_FAILED, como nas demais escritas
    source: [FR2.6, Q1]
  - id: BR1.8
    statement: Quem já saiu da lista pode pedir de novo.
    category: policy
    applies_to: InviteRequest
    trigger: pedido de um e-mail sem pedido guardado
    logic: SE o pedido anterior foi apagado (prazo, convite ou à mão), ENTÃO o novo é tratado como pedido novo e conta no total do dia. Nada guarda que o e-mail já pediu antes.
    violation: não se aplica
    source: [FR3.1, FR2.7]
  - id: BR1.9
    statement: O corpo do pedido só tem o campo email.
    category: validation
    applies_to: InviteRequest
    trigger: chegada do pedido
    logic: >
      SE o corpo passa de 1 KiB, ENTÃO recusa sem ler além do limite, antes de qualquer outra leitura do corpo. SE ele
      falta, não é o formato esperado ou tem campo desconhecido, ENTÃO recusa. A exceção é um campo de modo de
      operação, recusado antes pela guarda comum da API (BR2.3).
    violation: 400 VALIDATION_FAILED, sem repetir o conteúdo
    source: [FR2.4, NFR4]

  # BR2 Proteção da rota
  - id: BR2.1
    statement: O pedido de convite só funciona com a trava ligada, e ela vem desligada.
    category: policy
    applies_to: WaitlistSettings
    trigger: qualquer chamada à rota do pedido
    logic: SE enabled é falso, ENTÃO responde 404 antes de ler a chave, o corpo ou o limite, e nada é gravado nem contado. A trava vale só para esta rota. A limpeza (BR3.1) roda com a trava ligada ou desligada.
    violation: 404 NOT_FOUND
    source: [FR6.4]
  - id: BR2.2
    statement: Cada IP faz no máximo 5 pedidos por minuto.
    category: constraint
    applies_to: IpAttemptWindow
    trigger: POST do pedido com a trava ligada
    logic: SE a origem da chamada já tem 5 tentativas aceitas pelo limite no último minuto, ENTÃO recusa; SENÃO conta esta, válida ou não. A recusa não conta. O IP vem da regra de proxy confiável de hoje; no IPv6, o bloco /64 conta como uma origem só. Nenhuma rede fica isenta.
    violation: 429 RATE_LIMITED com Retry-After em segundos inteiros, no mínimo 1
    source: [NFR4]
  - id: BR2.3
    statement: Um pedido que declara um modo de operação é recusado pela guarda comum da API.
    category: policy
    applies_to: InviteRequest
    trigger: POST com modo diferente de PAPER no endereço ou no corpo
    logic: SE há esse modo, ENTÃO a guarda de hoje recusa, antes da chave e do formato, e grava o evento de auditoria de hoje, que só tem o modelo da rota e o motivo. A rota não ganha exceção à guarda. O limite por IP e o de tamanho do corpo já passaram, então a quantidade de eventos é limitada.
    violation: 403 REAL_MODE_UNAVAILABLE
    source: [NFR3, NFR4]
  - id: BR2.4
    statement: A contagem por IP fica só na memória e tem tamanho limitado.
    category: constraint
    applies_to: IpAttemptWindow
    trigger: contagem de uma tentativa
    logic: As janelas sem tentativa no último minuto são descartadas a cada minuto. SE há 10.000 janelas, ENTÃO a de tentativa mais antiga sai para a nova entrar. Nenhum e-mail, nem hash dele, é contado ou guardado fora da tabela de pedidos.
    violation: teste do contador falha
    source: [NFR3, NFR4, Q3]
  - id: BR2.5
    statement: A recusa por limite não depende do e-mail.
    category: policy
    applies_to: IpAttemptWindow
    trigger: recusa por BR2.2
    logic: O limite é conferido antes de ler o corpo, e não existe limite por e-mail. A mesma sequência de envios recebe a mesma sequência de respostas para um e-mail novo e para um que já está na lista.
    violation: teste que compara as duas sequências falha
    source: [NFR4, FR2.5, Q3]
  - id: BR2.6
    statement: Só a origem do site chama a rota pelo navegador.
    category: authorization
    applies_to: WaitlistSettings
    trigger: requisição com origem, inclusive a de verificação prévia do navegador
    logic: >
      Aceitar só siteOrigin, só POST e a verificação prévia, só os cabeçalhos Content-Type e Idempotency-Key, sem
      credenciais; expor Retry-After e X-Correlation-Id; a verificação prévia vale por 10 minutos e não conta no
      limite. A regra vale com a trava ligada ou desligada e é avaliada antes da regra geral das rotas do app. SE a
      rota é outra, ENTÃO a origem do site é recusada como hoje. Toda resposta à origem do site, inclusive 400, 403
      da guarda de modo, 404 da trava, 429 e 5xx, leva os cabeçalhos de origem. Uma chamada sem origem (fora do
      navegador) segue para a trava.
    violation: 403 para outra origem
    source: [NFR5]
  - id: BR2.7
    statement: Nada do que identifica quem pede aparece em log, métrica, auditoria ou erro.
    category: constraint
    applies_to: InviteRequest
    trigger: qualquer resultado da rota ou da limpeza
    logic: O log tem só o modelo da rota, o resultado e o identificador de correlação. SE a mensagem de uma falha interna pode conter o e-mail (por exemplo, a colisão de unicidade), ENTÃO ela não vai para o log.
    violation: teste que procura o e-mail, o IP e o corpo nas saídas falha
    source: [NFR3]
  - id: BR2.8
    statement: A API mede o uso da rota e avisa sobre abuso.
    category: policy
    applies_to: WaitlistSettings
    trigger: pedido aceito, recusa, execução da limpeza
    logic: >
      A borda da rota conta cada resultado final: aceito (sem separar novo de repetido) ou recusado, com o motivo
      (limite, chave, formato, modo). A recusa de chave é contada ali, mesmo sendo feita pela conferência comum. A
      limpeza conta execuções com sucesso, com falha e pedidos apagados. Três regras de alerta em
      infra/observability, validadas pelo promtool, usam essas métricas: recusas por limite em 1 hora acima do
      limiar; aceitos em 24 horas acima do limiar; e mais de 3 horas sem uma limpeza com sucesso. Os limiares ficam
      só nas regras de alerta.
    violation: não se aplica
    source: [NFR8, FR3.1]
  - id: BR2.9
    statement: A rota nova entra no contrato e em todas as listas fechadas de rotas.
    category: constraint
    applies_to: WaitlistSettings
    trigger: testes da API
    logic: A rota está no contrato do convidado, no registro de rotas como GLOBAL e nas três listas fechadas dos testes.
    violation: os testes de contrato e de rotas falham
    source: [NFR6]
  - id: BR2.10
    statement: As verificações da rota têm uma ordem fixa.
    category: policy
    applies_to: InviteRequest
    trigger: POST do pedido
    logic: Origem, trava, limite por IP, tamanho do corpo, guarda de modo, chave de repetição, forma do corpo e formato do e-mail, gravação. A primeira que recusa encerra a requisição. A rota não pede sessão e ignora uma sessão enviada.
    violation: a da verificação que recusou
    source: [FR6.4, NFR4, FR2.6]

  # BR3 Guarda
  - id: BR3.1
    statement: O pedido é apagado quando completa 90 dias.
    category: policy
    applies_to: InviteRequest
    trigger: execução da limpeza
    logic: SE requestedAt + 90 dias é menor ou igual a agora, ENTÃO apaga; SENÃO mantém. Apaga em lotes, cada lote na própria transação, até não sobrar pedido vencido.
    violation: não se aplica
    source: [FR3.1]
  - id: BR3.2
    statement: A limpeza roda logo depois da partida e de hora em hora, em um processo por vez.
    category: policy
    applies_to: InviteRequest
    trigger: partida do processo que roda as tarefas; agenda
    logic: SE outra execução está em andamento, ENTÃO esta não começa. SE um lote falha, ENTÃO os lotes já apagados continuam apagados, a falha é registrada e a próxima execução retoma. Sem falha, um pedido fica no máximo 1 hora além dos 90 dias.
    violation: alerta de BR2.8
    source: [FR3.1]
  - id: BR3.3
    statement: Apagar um pedido por outro motivo só acontece dentro da transação de quem pede.
    category: constraint
    applies_to: InviteRequest
    trigger: emissão de convite ou apagamento à mão (U3)
    logic: SE quem chama não tem transação aberta, ENTÃO recusa. SE a transação é desfeita, ENTÃO o pedido continua. O resultado diz se o pedido existia, para quem chama desfazer a emissão quando ele já saiu.
    violation: erro interno, nada é apagado
    source: [FR3.2, FR3.3]
  - id: BR3.4
    statement: O prazo aplicado e o prazo declarado são o mesmo.
    category: constraint
    applies_to: RetentionRule
    trigger: testes de conformidade
    logic: A limpeza declara 90 dias a partir da criação, lidos da mesma configuração que ela aplica, e a linha WAITLIST_REQUEST do catálogo diz o mesmo.
    violation: a conformidade falha e nomeia a linha e os dois prazos
    source: [FR3.4]
  - id: BR3.5
    statement: Uma linha do catálogo só vale a partir da versão dos textos dela.
    category: policy
    applies_to: RetentionRule
    trigger: tabela da política mostrada no app; conformidade de cada versão
    logic: >
      SE sinceTermsVersion é "sempre", ENTÃO a linha vale em todas as versões, como hoje. SE é "próxima versão", ENTÃO
      ela fica fora da tabela que a API serve e da comparação com a tabela de qualquer versão, mas continua na
      conferência com a limpeza (BR3.4). SE é uma versão nomeada, ENTÃO vale dela em diante. A U1 usa só os dois
      primeiros valores; a U2 fixa a versão. Enquanto houver uma linha em "próxima versão", um teste a lista como
      pendente, para ela não ser esquecida.
    violation: a conformidade falha
    source: [FR3.4, FR6.1]
  - id: BR3.6
    statement: Quem administra a lista consulta os pedidos por uma interface do módulo, do mais antigo para o mais novo.
    category: policy
    applies_to: InviteRequest
    trigger: consulta feita por outra parte da API (U3)
    logic: >
      Ordenar por requestedAt e, no empate, por requestId. A página tem de 1 a 100 pedidos e um cursor opaco para a
      próxima, ausente na última; o cursor aponta para o último pedido lido, então apagar um pedido entre duas
      páginas não repete nem pula outro. A busca de um pedido pelo identificador devolve o pedido ou nada. SE quem
      chama não tem transação aberta, ENTÃO recusa. A interface só entrega dados a código da API; a permissão de
      ADMIN é conferida pela rota da U3.
    violation: limite fora da faixa ou cursor inválido é erro de validação, que a rota da U3 responde como 400
    source: [FR4.1]
  - id: BR3.7
    statement: Os totais por dia são lidos por uma interface do módulo, sem dado pessoal.
    category: policy
    applies_to: InviteRequestDailyTotal
    trigger: consulta feita por outra parte da API (U6)
    logic: Receber o primeiro e o último dia UTC, os dois incluídos, e devolver um item por dia com pedido novo, em ordem de dia. Dia sem pedido não aparece. SE o primeiro dia é depois do último, ENTÃO recusa.
    violation: erro de validação
    source: [FR5.5]

  # BR4 Página e formulário
  - id: BR4.1
    statement: O tema claro vale na primeira visita, e a escolha vale antes da primeira pintura.
    category: policy
    applies_to: ThemeChoice
    trigger: abertura da página; botão "Tema escuro"
    logic: SE a escolha guardada é "dark", ENTÃO a página já pinta escura; SENÃO pinta clara. O botão troca o tema, guarda a escolha e informa se está pressionado.
    violation: não se aplica
    source: [FR1.2]
  - id: BR4.2
    statement: Uma escolha de tema ausente, inválida ou ilegível vale como claro, sem erro.
    category: policy
    applies_to: ThemeChoice
    trigger: leitura ou gravação que falha
    logic: SE a leitura falha ou o valor não é conhecido, ENTÃO tema claro. SE a gravação falha, ENTÃO o tema troca só nesta abertura.
    violation: nada aparece na tela
    source: [FR1.2]
  - id: BR4.3
    statement: O site e o app usam o mesmo mecanismo de tema, cada um com a própria escolha.
    category: policy
    applies_to: ThemeChoice
    trigger: teste de paridade
    logic: A chave, os valores e o script do tema do site são iguais aos do app. O site não lê nem altera a escolha do app, que fica noutra origem.
    violation: o teste de paridade falha
    source: [FR1.2, Q2]
  - id: BR4.4
    statement: Um envio por vez, com tempo máximo de 10 segundos.
    category: constraint
    applies_to: InviteRequest
    trigger: envio do formulário com e-mail válido
    logic: SE há um envio em andamento, ENTÃO um novo clique ou Enter é ignorado. Cada envio leva uma chave de repetição nova. Depois de 10 segundos sem resposta, o envio é encerrado e tratado como falha.
    violation: não se aplica
    source: [FR2.2, FR2.3]
  - id: BR4.5
    statement: Pedido aceito troca o formulário pela mensagem de recebido.
    category: policy
    applies_to: InviteRequest
    trigger: resposta 202
    logic: O formulário dá lugar a "Pedido recebido. Os convites saem aos poucos, sem data marcada.", que recebe o foco e é anunciada; uma falha anterior some.
    violation: não se aplica
    source: [FR2.2]
  - id: BR4.6
    statement: Qualquer outro resultado mostra a mesma mensagem de falha e não perde o e-mail.
    category: policy
    applies_to: InviteRequest
    trigger: 429, 5xx, 404, 400 vindo da API, resposta inesperada, falta de resposta ou tempo esgotado
    logic: A mensagem "Não foi possível enviar agora. Tente de novo mais tarde." aparece acima do botão, com ícone e texto, é anunciada, o e-mail continua no campo e o foco fica no botão. O navegador não reenvia sozinho.
    violation: não se aplica
    source: [FR2.3]
  - id: BR4.7
    statement: Um e-mail inválido no navegador mostra o erro no campo.
    category: validation
    applies_to: InviteRequest
    trigger: envio que não passa em BR1.1
    logic: A mensagem "Digite um e-mail válido, como voce@exemplo.com." aparece junto do campo, ligada a ele, o campo fica marcado como inválido e recebe o foco. A marca e a mensagem ficam enquanto a pessoa edita e saem quando um novo envio passa na conferência.
    violation: nada é enviado
    source: [FR2.1]
  - id: BR4.8
    statement: Os links da página mínima têm destino fixo, definido no build.
    category: policy
    applies_to: InviteRequest
    trigger: ativação de um link
    logic: >
      "Entrar" abre a entrada do app. O link da frase do formulário abre a política de privacidade do app. "Pedir convite" do topo vai ao formulário e põe o foco no campo ou, SE o pedido já foi recebido nesta abertura, na mensagem de recebido. SE um endereço de destino falta no build, ENTÃO o build falha.
    violation: build falha
    source: [FR1.5, FR6.3]
  - id: BR4.9
    statement: Sem JavaScript, ou sem o script do site, a página mostra o conteúdo e diz o que fazer.
    category: policy
    applies_to: ThemeChoice
    trigger: página aberta sem JavaScript; script do site que não carrega
    logic: >
      SE não há JavaScript, ENTÃO aparecem o tema claro e "Para pedir o convite, ative o JavaScript no navegador."; o
      formulário e o botão de tema não aparecem. SE há JavaScript, o formulário aparece desde o começo com o campo e
      o botão desativados, e o script do site os ativa; até lá nenhum envio é possível, para o e-mail nunca ir para o
      endereço da página. SE o script não os ativa em 10 segundos, ENTÃO aparece, sem depender dele, "Não foi possível
      carregar o formulário. Recarregue a página."; a frase some quando o script ativa o formulário.
    violation: teste sem JavaScript ou com o script bloqueado falha
    source: [FR1.8]
  - id: BR4.10
    statement: A página mínima funciona de 320 px a 1440 px, sem rolar para o lado.
    category: constraint
    applies_to: ThemeChoice
    trigger: medida em 320, 360, 768 e 1440 px, nos dois temas
    logic: Abaixo de 1440 px, coluna única. O topo mostra a marca, o botão de tema, "Entrar" e "Pedir convite"; abaixo de 480 px o botão de tema mostra só o ícone, com o mesmo nome acessível. Largura do documento menor ou igual à da janela.
    violation: teste de largura falha
    source: [FR1.3]
  - id: BR4.11
    statement: A página mínima atende às regras de acessibilidade nos dois temas.
    category: constraint
    applies_to: ThemeChoice
    trigger: testes
    logic: >
      "Pular para o conteúdo" é o primeiro item focável e leva o foco ao conteúdo. Um h1 só. Nenhuma violação de WCAG 2.1 AA na verificação automática, também com as mensagens de erro, falha e recebido na tela. Texto com contraste de 4,5:1; borda de campo e anel de foco com 3:1. Áreas de toque de pelo menos 44 px.
    violation: teste falha
    source: [FR1.4, NFR2]
  - id: BR4.12
    statement: Todo texto vem do catálogo do site e não promete lucro nem garantia.
    category: constraint
    applies_to: ThemeChoice
    trigger: teste de termos proibidos
    logic: Todo texto, inclusive os nomes acessíveis, está no catálogo em português do Brasil. SE um termo proibido aparece, ENTÃO o teste falha, também com um termo plantado. Junto do formulário fica a frase de maiores de 18 anos e de alto risco.
    violation: teste falha
    source: [FR1.6]
  - id: BR4.13
    statement: Cada diferença entre a página e a prancheta é listada e aprovada.
    category: policy
    applies_to: ThemeChoice
    trigger: fechamento da Unit
    logic: A tabela do resumo da Unit tem uma linha por prancheta com a captura, a prancheta e os desvios, inclusive as cores do tema escuro que não são as do canvas e as partes que só entram na U4. SE um desvio não foi aprovado pelo fundador, ENTÃO a Unit não fecha.
    violation: ponto de controle não é aprovado
    source: [FR1.1, FR1.4]

  # BR5 Segurança da página
  - id: BR5.1
    statement: A CSP é calculada no build a partir da saída gerada e fica num arquivo só.
    category: calculation
    applies_to: ContentSecurityPolicy
    trigger: build do site
    logic: Calcular o SHA-256 de cada script inline da saída e montar a política com a própria origem, os hashes e, para conexões, a origem da API. Nunca liberar código inline nem avaliação de texto como código. Quem serve a página lê esse arquivo, sem cópia à mão.
    violation: build falha
    source: [NFR1]
  - id: BR5.2
    statement: A guarda confere a saída do build e falha em qualquer brecha.
    category: validation
    applies_to: ContentSecurityPolicy
    trigger: depois do build
    logic: SE há script inline sem hash, hash sem script, liberação ampla ou origem de terceiro na CSP, atributo de estilo, bloco de estilo sem hash, ou recurso (script, fonte, imagem, folha de estilo) de outra origem, ENTÃO falha e nomeia o arquivo e o motivo.
    violation: build falha
    source: [NFR1]
  - id: BR5.3
    statement: O texto do script do tema é fixo e igual ao aprovado no app.
    category: constraint
    applies_to: ContentSecurityPolicy
    trigger: build e teste de paridade
    logic: SE o texto na saída difere do aprovado, ENTÃO falha.
    violation: build falha
    source: [NFR1]
  - id: BR5.4
    statement: A página só fala com o próprio site e com a API, e não grava cookie.
    category: constraint
    applies_to: ContentSecurityPolicy
    trigger: página aberta no navegador, nos dois temas
    logic: SE há requisição a outra origem, cookie gravado ou violação de CSP, ENTÃO o spec falha.
    violation: spec falha
    source: [NFR1]

  # BR6 Entrega
  - id: BR6.1
    statement: Os textos prontos da CI cobrem o site com os mesmos portões dos outros apps.
    category: policy
    applies_to: ContentSecurityPolicy
    trigger: entrega da Unit
    logic: O texto do job do site instala pelo lockfile, roda lint, formatação, tipos, testes com o piso de 80%, build e guarda da CSP. O texto da segurança roda a auditoria de pacotes do site, e o do Dependabot tem a espera de 5 dias. Só o fundador os aplica.
    violation: ponto de controle não fecha sem o job verde
    source: [FR8.1]
  - id: BR6.2
    statement: As cópias do app e a lista de pacotes do site são conferidas por teste.
    category: constraint
    applies_to: ThemeChoice
    trigger: testes do site
    logic: Contraste nas duas paletas; paridade do tema, das fontes e do script com o app; lista fechada de fontes com a licença; lista fechada de pacotes de produção. O app e o admin não mudam por causa do site.
    violation: teste falha
    source: [NFR10, NFR9]
  - id: BR6.3
    statement: Os testes do dado pessoal vêm antes do código.
    category: policy
    applies_to: InviteRequest
    trigger: construção
    logic: Os testes de BR1.4, BR3.1, BR3.2 e BR3.3 são escritos e falham antes do código que os atende; o resumo da Unit registra a ordem.
    violation: a revisão aponta
    source: [NFR10]
  - id: BR6.4
    statement: Nenhum caso dos testes de ponta a ponta se perde.
    category: constraint
    applies_to: InviteRequest
    trigger: fechamento da Unit
    logic: Contar os casos do script de verificação no commit de partida e no fim. SE algum caso de antes sumiu, ENTÃO a Unit não fecha.
    violation: ponto de controle não é aprovado
    source: [NFR10]
  - id: BR6.5
    statement: A suíte de capturas do site fotografa a página nos dois temas.
    category: policy
    applies_to: ThemeChoice
    trigger: disparo manual, com o texto pronto aplicado pelo fundador
    logic: Página em 1280 px e 360 px, nos dois temas, nos três motores de navegador. O resumo da Unit registra o tempo, as telas e o SHA do run.
    violation: ponto de controle não é aprovado
    source: [FR8.2]
  - id: BR6.6
    statement: O cenário de carga mede a rota do pedido.
    category: policy
    applies_to: WaitlistSettings
    trigger: disparo manual, antes da publicação da API
    logic: 20 usuários ao mesmo tempo, e-mails fictícios diferentes, com o limite por IP aumentado só na configuração do ambiente de carga. SE o p95 passa de 1 segundo, ENTÃO o cenário falha. O relatório registra as pausas da coleta de memória e a memória usada, sem portão. O cenário tem teste próprio e sai com o texto pronto.
    violation: publicação da API não sai
    source: [FR8.3, NFR7]
  - id: BR6.7
    statement: O pedido só é ligado e o site só é publicado com a política aprovada.
    category: policy
    applies_to: WaitlistSettings
    trigger: publicação
    logic: A documentação do site traz a lista de condições, com a aprovação do advogado, a política em vigor com a finalidade "pedido de convite" e a trava ligada numa implantação própria.
    violation: publicação não sai
    source: [FR6.4]
```

## Resumo

| Grupo | Regras | O que garante |
|---|---|---|
| BR1 Pedido | BR1.1 a BR1.9 | Um pedido por e-mail, com o mínimo de dados e sem revelar quem já pediu |
| BR2 Proteção | BR2.1 a BR2.10 | Trava, limite por IP, origem única, nada identificável fora da tabela |
| BR3 Guarda | BR3.1 a BR3.7 | Apagamento em 90 dias, igual ao que a política declara, e consulta pelas outras Units |
| BR4 Página | BR4.1 a BR4.13 | Tema, formulário, teclado, larguras e textos |
| BR5 Segurança | BR5.1 a BR5.4 | CSP por hash e nada de terceiro |
| BR6 Entrega | BR6.1 a BR6.7 | CI, capturas, carga e condições da publicação |
