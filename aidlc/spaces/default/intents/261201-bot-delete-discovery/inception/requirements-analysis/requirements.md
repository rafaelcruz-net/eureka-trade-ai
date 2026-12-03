# Requisitos — Excluir bot e descoberta automática pelo scanner

Base: `ideation/intent-capture/intent-statement.md`, `ideation/scope-definition/scope-document.md`, `ideation/scope-definition/intent-backlog.md`, `ideation/feasibility/constraint-register.md`, `ideation/rough-mockups/wireframes.md`, `ideation/approval-handoff/initiative-brief.md`, `inception/practices-discovery/team-practices.md`, a base de conhecimento do código (`codekb/eureka-trader-ai/`: `business-overview.md`, `architecture.md`, `code-structure.md`) e `requirements-analysis-questions.md` (Q1 a Q18).

Profundidade: **Standard**. É uma melhoria de um produto existente (escopo `feature`), com várias partes envolvidas (API, worker, app web e admin) e com as regras de dinheiro já definidas.

## 1. Análise da intenção

O fundador testou o produto localmente e encontrou duas travas antes do envio dos convites do beta:

1. **Criar um bot exige conhecer um mint ou montar uma regra do scanner.** Quem está começando não sabe fazer isso. O objetivo é que o convidado crie um bot em poucos minutos sem entender mint nem regras, e que o bot encontre sozinho, a cada ciclo, os tokens em que vai operar.
2. **Não há como excluir um bot.** A lista de bots só cresce. O objetivo é tirar da lista os bots que não servem mais, sem perder o histórico financeiro.

Metas (Escopo Q4 e Q5; Captura Q3):

| Meta | Limite |
|---|---|
| Bots criados sem mint nem regra | Pelo menos 50% dos bots criados nos primeiros 30 dias do beta |
| Tempo até o primeiro bot | Até 5 minutos a partir do primeiro login, sem ajuda |
| Primeira operação de um bot em descoberta | Primeira operação PAPER no mesmo dia da criação |

Ordem de valor (Escopo Q1): descoberta no PAPER; depois excluir bot; depois as partes do REAL, o filtro padrão no admin e o desfazer.

## 2. Requisitos funcionais

### FR1 — Descoberta automática na criação do bot

- **FR1.1** O assistente de criação oferece, na etapa de seleção de tokens, a opção "Descoberta automática", marcada por padrão (Esboços Q3, T1).
- **FR1.2** Um bot pode ser criado sem nenhum token e sem nenhuma regra. A seleção vazia passa a significar "usar o filtro padrão vigente", e a validação que hoje exige pelo menos um token ou uma regra (BR1.3) muda para aceitar esse caso (intent-statement).
- **FR1.3** O usuário pode trocar o filtro padrão por filtros próprios, com até 5 regras sobre os mesmos cinco campos, ou informar tokens. Ao fazer isso, o bot deixa de usar o filtro padrão (intent-statement; limites atuais de `TokenSelection`).
- **FR1.4** O usuário pode voltar um bot com filtros próprios para o filtro padrão. Critério: depois de salvar, a tela do bot mostra "Filtro padrão" e a versão vigente.
- **FR1.5** A descoberta automática vale para bots PAPER e REAL, com as mesmas regras de seleção (Viabilidade Q1).

### FR2 — Seleção de tokens em cada ciclo

