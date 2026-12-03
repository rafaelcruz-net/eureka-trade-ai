# Histórias de Usuário — Excluir bot e descoberta automática

Base: `inception/requirements-analysis/requirements.md` (FR1 a FR10, NFR1 a NFR11), `personas.md` e `user-stories-questions.md` (Q1 a Q7).

Todas as histórias são **Must** (Q4). A ordem de entrega fica para o Planejamento de Entrega. Critérios em Given/When/Then.

## Grupo 1 — Descoberta automática no PAPER

### US1.1 — Criar bot sem mint nem regra

Como **convidado iniciante (P1)**, quero criar um bot com "Descoberta automática", sem informar mint nem regra, para começar a operar em poucos minutos.

- **AC1.1.1** Dado o assistente de criação, quando chego à etapa de seleção de tokens, então "Descoberta automática" já vem marcada (FR1.1).
- **AC1.1.2** Dado um bot PAPER sem tokens e sem regras, quando concluo o assistente, então a API aceita a criação e o bot passa a usar o filtro padrão vigente (FR1.2, FR1.5).
- **AC1.1.3** Dado o bot criado, quando abro a tela dele, então vejo "Filtro padrão (versão N)" com as cinco regras da versão vigente (FR3.1, FR4.1).
- **AC1.1.4** Dado o assistente em 360 px, quando percorro as etapas só pelo teclado, então todos os campos têm rótulo visível, foco visível e a página não rola para o lado (NFR6).
- **AC1.1.5** Dado que crio o bot, quando a criação é gravada, então o modo de seleção "descoberta" fica registrado (NFR11).

Dependências: nenhuma. INVEST: independente e pequena; a descoberta em si está em US1.3.

### US1.2 — Ver o que o bot está usando e escolhendo

Como **convidado iniciante (P1)**, quero ver na tela do bot os filtros em uso e os tokens do último ciclo, para entender o que o bot está fazendo.

- **AC1.2.1** Dado um bot em descoberta, quando abro a tela dele, então vejo o filtro em uso (padrão com versão, ou próprios) e os tokens do último ciclo com fonte e horário do dado e o horário do ciclo (FR4.1, FR4.2).
- **AC1.2.2** Dado que nenhum token passou no último ciclo, quando abro a tela, então vejo "Nenhum token passou no filtro no último ciclo" (FR2.6).
- **AC1.2.3** Dado o assistente, a tela do bot e a tela do admin, quando comparo os cinco campos, então nomes, ordem e unidades são iguais (FR4.3).
- **AC1.2.4** Dado qualquer tela da descoberta, quando leio os textos, então nenhum promete lucro nem garante bons tokens (FR4.4).
- **AC1.2.5** Dado carregamento, erro e campo `unknown`, quando cada um acontece, então a tela mostra estados visíveis distintos.

Dependências: US1.1, US1.3.

### US1.3 — O bot descobre tokens a cada ciclo

Como **convidado iniciante (P1)**, quero que o bot encontre sozinho, a cada ciclo, os tokens que passam no filtro, para fazer a primeira operação PAPER no mesmo dia.

- **AC1.3.1** Dado um bot PAPER em descoberta e ativo, quando o ciclo roda, então são selecionados os tokens que passam em todas as regras do filtro em uso, com fronteiras inclusivas (FR2.1).
- **AC1.3.2** Dado mais de 10 tokens elegíveis, quando o ciclo seleciona, então ficam no máximo 10, por liquidez decrescente (FR2.2).
- **AC1.3.3** Dado um token com `unknown` em qualquer um dos cinco campos ou sem avaliação de risco, quando o ciclo seleciona para um bot em descoberta (com filtro padrão ou filtros próprios), então o token fica de fora; um bot com tokens informados segue a regra atual (FR2.3; Q5).
- **AC1.3.4** Dado um token selecionado, quando o bot decide comprar, então a ordem passa pelos controles de risco, pelos limites autorizados e pela chave de idempotência (FR2.4).
- **AC1.3.5** Dado um ciclo, quando ele termina, então ficam registrados o filtro usado (e a versão do padrão), os tokens escolhidos e o horário; o registro é expurgado depois de 30 dias (FR2.7).
- **AC1.3.6** Dado o ciclo, quando ele termina, então o worker publica a quantidade de tokens selecionados e se o ciclo teve zero tokens (NFR5).
- **AC1.3.7** Dado o cenário de carga do PAPER com 20 usuários, quando a descoberta está ligada, então o tempo do ciclo cresce no máximo 20% (NFR4).

