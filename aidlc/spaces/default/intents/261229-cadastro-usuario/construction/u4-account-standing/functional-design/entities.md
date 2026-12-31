# Entidades: U4 `u4-account-standing`

Fontes: `components.md`, `contract-summary.md` (C2, C8, C9, C12), `requirements.md`, `stories.md` e as respostas de `functional-design-questions.md`.

Uma entidade guardada nova: a recusa do cadastro. A situação da conta é calculada, nunca guardada.

```yaml
entities:
  - name: RegistrationRefusal
    description: Marca de que a última tentativa de completar o cadastro foi recusada. Não guarda nada do que foi digitado.
    storage: persistente
    attributes:
      - { name: userId, type: uuid, required: true, unique: true, references: Account }
      - { name: tenantId, type: uuid, required: true, references: Tenant }
      - { name: reason, type: enum, required: true, constraints: "UNDERAGE ou CPF_IN_USE" }
      - { name: refusedAt, type: instant, required: true, constraints: UTC; o da última recusa }
    constraints:
      - No máximo uma por conta; a recusa nova troca o motivo e a hora (BR2.3)
      - Some quando um cadastro válido é gravado e quando a conta é excluída (BR2.4, BR7.1)
      - Nunca existe junto com um cadastro (BR2.3)
    relationships:
      - { to: Account, cardinality: "0..1:1", direction: a recusa aponta para a conta }

  - name: UserRegistration
    description: O cadastro, criado na U1. Aqui passa a nascer também para uma conta que já existe. Nenhum atributo novo.
    storage: persistente
    attributes:
      - { name: userId, type: uuid, required: true, unique: true, references: Account }
    constraints:
      - As mesmas regras da U1, menos a comparação do e-mail com o convite (BR1.2)
    relationships:
      - { to: Account, cardinality: "0..1:1", direction: o cadastro aponta para a conta }

  - name: AccountStanding
    description: A situação da conta, calculada a cada leitura.
    storage: não é guardada
    attributes:
      - { name: state, type: enum, required: true, constraints: "ACTIVE, REGISTRATION_PENDING ou REGISTRATION_REFUSED; BLOCKED fica reservado para a U7" }
      - { name: refusalReason, type: enum, required: false, constraints: "UNDERAGE ou NOT_ACCEPTED; só em REGISTRATION_REFUSED" }
    constraints:
      - Uma resposta só para todos: rotas, barreira, assinatura, envio e canal ao vivo (BR3.1)
      - Para a pessoa, CPF_IN_USE aparece como NOT_ACCEPTED (BR3.3)
    relationships:
      - { to: Account, cardinality: "1:1", direction: calculada a partir da conta, do cadastro e da recusa }

  - name: Position
    description: Quantidade de um token que a pessoa ainda tem, só para leitura.
    storage: não é guardada; vem do ledger do próprio modo
    attributes:
      - { name: mint, type: text, required: true }
      - { name: symbol, type: text, required: false, constraints: ausente quando desconhecido }
      - { name: quantity, type: decimal exato em texto, required: true, constraints: maior que zero }
    constraints:
      - Uma lista é sempre de um modo só, PAPER ou REAL (BR6.1)
    relationships:
      - { to: Bot, cardinality: "N:1", direction: na leitura por bot; a da carteira soma os bots REAL }

  - name: RealOrder
    description: Ordem REAL de hoje. Ganha um motivo de cancelamento.
    storage: persistente
    attributes:
      - { name: side, type: enum, required: true, constraints: BUY ou SELL }
      - { name: failureCode, type: enum, required: false, constraints: "ganha ACCOUNT_RESTRICTED" }
    constraints:
      - ACCOUNT_RESTRICTED só aparece em compra (BR5.6)
    relationships:
      - { to: Account, cardinality: "N:1", direction: a ordem é da conta }
```

## Resumo

| Entidade | O que muda |
|---|---|
| Recusa do cadastro | nova; só o motivo e a hora |
| Cadastro | passa a nascer também para quem já tem conta |
| Situação da conta | nova; calculada |
| Posição | leitura nova, por bot e da carteira REAL |
| Ordem REAL e recusa da barreira | ganham o motivo "conta com restrição" |
