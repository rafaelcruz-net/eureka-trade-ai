# Especificação funcional: U6 `u6-registration-care`

Fontes: `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `decisions.md`, `contract-summary.md` (C3, C4, C6, C8, C11, C12, C13), `interaction-spec.md`, `mockups.md` e `functional-design-questions.md`.

Histórias (`stories.md`): US4.1, US4.2, US5.1, US5.2, US5.3, US7.2 e a parte desta Unit em US7.1. A situação "bloqueada" e as recusas de bloquear, de US5.1, são da U7.

Este arquivo manda nos fluxos e nas telas. A forma dos dados está em `entities.md`, e as decisões, em `rules.md`.

## Fluxos

### F1. Ver o próprio cadastro

1. A pessoa abre a tela Conta. A seção "Seu cadastro" lê os dados à parte (BR1.1, BR6.1).
2. Com cadastro: mostra os cinco dados e "Editar". Sem CPF: "sem CPF (mora fora)".
3. Cadastro desligado: a seção não aparece, e a Conta fica como hoje.
4. Falha: a seção mostra o erro com "Tentar de novo"; o resto da Conta continua.
5. Para CPF e data de nascimento, um texto leva aos pedidos sobre os dados, com o tipo "correção" (BR1.2).

### F2. Mudar o próprio cadastro

1. "Editar" abre o formulário com nome, e-mail e país. Se o país é Brasil e não há CPF, o campo CPF aparece (BR1.4).
2. A API confere nesta ordem:

| Passo | Conferência | Recusa |
|---|---|---|
| a | Cadastro ligado | `404`, sem ler o corpo |
| b | Endereço de rede dentro do limite (BR1.7) | `429` |
| c | Corpo e chave de repetição (BR2.1) | `400` ou `409 IDEMPOTENCY_CONFLICT` |
| d | Existe cadastro (BR1.1) | `404` |
| e | Versão atual (BR1.3) | `409 REGISTRATION_CHANGED` |
| f | Campos e CPF exigido ou proibido (BR1.2, BR1.4) | `422`, com todos os campos |
| g | Conta dentro do limite (BR1.7) | `429` |
| h | Alguma coisa mudou (BR2.2) | `204`, sem gravar |
| i | Conta travada, em uso e na mesma versão (BR1.3, BR1.6) | `404` ou `409 REGISTRATION_CHANGED` |
| j | CPF livre (BR1.5) | `409 REGISTRATION_NOT_ACCEPTED` |

3. Gravado: a tela lê de novo e diz "Cadastro atualizado.".
4. Nenhuma recusa muda a situação da conta nem os bots.

Um envio repetido depois do sucesso, com a mesma chave, recebe a mesma resposta antes do passo d.

### F3. Listar e buscar usuários

1. O admin abre "Usuários". A lista começa pelas contas mais novas (BR4.1).
2. Ele escolhe a situação, escreve um termo ou os dois, e aperta Buscar ou Enter.
3. A resposta volta à primeira página. "Mostrar mais" traz a página seguinte com o mesmo termo e o mesmo filtro.
4. O termo não aparece no endereço nem em nenhum registro (BR4.5).

### F4. Corrigir um cadastro

1. "Corrigir" abre o diálogo e lê o cadastro da conta. Erro ou 404 aparecem no próprio diálogo.
2. O admin muda os dados e escreve o motivo.
3. A API confere nesta ordem:

| Passo | Conferência | Recusa |
|---|---|---|
| a | Papel de administrador (BR3.1) | `403` |
| b | Cadastro ligado | `404`, sem ler o corpo |
| c | Corpo e chave de repetição (BR2.1) | `400` ou `409 IDEMPOTENCY_CONFLICT` |
| d | Convidado em uso, com cadastro (BR3.1) | `404` |
| e | Versão atual (BR1.3) | `409 REGISTRATION_CHANGED` |
| f | Campos, CPF e motivo (BR3.2, BR3.3, BR3.5) | `422`, com todos os campos |
| g | Idade, se a data mudou (BR3.2) | `422 UNDERAGE`, com evento |
| h | Alguma coisa mudou (BR2.2) | `204`, sem gravar |
| i | Conta travada, em uso e na mesma versão | `404` ou `409 REGISTRATION_CHANGED` |
| j | CPF livre (BR3.4) | `409 CPF_ALREADY_REGISTERED`, com evento |

4. O módulo de identidade responde à administração com um destes resultados: corrigido, nada mudou, não existe, desatualizado, campos errados, menor de 18 ou CPF em outra conta. Só "corrigido" guarda o motivo.
5. Nas duas recusas com evento, a administração desfaz a transação e pede ao módulo de identidade que grave o evento numa transação nova. Se ela falhar, a resposta é `503`, e nada mudou.
6. Gravado: cadastro, evento, motivo e resposta nascem juntos (BR3.5). O diálogo fecha, e a linha mostra o dado novo.

### F5. Receber a cópia dos dados

1. O admin atende um pedido de acesso, como hoje.
2. A cópia ganha a parte "Cadastro": os dados com o CPF mascarado ou "Não há cadastro." (BR5.1).
3. A pessoa e o admin veem a mesma coisa.

### F6. Excluir a conta

1. A exclusão trava a conta, como na U4.
2. Além do que já apaga, tira o cadastro das cópias guardadas (BR5.2) e apaga os motivos das ações do admin (BR5.3).
3. Repetir a exclusão apaga de novo o que uma versão anterior tenha deixado.

## Telas

| Prancheta | Tela | Estados |
|---|---|---|
| 12 | Conta, seção "Seu cadastro" | dados, sem CPF, carregando, erro, ausente |
| 13 | Conta, "Editar cadastro" | editando, CPF pedido, campo errado, salvando |
| 14 | Admin, "Usuários" | lista, com filtro e busca |
| 15 | Admin, "Usuários" | carregando, vazia, sem resultado, erro |
| 16 | Admin, "Corrigir cadastro" | carregando, campos, campo errado, salvando |
| 18 | Avisos da Conta e da correção | salvo, desatualizado, falha ao salvar |

As pranchetas mandam no visual, e `interaction-spec.md`, nos textos e no comportamento. O que elas não trazem e a tela precisa:

| Caso | Texto |
|---|---|
| CPF em outra conta, na Conta | a mensagem neutra que a tela de completar já usa |
| CPF em outra conta, no admin | "Este CPF já está em outra conta. Nada mudou." |
| Menos de 18, no admin | "A data informada é de menor de 18 anos. Nada mudou." |
| Limite de tentativas, na Conta | "Você tentou muitas vezes. Tente de novo em {tempo}." |
| Conta que sumiu durante a correção | "Esta conta não está mais na lista." |
| CPF exigido, no admin | "Informe o CPF: quem mora no Brasil precisa ter um." |
| Ativa e sem dados, com o cadastro desligado | "sem cadastro" |

O diálogo "Corrigir" não pede uma segunda confirmação: o motivo obrigatório e o botão "Salvar correção" já são a confirmação.

## Vida do cadastro

```mermaid
stateDiagram-v2
  [*] --> Guardado: cadastro criado
  Guardado --> Guardado: mudança ou correção válida
  Guardado --> [*]: exclusão da conta
