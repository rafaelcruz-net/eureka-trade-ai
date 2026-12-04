# Especificação Funcional — U3 u3-real-discovery

Base: `entities.md` e `rules.md` desta pasta (fonte de verdade dos dados e das regras), `inception/contract-design/contract-summary.md` (C1, C3), `inception/refined-mockups/` (M3, M10, C3, C10) e `functional-design-questions.md` (Q1 a Q4). Este arquivo é a fonte de verdade dos fluxos e das transições.

## 1. Fluxos

### F1 — Criar bot REAL em descoberta pelo assistente

A criação usa as rotas que já existem. `POST /api/v1/bots` cria o rascunho só com modelo, nome e modo. As etapas seguintes vão por `PUT /api/v1/bots/{botId}/draft`.

1. **Etapa 1 do rascunho** (parâmetros e seleção): a seleção DISCOVERY de um rascunho REAL passa a ser válida e é gravada sem aceite. Um rascunho não roda ciclo nem pode ser ativado (BR1.7).
2. **Etapa 2** (limites): sem mudança. Um bot REAL usa os limites REAL da conta.
3. **Etapa 3** (validação, pedida pela confirmação M3): a API confere as violações atuais primeiro. Se o rascunho é REAL em DISCOVERY e o corpo não traz `realDiscoveryAccepted: true`:
   - responde `422 REAL_DISCOVERY_ACCEPTANCE_REQUIRED`;
   - o rascunho não muda;
   - a recusa é auditada (BR1.1, BR1.8).
4. **Com o aceite**, a validação segue como hoje: o bot passa de `DRAFT` a `VALIDATED` e o registro da criação é gravado. Na mesma transação são gravados um `RealDiscoveryAcceptance` com `origin = WIZARD_VALIDATE` e o evento `REAL_DISCOVERY_ACCEPTED` (BR1.3).
5. **Repetições:** repetir a etapa 3 com a mesma chave devolve a resposta gravada. Validar de novo um bot já `VALIDATED` devolve o bot sem novo aceite (BR1.3, BR1.10).
6. **Volta pelo assistente:** um bot `VALIDATED` editado pelo assistente volta a `DRAFT`, como hoje. A nova validação pede o aceite de novo (BR1.7).

### F2 — Editar a seleção de bot REAL (PUT /api/v1/bots/{botId}/selection)

1. **Leitura e estado:** o bot é lido no tenant da pessoa. Bot de outra conta ou excluído responde 404 (U2). O estado precisa permitir a edição, como hoje (409 `BOT_STATE_FORBIDS_EDIT`).
2. **Versão:** a versão enviada é conferida como hoje. Se for diferente, responde 409 `BOT_CONFLICT`.
3. **Aceite obrigatório:** com kind DISCOVERY num bot REAL, a requisição precisa de `realDiscoveryAccepted: true` em toda gravação (BR1.2, Q2). Sem ele:
   - responde 422 `REAL_DISCOVERY_ACCEPTANCE_REQUIRED`;
   - o bot não muda;
   - a recusa é auditada.
4. **Seleção que muda para DISCOVERY:** grava a seleção, a versão nova do bot, um `RealDiscoveryAcceptance` com `origin = EDIT_SELECTION` e os eventos `BOT_SELECTION_CHANGED` e `REAL_DISCOVERY_ACCEPTED` na mesma transação.
5. **Bot que já estava em DISCOVERY** ("Salvar" sem mudança):
   - a seleção não é regravada e a versão não muda;
   - o aceite é gravado e auditado;
   - a resposta é 200 com o bot como está (BR1.4).

   O atalho atual de seleção igual continua valendo para os demais casos.
6. **Edição para CUSTOM_RULES ou TOKENS:** não pede aceite e mantém os aceites anteriores (BR1.5, BR1.6).
7. **Vigência:** a seleção nova vale a partir do próximo ciclo.

### F3 — Ativar bot REAL em descoberta

Os comandos `start` e `resume` seguem as regras atuais do REAL. Antes delas, um bot REAL em DISCOVERY sem nenhum aceite é recusado com 422 `REAL_DISCOVERY_ACCEPTANCE_REQUIRED`, auditado. É uma defesa da invariante (BR1.9).

### F4 — Ciclo de bot REAL em descoberta

