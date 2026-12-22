# Especificação funcional: U2 `u2-legal-texts`

Fontes: `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md` (US6.1), `requirements.md` (FR6.1 a FR6.4), `components.md`, `contract-summary.md` (C9) e `functional-design-questions.md`.

História: US6.1. A US6.2 (ligar o pedido só com a política aprovada) é da U1; a U2 só acrescenta à lista de condições dela que a versão exigida é a v5.

Este arquivo manda nos fluxos, nos estados e no texto da v5. A forma dos dados está em `entities.md`, e as decisões, em `rules.md`.

## Situação de partida

- A v4 foi aprovada em 2026-12-21, sem o pedido de convite, e vale a partir de 2027-01-01. Até lá vale a v3.
- O advogado aprovou o rascunho do pedido de convite como estava [Q1]. Quatro pontos dele não correspondem ao sistema ou faltavam: o limite por e-mail, que não existe mais; o IP "não gravado em disco"; as cópias de segurança; e a mensagem do convite, que fica na caixa de e-mail do fundador.
- A API escolhe a versão em vigor só na partida (BR2.6). Para a v4 valer em 2027-01-01, a API precisa partir nessa data ou depois. Hoje não há ambiente na nuvem no ar, então a primeira implantação já resolve isso.
- O texto corrigido entra como v5 em preparação [Q2] e diz que os registros de acesso guardam o IP [Q3].

## Texto da v5

O texto exato está em `texto-para-o-advogado.md`, na seção "Texto completo do que muda na política". A marca **[confirmar]** é só para o advogado e não entra na v5. Posição de cada trecho na política da v4:

| Seção | O que muda |
|---|---|
| Resumo | A frase do pedido entra no fim do item 3, "Guardamos o endereço público da carteira..." (BR1.7) |
| Dados que tratamos e finalidade | Três parágrafos novos (pedido, contagem, registros de acesso) antes de "Registros de segurança e trilha de auditoria" |
| Base legal | Dois parágrafos novos no fim (pedido e registros de acesso) |
| Retenção | Cinco parágrafos novos no fim: 90 dias, cópias de segurança, mensagem do convite, limite por IP, registros de acesso |
| Compartilhamento | A frase da AWS é trocada, e entra o provedor da caixa de e-mail do fundador |
| Tabela de retenção | A linha 23, com o mesmo texto do catálogo |
| Armazenamento no navegador | O parágrafo da escolha do tema é trocado |

O resto da política e os outros textos são iguais aos da v4 (BR1.6).

## Fluxos

### F1. Iniciar a API com a v5 em preparação

1. A API lê todas as versões e confere a forma de cada uma, inclusive a v5. Uma v5 malformada impede a partida.
2. A v5 não tem revisão registrada, então é ignorada com o motivo "não revisada" (BR2.2).
3. A versão marcada continua a v4. Antes de 2027-01-01 vale a v3; a partir dessa data, a v4.

### F2. Mostrar a política

1. A pessoa abre a página da política no app.
2. A API responde com o texto da versão em vigor.
3. O texto e a tabela de retenção foram montados juntos na partida, para a mesma versão (BR3.3).
4. A Identity diz à Privacy qual é a versão em vigor, e a Privacy devolve as linhas que valem para ela. Hoje a Privacy devolve as linhas sem saber a versão.

### F3. Pôr a v5 em vigor

Este fluxo não acontece na U2. Ele é uma mudança pequena, feita quando o advogado confirmar (BR2.3):

1. O fundador informa a confirmação e a data em que a v5 passa a valer, posterior à da v4.
2. Numa só mudança: a v5 recebe a revisão e a data; a marca de versão atual passa da v4 para a v5; a versão exigida pelo REAL passa a ser a v5; os testes que fixam a versão atual passam a esperar a v5. Os textos da v4 não mudam.
3. A implantação acontece na data da v5 ou depois dela, nunca antes (BR2.6). A API nova parte já com a v5 em vigor.
4. O fundador confere na página da política que a versão mostrada é a v5. Durante a troca, a API antiga e a nova convivem por alguns minutos, e cada uma mostra a versão dela.
5. O app pede o novo aceite (BR2.4), e o REAL exige a v5 (BR2.5). O saque continua disponível.
6. Só depois da conferência do passo 4 o pedido de convite pode ser ligado, numa implantação própria, e o site, publicado (BR4.3).

