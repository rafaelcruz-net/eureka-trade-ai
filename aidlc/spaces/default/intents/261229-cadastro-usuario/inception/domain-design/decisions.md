# Decisões do desenho do domínio

Decisões do cadastro do usuário, aprovadas pelo fundador em 2026-12-29. As ADR-004, ADR-006 e ADR-009 já trazem as correções pedidas na aprovação.

## ADR-001: O cadastro é um bloco próprio do `identity`, com tabela própria

**Status**: aceita pelo fundador, 2026-12-29

**Context**: O cadastro guarda os dados pessoais mais sensíveis do produto e precisa nascer junto com a conta (FR3.1). A versão anterior da API ainda cria contas sem ele (NFR8).

**Decision**: `UserRegistration` fica no módulo `identity`, numa tabela separada da conta, ligada pelo identificador dela. Os outros módulos o leem só por interface pública.

**Consequences**:

- A favor: conta e cadastro na mesma transação, sem coordenação entre módulos
- A favor: a exclusão apaga a linha inteira
- A favor: a API antiga continua funcionando, porque a tabela da conta não muda
- Contra: o `identity`, que já é grande, cresce mais

**Alternatives Rejected**:

- **Colunas em `app_user`**: a tabela é lida em toda requisição, e os dados pessoais ficariam no caminho de quem só precisa do papel da conta.
- **Módulo novo**: a transação da entrada cruzaria dois módulos, e o `identity` dependeria de quem depende dele.

## ADR-002: O CPF é cifrado numa peça só, e o texto mascarado nasce na leitura

**Status**: aceita pelo fundador, 2026-12-29

**Context**: O CPF não pode aparecer legível no banco (NFR1), mas precisa ser comparado e mostrado mascarado. A API não tem acesso ao KMS.

**Decision**: `CpfProtection` guarda o CPF cifrado com autenticação e a versão da chave, calcula a marca com outra chave e decifra só para devolver o texto mascarado.

**Consequences**:

- A favor: um lugar só para revisar e testar
- A favor: a versão da chave permite uma troca futura
- Contra: perder a chave da cifra é perder os CPFs; o runbook trata da guarda
- Contra: a lista do admin decifra uma página de CPFs por leitura
- Contra: quem tiver a chave da marca e o banco consegue testar todos os CPFs; por isso ela é separada e fica fora do banco

**Alternatives Rejected**:

- **Guardar o CPF mascarado em claro**: com seis dígitos visíveis sobram mil combinações.
- **Só a marca, sem a cifra**: não haveria como mostrar o CPF nem trocar a chave.
- **KMS na API**: a permissão é só do serviço de assinatura.

## ADR-003: Uma resposta única sobre a situação da conta

**Status**: aceita pelo fundador, 2026-12-29

**Context**: Bloqueio, recusa e pendência afetam rotas, bots, ordens e telas de formas diferentes. Uma conta pendente continua com os bots comprando (FR4.5), mas a pessoa não assina compra (FR4.8).

**Decision**: `AccountStanding` calcula a situação e responde separadamente se os bots podem comprar e se a pessoa pode assinar uma compra. O bloqueio é um registro próprio, não o estado `DISABLED`.

**Consequences**:

- A favor: a regra existe num lugar só
- A favor: bloqueio funciona com o cadastro ligado ou desligado
- A favor: API e worker leem a mesma resposta no banco
- Contra: a chave do cadastro precisa ter o mesmo valor na API e no worker, e a subida confere isso só em cada processo

**Alternatives Rejected**:

- **Usar `DISABLED`**: encerra a sessão e corta o saque.
- **Cada módulo calcular**: uma regra esquecida deixaria um bot comprar.

## ADR-004: As compras param na barreira obrigatória, não com a pausa dos bots

**Status**: aceita pelo fundador, 2026-12-29

**Context**: Bloqueio e recusa param as compras e mantêm as saídas automáticas (FR7.3, FR4.6). No simulado, stop e alvo são avaliados dentro do ciclo do bot, que não roda quando ele está pausado.

**Decision**: Os bots continuam rodando. `RiskControl` recusa a compra nos dois modos. No REAL há mais três conferências, só para compras: quando a execução assume a reserva, antes de pedir a assinatura e antes de enviar à rede.

**Consequences**:

- A favor: as saídas não param
- A favor: nenhuma ordem passa fora da barreira
- A favor: uma compra aprovada ou assinada antes do bloqueio, mas ainda não enviada, também para
- Contra: um bot bloqueado que insiste em comprar gera uma recusa por ciclo na trilha
- Contra: uma leitura a mais em cada compra simulada e até três na REAL
- Contra: uma ordem já enviada à rede segue até o fim, como FR7.2 permite

**Alternatives Rejected**:

- **Pausar os bots**: para o stop e o alvo do simulado.
- **Conferir só no ciclo**: a compra REAL já na fila passaria.
- **Usar a pausa do REAL (`RealPauses`)**: não alcança o simulado e mudaria os motivos de pausa que a pessoa vê.

## ADR-005: Uma trava de rotas por situação, depois da trava do novo aceite

**Status**: aceita pelo fundador, 2026-12-29

**Context**: A ordem é novo aceite, cadastro, produto (FR4.2). A conta bloqueada não passa pela trava do cadastro (FR7.6). As ações de saída são as mesmas nos dois casos.

**Decision**: `AccountAccessGate` é um filtro próprio com uma lista por situação e uma lista comum de saídas. O que não está na lista é recusado.

**Consequences**:

- A favor: uma leitura por requisição
- A favor: rota nova nasce recusada, e o teste percorre todas as rotas
- Contra: cada requisição do convidado ganha uma leitura; o cenário `charts` mede o custo
- Contra: a trava libera a rota de assinatura, e a recusa da compra depende da ADR-003

