# Regras de negócio: U2 `u2-legal-texts`

Fontes: `requirements.md` (FR6), `stories.md` (US6.1), `contract-summary.md` (C9), `bolt-plan.md` (B2) e as respostas de `functional-design-questions.md` ([Q1] a [Q3]).

```yaml
rules:
  # BR1 Texto da política
  - id: BR1.1
    statement: "A v5 declara o pedido de convite."
    category: policy
    applies_to: LegalTextVersion
    trigger: "leitura da política v5"
    logic: "A política diz que o dado é o e-mail e o horário do pedido; que o uso é só mandar o convite, pela caixa de e-mail do fundador; que a mensagem enviada fica nessa caixa e no provedor dela; que a guarda na lista é de 90 dias ou até o convite ser emitido, o que vier primeiro; e que a pessoa pode pedir o apagamento antes, pelo e-mail do encarregado."
    violation: "teste de conteúdo falha"
    source: [FR6.1]
  - id: BR1.2
    statement: "A v5 declara a contagem de visitas sem prometer mais do que ela cumpre."
    category: policy
    applies_to: LegalTextVersion
    trigger: "leitura da política v5"
    logic: "A política diz que só o total de cada dia é guardado e que a contagem não usa cookie, não guarda o IP e não identifica quem visitou. A frase fala da contagem, não do serviço inteiro."
    violation: "teste de conteúdo falha"
    source: [FR6.1, Q3]
  - id: BR1.3
    statement: "A v5 declara os registros de acesso com o IP."
    category: policy
    applies_to: LegalTextVersion
    trigger: "leitura da política v5"
    logic: "A política diz que os registros de acesso dos servidores e da rede guardam o IP, o horário, o endereço chamado e a identificação do navegador por até 90 dias, só para segurança, inclusive nas chamadas feitas pelo site. SE uma frase da v5 diz que o IP não é gravado em disco, ENTÃO o texto está errado."
    violation: "teste de conteúdo falha"
    source: [FR6.1, Q3]
  - id: BR1.4
    statement: "A v5 declara o prazo nas cópias de segurança."
    category: policy
    applies_to: LegalTextVersion
    trigger: "leitura da política v5"
    logic: "A política diz que o e-mail apagado da lista ainda pode ficar até 30 dias nas cópias do banco."
    violation: "teste de conteúdo falha"
    source: [FR6.1]
  - id: BR1.5
    statement: "A v5 não fala em limite por e-mail."
    category: policy
    applies_to: LegalTextVersion
    trigger: "leitura da política v5"
    logic: "A política cita só o limite por IP, na memória e por pouco tempo."
    violation: "teste de conteúdo falha"
    source: [FR6.1]
  - id: BR1.6
    statement: "Só a política muda da v4 para a v5."
    category: constraint
    applies_to: LegalTextVersion
    trigger: "criação da v5"
    logic: "Os termos, o resumo dos termos e o aviso de risco da v5 são iguais aos da v4. Na política, tudo que não está em \"Texto da v5\" de functional-spec.md é igual à v4."
    violation: "teste que compara as duas versões falha"
    source: [FR6.1]
  - id: BR1.7
    statement: "O resumo da política continua com no máximo 7 itens."
    category: validation
    applies_to: LegalTextVersion
    trigger: "partida da API"
    logic: "O resumo da v4 já tem 7 itens. A frase do pedido de convite entra no fim do item sobre os dados guardados, sem item novo."
    violation: "a API não inicia"
    source: [FR6.1]
  # BR2 Versão
  - id: BR2.1
    statement: "O texto novo é uma v5, e as versões anteriores não mudam."
    category: constraint
    applies_to: LegalTextVersion
    trigger: "criação da v5"
    logic: "O texto entra como versão nova. Os textos e as tabelas da v1 à v4 ficam iguais, mesmo que o advogado confirme antes de 2027-01-01."
    violation: "teste das versões anteriores falha"
    source: [FR6.2, Q2]
  - id: BR2.2
    statement: "A v5 em preparação nunca aparece nem vale."
    category: policy
    applies_to: LegalTextVersion
    trigger: "partida da API"
    logic: "SE a versão não tem revisão registrada, ENTÃO ela é ignorada com o motivo \"não revisada\", não aparece no histórico nem nas páginas e não pode ser aceita, mesmo depois da data dela. A v3 e depois a v4 continuam valendo nas datas de hoje."
    violation: "teste de ativação falha"
    source: [FR6.2, Q2]
  - id: BR2.3
    statement: "A v5 só passa a valer depois da confirmação do advogado."
    category: policy
    applies_to: LegalTextVersion
    trigger: "confirmação do advogado, informada pelo fundador"
    logic: "SE o advogado confirmou o texto e o fundador deu a data, ENTÃO vale o fluxo F3. SENÃO nada muda. A confirmação do rascunho anterior não vale para as quatro correções."
    violation: "a v5 continua ignorada"
    source: [FR6.2, FR6.4, Q1]
  - id: BR2.4
    statement: "A v5 em vigor exige novo aceite."
    category: policy
    applies_to: LegalTextVersion
    trigger: "v5 em vigor"
    logic: "Quem aceitou só uma versão anterior aceita a v5 antes de usar o app, com as exceções de hoje (ver a carteira do bot e sacar)."
    violation: "403 TERMS_REACCEPTANCE_REQUIRED, como hoje"
    source: [FR6.2]
  - id: BR2.5
    statement: "A versão que o REAL exige acompanha a versão em vigor."
    category: constraint
    applies_to: LegalTextVersion
    trigger: "v5 em vigor"
    logic: "O REAL confere o aceite de uma versão exata, hoje a v4. SE a v5 passa a valer, ENTÃO a exigência passa a ser a v5, na mesma implantação que põe a v5 em vigor. Antes dela, o REAL recusaria todos, porque a v5 ainda não pode ser aceita; depois, recusaria quem só pôde aceitar a v5. O saque não depende disso."
    violation: "o REAL recusa quem não aceitou a versão exigida"
    source: [FR6.2]
  - id: BR2.6
    statement: "Uma versão só entra em vigor numa partida da API."
    category: constraint
    applies_to: LegalTextVersion
    trigger: "partida da API"
    logic: "A API escolhe a versão na partida e não a troca enquanto roda. A v5 é implantada quando a data dela já chegou, então vale assim que a API nova parte. SE a data chega com a API no ar, ENTÃO nada muda até a próxima partida; isso vale também para a v4 em 2027-01-01."
    violation: "a versão anterior continua valendo até a API reiniciar"
    source: [FR6.2]
  # BR3 Retenção
  - id: BR3.1
    statement: "A linha do pedido de convite vale a partir da v5."
    category: constraint
    applies_to: RetentionRule
    trigger: "leitura do catálogo"
    logic: "SE a versão é a v5 ou posterior, ENTÃO a tabela tem 23 linhas, com a do pedido no fim; SENÃO tem as 22 de hoje."
    violation: "teste de conformidade falha"
    source: [FR6.1]
  - id: BR3.2
    statement: "A tabela de cada versão é igual ao catálogo daquela versão."
    category: constraint
    applies_to: LegalTextVersion
    trigger: "teste de conformidade"
    logic: "Linha por linha e na mesma ordem, a tabela da v4 é igual às 22 regras dela, e a da v5, às 23. A v2 e a v3 continuam como hoje."
    violation: "teste de conformidade falha"
    source: [FR6.1]
  - id: BR3.3
    statement: "O app mostra a tabela da versão em vigor."
    category: policy
    applies_to: RetentionRule
    trigger: "abertura da página da política"
    logic: "A API escolhe a versão em vigor na partida e, na mesma hora, monta o texto e a tabela dela. Com a v3 ou a v4 em vigor, a linha do pedido de convite não aparece. Hoje a tabela exibida ignora a versão, e a linha apareceria antes da hora."
    violation: "teste da tabela exibida falha"
    source: [FR6.1, FR6.2]
  - id: BR3.4
    statement: "Nenhuma linha fica esperando a próxima versão."
    category: constraint
    applies_to: RetentionRule
    trigger: "teste do catálogo"
    logic: "Depois da U2, a lista de linhas sem versão definida é vazia."
    violation: "teste do catálogo falha"
    source: [FR6.1]
  # BR4 Entrega
  - id: BR4.1
    statement: "O advogado recebe só o que precisa confirmar, com o texto completo."
    category: policy
    applies_to: LegalTextVersion
    trigger: "fim do desenho da U2"
    logic: "texto-para-o-advogado.md traz as quatro correções, o motivo de cada uma e o texto completo do que muda. O texto da v5 é igual a ele."
    violation: "o fundador não tem o que enviar"
    source: [FR6.1]
  - id: BR4.2
    statement: "A frase do formulário leva à política do app."
    category: policy
    applies_to: LegalTextVersion
    trigger: "uso do link no site"
    logic: "A frase aprovada é a que a U1 já usa, com o link para a página da política no app. A U2 não muda o site."
    violation: "teste da U1 falha"
    source: [FR6.3]
  - id: BR4.3
    statement: "O pedido de convite só é ligado com a v5 em vigor."
    category: policy
    applies_to: LegalTextVersion
    trigger: "publicação do site"
    logic: "SE a v5 não está em vigor, ENTÃO o pedido de convite continua desligado e o site não é publicado. A lista de condições de `apps/site/README.md`, escrita na U1, passa a citar a v5."
    violation: "publicação não sai"
    source: [FR6.4]
```

