# Especificação funcional: U1 `u1-registration-skeleton`

Fontes: `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `contract-summary.md`, `mockups.md` (telas 1 a 7 e 18), `interaction-spec.md` e `functional-design-questions.md`.

Histórias (`stories.md`): US1.2, US2.1, US2.2, US2.3, US2.5, US2.4 (menos AC2.4.7, da U4), e as partes desta Unit em US7.1, US8.2 e US8.3.

Este arquivo manda nos fluxos e nos estados. A forma dos dados está em `entities.md`, e as decisões, em `rules.md`.

## Fluxos

### F1. Abrir o convite

1. A página pede a situação do convite pelo código, com o limite por IP de hoje.
2. A API responde situação, validade, termos e se o cadastro é pedido, sem o e-mail (BR2.4).
3. Convite aberto com cadastro pedido: tela 1, com os avisos antes dos campos (BR7.1, BR7.2).
4. Convite aberto sem e-mail, com o cadastro ligado: tela 7 (BR2.3).
5. Cadastro desligado: a tela de hoje, com os aceites e a carteira (BR5.1).
6. Convite usado, com o cadastro pedido: o texto de F5. Usado sem o cadastro pedido, vencido, revogado, desconhecido, limite ou falha: os textos de hoje.

### F2. Preencher e conferir os dados

1. A pessoa preenche os campos. Mudar o país mostra ou tira o CPF (BR7.3).
2. Ao sair de um campo e ao enviar, o navegador confere. Com erro, mostra e não envia.
3. O navegador envia a conferência, e o botão fica desativado.
4. A API segue a ordem de BR4.1 e não grava nada.
5. Aceito: a tela vai para o passo 2, com o foco no título.
6. Erro de campo ou e-mail diferente do convite: erro no campo (tela 3). Menor de 18 anos: tela 4, de onde a pessoa volta e corrige a data se errou.
7. Convite que deixou de valer: os dados são descartados e aparece a tela 7 ou o texto do motivo.

### F3. Aceitar, assinar e criar a conta

1. A pessoa marca os dois aceites e escolhe a carteira. "Voltar ao cadastro" mantém o que digitou.
2. O app pede a mensagem de login, a pessoa assina e o app envia assinatura, convite, versão dos termos e cadastro.
3. A API confere, nesta ordem:

| Passo | Conferência | Recusa | Gasta a mensagem | Evento |
|---|---|---|---|---|
| a | Cadastro enviado sem ser pedido (BR4.8) | `400` | não | não |
| b | Limites de login de hoje | `429` | não | não |
| c | Cadastro ausente ou campo errado (BR4.8, BR1) | `422 VALIDATION_FAILED` | não | não |
| d | Mensagem e assinatura | `401`, como hoje | como hoje | sim |
| e | Convite existe e está aberto | `404` ou `422 INVITE_INVALID` | sim | sim |
| f | Convite tem e-mail (BR2.3) | `422 INVITE_INVALID`, `EMAIL_MISSING` | sim | sim |
| g | Carteira, tenant e termos | os de hoje | sim | sim |
| h | Idade (BR2.1) | `422 UNDERAGE` | sim | sim |
| i | E-mail do convite (BR2.2) | `422 INVITE_EMAIL_MISMATCH` | sim | sim |
| j | Tentativas do convite (BR4.4) | `429` | sim | não |
| k | CPF em outra conta (BR2.5) | `409 REGISTRATION_NOT_ACCEPTED` | sim | sim |

4. Tudo aceito: na mesma transação, criar conta, carteira e cadastro, marcar o convite como usado sem o e-mail, gravar os aceites e os eventos e abrir a sessão (BR4.5, BR4.7, BR6.1).
5. O app descarta o cadastro da memória e abre o painel no modo simulado (BR4.9).

O convite fica travado desde o passo e, como hoje, então dois usos do mesmo convite não passam. Nas recusas f, h, i e j a transação termina gravando só a mensagem gasta e o evento, quando há. Na k, vale BR4.6.

O passo c vem antes da mensagem para um erro de digitação não obrigar a assinar de novo. Ele não revela nada: confere só o que a própria pessoa enviou.

### F4. Duas pessoas com o mesmo CPF ao mesmo tempo

1. As duas chegam à gravação, cada uma com o próprio convite.
2. O armazenamento aceita uma e faz a outra esperar.
3. Quando a primeira termina, a segunda recebe CPF repetido, e a criação dela é desfeita (BR2.5, BR4.6). Se a primeira falhou, a segunda conclui.
4. O convite de quem perdeu continua aberto. Existe uma conta só.

### F5. Resposta perdida

1. A API criou a conta, mas a resposta não chegou.
2. A tela diz que não foi possível confirmar e que a conta pode já existir. Os dados ficam na página.
3. A nova tentativa encontra o convite usado. Com o cadastro pedido, a tela diz que o convite já foi usado, que a conta pode já ter sido criada, e mostra o link para a entrada normal, no lugar de "Peça um novo convite". Nenhuma segunda conta nasce.

### F6. Subir a API

1. Ler a configuração e conferir BR5.2.
2. Falha: a API não sobe e diz o que falta, sem o valor.
3. No ambiente de teste, os semeadores criam a conta do smoke com cadastro e os convites com e-mail, sem repetir (BR8.1).

### F7. Excluir a conta

1. O admin confirma a anonimização, como hoje.
2. Na mesma transação, depois das conferências de hoje, a exclusão apaga o cadastro, o e-mail do convite usado e os textos livres dos pedidos ligados à conta (BR5.3).
3. O contato de cada pedido sai agora ou quando a resposta for marcada como enviada (BR5.4).
4. Repetir a exclusão de uma conta já excluída também passa pelos passos 2 e 3, sem mudar data nem gerar outro evento.
5. Qualquer falha desfaz a exclusão inteira.

### F8. Ler um CPF guardado

1. A peça da cifra recebe o valor, a versão da chave e a conta.
2. Confere a autenticação e devolve só o texto mascarado (BR3.3).
3. Falha: erro claro, sem valor, e a contagem de BR6.3 sobe.

Nesta parte, só os testes chamam este fluxo. As telas que mostram o CPF vêm na U6.

## Estados

### Convite

| De | Evento | Para | E-mail |
|---|---|---|---|
| Aberto | criação aceita | Usado | apagado (BR4.7) |
| Aberto | criação recusada ou desfeita | Aberto | fica |
| Aberto | revogado ou venceu | Revogado ou vencido, como hoje | a U2 apaga |

"Sem e-mail" não é um estado guardado: é como um convite aberto aparece quando o cadastro está ligado e falta o e-mail.

### Tela de entrada

```mermaid
stateDiagram-v2
  [*] --> Abrindo
  Abrindo --> Dados: convite aberto com cadastro pedido
  Abrindo --> Aceites: cadastro desligado
  Abrindo --> SemValor: convite sem valor ou sem e-mail
  Dados --> Conferindo: enviar com campos certos no navegador
  Conferindo --> Aceites: aceito
  Conferindo --> Dados: erro de campo, limite ou falha
  Conferindo --> Menor: menor de 18 anos
  Conferindo --> SemValor: convite deixou de valer
  Menor --> Dados: corrigir a data
  Aceites --> Dados: voltar ao cadastro
  Aceites --> Assinando: conectar a carteira
  Assinando --> Painel: conta criada
  Assinando --> Aceites: recusa na carteira, limite, falha, carteira com conta ou termos novos
  Assinando --> Dados: erro de campo ou e-mail diferente
  Assinando --> Menor: menor de 18 anos
  Assinando --> SemValor: convite deixou de valer
  Assinando --> NaoConcluido: CPF em outra conta
  NaoConcluido --> Dados: corrigir os dados
  Painel --> [*]