Dependências: nenhuma. Testes antes do código (seleção da descoberta, NFR8).

### US1.4 — Usar filtros próprios e voltar ao padrão

Como **convidado experiente (P2)**, quero trocar o filtro padrão pelos meus filtros e depois voltar ao padrão, para ajustar o bot ao meu gosto.

- **AC1.4.1** Dado um bot em descoberta, quando salvo até 5 regras próprias sobre os cinco campos, então o bot passa a usar "Filtros próprios" e deixa de seguir o filtro padrão (FR1.3).
- **AC1.4.2** Dado um bot com filtros próprios ou tokens, quando escolho "Usar filtro padrão" e salvo, então a tela mostra "Filtro padrão" com a versão vigente (FR1.4).
- **AC1.4.3** Dado um bot com filtros próprios, quando o administrador muda o filtro padrão, então meu bot não muda (FR3.3).

Dependências: US1.1.

### US1.5 — Posição aberta continua gerenciada fora da seleção

Como **fundador (P3)**, quero que toda posição aberta continue sendo avaliada para saída mesmo quando o token sai da seleção, para nenhuma posição ficar esquecida.

- **AC1.5.1** Dado um bot (PAPER ou REAL) com posição aberta no token X, quando X deixa de passar no filtro, vira `unknown` ou sai dos 10 primeiros, então o ciclo seguinte ainda avalia a saída da posição em X e pode fechá-la (FR2.8).
- **AC1.5.2** Dado o mesmo caso, quando o ciclo roda, então nenhuma compra nova é feita em X.

Dependências: US1.3.

## Grupo 2 — Exclusão e desfazer

### US2.1 — Excluir um bot que não uso mais

Como **convidado experiente (P2)**, quero excluir um bot parado, para manter a lista limpa sem perder o histórico.

- **AC2.1.1** Dado um bot meu em `VALIDATED` (nunca ativado) ou `STOPPED`, sem posição aberta, quando escolho "Excluir" na lista ou na tela do bot, então aparece um diálogo com o nome do bot, o modo e o que acontece com o histórico (FR6.1, FR6.2, FR6.5).
- **AC2.1.2** Dado que confirmo, quando a exclusão termina, então o bot sai da lista e é marcado como excluído, sem apagar ordens nem lançamentos (FR6.4).
- **AC2.1.3** Dado bots com histórico, quando são excluídos, então o ledger PAPER e o REAL ficam idênticos byte a byte antes e depois (NFR1).
- **AC2.1.4** Dado um bot excluído, quando o worker roda, então o bot não roda ciclo, não gera ordem e a API recusa ativar, editar ou clonar o bot (FR6.6).
- **AC2.1.5** Dado que excluo pela tela do bot, quando confirmo, então volto para a lista de bots com o aviso "Desfazer" (FR6.8).
- **AC2.1.6** Dado que excluo um bot, quando confiro meus dados pessoais, então nada foi apagado nem anonimizado (FR6.9).
- **AC2.1.7** Dado um bot já marcado como excluído, quando repito a exclusão, então recebo sucesso sem novo efeito nem novo registro de auditoria (FR6.7).

Dependências: nenhuma. Testes antes do código (regras de exclusão, NFR8).

### US2.2 — Apagar de verdade o rascunho que nunca operou

Como **convidado iniciante (P1)**, quero que um rascunho que nunca usei seja apagado de verdade, para não deixar lixo.

- **AC2.2.1** Dado um bot em `DRAFT` sem versão de limites gravada e sem nenhuma ordem, quando confirmo a exclusão, então ele é apagado de verdade, sem aviso "Desfazer" (FR6.3).
- **AC2.2.2** Dado um `DRAFT` que voltou de `VALIDATED` pela edição (já tem versão de limites), quando confirmo a exclusão, então ele é só marcado como excluído (FR6.3).
- **AC2.2.3** Dado um rascunho já apagado, quando repito a exclusão, então recebo 404 sem auditoria de divergência de conta, e a tela mostra "já excluído" (FR6.7).

