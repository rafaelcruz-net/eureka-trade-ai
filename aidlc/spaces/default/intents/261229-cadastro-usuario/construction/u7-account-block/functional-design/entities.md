# Entidades: U7 `u7-account-block`

Fontes: `components.md`, `contract-summary.md` (C6, C9, C10, C12), `requirements.md`, `stories.md` e as respostas de `functional-design-questions.md`.

Uma entidade guardada nova: o bloqueio. As demais já existem.

```yaml
entities:
  - name: AccountBlock
    description: O bloqueio em vigor de uma conta de convidado. Existe enquanto a conta está bloqueada.
    storage: persistente
    attributes:
      - { name: userId, type: uuid, required: true, unique: true, references: Account }
      - { name: tenantId, type: uuid, required: true, references: Tenant }
      - { name: reason, type: text, required: true, constraints: 1 a 500 caracteres depois de cortar os espaços das pontas; sem CPF válido }
      - { name: adminId, type: uuid, required: true, references: Account, constraints: quem bloqueou }
      - { name: blockedAt, type: instant, required: true, constraints: UTC }
    constraints:
      - No máximo um por conta (BR1.4)
      - Nunca muda; nasce no bloqueio e some no desbloqueio ou na exclusão da conta (BR2.2, BR5.1)
      - Só de conta de convidado em uso (BR1.2)
    relationships:
      - { to: Account, cardinality: "0..1:1", direction: o bloqueio aponta para a conta }

  - name: AccountStanding
    description: A situação da conta, da U4. Aqui passa a poder ser BLOCKED.
    storage: não é guardada; calculada a cada leitura
    attributes:
      - { name: state, type: enum, required: true, constraints: "ACTIVE, REGISTRATION_PENDING, REGISTRATION_REFUSED ou BLOCKED" }
      - { name: refusalReason, type: enum, required: false, constraints: só em REGISTRATION_REFUSED }
    constraints:
      - BLOCKED vale antes de qualquer outra (BR3.1)
      - Não traz o motivo do bloqueio (BR3.5)
    relationships:
      - { to: AccountBlock, cardinality: "1:0..1", direction: lida do bloqueio }

  - name: AdminActionReason
    description: O motivo de uma ação do admin, criado na U6. A U7 grava a ação ACCOUNT_UNBLOCKED.
    storage: persistente
    attributes:
      - { name: action, type: enum, required: true, constraints: "REGISTRATION_CORRECTED ou ACCOUNT_UNBLOCKED" }
    constraints:
      - Nenhum atributo novo; fica enquanto a conta existe (BR2.3, BR5.1)
    relationships:
      - { to: Account, cardinality: "N:1", direction: o motivo aponta para a conta alcançada }

  - name: Bot
    description: O bot da pessoa. Nenhum atributo novo; o desbloqueio acrescenta um motivo de pausa que já existe.
    storage: persistente
    attributes:
      - { name: state, type: enum, required: true, constraints: os estados de hoje }
      - { name: pauseReasons, type: conjunto de enum, required: false, constraints: ganha ADMIN_RELEASED no desbloqueio }
    constraints:
      - Só a própria pessoa tira ADMIN_RELEASED, ao retomar o bot (BR2.5)
    relationships:
      - { to: Account, cardinality: "N:1", direction: o bot aponta para o dono }
```

## Resumo

| Entidade | O que muda |
|---|---|
| Bloqueio | nova; existe só enquanto a conta está bloqueada |
| Situação da conta | ganha "bloqueada", que vale antes das outras |
| Motivo de uma ação do admin | passa a guardar também o do desbloqueio |
| Bot | pausa na volta, com um motivo que já existe |