```

Texto do diagrama: o convite aberto leva aos dados, ou direto aos aceites quando o cadastro está desligado. Dos dados, a conferência leva aos aceites, volta com erro, mostra a tela de menor de idade ou a de convite sem valor. Dos aceites, a pessoa volta aos dados ou assina. A assinatura leva ao painel, volta aos aceites, volta aos dados com erro ou mostra que o cadastro não foi concluído.

| Estado | Tela | Dados digitados | Foco |
|---|---|---|---|
| Dados | 1, 2; 3 com erro | ficam | título; primeiro campo errado no erro |
| Conferindo | 18, "Conferindo os seus dados…" | ficam | não muda |
| Menor | 4 | ficam na memória até sair | aviso |
| Aceites | 5; 18 nos avisos | ficam | título |
| Assinando | "Confirme a assinatura na sua carteira…" | ficam | não muda |
| Não concluído | 6 | ficam na memória até sair | aviso |
| Sem valor | 7, o texto de hoje ou, no convite usado, o de F5 | descartados | aviso |

Se a chave do cadastro mudar com a página aberta, a criação responde com erro no campo `registration`, e a conferência, com `404 NOT_FOUND`, diferente do `404 INVITE_NOT_FOUND` do convite desconhecido. Nos dois casos o app abre o convite de novo e segue o que ele disser. Quando o cadastro foi desligado, os dados são descartados.

## Entidades (derivado de `entities.md`)

```mermaid
erDiagram
  ACCOUNT ||--o| USER_REGISTRATION : "tem"
  INVITE |o--o| ACCOUNT : "criou"
  ACCOUNT |o--o{ DATA_SUBJECT_REQUEST : "fez"
  USER_REGISTRATION {
    uuid accountId
    text fullName
    text email
    text country
    date birthDate
    binary cpfEncrypted
    integer cpfKeyVersion
    text cpfFingerprint
    integer version
  }
  INVITE {
    uuid inviteId
    text email
  }
  DATA_SUBJECT_REQUEST {
    uuid requestId
    text details
    text contact
  }
```

Texto do diagrama: uma conta tem no máximo um cadastro e nasce de no máximo um convite; os pedidos sobre os dados podem apontar para a conta. Configuração, contagem de tentativas e o que está digitado na tela não vão para o banco.

## Regras (derivado de `rules.md`)

| Grupo | Regras | Fluxos |
|---|---|---|
| Campos | BR1.1 a BR1.6 | F2, F3 |
| Quem pode entrar | BR2.1 a BR2.6 | F1, F2, F3, F4 |
| Proteção | BR3.1 a BR3.7 | F2, F3, F8 |
| Conferência e criação | BR4.1 a BR4.9 | F2, F3, F4, F5 |
| Chave e exclusão | BR5.1 a BR5.6 | F1, F6, F7 |
| Registro | BR6.1 a BR6.3 | F2, F3, F8 |
| Tela | BR7.1 a BR7.6 | F1, F2, F3 |
| Entrega | BR8.1 a BR8.4 | F6 e fechamento da Unit |

## Mudanças em relação ao desenho anterior

- ADR-009 supunha que a entrada guarda uma marca do corpo por 24 horas. O código mostra que ela não guarda nada, e continua assim [Q2]. A chave da marca é exigida na subida desde já, como diz o C11.
- O ADR-009 fala do texto livre dos pedidos. O e-mail de contato entra também, depois da última resposta [Q3].
- O limite de 10 por minuto por IP na criação, do C1, é o limite de login que já existe; a conferência ganha uma contagem própria.

## Pontos da revisão

A revisão deu o desenho como pronto, com sete pontos menores, todos corrigidos aqui: convite usado depois de resposta perdida, e-mail dos convites de teste, cadastro da conta do smoke, chave desligada com a página aberta, rótulo da métrica, textos escritos depois da exclusão e repetição da exclusão.

## Suposições

- Os dois limites novos valem por processo da API, como os de hoje. Reiniciar a API zera a contagem.
- Um pedido por e-mail que nunca foi ligado a uma conta não é alcançado pela exclusão, porque nada liga os dois. Ele segue a limpeza de hoje.
- O admin que emite um convite com o cadastro ligado, antes da U2, gera um convite sem e-mail, que responde `EMAIL_MISSING`. Isso só acontece no ambiente de teste.
- Os backups ainda guardam os dados excluídos por até 30 dias, como a v6 dirá.