Dependências: US2.1.

### US2.3 — Saber por que não posso excluir e como resolver

Como **convidado experiente (P2)**, quero entender por que um bot ativo ou com posição não pode ser excluído e ter um caminho para resolver.

- **AC2.3.1** Dado um bot em `ACTIVE`, `PAUSED`, `CLOSING_PENDING` ou com posição aberta, quando peço para excluir, então a exclusão é recusada com erro de domínio auditado (FR6.5).
- **AC2.3.2** Dado essa recusa, quando vejo o diálogo, então ele explica que é preciso parar o bot e encerrar as posições, e leva ao caminho de encerrar posições (FR6.10).
- **AC2.3.3** Dado um bot parado com posição aberta, quando uso "Encerrar posições", então as ordens de saída passam pelos controles de risco, pela idempotência e, no REAL, pela política do TxSigner (FR6.10).

Dependências: US2.1.

### US2.4 — Desfazer uma exclusão

Como **convidado iniciante (P1)**, quero desfazer logo depois de excluir por engano.

- **AC2.4.1** Dado que excluí um bot marcado, quando a exclusão termina, então o aviso "Desfazer" fica 10 segundos na tela (FR7.1).
- **AC2.4.2** Dado o aviso, quando uso só o teclado ou um leitor de tela, então alcanço o botão "Desfazer", o aviso é anunciado e a contagem pausa com foco ou mouse sobre ele (FR7.2, NFR6).
- **AC2.4.3** Dado que desfaço a tempo, quando a ação termina, então o bot volta à lista no estado anterior (`DRAFT`, `VALIDATED` ou `STOPPED`), com a mesma seleção e os mesmos limites (FR7.3).
- **AC2.4.4** Dado que a janela passou (com a folga do servidor), quando peço para desfazer, então o pedido é recusado e o bot fica excluído para sempre (FR7.4).
- **AC2.4.5** Dado um desfazer, quando ele acontece, então fica auditado (FR7.5).
- **AC2.4.6** Dado outro bot meu com o mesmo nome, quando desfaço, então o desfazer funciona (Q6).

Dependências: US2.1. Relógio injetável nos testes (NFR7).

### US2.5 — Bot de outra conta nunca é exposto

Como **fundador (P3)**, quero que ninguém exclua, desfaça ou leia um bot de outra conta, para manter o isolamento entre contas.

- **AC2.5.1** Dado um bot de outra conta, quando alguém pede para ler, excluir ou desfazer pelo id, então recebe 404 e nunca o dado (FR9.1, NFR3).
- **AC2.5.2** Dado essa tentativa, quando ela acontece, então fica auditada como `TENANT_MISMATCH`, usando a consulta que devolve só sim ou não, restrita por ArchUnit a esses caminhos do 404 (FR9.2).
- **AC2.5.3** Dado excluir, apagar o rascunho ou desfazer, quando acontecem, então ficam auditados com bot, conta, modo e horário (FR9.3).

Dependências: US2.1, US2.4.

### US2.6 — Ações ao mesmo tempo no mesmo bot

Como **fundador (P3)**, quero que excluir nunca dispute com ativar, editar ou rodar o ciclo, para não haver bot excluído operando.

- **AC2.6.1** Dado um pedido de exclusão e outro de ativação (ou edição, ou início de ciclo) no mesmo bot ao mesmo tempo, quando os dois chegam, então a primeira ação gravada vence e a outra recebe erro de domínio 409 (Q6; FR6.6).
- **AC2.6.2** Dado que a exclusão venceu, quando o ciclo tenta rodar, então não roda nem gera ordem (FR6.6).

Dependências: US2.1.

## Grupo 3 — P&L e leituras do bot excluído

### US3.1 — Ver o resultado de bots excluídos no P&L

Como **convidado experiente (P2)**, quero continuar vendo o resultado dos bots que excluí, para comparar e para o total conferir.