**Alternatives Rejected**:

- **Duas travas**: a segunda teria de conhecer a primeira.
- **Conferir em cada controlador**: fácil de esquecer.

## ADR-006: A administração coordena o desbloqueio

**Status**: aceita pelo fundador, 2026-12-29

**Context**: Ao desbloquear, os bots ficam pausados até a pessoa retomar (FR7.7). `identity` não pode chamar `bots`, porque `bots` já depende dele.

**Decision**: `UserAdministration` pausa os bots da conta e tira o bloqueio na mesma transação. A pausa acrescenta o motivo `ADMIN_RELEASED` a todo bot ativo ou pausado, inclusive o pausado só por perda diária, que hoje volta sozinho à meia-noite UTC. A transição é nova; o motivo já existe.

**Consequences**:

- A favor: não há instante em que a conta está livre com um bot ativo
- A favor: sem dependência circular
- A favor: a pessoa retoma pelo comando de hoje
- Contra: um bot que a pessoa já tinha pausado mostra também o motivo da administração
- Contra: a transação toca dois módulos e precisa de uma ordem fixa de travas

**Alternatives Rejected**:

- **Evento depois do desbloqueio**: um bot poderia comprar antes da pausa.
- **Pausar no bloqueio**: ver ADR-004.

## ADR-007: A lista de usuários é uma leitura própria

**Status**: aceita pelo fundador, 2026-12-29

**Context**: A tela cruza conta, carteira, cadastro e bloqueio, com filtro, busca e página (FR6.1 a FR6.3).

**Decision**: `AccountDirectory` faz uma consulta só, dentro do `identity`, e devolve o CPF já mascarado.

**Consequences**:

- A favor: filtro e página corretos
- A favor: nenhum dono dos dados passa a depender dos outros
- Contra: a consulta conhece três tabelas do mesmo módulo e muda junto com elas

**Alternatives Rejected**:

- **Três leituras juntadas em `administration`**: o filtro por situação quebraria a página.
- **Uma tabela só para a lista**: mais uma cópia de dado pessoal para apagar.

## ADR-008: O e-mail fica no convite só enquanto ele está aberto

**Status**: aceita pelo fundador, 2026-12-29

**Context**: O convite passa a valer para um e-mail (FR1.1), que precisa sumir quando ele termina (FR1.3). A regra de normalizar e-mail mora hoje na lista de espera.

**Decision**: `Invite` ganha o e-mail, apagado na mesma transação do uso ou da revogação e por uma limpeza do vencido. A regra de normalizar vai para o `shared`, e convite, cadastro e lista de espera usam a mesma.

**Consequences**:

- A favor: uma regra só de comparação
- A favor: o e-mail não fica em convites encerrados
- Contra: mudar a peça de lugar toca a lista de espera, que já está pronta

**Alternatives Rejected**:

- **Tabela separada para o e-mail**: mais uma peça para um dado que vive dias.
- **Guardar só uma marca do e-mail**: o admin não o veria na lista (FR1.2).

## ADR-009: A exclusão alcança as cópias escondidas dos dados

**Status**: aceita pelo fundador, 2026-12-29

**Context**: O resumo de acesso fica 12 meses gravado no pedido da pessoa. O texto livre do pedido pode trazer CPF e data de nascimento, porque é por ele que a pessoa pede a correção dos dois (FR5.4). O registro contra envio repetido guarda por 24 horas a resposta e uma marca do corpo da requisição, hoje um SHA-256 simples. Os três podem revelar o cadastro.

**Decision**: A exclusão tira o cadastro das cópias guardadas e apaga o texto livre dos pedidos da pessoa, mantendo tipo, situação e datas. `RequestDeduplication` passa a calcular a marca do corpo com uma chave na entrada, no cadastro próprio e na correção do admin. A resposta guardada dessas rotas, e a da emissão e da revogação de convite, inclusive pela lista de espera, não leva dado pessoal; o e-mail do convite é lido de novo do próprio convite. A chave usada é definida no desenho de segurança.

**Consequences**:

- A favor: depois da exclusão não sobra nada do cadastro nas tabelas
- A favor: um vazamento do registro de repetição não entrega CPF
- Contra: depois da exclusão, o que foi escrito no pedido não pode mais ser consultado
- Contra: `Privacy` precisa mudar um pedido já concluído, o que hoje não faz
- Contra: os backups ainda guardam o dado por até 30 dias, como a v6 dirá

**Alternatives Rejected**:

- **Pedir à pessoa que não escreva o CPF no pedido**: não garante nada.
- **Apagar o pedido inteiro**: perderia a prova do atendimento.
- **Não gravar a cópia**: mudaria como o admin entrega o pedido.

## ADR-010: O cadastro tem uma chave só, com conferência na subida

**Status**: aceita pelo fundador, 2026-12-29

**Context**: O código vai para produção antes da v6 (FR10.1, FR10.2). O bloqueio não depende da chave (FR10.3).

**Decision**: A chave mora em `UserRegistration` e vale para a API e o worker. Ligada, a API só sobe com as duas chaves do CPF e, fora do teste, com a v6 vigente. Desligada, situações de cadastro são ignoradas e o bloqueio continua.

**Consequences**:

- A favor: voltar atrás é desligar a chave, sem apagar dado
- A favor: nenhum dado é pedido antes da política
- Contra: API e worker precisam receber o mesmo valor na mesma implantação

**Alternatives Rejected**:

- **Chave no banco**: poderia ser ligada sem a conferência da política.
- **Uma chave por tela**: combinações demais para testar.

