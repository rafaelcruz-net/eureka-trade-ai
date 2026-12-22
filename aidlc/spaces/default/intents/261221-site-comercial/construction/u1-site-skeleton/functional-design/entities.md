# Entidades: U1 `u1-site-skeleton`

Fontes: `unit-of-work.md`, `components.md`, `contract-summary.md` (C1, C5, C7, C8, C9), `requirements.md`, `stories.md` e as respostas de `functional-design-questions.md`.

```yaml
entities:
  - name: InviteRequest
    description: Pedido de convite feito no site por quem ainda não tem conta. É dado pessoal.
    storage: persistente
    attributes:
      - { name: requestId, type: uuid, required: true, unique: true, constraints: gerado pela API; não deriva do e-mail }
      - { name: normalizedEmail, type: text, required: true, unique: true, max: 254, constraints: já normalizado (BR1.2); o tamanho é conferido depois de normalizar }
      - { name: requestedAt, type: instant, required: true, constraints: UTC, do relógio injetável }
    constraints:
      - Existe no máximo um InviteRequest por normalizedEmail, garantido pelo armazenamento, não só pela aplicação
      - Nenhum outro atributo (IP, navegador, chave de repetição) é guardado
      - Não muda depois de criado; só é apagado
    relationships:
      - { to: InviteRequestDailyTotal, cardinality: N:1, direction: criar um pedido soma 1 no total do dia UTC de requestedAt; não há referência guardada }

  - name: InviteRequestDailyTotal
    description: Quantos pedidos novos chegaram em cada dia UTC. Não é dado pessoal.
    storage: persistente
    attributes:
      - { name: day, type: date, required: true, unique: true, constraints: dia em UTC }
      - { name: newRequests, type: integer, required: true, default: 0, min: 0 }
    constraints:
      - Só cresce; apagar um pedido não diminui o total
      - Dia sem pedido novo não tem linha
    relationships: []

  - name: IpAttemptWindow
    description: Contagem de tentativas recentes por IP, usada no limite contra abuso.
    storage: só na memória do processo da API; some quando ele reinicia
    attributes:
      - { name: source, type: text, required: true, unique: true, constraints: "IPv4 inteiro ou o bloco /64 do IPv6 de quem chama" }
      - { name: attempts, type: lista de instant, required: true, constraints: só os instantes do último minuto }
    constraints:
      - Uma janela sem tentativa no último minuto é descartada
      - No máximo 10.000 janelas; ao passar disso, sai a de tentativa mais antiga
      - Nunca vai para disco, log, métrica ou resposta
    relationships: []

  - name: WaitlistSettings
    description: Configuração do pedido de convite, lida na partida da API.
    storage: configuração
    attributes:
      - { name: enabled, type: boolean, required: true, default: false }
      - { name: siteOrigin, type: origin, required: true, default: endereço local do site, constraints: uma única origem; vale com a trava ligada ou desligada }
      - { name: ipLimitPerMinute, type: integer, required: true, default: 5, min: 1 }
      - { name: retention, type: duration, required: true, default: 90 dias }
      - { name: purgeInterval, type: duration, required: true, default: 1 hora, max: 1 hora }
    constraints:
      - Um valor inválido impede a partida da API, com o nome do campo na mensagem
      - Os limiares dos alertas não ficam aqui; ficam só nas regras de alerta
    relationships: []

  - name: RetentionRule
    description: Linha existente do catálogo de retenção; ganha um atributo e uma linha nova.
    storage: código
    attributes:
      - { name: id, type: text, required: true, unique: true, constraints: "linha nova: WAITLIST_REQUEST" }
      - { name: order, type: integer, required: true, unique: true, constraints: "linha nova: 23, depois das 22 de hoje" }
      - { name: dataItem, type: text, required: true, constraints: "linha nova: Pedido de convite feito no site (e-mail e horário)" }
      - { name: purpose, type: text, required: true, constraints: "linha nova: Mandar o convite do beta" }
      - { name: period, type: prazo, required: true, constraints: "linha nova: 90 dias a partir da criação; texto: 90 dias, ou até o convite ser emitido" }
      - { name: endAction, type: text, required: true, constraints: "linha nova: Apagar" }
      - { name: enforcer, type: referência ao expurgo, required: true, constraints: "linha nova: waitlist-request-purge" }
      - { name: sinceTermsVersion, type: enum, required: true, allowed: [sempre, próxima versão, uma versão nomeada], default: sempre, constraints: "atributo novo; linha nova: próxima versão" }
    constraints:
      - As 22 linhas de hoje ficam com sinceTermsVersion igual a "sempre" e com o mesmo texto
    relationships: []

  - name: ContentSecurityPolicy
    description: Resultado do build do site; um arquivo só, lido por quem serve a página.
    storage: arquivo da saída do build
    attributes:
      - { name: policy, type: text, required: true }
      - { name: scriptHashes, type: lista de hash SHA-256, required: true }
      - { name: apiOrigin, type: origin, required: true }
      - { name: buildSha, type: text, required: true }
    constraints:
      - Cada script inline da saída tem o hash na lista, e cada hash da lista corresponde a um script da saída
    relationships: []

  - name: ThemeChoice
    description: Tema escolhido no aparelho do visitante.
    storage: armazenamento local do navegador, na origem do site
    attributes:
      - { name: value, type: enum, required: false, allowed: [light, dark], default: light }
    constraints:
      - Nunca é enviado a servidor algum
      - O app tem a própria escolha, noutra origem; uma não altera a outra
    relationships: []
```

## Resumo

- Só duas entidades vão para o banco: o pedido, que tem o e-mail e sai na primeira limpeza depois de completar 90 dias (de hora em hora), e o total por dia, que não tem dado pessoal e fica.
- As tentativas por IP ficam só na memória, por no máximo um minuto. Não há contagem por e-mail.
- A chave de repetição não é entidade: ela é exigida e conferida, e nunca guardada.
- O catálogo de retenção ganha a linha do pedido e o atributo que diz a partir de qual versão dos textos cada linha vale.