1. **Leitura antes da transação do ciclo.** O ciclo lê como dono, na transação só de leitura da U1 e com prazo de 1 s. A leitura para no primeiro passo que falha, e o estado é o desse passo (BR2.4):
   1. o filtro padrão vigente (`FILTER_UNAVAILABLE`);
   2. a lista de bloqueio, pela interface pública do `riskcontrol`, dentro dessa transação, usando só `chain = solana` e o `mint` (`BLOCKLIST_UNAVAILABLE`, BR2.1);
   3. os candidatos, no banco, sem os mints bloqueados, antes da ordenação por liquidez e do limite de 11. Na mesma leitura, uma contagem dá quantos tokens que passam nas regras estão bloqueados, em `blockedRemoved` (`LISTING_UNAVAILABLE`, BR2.2).
2. **Seleção:** usa as mesmas regras do PAPER: `unknown` fora nos cinco campos e sem avaliação de risco, ordenação por liquidez e no máximo 10 tokens (BR2.8).
3. **Lista não lida:** com `BLOCKLIST_UNAVAILABLE`, o `decision` recebe o estado na entrada da seleção e não tem candidato para compra, como nas outras falhas.
4. **Posições abertas:** entram para avaliar a saída, inclusive em token bloqueado, sem compra nova (BR2.3).
5. **REAL desligado:** o caminho REAL do ciclo pula com `REAL_UNAVAILABLE`, como hoje, e nada é assinado nem enviado (BR2.9).
6. **Compra decidida:** passa pela barreira do REAL, que confere de novo a lista de bloqueio, pelo teto, pela deduplicação e pela política do TxSigner, sem caminho novo (BR2.7).
7. **Registro do ciclo:** o ciclo leva `blockedRemoved` da leitura ao registro da seleção do ciclo, sem passar pela decisão. O registro guarda também o estado, com o expurgo de 30 dias da U1. O log do ciclo leva a contagem e nunca o motivo nem o autor do bloqueio (BR2.6).

### F5 — Ciclo de bot PAPER e de bot REAL fora da descoberta

Sem mudança. O ciclo não lê a lista de bloqueio, `blockedRemoved` é 0 e `BLOCKLIST_UNAVAILABLE` nunca aparece. Num bot REAL em CUSTOM_RULES ou TOKENS, a barreira continua recusando a compra de token bloqueado, como hoje (BR2.5).

### F6 — Telas

- **M3, confirmação do assistente** (pede a etapa 3): com REAL e "Descoberta automática", mostra:
  - o aviso fixo, na caixa de alerta atual;
  - a caixa "Entendo que o bot escolhe sozinho os tokens que compra com o meu SOL", desmarcada.

  O botão que conclui fica desativado, com o motivo ligado ao botão para o leitor de tela, até a caixa ser marcada. A etapa 3 envia `realDiscoveryAccepted: true` (BR3.1).
- **M10, editar seleção:** num bot REAL com "Filtro padrão" escolhido, o mesmo aviso e a mesma caixa aparecem antes de "Salvar", desmarcados a cada abertura. "Salvar" fica desativado até a caixa ser marcada. Uma recusa 422 mostra "Confirme que entende que o bot escolhe sozinho os tokens antes de salvar." (BR3.2).
- **A caixa se desmarca quando a escolha muda:** voltar uma etapa, trocar o modo ou trocar o tipo de seleção desmarca a caixa (BR3.3).
- **PAPER:** nunca mostra o aviso (BR3.4).
- **360 px:** nenhuma das duas telas rola para o lado (BR3.5).
- **M4, tela do bot:** "Tokens do último ciclo" continua mostrando só os tokens selecionados (BR2.6, Q4).

## 2. Transições

A máquina de estados do bot não muda. A U3 só muda quando uma transição é permitida para um bot REAL em descoberta:

| De | Para | Condição nova da U3 |
|---|---|---|
| (nenhum) | DRAFT | nenhuma; a etapa 1 grava a descoberta sem aceite (BR1.7) |
| DRAFT | VALIDATED | a etapa 3 exige o aceite e grava um registro (BR1.1) |
| VALIDATED ou PAUSED | ACTIVE | bot REAL em DISCOVERY precisa ter um aceite (BR1.9) |
| VALIDATED, PAUSED ou STOPPED | o mesmo estado, com a seleção DISCOVERY | cada gravação pela edição exige o aceite (BR1.2, BR1.4) |
| VALIDATED | DRAFT | sem mudança (edição pelo assistente); a nova validação pede o aceite de novo |