- **FR2.1** Em cada ciclo, um bot em descoberta seleciona os tokens do scanner que passam em todas as regras do filtro em uso, com fronteiras inclusivas.
- **FR2.2** No máximo 10 tokens por ciclo, por liquidez decrescente (CT-5).
- **FR2.3** Na descoberta automática, um token com `unknown` em qualquer um dos cinco campos (liquidez, volume 24 h, holders, idade e pontuação de risco), ou sem avaliação de risco disponível, fica fora do ciclo, mesmo que o filtro em uso não use esse campo (Q9; CT-3).
- **FR2.4** Os tokens selecionados continuam passando pelos controles de risco, pelos limites autorizados e pela deduplicação por chave de idempotência antes de qualquer ordem (CT-7).
- **FR2.5** No REAL, os tokens selecionados também passam pela lista de bloqueio do REAL. Não existe lista de permitidos nem flag própria (Viabilidade Q1 e Q2).
- **FR2.6** Quando nenhum token passa no filtro, o ciclo não gera ordem e registra que zero tokens passaram. A tela do bot mostra "Nenhum token passou no filtro no último ciclo".
- **FR2.7** A seleção do ciclo é registrada com o filtro usado (padrão ou próprio, e a versão do padrão), os tokens escolhidos e o horário. Esse registro fica 30 dias e depois é expurgado por tarefa (Q17).
- **FR2.8** Toda posição aberta do bot continua avaliada para saída (saídas, stop e fechamento) em todo ciclo, esteja o token na seleção do ciclo ou não, no PAPER e no REAL. A seleção decide só as compras novas (Q12). Critério: dado um bot com posição aberta no token X, quando X deixa de passar no filtro (ou vira `unknown`, ou sai dos 10 primeiros), então o ciclo seguinte ainda avalia a saída da posição em X e pode fechá-la.

### FR3 — Filtro padrão

- **FR3.1** O filtro padrão inicial (versão 1) é (Q1):

  | Campo | Regra |
  |---|---|
  | Liquidez | ≥ US$ 50.000 |
  | Volume 24 h | ≥ US$ 100.000 |
  | Holders | ≥ 200 |
  | Idade | ≥ 60 minutos |
  | Pontuação de risco | ≤ limite superior da faixa MÉDIA do conjunto de pesos vigente na criação da versão |

- **FR3.2** O filtro padrão é único para todo o produto, versionado, e cada mudança cria uma versão nova. Versões antigas não são apagadas.
- **FR3.4** Cada versão guarda o limite de risco como número (a pontuação máxima), copiado do conjunto de pesos no momento em que a versão é criada. Uma mudança dos pesos de risco não muda o filtro; o administrador cria uma versão nova se quiser acompanhar (Q15).
- **FR3.5** Antes do lançamento, uma amostra gravada da fonte real de mercado (CoinGecko) é passada pelo filtro v1, e pelo menos 1 token precisa passar. Se a amostra mostrar que a fonte não cobre um dos cinco campos, o fundador decide o ajuste antes dos convites (Q13).
- **FR3.3** Uma mudança no filtro padrão vale a partir do próximo ciclo para todos os bots que usam o padrão, PAPER e REAL. Os bots com filtros próprios não mudam (Q8).

### FR4 — Tela do bot: filtros e tokens

- **FR4.1** A tela do bot mostra o filtro em uso: "Filtro padrão (versão N)" com as cinco regras, ou "Filtros próprios" com as regras do usuário (Esboços Q4, T2; Q8).
- **FR4.2** A tela do bot mostra os tokens do último ciclo, com fonte e horário do dado, e o horário do ciclo (Esboços Q4).
- **FR4.3** Os cinco campos têm o mesmo nome, a mesma ordem e a mesma unidade no assistente, na tela do bot e na tela do filtro padrão no admin (pendência da Ideação).
- **FR4.4** Nenhuma tela apresenta a descoberta como garantia de bons tokens ou de lucro (CR-3).

### FR5 — Aviso do REAL em descoberta

- **FR5.1** Quando o usuário escolhe REAL e descoberta automática no assistente, aparece um aviso fixo de que o bot escolhe sozinho os tokens que compra, e uma caixa obrigatória: "Entendo que o bot escolhe sozinho os tokens que compra com o meu SOL" (Q7).
- **FR5.2** Sem a caixa marcada, o assistente não deixa concluir a criação do bot REAL em descoberta. A API também recusa a criação sem esse aceite, que fica registrado com o horário.
- **FR5.3** A mesma confirmação vale quando um bot REAL existente passa de filtros próprios ou tokens para o filtro padrão.

