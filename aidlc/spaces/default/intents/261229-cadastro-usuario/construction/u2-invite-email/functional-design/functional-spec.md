# Especificação funcional: U2 `u2-invite-email`

Fontes: `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `contract-summary.md` (C5, C7, C12), `mockups.md` (telas 16 e 17), `interaction-spec.md` e `functional-design-questions.md`.

Histórias (`stories.md`): US1.1 e a parte dos convites em AC8.2.1.

Este arquivo manda nos fluxos e nos estados. A forma dos dados está em `entities.md`, e as decisões, em `rules.md`.

## Fluxos

### F1. Emitir direto

1. O admin abre "Emitir convite". A lista já disse se o cadastro está ligado. Se ela ainda carrega ou falhou, o diálogo abre sem o e-mail, e a primeira recusa o faz aparecer (BR5.2).
2. Ligado: o primeiro campo é o e-mail. Desligado: o formulário de hoje (BR5.1).
3. O admin envia. O navegador confere o e-mail, o tenant e a validade.
4. A API confere nesta ordem:

| Passo | Conferência | Recusa |
|---|---|---|
| a | Corpo e chave de repetição | `400`, como hoje |
| b | Mesma chave com outro corpo (BR4.2) | `409`, como hoje |
| c | E-mail enviado com o cadastro desligado (BR1.4) | `400` em `email` |
| d | E-mail ausente ou errado com o cadastro ligado (BR1.1) | `422` em `email` |
| e | Tenant e validade | `422`, como hoje |

5. Aceito: convite, evento e resposta guardada nascem na mesma transação (BR1.2, BR4.1).
6. A tela mostra o link uma vez, como hoje, e a linha nova da lista mostra o e-mail.

Uma recusa não gasta a chave de repetição, como hoje.

### F2. Emitir pela lista de espera

1. O admin abre "Emitir convite" num pedido. O e-mail aparece só para leitura (BR5.4).
2. A API lê e apaga o pedido e emite o convite. Ligado, com o e-mail do pedido (BR2.1); desligado, sem e-mail (BR1.4).
3. Pedido que já saiu da lista, tenant ou validade recusados: os erros de hoje, e nada muda.

### F3. Repetir uma emissão

1. A mesma chave e o mesmo corpo devolvem o convite já emitido, sem o código.
2. A situação e o e-mail são lidos do convite nesse momento. Se ele já foi usado, revogado ou venceu, a resposta diz isso, com o e-mail vazio (BR4.1).

### F4. Ver a lista

1. A API devolve a página com a situação de cada convite no mesmo instante, o e-mail dos abertos e se o cadastro está ligado (BR3.3).
2. A tela mostra a coluna do e-mail só com o cadastro ligado (BR5.3).

### F5. Revogar

1. A revogação trava o convite, muda a situação e apaga o e-mail juntos (BR3.1).
2. A linha passa a mostrar "apagado".
3. Convite usado ou vencido: a recusa de hoje.

### F6. Limpar os vencidos

1. Trinta segundos depois de a API subir e a cada hora, uma rodada lê o relógio e apaga, em lotes, o e-mail dos convites que não estão abertos (BR3.2).
2. Um convite travado por outra operação fica para a rodada seguinte.
3. Com mais de um processo, só um faz a rodada.
4. Falha: a rodada termina, é contada, e a seguinte tenta de novo (BR6.1).

### F7. A chave muda

| Mudança | Convites que já existem |
|---|---|
| De desligado para ligado | os abertos não têm e-mail e deixam de abrir a entrada; a lista diz para emitir outro |
| De ligado para desligado | os abertos continuam com o e-mail até terminar, e a entrada volta a ser a de hoje; a limpeza segue |

Um diálogo aberto durante a mudança se corrige na primeira recusa (BR5.2).

## Estados do e-mail no convite

```mermaid
stateDiagram-v2
  [*] --> Com: emitido com o cadastro ligado
  [*] --> Sem: emitido com o cadastro desligado
  Com --> Apagado: usado ou revogado
  Com --> Escondido: venceu
  Escondido --> Apagado: limpeza em até 24 horas
  Apagado --> [*]
  Sem --> [*]
```

Texto do diagrama: um convite emitido com o cadastro ligado nasce com o e-mail, que é apagado no uso ou na revogação. Ao vencer, o e-mail deixa de aparecer na hora e é apagado pela limpeza. Um convite emitido com o cadastro desligado nunca tem e-mail.

| Situação do convite | E-mail guardado | Na lista, com o cadastro ligado |
|---|---|---|
| Aberto, com e-mail | sim | o e-mail |
| Aberto, sem e-mail | não | "NÃO VALE MAIS", "sem e-mail: emita outro" |
| Usado | não | "apagado após o uso" |
| Revogado | não | "apagado" |
| Vencido | até a limpeza | "apagado" |

## Entidades (derivado de `entities.md`)

```mermaid
erDiagram
  TENANT ||--o{ INVITE : "recebe"
  WAITLIST_REQUEST |o..o| INVITE : "entrega o e-mail"
  INVITE {
    uuid inviteId
    uuid tenantId
    text status
    instant expiresAt
    text email
  }
  WAITLIST_REQUEST {
    uuid requestId
    text email
  }
```

Texto do diagrama: um tenant tem vários convites. O pedido da lista de espera entrega o e-mail ao convite e some, sem ficar ligado a ele.

## Regras (derivado de `rules.md`)

| Grupo | Regras | Fluxos |
|---|---|---|
| Emissão direta | BR1.1 a BR1.4 | F1, F7 |
| Lista de espera | BR2.1, BR2.2 | F2 |
| Fim do e-mail | BR3.1 a BR3.3 | F3, F4, F5, F6 |
| Cópias | BR4.1 a BR4.3 | F1, F2, F3, F5 |
| Telas | BR5.1 a BR5.4 | F1, F2, F4, F7 |
| Entrega | BR6.1 a BR6.3 | F6 e fechamento da Unit |

## Mudanças em relação ao desenho anterior

- O C5 ganha `registrationRequired` na página da lista [Q3] e a recusa `400` em `email` com o cadastro desligado [Q1].
- A marca com chave, que o ADR-009 pede nas rotas do cadastro, vale também na emissão direta [Q4].
- A tela 17 não desenha a coluna "Emitido em" que a lista tem hoje. A coluna fica, porque ninguém pediu para tirá-la.
- A linha do e-mail do convite no catálogo de prazos continua na U3. Esta parte declara o prazo que a limpeza aplica: 24 horas depois do vencimento.

- O "Onde muda" da U2 não citava `infra/`. Esta parte também muda a regra de alerta local, o alarme e o tamanho do agendador da API, no código da infraestrutura, sem `apply` (BR6.1).

## Pontos da revisão

A revisão deu o desenho como pronto, com um ponto maior e cinco menores, todos corrigidos aqui: onde fica o alerta da limpeza, repetição de um convite encerrado, texto de quem nunca teve e-mail, diálogo antes de a lista responder, capturas e uma frase contraditória em `entities.md`.

## Suposições

- Nenhum convite foi enviado a convidados, então os que perderem o valor ao ligar o cadastro não afetam ninguém.
- Os backups ainda guardam o e-mail apagado por até 30 dias, como a v6 dirá.
- A volta para a versão anterior deixa o e-mail nos convites que ela revogar. A primeira rodada da limpeza, quando esta versão voltar, o apaga.