## Resumo

| Regra | O que diz | Origem |
|---|---|---|
| BR1.1 | A v5 declara o pedido de convite. | FR6.1 |
| BR1.2 | A v5 declara a contagem de visitas sem prometer mais do que ela cumpre. | FR6.1, Q3 |
| BR1.3 | A v5 declara os registros de acesso com o IP. | FR6.1, Q3 |
| BR1.4 | A v5 declara o prazo nas cópias de segurança. | FR6.1 |
| BR1.5 | A v5 não fala em limite por e-mail. | FR6.1 |
| BR1.6 | Só a política muda da v4 para a v5. | FR6.1 |
| BR1.7 | O resumo da política continua com no máximo 7 itens. | FR6.1 |
| BR2.1 | O texto novo é uma v5, e as versões anteriores não mudam. | FR6.2, Q2 |
| BR2.2 | A v5 em preparação nunca aparece nem vale. | FR6.2, Q2 |
| BR2.3 | A v5 só passa a valer depois da confirmação do advogado. | FR6.2, FR6.4, Q1 |
| BR2.4 | A v5 em vigor exige novo aceite. | FR6.2 |
| BR2.5 | A versão que o REAL exige acompanha a versão em vigor. | FR6.2 |
| BR2.6 | Uma versão só entra em vigor numa partida da API. | FR6.2 |
| BR3.1 | A linha do pedido de convite vale a partir da v5. | FR6.1 |
| BR3.2 | A tabela de cada versão é igual ao catálogo daquela versão. | FR6.1 |
| BR3.3 | O app mostra a tabela da versão em vigor. | FR6.1, FR6.2 |
| BR3.4 | Nenhuma linha fica esperando a próxima versão. | FR6.1 |
| BR4.1 | O advogado recebe só o que precisa confirmar, com o texto completo. | FR6.1 |
| BR4.2 | A frase do formulário leva à política do app. | FR6.3 |
| BR4.3 | O pedido de convite só é ligado com a v5 em vigor. | FR6.4 |
