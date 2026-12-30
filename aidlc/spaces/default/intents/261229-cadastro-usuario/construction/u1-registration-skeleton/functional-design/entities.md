# Entidades: U1 `u1-registration-skeleton`

Fontes: `unit-of-work.md`, `components.md`, `contract-summary.md` (C1, C7, C8, C11, C12, C13), `requirements.md`, `stories.md` e as respostas de `functional-design-questions.md`.

```yaml
entities:
  - name: UserRegistration
    description: Cadastro de uma pessoa. Dado pessoal. Uma linha por conta.
    storage: persistente
    attributes:
      - { name: accountId, type: uuid, required: true, unique: true, references: Account }
      - { name: tenantId, type: uuid, required: true, constraints: o da conta }
      - { name: fullName, type: text, required: true, max: 120, constraints: como digitado, sem os espaços das pontas (BR1.2) }
      - { name: email, type: text, required: true, max: 254, constraints: já normalizado (BR1.3) }
      - { name: country, type: text, required: true, constraints: código ISO 3166-1 de duas letras (BR1.4) }
      - { name: birthDate, type: date, required: true }
      - { name: cpfEncrypted, type: binary, required: false, constraints: cifrado e autenticado (BR3.1) }
      - { name: cpfKeyVersion, type: integer, required: false, min: 1 }
      - { name: cpfFingerprint, type: text, required: false, unique: true, constraints: marca calculada com chave própria (BR3.2) }
      - { name: version, type: integer, required: true, default: 1, min: 1, constraints: sobe a cada mudança; a U6 usa }
      - { name: createdAt, type: instant, required: true, constraints: UTC, do relógio injetável }
      - { name: updatedAt, type: instant, required: true, constraints: igual a createdAt na criação }
    constraints:
      - Os três atributos do CPF existem juntos ou nenhum existe
      - O armazenamento garante uma cpfFingerprint por cadastro; a aplicação sozinha não basta
      - Na criação, country BR exige CPF e outro país proíbe. O armazenamento não impõe isso, porque quem muda do Brasil para outro país guarda o CPF (FR5.3)
      - O e-mail pode se repetir entre contas (Q4)
      - A conta pode existir sem cadastro
    relationships:
      - { to: Account, cardinality: 1:1, direction: o cadastro aponta para a conta }

  - name: Invite
    description: Convite que já existe. Ganha um atributo.
    storage: persistente
    attributes:
      - { name: email, type: text, required: false, max: 254, constraints: "atributo novo; normalizado; vazio nos convites antigos e nos emitidos pela versão anterior" }
    constraints:
      - Um convite usado não tem e-mail (BR4.7)
      - O e-mail nunca sai na resposta pública do convite
    relationships:
      - { to: Account, cardinality: "0..1:1", direction: o convite usado aponta para a conta, como hoje }

  - name: RegistrationInput
    description: O que a pessoa enviou. Existe só durante a requisição.
    storage: só na memória da requisição
    attributes:
      - { name: fullName, type: text, required: true }
      - { name: email, type: text, required: true }
      - { name: country, type: text, required: true }
      - { name: birthDate, type: text, required: true, constraints: ano-mês-dia }
      - { name: cpf, type: text, required: false, constraints: com ou sem pontuação }
    constraints:
      - O texto padrão do objeto não mostra nenhum valor
      - Nunca é gravado, registrado em log nem devolvido
    relationships: []

  - name: Cpf
    description: CPF válido, com 11 dígitos.
    storage: só na memória da requisição
    attributes:
      - { name: digits, type: text, required: true, constraints: 11 dígitos conferidos (BR1.6) }
    constraints:
      - O texto padrão sai mascarado
      - Só a peça da cifra lê os dígitos
    relationships: []

  - name: RegistrationSettings
    description: Configuração do cadastro, lida na subida da API.
    storage: configuração
    attributes:
      - { name: enabled, type: boolean, required: true, default: false }
      - { name: cpfKey, type: segredo, required: "quando enabled", constraints: 32 bytes }
      - { name: cpfFingerprintKey, type: segredo, required: "quando enabled", constraints: 32 bytes ou mais }
      - { name: requestMarkKey, type: segredo, required: true, constraints: 32 bytes ou mais }
      - { name: checkLimitPerMinute, type: integer, required: true, default: 10, min: 1 }
      - { name: createLimitPerHour, type: integer, required: true, default: 5, min: 1 }
    constraints:
      - As três chaves são diferentes entre si
      - Um valor inválido impede a subida, com o nome do que falta e sem o valor
    relationships: []

  - name: AttemptWindow
    description: Contagem de tentativas recentes. Há uma por IP na conferência e uma por convite na criação.
    storage: só na memória do processo da API
    attributes:
      - { name: source, type: text, required: true, unique: true, constraints: "IP, como nos limites de hoje, ou o identificador do convite" }
      - { name: attempts, type: lista de instant, required: true, constraints: só os do período do limite }
    constraints:
      - No máximo 10.000 janelas de cada tipo; ao passar disso, sai a de tentativa mais antiga
      - Nunca vai para disco, log, métrica ou resposta
    relationships: []

  - name: DataSubjectRequest
    description: Pedido sobre os dados, que já existe. A exclusão da conta passa a apagar os textos livres dele.
    storage: persistente
    attributes:
      - { name: details, type: text, required: true, constraints: "vira o texto fixo de pedido apagado (BR5.3)" }
      - { name: response, type: text, required: false, constraints: "vira o texto fixo quando existia; a resposta padrão da exclusão fica" }
      - { name: refusalReason, type: text, required: "quando recusado", constraints: vira o texto fixo quando existia }
      - { name: contact, type: text, required: "quando feito por e-mail", constraints: "vira o texto fixo (BR5.4)" }
    constraints:
      - Tipo, situação e datas não mudam
    relationships:
      - { to: Account, cardinality: "N:0..1", direction: o pedido aponta para a conta, como hoje }

  - name: RegistrationForm
    description: O que está digitado na tela de entrada.
    storage: só na memória da página
    attributes:
      - { name: values, type: objeto, required: true, constraints: os campos de RegistrationInput }
      - { name: step, type: enum, required: true, allowed: [dados, aceites], default: dados }
      - { name: fieldErrors, type: lista, required: true, constraints: nome do campo e texto }
    constraints:
      - Some ao recarregar, ao sair, quando o convite deixa de valer e quando a conta é criada
      - Nunca vai para armazenamento do navegador, cookie ou endereço
    relationships: []
```

## Resumo

A única tabela nova é a do cadastro, ligada à conta. O convite ganha um e-mail opcional. O pedido sobre os dados não ganha atributo: só passa a ter os textos apagados na exclusão. O resto vive na memória ou na configuração.