Se a implantação voltar para a versão anterior, a v4 volta a valer junto com a exigência dela no REAL, e o pedido de convite é desligado antes.

Se o advogado pedir outra mudança, ela é feita na v5, que ainda não foi aprovada nem publicada, e o passo 1 recomeça.

## Estados da versão

```mermaid
stateDiagram-v2
    [*] --> EmPreparacao: U2 cria a v5
    EmPreparacao --> EmPreparacao: advogado pede mudança
    EmPreparacao --> Aprovada: revisão e data registradas
    Aprovada --> EmVigor: a API parte na data ou depois
    EmVigor --> Anterior: outra versão entra em vigor
```

Em texto: a v5 nasce em preparação e pode ser corrigida; com a revisão registrada, fica aprovada e o texto não muda mais; na primeira partida da API na data ou depois dela, entra em vigor; quando outra versão entra em vigor, vira anterior.

| Estado | Aparece no app | Pode ser aceita | O texto pode mudar |
|---|---|---|---|
| Em preparação | não | não | sim |
| Aprovada, ainda não em vigor | não | não | não |
| Em vigor | sim | sim | não |
| Anterior | não na página, que mostra só a atual | não | não |

## Cenários de conferência

| Relógio na partida da API | Versão em vigor e exigida pelo REAL | Linhas na tabela exibida | v5 |
|---|---|---|---|
| 2026-12-22 | v3; o REAL exige a v4 e recusa todos, como hoje | 22 | ignorada, não revisada |
| 2027-01-01 | v4 | 22 | ignorada, não revisada |
| 2027-06-02, sem confirmação | v4 | 22 | ignorada, não revisada |
| Catálogo de teste com a v5 aprovada, um segundo antes da data dela | v4 | 22 | ignorada, data futura |
| Catálogo de teste com a v5 aprovada, na data dela | v5 | 23 | em vigor |

A última conferência usa também a API que partiu antes da data e continua no ar depois dela: a versão não muda até a próxima partida.

## Testes antigos que a mudança alcança

Mudam porque a regra muda, não para fazer um teste passar:

- o teste do catálogo de retenção, que hoje espera 22 linhas na v5 e o pedido na lista de espera;
- o teste de conformidade, que passa a conferir a v5 com 23 linhas e as comparações que usam "todas as linhas publicadas";
- os testes da fonte da tabela, na Identity e na Privacy, e o da página dos textos, porque a fonte passa a receber a versão.

Os testes que fixam a v4 como versão atual não mudam na U2; mudam no F3.

## Entidades (derivado de `entities.md`)

```mermaid
erDiagram
    LegalTextVersion }o--o{ RetentionRule : "tabela da versão"
    LegalTextVersion {
        text version
        boolean markedCurrent
        instant effectiveAt
        date legalReviewedAt
    }
    RetentionRule {
        text id
        text sinceTermsVersion
    }
```

Em texto: cada versão tem uma tabela de retenção, formada pelas regras que valem para ela.

## Regras (derivado de `rules.md`)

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

## O que as próximas Units recebem

- **Lista de condições**: a própria U2 muda as duas listas de `apps/site/README.md` para pedir a v5 em vigor.
- **U3**: emitir o convite apaga o pedido, como a política promete.
- **U5**: os registros de acesso das páginas do site (os da rede de entrega) ficam desligados ou sem o IP do visitante, porque a política só fala dos servidores e da rede. Ligá-los com o IP depois da v5 exigiria uma v6 com novo aceite. A lista de condições da publicação cita a v5 em vigor.
- **U6**: a contagem não usa cookie, não guarda o IP e não é cruzada com os registros de acesso.

## Mudanças em documentos anteriores

- `rascunho-politica-pedido-de-convite.md` passa a apontar para `texto-para-o-advogado.md`.
- O AC6.1.2 (entrar na v4 se a aprovação chegar antes de 2027-01-01) não se aplica: o fundador escolheu a v5 mesmo nesse caso [Q2].

## Suposições

- [assumption] O advogado não respondeu separadamente às perguntas do rascunho sobre base legal, provedor de e-mail e idade. A aprovação sem mudança é tratada como aceite do texto, e as três voltam no documento para ele.
- [assumption] A data 2027-06-01 da v5 é provisória e não tem efeito enquanto não houver revisão registrada.
