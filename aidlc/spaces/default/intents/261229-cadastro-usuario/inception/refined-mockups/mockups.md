# Telas do cadastro

**Pranchetas**: `docs/design/cadastro-usuario/pranchetas.html` (22 pranchetas, nos dois temas, em 1200 e 360 px).

Fontes: `stories.md`, `requirements.md` e `team-practices.md`. As etapas de `wireframes` e `user-flow` não fazem parte deste plano; por isso as telas saem direto das histórias e dos requisitos.

## Caminhos

**Pessoa convidada**: abre o link → 1 (cadastro) → 5 (aceites e carteira) → assina → painel no modo simulado.
Desvios: convite que não vale → 7; campo errado → 3; menor de 18 anos → 4; CPF de outra conta → 6; espera ou falha → 18.

**Quem já tem conta**: entra → novo aceite (tela de hoje) → 8 (completar o cadastro) → painel.
Desvios: recusado → 9; bloqueado → 10; nos três casos, só as telas de saída abrem → 11, 19, 20, 21 e 22.

**Fundador**: Convites → emitir com e-mail (16, 17) → Usuários (14) → corrigir, bloquear ou desbloquear (16).

## Telas

| Nº | Prancheta | Onde aparece | Histórias | O que a pessoa faz |
|---|---|---|---|---|
| 1 | `CadastroConvite` | `/convite/<código>`, passo 1 | US1.2, US2.1, US2.5 | Preenche os cinco dados. O aviso de que precisa da carteira vem antes dos campos. |
| 2 | `CadastroFora` | passo 1 | US2.1 | Escolhe outro país; o campo CPF some. |
| 3 | `CadastroErros` | passo 1 | US2.1, US2.2 | Corrige os campos marcados. |
| 4 | `CadastroMenor` | passo 1 | US2.3 | Lê o motivo; pode corrigir a data se errou. |
| 5 | `CadastroAceite` | passo 2 | US2.4, US8.1 | Lê, marca os dois aceites de hoje e conecta a carteira. |
| 6 | `CadastroNaoConcluido` | passo 2 | US2.5 | Lê a mensagem neutra e fala com o suporte. |
| 7 | `ConviteSemEmail` | `/convite/<código>` | US1.2 | Pede outro convite. |
| 8 | `CadastroPendente` | rota nova do app | US3.1, US3.2 | Completa o cadastro ou usa uma saída. |
| 9 | `CadastroRecusado` | mesma rota de 8 | US3.3 | Fala com o suporte, tenta de novo ou usa uma saída. |
| 10 | `ContaBloqueada` | rota nova do app | US6.2, US6.3 | Lê que está bloqueada e usa uma saída. |
| 11 | `BotsSoSaidas` | Bots | US3.2, US6.2 | Escolhe um bot. |
| 12 | `ContaCadastro` | Conta | US4.1 | Confere os dados; CPF mascarado. |
| 13 | `ContaCadastroEditar` | Conta | US4.2 | Muda nome, e-mail e país. |
| 14 | `AdminUsuarios` | admin, Usuários | US5.1, US5.2 | Busca, filtra e abre as ações. |
| 15 | `AdminUsuariosEstados` | admin, Usuários | US5.1, US5.2 | Vê carregando, vazio, sem resultado ou erro. |
| 16 | `AdminUsuariosDialogos` | admin, Usuários e Convites | US1.1, US5.3, US6.1 | Bloqueia, desbloqueia, corrige ou emite convite. |
| 17 | `AdminConvitesEmail` | admin, Convites | US1.1 | Vê para quem é cada convite aberto. |
| 18 | `CadastroAvisos` | dentro de 1, 5, 8, 13 e 16 | US2.2, US2.4, US4.2, US5.3 | Espera, tenta de novo ou confere os dados. |
| 19 | `BotSoSaidas` | Bot | US3.2, US6.2 | Encerra o bot e, no REAL, as posições de um bot encerrado. |
| 20 | `SaqueSoSaidas` | REAL, Depósito e saque | US3.2, US6.2 | Saca ou vende tudo e saca. |
| 21 | `OrdensSoSaidas` | REAL, Ordens | US3.2, US6.2 | Vê ordens, assina uma venda e cancela uma saída automática. |
| 22 | `ContaSoPedidos` | Conta | US3.2, US6.2 | Faz um pedido sobre os próprios dados. |

## Regras das telas

- **Itens da lista de saídas** (8, 9 e 10): só aparecem os que servem para a pessoa. Quem tem carteira do bot vê "Sacar" e "Vender tudo e sacar" sempre; "Assinar uma venda" e "Cancelar uma saída automática" só quando há uma. Quem não tem carteira do bot, o caso de quem só usou o simulado, lê "Você não tem saldo no REAL" no lugar desses itens, sem link, e nunca é levado à ativação do REAL. Se a leitura da carteira do bot falhar, "Sacar" continua na lista: a falta de resposta nunca vira "sem saldo". "Pedidos sobre os seus dados" aparece sempre.
- **REAL desligado ou kill switch**: o saque continua. Quando uma venda não é aceita, a tela mostra a recusa que o REAL já mostra hoje.
- **Menu com só saídas** (11 e 19 a 22): Início (volta para 8, 9 ou 10), Bots, Saque, Ordens e Conta. Saque e Ordens só aparecem para quem tem carteira do bot. Painel, Scanner, P&L, a visão geral do REAL, o modo e a ativação saem do menu; quem abre um desses endereços vai para 8, 9 ou 10.
- **Bots com só saídas** (11, 19): os botões continuam dentro do bot, como hoje. "Encerrar posições", que hoje só se alcança pelo diálogo de excluir, ganha um botão no bot REAL encerrado, porque excluir não é permitido nesse modo. P&L, limites, filtros e último ciclo não aparecem.
- **Contato do suporte** (6, 9, 10): o e-mail de contato da política de privacidade, como dizem as premissas de `requirements.md`.
- **Recusado por idade** (9): o texto passa a "O MemeTrade é só para maiores de 18 anos.", com o mesmo contato do suporte.
- **Bloqueio e cadastro pendente juntos**: vale só a tela 10.
- **"Seus dados" na Conta** (12): a seção de hoje (carteira, data da conta, termos) continua com o mesmo nome, e a nova se chama "Seu cadastro".
- **Admin sem cadastro** (14): a conta pendente ou recusada não tem "Corrigir", porque não há dado gravado; dá para bloqueá-la.
- **Convite vindo da lista de espera** (16): o diálogo próprio da lista de espera mostra o e-mail do pedido só para leitura (FR1.1). Só a emissão direta tem o campo de e-mail.

## Histórias sem tela nova

| História | Por quê |
|---|---|
| US7.1 | Usa os pedidos sobre os dados e o admin de hoje. |
| US7.2 | A cópia é um arquivo; ganha os campos do cadastro. |
| US8.1 | Usa as páginas de documentos e o novo aceite de hoje, com o texto da v6. |
| US8.2 | A chave é configuração, sem tela. |
| US8.3 | São métricas e alarmes, sem tela nova. |

## O que falta decidir

| Item | Quem decide | Até quando |
|---|---|---|
| R-04: telas do admin com o cadastro desligado | Fundador | desenho da parte do admin |
| R-06: CPF obrigatório quando o admin muda o país para Brasil. O diálogo 16 já tem o campo. | Fundador | desenho da parte do admin |
| R-07: quem tem um nome só. A tela 1 não promete a regra. | Fundador | desenho da primeira parte |

R-03 e R-05 não mudam nenhuma tela.
