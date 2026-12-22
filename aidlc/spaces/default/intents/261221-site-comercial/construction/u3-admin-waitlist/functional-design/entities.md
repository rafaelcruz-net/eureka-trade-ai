# Entidades: U3 `u3-admin-waitlist`

Fontes: `unit-of-work.md`, `components.md`, `contract-summary.md` (C3, C5, C6), `requirements.md`, `stories.md` e as entidades da U1. A U3 não cria tabela nem muda as que existem.

```yaml
entities:
  - name: InviteRequest
    description: Pedido de convite feito no site (entidade da U1, sem mudança). É dado pessoal.
    storage: persistente, dono Waitlist
    attributes:
      - { name: requestId, type: uuid, required: true, unique: true }
      - { name: normalizedEmail, type: text, required: true, unique: true, max: 254 }
      - { name: requestedAt, type: instant, required: true, constraints: UTC }
    constraints:
      - Só é criado pela rota pública e só é apagado; nunca muda
    relationships:
      - { to: Invite, cardinality: "1:0..1", direction: "emitir o convite apaga o pedido; nenhuma referência fica guardada nas duas entidades" }

  - name: WaitlistItem
    description: Um pedido como a administração o vê.
    storage: nenhum; montado a cada leitura
    attributes:
      - { name: requestId, type: uuid, required: true }
      - { name: email, type: text, required: true, constraints: igual ao normalizedEmail; mostrado como texto (BR1.5) }
      - { name: requestedAt, type: instant, required: true }
      - { name: deleteBy, type: instant, required: true, constraints: requestedAt mais o prazo de guarda da configuração (90 dias) }
    constraints:
      - Um pedido que completou o prazo não aparece, mesmo antes da limpeza
    relationships:
      - { to: InviteRequest, cardinality: "1:1", direction: derivado de }

  - name: Invite
    description: Convite de uso único (entidade do Identity, sem mudança).
    storage: persistente, dono Identity
    attributes:
      - { name: inviteId, type: uuid, required: true, unique: true }
      - { name: tenantId, type: uuid, required: true, constraints: tenant ativo }
      - { name: expiresAt, type: instant, required: true, constraints: de 1 hora a 30 dias depois da emissão }
      - { name: status, type: enum, required: true, allowed: [PENDING, USED, EXPIRED, REVOKED] }
    constraints:
      - Nunca guarda o e-mail nem o identificador do pedido
      - O código completo só existe na primeira resposta da emissão
    relationships: []

  - name: AuditEvent
    description: Evento da trilha de auditoria (entidade do Audit); ganha duas ações.
    storage: persistente, dono Audit
    attributes:
      - { name: action, type: enum, required: true, allowed: [WAITLIST_REQUEST_INVITED, WAITLIST_REQUEST_DELETED], constraints: ações novas; as de hoje continuam }
      - { name: actor, type: administrador, required: true }
      - { name: target, type: text, required: true, constraints: o identificador do pedido }
      - { name: details, type: mapa, required: false, constraints: "só inviteId, e só em WAITLIST_REQUEST_INVITED" }
      - { name: occurredAt, type: instant, required: true }
    constraints:
      - Nenhum campo leva o e-mail nem o código do convite
    relationships: []
```

## Resumo

- **InviteRequest** e **Invite** já existem e não mudam. Emitir apaga o pedido e cria o convite; o convite não aponta para o pedido.
- **WaitlistItem** é só a forma da resposta: o pedido com a data em que ele será apagado.
- **AuditEvent** ganha duas ações. O registro da emissão guarda o identificador do pedido e o do convite, para o fundador conseguir ligar os dois depois. O identificador do pedido é sorteado e não leva ao e-mail, que já foi apagado.
