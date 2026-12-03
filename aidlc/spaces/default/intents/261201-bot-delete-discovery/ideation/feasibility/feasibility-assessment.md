# Avaliação de Viabilidade — Excluir bot e descoberta automática pelo scanner

Base: `ideation/intent-capture/intent-statement.md` (problema, métricas e limite da primeira versão) e as respostas de `feasibility-questions.md` (Q1 a Q4).

## Veredito

**Viável no monólito modular atual, sem serviço novo e sem mudança de infraestrutura na AWS.** As duas partes reaproveitam peças que já existem. O maior risco não é técnico, e sim de produto: com Q1 = A e Q2 = B, um bot REAL passa a escolher tokens sozinho, sem lista de permitidos e sem uma flag própria. Esse risco fica controlado pelo que já está em vigor: o REAL só chega aos convidados pelas etapas do rollout, e o primeiro uso na mainnet é só a carteira do fundador, com teto baixo.

## Parte 1 — Descoberta automática pelo scanner

**O que já existe no código:**
- A seleção de tokens do bot aceita até 10 mints explícitos e até 5 filtros do scanner (`TokenSelection`, `MAX_TOKENS = 10`, `MAX_RULES = 5`).
- A cada ciclo, o worker resolve os filtros contra o scanner (`TokenSelectionResolver`): pega os tokens que passam em todos os filtros, ordena por liquidez decrescente, limita a 10 por ciclo e deixa de fora o token cujo campo do filtro é `unknown`.
- Os campos de filtro disponíveis são liquidez, volume em 24 h, holders, idade em minutos e score de risco (`SelectionRule.Field`).

**O que muda:**
- A regra BR1.3 (`BotConfigValidator`: "pelo menos um token ou uma regra") passa a aceitar a seleção vazia, que significa descoberta automática.
- Um filtro padrão, com valores ajustáveis pelo administrador (Q8 e Q9 da Captura), é aplicado quando a seleção está vazia. A tela mostra os filtros em uso, e o usuário pode trocá-los pelos dele.
- No REAL, a descoberta vale para qualquer token que passe no filtro padrão, nos controles de risco e na lista de bloqueio do REAL (Q1 = A), sem flag própria (Q2 = B).

**Esforço relativo:** baixo a médio. O resolvedor já faz o trabalho; o novo é a origem do filtro padrão (configuração editável pelo administrador, com auditoria), a validação e a tela.

## Parte 2 — Excluir bot

**O que já existe no código:** os estados `DRAFT`, `VALIDATED`, `ACTIVE`, `PAUSED`, `CLOSING_PENDING` e `STOPPED`; os comandos pausar e parar; o ledger append-only; o P&L por bot e por modo.

**O que muda:**
- Um estado ou marcação de "excluído" que tira o bot da lista e dos totais visíveis sem apagar ordens, lançamentos nem P&L (o ledger continua sem UPDATE nem DELETE).
- Desfazer a exclusão (Q8 e Q9 da Captura) exige que a exclusão seja reversível: na prática, uma marcação, não um apagamento.
- Bot REAL só pode ser excluído parado (`STOPPED`) e sem posição aberta; nunca em `CLOSING_PENDING`.
- O rascunho que nunca operou ("talvez apagado de verdade") fica para a etapa de requisitos, porque um apagamento físico conflita com o desfazer.
- A exclusão não toca dados pessoais; eles continuam no fluxo de privacidade que já existe (Q3 = A).

**Esforço relativo:** médio. Toca o módulo de bots, as listas e o P&L (o que a tela mostra de um bot excluído), a auditoria e o isolamento entre contas.

## Prazo

Não há data fixa: os convites saem quando isto e as pendências do lançamento estiverem prontos (Q4 = A). Como tudo entra antes dos convites (Q9 da Captura), este trabalho passa a ser mais uma condição para o envio dos convites.

## Assumptions & Open Questions

- Os valores do filtro padrão ainda não foram escolhidos; ficam para a etapa de requisitos. [assumption]
- O que o P&L mostra de um bot excluído (continua no período, some da lista por bot ou aparece como "excluído") fica para a etapa de requisitos. [assumption]