O estado da leitura da seleção ganha um valor. A ordem da leitura define a precedência entre as falhas:

```mermaid
stateDiagram-v2
    [*] --> Filtro
    Filtro --> FILTER_UNAVAILABLE: filtro padrão não lido
    Filtro --> Lista: filtro lido
    Lista --> BLOCKLIST_UNAVAILABLE: lista não lida (só REAL em descoberta)
    Lista --> Candidatos: lista lida, ou bot fora do REAL em descoberta
    Candidatos --> LISTING_UNAVAILABLE: candidatos ou contagem não lidos
    Candidatos --> READ: lidos
    READ --> SELECTION_CHANGED: seleção mudou antes da trava do ciclo
    READ --> [*]: compras e saídas
    FILTER_UNAVAILABLE --> [*]: só saídas
    BLOCKLIST_UNAVAILABLE --> [*]: só saídas
    LISTING_UNAVAILABLE --> [*]: só saídas
    SELECTION_CHANGED --> [*]: só saídas
```

**Versão em texto.** A leitura segue a ordem filtro, lista e candidatos, e para no primeiro passo que falha:
- `FILTER_UNAVAILABLE`, `BLOCKLIST_UNAVAILABLE` e `LISTING_UNAVAILABLE` permitem só saídas;
- `READ` permite compras e saídas;
- `READ` vira `SELECTION_CHANGED` se a seleção mudou antes da trava do ciclo, e aí também só há saídas.

`BLOCKLIST_UNAVAILABLE` só acontece em bot REAL em descoberta.

## 3. Modelo de dados (derivado de `entities.md`)

```mermaid
erDiagram
    BOT ||--o{ REAL_DISCOVERY_ACCEPTANCE : "tem aceites"
    BOT ||--o{ CYCLE_SELECTION_RECORD : "registra ciclos"
    BLOCKED_TOKEN }o..o{ CYCLE_SELECTION_RECORD : "tira candidatos (contagem)"
    BOT {
        uuid botId
        uuid tenantId
        enum market
        enum selectionKind
        enum state
        int version
    }
    REAL_DISCOVERY_ACCEPTANCE {
        uuid acceptanceId
        uuid botId
        uuid tenantId
        uuid userId
        instant acceptedAt
        enum origin
    }
    CYCLE_SELECTION_RECORD {
        enum status
        int blockedRemoved
    }
    BLOCKED_TOKEN {
        string chain
        string mint
    }
```

**Versão em texto.**
- Um bot tem zero ou mais aceites e zero ou mais registros de ciclo.
- A lista de bloqueio não se liga a um bot. Ela só reduz os candidatos de cada ciclo de um bot REAL em descoberta, e o registro guarda quantos saíram.

## 4. Resumo das regras (derivado de `rules.md`)

- **Aceite (BR1.1 a BR1.10):**
  - o rascunho REAL pode guardar a descoberta;
  - validar o rascunho, editar a seleção para a descoberta ou ativar o bot exige o aceite;
  - cada gravação aceita vira um registro novo e imutável, inclusive o "Salvar" sem mudança, que não muda a versão;
  - a recusa responde 422 `REAL_DISCOVERY_ACCEPTANCE_REQUIRED` e é auditada;
  - a idempotência cobre o campo.
- **Lista de bloqueio (BR2.1 a BR2.9):**
  - só o bot REAL em descoberta lê a lista no ciclo, dentro da leitura da U1;
  - os bloqueados saem antes da ordenação e do corte, e uma contagem diz quantos saíram;
  - a precedência das falhas segue a ordem da leitura;
  - sem a lista, o ciclo faz só saídas;
  - o estado e a contagem vão ao registro, não à tela;
  - os demais bots e os controles do REAL não mudam;
  - o REAL desligado não assina.
- **Telas (BR3.1 a BR3.5):**
  - o aviso e a caixa desmarcada aparecem na confirmação do assistente e em cada edição para o filtro padrão;
  - o botão fica desativado até a caixa ser marcada;
  - o PAPER nunca mostra o aviso;
  - sem rolagem lateral em 360 px.