- **AC3.1.1** Dado um bot excluído com histórico, quando abro o P&L do modo dele, então ele aparece na lista por bot com o nome e a marca "Excluído" (FR8.1).
- **AC3.1.2** Dado o total do modo, quando há bots excluídos, então o total inclui o resultado deles e confere com o ledger desse modo (FR8.2).
- **AC3.1.3** Dado os blocos PAPER e REAL, quando há bots excluídos nos dois modos, então os modos nunca são somados (FR8.3, NFR2).
- **AC3.1.4** Dado a linha "Excluído", quando passo o mouse ou o foco, então ela não tem link para a tela do bot (FR8.4).

Dependências: US2.1. Cenários de P&L com resultado conhecido escritos antes do código.

### US3.2 — Lista e leituras sem bots excluídos

Como **convidado iniciante (P1)**, quero que a lista e as contagens mostrem só os bots que existem para mim.

- **AC3.2.1** Dado bots excluídos, quando abro a lista de bots, então eles não aparecem e as contagens (ativos, total e filtrados) não os contam (FR6.11).
- **AC3.2.2** Dado um bot meu excluído, quando a tela pede ele pelo id, então recebe 404 sem auditoria de divergência de conta (FR6.11).

Dependências: US2.1.

## Grupo 4 — REAL

### US4.1 — Criar bot REAL em descoberta com aceite

Como **fundador (P3)**, quero criar um bot REAL em descoberta automática só depois de confirmar que entendo que ele escolhe sozinho o que compra.

- **AC4.1.1** Dado o assistente com REAL e descoberta automática, quando chego à confirmação, então vejo o aviso fixo e a caixa "Entendo que o bot escolhe sozinho os tokens que compra com o meu SOL" (FR5.1).
- **AC4.1.2** Dado a caixa desmarcada, quando tento concluir, então o assistente não deixa, e a API recusa a criação sem o aceite (FR5.2).
- **AC4.1.3** Dado um bot REAL com tokens ou filtros próprios, quando passo para o filtro padrão pelo assistente, então o mesmo aceite é pedido (FR5.3).
- **AC4.1.4** Dado um bot REAL, quando uma edição pela API deixa a seleção vazia sem o aceite registrado, então a API recusa a edição (Q7).
- **AC4.1.5** Dado o aceite, quando é dado, então fica registrado com o horário (FR5.2).

Dependências: US1.1.

### US4.2 — Descoberta no REAL com os controles do REAL

Como **fundador (P3)**, quero que a descoberta no REAL use o mesmo filtro e passe pela lista de bloqueio, pelos controles de risco e pelo teto, para limitar o risco R1.

- **AC4.2.1** Dado um bot REAL em descoberta, quando o ciclo seleciona, então usa as mesmas regras do PAPER (FR1.5, FR2.1 a FR2.3).
- **AC4.2.2** Dado um token na lista de bloqueio do REAL, quando passaria no filtro, então fica de fora (FR2.5).
- **AC4.2.3** Dado uma compra REAL, quando o bot decide, então ela passa pelos controles de risco, pelo teto autorizado, pela idempotência e pela política do TxSigner (FR2.4).
- **AC4.2.4** Dado o REAL desligado por padrão, quando a descoberta roda, então nenhum caminho do REAL assina nem envia transação.

Dependências: US1.3, US4.1.

### US4.3 — Excluir bot REAL só quando é seguro

Como **fundador (P3)**, quero excluir um bot REAL só quando ele está parado e sem posição, para nunca perder dinheiro de vista.

- **AC4.3.1** Dado um bot REAL `STOPPED` ou `VALIDATED` sem posição aberta, quando confirmo a exclusão, então ele é marcado como excluído e o ledger REAL não muda (FR6.4, FR6.5).
- **AC4.3.2** Dado um bot REAL com posição aberta ou em `CLOSING_PENDING`, quando peço para excluir, então a exclusão é recusada e o diálogo leva a encerrar as posições (FR6.5, FR6.10).
- **AC4.3.3** Dado um bot REAL excluído, quando abro o P&L REAL, então ele aparece com a marca "Excluído", em SOL, separado do PAPER (FR8.1, FR8.3).

Dependências: US2.1, US2.3.

## Grupo 5 — Administrador e medições

### US5.1 — Ver o filtro padrão e o histórico

Como **administrador (P4)**, quero ver o filtro padrão vigente e o histórico das versões, para saber o que os bots estão usando.