```

Texto do diagrama: o cadastro nasce guardado, na versão 1. Cada mudança ou correção válida sobe a versão em 1. Uma recusa não muda nada. Só a exclusão da conta o apaga.

## Entidades (derivado de `entities.md`)

```mermaid
erDiagram
  ACCOUNT ||--o| USER_REGISTRATION : "tem"
  ACCOUNT ||--o{ ADMIN_ACTION_REASON : "recebeu"
  ACCOUNT ||--o{ DATA_SUBJECT_REQUEST : "fez"
  DATA_SUBJECT_REQUEST ||--o| REGISTRATION_COPY : "guarda"
  USER_REGISTRATION {
    uuid userId
    int version
    instant updatedAt
  }
  ADMIN_ACTION_REASON {
    uuid reasonId
    uuid userId
    text action
    text reason
    uuid adminId
    instant createdAt
  }
  REGISTRATION_COPY {
    text fullName
    text cpfMasked
  }
```

Texto do diagrama: uma conta tem no máximo um cadastro, pode ter vários motivos de ações do admin e vários pedidos sobre os dados. Um pedido atendido pode guardar uma cópia do cadastro.

## Regras (derivado de `rules.md`)

| Grupo | Regras | Fluxos |
|---|---|---|
| Ver e mudar | BR1.1 a BR1.7 | F1, F2 |
| Comuns | BR2.1 a BR2.3 | F2, F4 |
| Corrigir | BR3.1 a BR3.5 | F4 |
| Usuários | BR4.1 a BR4.6 | F3 |
| Cópia e exclusão | BR5.1 a BR5.3 | F5, F6 |
| Telas | BR6.1 a BR6.4 | F1 a F4 |
| Entrega | BR7.1 | fechamento da Unit |

## Mudanças em relação ao desenho anterior

- **R-04, na parte da tela**: a lista de usuários responde também com o cadastro desligado. A regra comum do contrato, `404` com ele desligado, continua para ler e corrigir um cadastro [Q1].
- **R-06**: decidido; o CPF é obrigatório na correção para o Brasil quando não há um guardado [Q2].
- **`BLOCKED`**: o contrato já o lista na busca e na linha. Ele entra no contrato e no filtro só com a U7, que cria o bloqueio.
- **Limite**: conta todo envio com os campos certos e a versão atual, e não só o que chega à conferência do CPF, como a U4 já fez [Q4].
- **Motivo com CPF**: a API recusa um motivo que contenha um CPF válido. O contrato limitava só o tamanho.
- **Resultado da correção**: o contrato (C8) dizia só "grava ou recusa". A lista de resultados está em F4.
- **Apagar os motivos**: o contrato não dizia por onde a exclusão os alcança. É por uma operação pública nova, `AdminActionReasons.erase(tenantId, userId)`, em `administration.api`, na transação da exclusão.
- **Motivos**: ficam enquanto a conta existe e saem com ela, como a U3 decidiu. Não há limpeza por tempo.

## Pontos da revisão

A revisão deu o desenho como pronto, com um ponto maior e três menores, todos corrigidos: CPF na cópia com o cadastro desligado, resultados da correção e quem grava o evento, por onde a exclusão apaga os motivos e o que conta como CPF dentro do motivo.

## Suposições

- A busca diferencia acentos: "Jose" não acha "José". Nenhum requisito pede o contrário, e o fundador pode buscar por outra parte do nome.
- O beta tem até 20 pessoas, então a busca por parte do nome não precisa de índice próprio. O desenho de desempenho confere isso.
- O motivo escrito pelo admin não entra na cópia dos dados: a v6 o descreve como registro interno. O runbook pede que ele não traga dado pessoal.
- A conta recusada na mudança não existe: quem já tem cadastro válido continua ativo mesmo que a mudança seja recusada.
- A v6 só entra em vigor depois desta parte e da U7, porque ela promete a exclusão dos motivos e das cópias.
