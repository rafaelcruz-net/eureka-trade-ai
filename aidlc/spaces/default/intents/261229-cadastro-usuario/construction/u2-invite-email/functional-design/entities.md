# Entidades: U2 `u2-invite-email`

Fontes: `unit-of-work.md`, `components.md`, `contract-summary.md` (C5, C7, C12), `requirements.md`, `stories.md` e as respostas de `functional-design-questions.md`.

Nenhuma entidade nem atributo guardado novo. O e-mail do convite já existe desde a U1; esta parte o preenche e o apaga.

```yaml
entities:
  - name: Invite
    description: Convite de uso único. O e-mail é dado pessoal.
    storage: persistente
    attributes:
      - { name: inviteId, type: uuid, required: true, unique: true }
      - { name: tenantId, type: uuid, required: true, references: Tenant }
      - { name: status, type: enum, required: true, constraints: "guardado: PENDING, USED ou REVOKED; EXPIRED é calculado" }
      - { name: expiresAt, type: instant, required: true, constraints: UTC }
      - { name: email, type: text, required: false, max: 254, constraints: normalizado pela regra única da U1 }
    constraints:
      - O e-mail só é mostrado enquanto o convite está aberto. O usado e o revogado não o guardam; o vencido o guarda até a limpeza (BR3.1 a BR3.3)
      - O e-mail pode se repetir entre convites
      - Um convite emitido com o cadastro desligado não tem e-mail (BR1.4)
    relationships:
      - { to: Tenant, cardinality: "N:1", direction: o convite aponta para o tenant }

  - name: WaitlistRequest
    description: Pedido de convite feito no site. Não muda.
    storage: persistente
    attributes:
      - { name: requestId, type: uuid, required: true, unique: true }
      - { name: email, type: text, required: true, unique: true, max: 254, constraints: já normalizado }
    constraints:
      - O pedido some na mesma transação em que o convite nasce (BR2.1)
    relationships:
      - { to: Invite, cardinality: "0..1:0..1", direction: o e-mail passa do pedido para o convite; nada liga os dois depois }

  - name: IssueInviteInput
    description: O que o admin enviou na emissão direta. Existe só durante a requisição.
    storage: só na memória da requisição
    attributes:
      - { name: tenantId, type: uuid, required: true }
      - { name: expiresAt, type: instant, required: true }
      - { name: email, type: text, required: false, constraints: obrigatório com o cadastro ligado (BR1.1) }
    constraints:
      - O texto padrão do objeto não mostra o e-mail
    relationships: []

  - name: InviteListPage
    description: Uma página da lista de convites.
    storage: não é guardada
    attributes:
      - { name: items, type: lista de convites, required: true, constraints: e-mail só nos abertos }
      - { name: registrationRequired, type: boolean, required: true, constraints: "atributo novo; diz se o cadastro está ligado [Q3]" }
    constraints: []
    relationships:
      - { to: Invite, cardinality: "1:N", direction: a página lista convites }
```

## Resumo

| Entidade | O que muda |
|---|---|
| Convite | ganha o e-mail na emissão e o perde ao terminar |
| Pedido da lista de espera | nada; entrega o e-mail ao convite antes de sumir |
| Entrada da emissão direta | ganha o e-mail |
| Página da lista | diz se o cadastro está ligado |