### FR6 — Excluir bot

- **FR6.1** O usuário pode excluir um bot próprio pela lista de bots e pela tela do bot (Esboços Q1, T3).
- **FR6.2** Toda exclusão pede confirmação num diálogo que diz o nome do bot, o modo e o que acontece com o histórico (Esboços Q2, T4).
- **FR6.3** Só é apagado de verdade, sem desfazer, o bot em `DRAFT` que não tem versão de limites gravada e não tem nenhuma ordem (Q4, Q11; Escopo Q2). Critério: um `DRAFT` que voltou de `VALIDATED` pela edição, e por isso já tem versão de limites, é marcado como excluído e não apagado.
- **FR6.4** Qualquer outro bot é só marcado como excluído. Ele sai da lista de bots, e as ordens, o ledger e o P&L ficam intactos (CT-1; intent-statement).
- **FR6.5** Um bot PAPER ou REAL pode ser excluído quando está em `DRAFT`, em `VALIDATED` (nunca ativado) ou em `STOPPED`, sempre sem posição aberta (Q3, Q11; intent-statement). Num bot `ACTIVE`, `PAUSED`, `CLOSING_PENDING` ou com posição aberta, a exclusão é recusada com erro de domínio auditado, e o diálogo explica o que fazer: parar o bot e encerrar as posições.
- **FR6.10** Um bot parado com posição aberta tem um caminho para encerrar as posições, e o diálogo de exclusão leva até ele. Se o Functional Design mostrar que o bot REAL parado não tem esse caminho hoje, este trabalho acrescenta a ação "Encerrar posições" para o bot parado, passando pelos controles de risco, pela idempotência e pela política do TxSigner (Q16).
- **FR6.6** Um bot excluído não roda ciclo, não gera ordem e não pode ser ativado, editado nem clonado pela API.
- **FR6.7** Excluir é idempotente: repetir a exclusão de um bot já marcado como excluído responde como sucesso, sem segundo registro de auditoria nem efeito novo. Repetir a exclusão de um rascunho já apagado de verdade responde 404, sem auditoria de divergência de conta, e a tela trata esse 404 logo depois de um sucesso como "já excluído" (Q18).
- **FR6.11** As contagens da lista de bots (ativos, total e filtrados) não contam bots excluídos. A leitura de um bot excluído pelo id responde 404, sem auditoria de divergência de conta (Q16).
- **FR6.8** Depois de excluir pela tela do bot, o usuário volta para a lista de bots, com o aviso "Desfazer" (Q6).
- **FR6.9** Excluir um bot não apaga nem anonimiza dados pessoais. Isso continua no fluxo de privacidade existente (CR-1).

### FR7 — Desfazer a exclusão

- **FR7.1** Depois de excluir um bot marcado (não o rascunho apagado), aparece o aviso "Desfazer" por 10 segundos (Q5).
- **FR7.2** O botão "Desfazer" é alcançável pelo teclado, o aviso é anunciado pelo leitor de tela, e a contagem pausa enquanto o foco ou o mouse estão no aviso (Q5).
- **FR7.3** Desfazer devolve o bot à lista no mesmo estado de antes (`DRAFT`, `VALIDATED` ou `STOPPED`), com a mesma seleção e os mesmos limites.
- **FR7.4** O servidor aceita desfazer só dentro da janela de 10 segundos a partir da exclusão registrada, com uma folga para a latência da rede definida no design. Depois disso, o desfazer é recusado, e o bot fica excluído para sempre (Escopo Q3).
- **FR7.5** Desfazer é auditado.

### FR8 — P&L de bot excluído