- **AC5.1.1** Dado a tela nova do admin, quando abro, então vejo a versão vigente com as cinco regras e o histórico com quem mudou e quando (FR10.1, FR3.2).
- **AC5.1.2** Dado o histórico, quando confiro as versões antigas, então nenhuma foi apagada (FR3.2).

Dependências: nenhuma.

### US5.2 — Mudar o filtro padrão com segurança

Como **administrador (P4)**, quero mudar o filtro padrão com limites e confirmação, para não afrouxar o filtro de todos os bots por engano.

- **AC5.2.1** Dado o papel ADMIN, quando salvo os cinco campos em decimal exato, então uma versão nova é criada e auditada com a anterior, a nova e o autor; outro papel recebe recusa (FR10.2, FR10.3).
- **AC5.2.2** Dado um valor abaixo dos mínimos (liquidez ou volume abaixo de US$ 10.000, holders abaixo de 50, idade abaixo de 10 minutos, risco acima da faixa MÉDIA), quando salvo, então a API recusa (FR10.5).
- **AC5.2.3** Dado uma mudança que afrouxa qualquer campo, quando salvo, então vejo uma confirmação com quantos bots PAPER e REAL em descoberta serão afetados; o aceite do REAL dos usuários não é refeito (FR10.6).
- **AC5.2.4** Dado a versão nova, quando é criada, então guarda o limite de risco como número copiado do conjunto de pesos daquele momento (FR3.4).
- **AC5.2.5** Dado a versão nova, quando o próximo ciclo roda, então todos os bots que usam o padrão passam a usá-la, e a tela avisa isso antes de salvar (FR3.3, FR10.4).

Dependências: US5.1, US1.3.

### US5.3 — Saber que a fonte real alimenta o filtro

Como **fundador (P3)**, quero confirmar antes do lançamento que a fonte real entrega os cinco campos e ser avisado quando um bot fica sem tokens, para a promessa do produto não falhar em silêncio.

- **AC5.3.1** Dado uma amostra gravada da fonte real (CoinGecko), quando passo pelo filtro v1, então pelo menos 1 token passa; se a fonte não cobre um campo, o fundador decide o ajuste antes dos convites (FR3.5).
- **AC5.3.2** Dado um bot em descoberta, quando ele passa 24 horas seguidas sem nenhum token selecionado, então um alerta dispara (NFR5).
- **AC5.3.3** Dado a API, quando há exclusões, desfazeres e recusas de exclusão, então as contagens são publicadas como métricas (NFR5).

Dependências: US1.3.

### US5.4 — Medir as metas do beta

Como **administrador (P4)**, quero consultar as metas do beta, para saber se a descoberta automática resolveu o problema.

- **AC5.4.1** Dado os bots criados nos primeiros 30 dias, quando consulto, então vejo a parcela criada em descoberta (NFR11).
- **AC5.4.2** Dado um convidado, quando consulto, então vejo o tempo entre o primeiro login e a criação do primeiro bot, e se o bot em descoberta fez a primeira ordem PAPER no mesmo dia (NFR11).

Dependências: US1.1.

## Dependências entre histórias

```
US1.1 --> US1.2, US1.4, US4.1, US5.4
US1.3 --> US1.2, US1.5, US4.2, US5.2, US5.3
US2.1 --> US2.2, US2.3, US2.4, US2.6, US3.1, US3.2, US4.3
US2.3 --> US4.3
US2.4 --> US2.5
US4.1 --> US4.2
US5.1 --> US5.2
```

Texto alternativo: US1.1 e US1.3 são a base da descoberta; US2.1 é a base da exclusão; US4.1 vem antes de US4.2; US5.1 vem antes de US5.2.

## Notas de INVEST

- Cada história tem critérios testáveis por conta própria; as dependências acima dizem só a ordem natural de construção.
- Histórias de regra (US1.3, US2.1, US2.2, US2.6) seguem a ordem de testes antes do código (`team-practices.md`).
- NFR7 a NFR10 (determinismo, ordem de testes, contrato e migração) não viram histórias: são cumpridos no desenho e na geração de código.

## Assumptions & Open Questions

- Nomes de bot não são únicos por conta, por isso o desfazer nunca é bloqueado por nome repetido (AC2.4.6). [assumption]