## 5. Mudanças de contrato e desvios em relação ao desenho anterior

- **O aceite da criação vai na etapa 3 do rascunho, não em `POST /api/v1/bots`.** O contrato C3 pedia o aceite em `POST /api/v1/bots`. Essa rota só recebe modelo, nome e modo, e a seleção entra pelo rascunho. O aceite vai então em `PUT /api/v1/bots/{botId}/draft`, na etapa 3 (validação), que é a etapa pedida pela confirmação M3. `PUT /api/v1/bots/{botId}/selection` recebe o campo como o C3 já dizia.
- **A lista de bloqueio é aplicada na leitura, não no `decision`.** O `components.md` diz que o ciclo passa a lista ao `decision`. Pela Q1, os bloqueados saem na própria leitura dos candidatos, no banco, para não ocupar vagas. O `decision` continua uma função pura e recebe só o estado.
- **Contratos públicos do `decision`** que mudam, todos aditivos:
  - `SelectionStatus` ganha `BLOCKLIST_UNAVAILABLE`;
  - `CycleSelectionHistory.NewRecord` ganha `blockedRemoved`.

  `SelectionInput` e `SelectionResult` não mudam: o estado já viaja em `SelectionInput.status`, e a contagem vai do ciclo ao registro.
- **Contrato público do `marketdata`** que muda, de forma aditiva:
  - `MarketListingQuery.SelectionRequest` ganha a lista de mints a excluir, vazia por padrão;
  - o resultado da seleção ganha a contagem dos excluídos que passam nas regras, contada pela mesma consulta antes do limite.

  `CycleMarketReader.candidates` passa a receber os mints a excluir. Um pedido sem exclusão se comporta como hoje, e é o caso do PAPER e do REAL fora da descoberta. A consulta única fica dentro da transação da leitura e do mesmo prazo de 1 s. A falha dela dá `LISTING_UNAVAILABLE`.
- **Migração do registro do ciclo**, no padrão expand-contract: uma coluna nova `blocked_removed`, inteira, não nula, com padrão 0, e uma coluna `unavailable_detail` opcional. `BLOCKLIST_UNAVAILABLE` é gravado como o estado já aceito `LISTING_UNAVAILABLE` com o detalhe `BLOCKLIST`, para uma imagem anterior continuar lendo o registro (Infrastructure Design).
- **Nova tabela** dos aceites, com a chave estrangeira para o bot e apagamento em cascata, como o registro da criação.
- **Novo código de erro.** `REAL_DISCOVERY_ACCEPTANCE_REQUIRED` (422) substitui a recusa da U1. Hoje essa recusa sai como `VALIDATION_FAILED` na criação e na edição, e como `SELECTION_INVALID` na validação, sempre com o texto "A descoberta automática ainda não está disponível no modo real.". O código `REAL_DISCOVERY_NOT_AVAILABLE` do contrato nunca chegou ao código nem ao OpenAPI. O código novo e `realDiscoveryAccepted` (no rascunho e na seleção) entram no OpenAPI do guest nesta Unit.

## 6. Histórias

Esta Unit implementa US4.1 (AC4.1.1 a AC4.1.5) e US4.2 (AC4.2.1 a AC4.2.4) de `inception/user-stories/stories.md`.

## Assumptions & Open Questions

- A lista de bloqueio continua pequena, mantida à mão pelo administrador, e a interface atual (`RealRiskGate.blockedTokens()`) a devolve inteira. Se ela crescer muito, o NFR Requirements define um limite ou uma leitura só dos mints. [assumption]
- Os dados de antes da U3 não têm bot REAL em descoberta fora de `DRAFT`, porque a U1 recusava a validação. Por isso nenhuma migração cria aceites retroativos. Um rascunho REAL salvo com a seleção vazia antes da U3 pede o aceite na validação, como qualquer outro. [assumption]
- O AC4.1.4 ("uma edição pela API deixa a seleção vazia sem o aceite registrado") é cumprido pela edição da seleção (BR1.2) e pela validação do rascunho (BR1.1). A etapa 1 do rascunho grava a descoberta sem aceite, mas o bot só sai de `DRAFT` com ele. [assumption]