- **FR8.1** Um bot excluído continua na lista por bot do P&L do próprio modo, com o nome e a marca "Excluído" (Q2).
- **FR8.2** O resultado do bot excluído continua no total do próprio modo, e o total continua conferindo com o ledger desse modo (CT-1).
- **FR8.3** Os modos nunca são somados, nem na linha do bot excluído (CT-2).
- **FR8.4** A linha "Excluído" do P&L não tem link para a tela do bot (Q16).

### FR9 — Isolamento entre contas e auditoria

- **FR9.1** Excluir, desfazer e ler um bot de outra conta responde 404, nunca o dado (CT-4).
- **FR9.2** Essas tentativas são auditadas como divergência de conta (`TENANT_MISMATCH`), com a mesma exceção usada hoje na leitura de bot (`BotDirectory.ownedByAnotherTenant`, que devolve só sim ou não), ampliada só para os caminhos do 404 de excluir e desfazer. A regra ArchUnit que restringe essa consulta é ampliada só para esses caminhos (Q10).
- **FR9.3** Excluir, apagar o rascunho e desfazer são auditados com o bot, a conta, o modo e o horário.

### FR10 — Filtro padrão no admin

- **FR10.1** Uma tela nova no admin mostra o filtro padrão vigente e o histórico das versões, com quem mudou e quando (Esboços Q5, T6).
- **FR10.2** Só o papel ADMIN muda o filtro padrão. A mudança exige os cinco campos, em decimal exato, e cria uma versão nova (CT-6).
- **FR10.5** A API recusa valores abaixo dos mínimos fixos: liquidez ≥ US$ 10.000, volume 24 h ≥ US$ 10.000, holders ≥ 50, idade ≥ 10 minutos, e risco nunca acima do limite da faixa MÉDIA (Q14).
- **FR10.6** Uma mudança que afrouxa qualquer campo pede uma confirmação que mostra quantos bots PAPER e quantos REAL em descoberta serão afetados. O aceite do REAL do usuário (FR5) não é refeito (Q14).
- **FR10.3** Cada mudança é auditada com a versão anterior, a nova e o autor.
- **FR10.4** A tela avisa que a mudança vale a partir do próximo ciclo para todos os bots que usam o padrão, inclusive os REAL (Q8).

## 3. Requisitos não funcionais

- **NFR1 — Integridade financeira.** Nenhum caminho de exclusão, apagamento de rascunho ou desfazer faz UPDATE ou DELETE em lançamento do ledger, PAPER ou REAL. Critério: teste que exclui bots com histórico e confere o ledger byte a byte antes e depois.
- **NFR2 — Separação dos modos.** A descoberta e a exclusão nunca misturam dados de PAPER e REAL, e nenhum total soma os dois (CT-2).
- **NFR3 — Segurança e isolamento.** O tenant vem do contexto de autenticação em todas as rotas novas. Nenhuma rota nova devolve dado de outra conta. A consulta fora da conta fica restrita por ArchUnit aos caminhos do 404 (FR9.2).
- **NFR4 — Desempenho do ciclo.** A seleção da descoberta não aumenta em mais de 20% o tempo do ciclo do worker medido no cenário de carga do PAPER com 20 usuários. O `load-test` registra o resultado, e a mudança toca o REAL, então a implantação exige um `load-test` verde do mesmo SHA (CO-4).
- **NFR5 — Observabilidade.** O worker publica por ciclo a quantidade de tokens selecionados por bot em descoberta e a quantidade de ciclos com zero tokens. A API publica a contagem de exclusões, desfazeres e recusas de exclusão. As métricas novas seguem o padrão de nomes das existentes. Um alerta dispara quando um bot em descoberta passa 24 horas seguidas sem nenhum token selecionado (Q13).
- **NFR11 — Medição das metas.** A criação do bot grava o modo de seleção (descoberta, filtros próprios ou tokens). As três metas da seção 1 são calculadas com esse campo, o horário do primeiro login da conta e o horário da primeira ordem PAPER do bot, numa consulta disponível ao administrador (Q17).
- **NFR6 — Acessibilidade.** Diálogos, aviso "Desfazer" e tela do filtro seguem o padrão básico do beta: navegação por teclado, foco visível, rótulos visíveis, contraste legível no tema escuro e cor sempre acompanhada de texto ou ícone. Em 360 px, a página nunca rola para o lado (project.md, Code Style).
- **NFR7 — Determinismo dos testes.** A janela do desfazer e o horário do ciclo usam o relógio injetável. A seleção é testada com fixtures gravadas do scanner (team.md, Testing Posture).
- **NFR8 — Ordem dos testes.** A seleção da descoberta (FR2) e as regras de exclusão (FR6.3, FR6.5) têm os testes escritos antes do código. Os testes obrigatórios por risco deste trabalho entram e ficam verdes (team-practices.md).
- **NFR9 — Contrato.** As rotas novas e as mudanças nas rotas de bots entram no `openapi-guest.yaml` e no `openapi-admin.yaml`, com erros em RFC 7807 e códigos de erro legíveis por máquina. Os tipos do frontend são gerados do contrato (CT-10).
- **NFR10 — Migração.** As mudanças no banco seguem o padrão expand-contract, sem remover coluna na mesma implantação (team.md, Deployment).

