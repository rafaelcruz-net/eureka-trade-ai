# Entidades: U6 `u6-registration-care`

Fontes: `components.md`, `contract-summary.md` (C3, C6, C8, C12), `requirements.md`, `stories.md` e as respostas de `functional-design-questions.md`.

Uma entidade guardada nova: o motivo de uma ação do admin. As demais já existem ou são só leitura.

```yaml
entities:
  - name: UserRegistration
    description: O cadastro, criado na U1. Aqui passa a poder mudar. Nenhum atributo novo.
    storage: persistente
    attributes:
      - { name: userId, type: uuid, required: true, unique: true, references: Account }
      - { name: fullName, type: text, required: true, constraints: regras da U1 }
      - { name: email, type: text, required: true, constraints: regras da U1; pode repetir em outra conta }
      - { name: country, type: text, required: true, constraints: código ISO 3166-1 de duas letras }
      - { name: birthDate, type: date, required: true, constraints: só o admin muda }
      - { name: cpf, type: texto cifrado, required: false, constraints: cifra, versão da chave e marca nascem e mudam juntas }
      - { name: version, type: integer, required: true, constraints: começa em 1 e sobe 1 a cada mudança gravada }
      - { name: updatedAt, type: instant, required: true, constraints: UTC }
    constraints:
      - Uma mudança só é gravada sobre a versão lida (BR1.3)
      - Um CPF em no máximo uma conta (BR1.5, BR3.4)
      - Sem CPF só quando mora fora do Brasil (BR1.4, BR3.3)
      - Um CPF guardado nunca é apagado por mudança de país (BR1.4)
    relationships:
      - { to: Account, cardinality: "0..1:1", direction: o cadastro aponta para a conta }

  - name: AdminActionReason
    description: O motivo que o admin escreveu ao corrigir um cadastro ou, na U7, ao desbloquear uma conta.
    storage: persistente
    attributes:
      - { name: reasonId, type: uuid, required: true, unique: true }
      - { name: tenantId, type: uuid, required: true, references: Tenant }
      - { name: userId, type: uuid, required: true, references: Account, constraints: a conta alcançada }
      - { name: action, type: enum, required: true, constraints: "REGISTRATION_CORRECTED ou ACCOUNT_UNBLOCKED; a U6 grava só o primeiro" }
      - { name: reason, type: text, required: true, constraints: 1 a 500 caracteres depois de cortar os espaços das pontas }
      - { name: adminId, type: uuid, required: true, references: Account }
      - { name: createdAt, type: instant, required: true, constraints: UTC }
    constraints:
      - Só acrescenta; ninguém muda um motivo gravado (BR3.5)
      - Fica enquanto a conta existe e some com a exclusão dela (BR5.3)
    relationships:
      - { to: Account, cardinality: "N:1", direction: o motivo aponta para a conta alcançada }

  - name: UserRow
    description: Uma linha da tela Usuários.
    storage: não é guardada; vem de uma consulta só
    attributes:
      - { name: userId, type: uuid, required: true }
      - { name: walletAddress, type: text, required: true, constraints: inteiro, só para o admin }
      - { name: createdAt, type: instant, required: true, constraints: UTC }
      - { name: state, type: enum, required: true, constraints: "ACTIVE, REGISTRATION_PENDING ou REGISTRATION_REFUSED; BLOCKED entra na U7" }
      - { name: registration, type: objeto, required: false, constraints: "nome, e-mail, país, idade e CPF mascarado; ausente sem cadastro e com o cadastro desligado" }
    constraints:
      - Só contas de convidado em uso; excluída e de administrador não aparecem (BR4.1)
      - A idade é calculada no dia, em São Paulo (BR4.2)
    relationships:
      - { to: Account, cardinality: "1:1", direction: lida da conta }

  - name: RegistrationCopy
    description: O cadastro dentro da cópia dos dados que a pessoa recebe.
    storage: dentro da cópia guardada no pedido da pessoa
    attributes:
      - { name: fullName, type: text, required: true }
      - { name: email, type: text, required: true }
      - { name: country, type: text, required: true }
      - { name: birthDate, type: date, required: true }
      - { name: cpfMasked, type: text, required: false }
    constraints:
      - Três casos distintos na cópia - com cadastro, "não há cadastro" e cópia feita antes desta parte (BR5.1)
      - Sai das cópias guardadas quando a conta é excluída (BR5.2)
    relationships:
      - { to: DataSubjectRequest, cardinality: "0..1:1", direction: a cópia fica no pedido }
```

## Resumo

| Entidade | O que muda |
|---|---|
| Cadastro | passa a mudar, com a versão conferida |
| Motivo de uma ação do admin | nova; guardada enquanto a conta existe |
| Linha de usuário | nova; só leitura |
| Cadastro na cópia dos dados | novo; dentro do pedido que já existe |