## 4. Restrições

- CT-1 a CT-10, CO-1 a CO-5 e CR-1 a CR-3 do `constraint-register.md` continuam valendo.
- O REAL continua desligado por padrão, e a primeira leva de convites é só PAPER. A descoberta no REAL só chega aos convidados pelo rollout do REAL (CR-2).
- A descoberta no REAL é exercida primeiro na carteira do fundador, com teto baixo, antes de qualquer convidado no REAL (project.md, Mandated).
- A fatia de ponta a ponta é a descoberta automática no PAPER, coberta por um spec novo com prefixo `zz-` no `verify.sh` depois de `zz-paper-real-unico` (team-practices.md, Walking Skeleton).

## 5. Premissas

- Um dado velho demais pela regra de frescor do scanner é tratado como `unknown` na descoberta, como já acontece no scanner. [assumption]
- Um bot excluído não conta para nenhum limite de quantidade de bots. Hoje não existe limite de quantidade. [assumption]
- A folga do servidor para a janela do desfazer (FR7.4) é de poucos segundos e é definida no Functional Design. [assumption]

## 6. Fora do escopo

- Lista de tokens permitidos para o REAL e flag própria da descoberta no REAL (Viabilidade Q1 e Q2).
- Recuperar um bot excluído depois do aviso "Desfazer" (Escopo Q3).
- Filtro padrão por usuário, ou mais de um filtro padrão.
- Apagar dados pessoais ao excluir bot (CR-1).
- Liberar o REAL a convidados (CR-2).
- Novo visual dos apps (Tailwind/shadcn): fica para um intent próprio.

## 7. Perguntas em aberto

- A ordem entre os dois specs `zz-` no `verify.sh` é decidida no Code Generation (evidence.md da Descoberta de Práticas).

## Sources

- Initial description: pedido do fundador em `project-description.json`. [desc]
- Workflow-selected scope: `feature`. [scope]
- `requirements-analysis-questions.md`, Q1 a Q18. [Q1] [Q2] [Q3] [Q4] [Q5] [Q6] [Q7] [Q8] [Q9] [Q10] [Q11] [Q12] [Q13] [Q14] [Q15] [Q16] [Q17] [Q18]
- `ideation/` deste intent (intent-statement, scope-document, intent-backlog, constraint-register, wireframes, initiative-brief).
- `inception/practices-discovery/team-practices.md` e `aidlc/spaces/default/memory/`.
- `codekb/eureka-trader-ai/` (business-overview, architecture, code-structure).

## Assumptions & Open Questions

- As três premissas da seção 5. [assumption]
- Se o bot REAL parado já tem caminho para encerrar posições é confirmado no Functional Design (FR6.10). [assumption]
- A ordem entre os dois specs `zz-` (seção 7). [assumption]
