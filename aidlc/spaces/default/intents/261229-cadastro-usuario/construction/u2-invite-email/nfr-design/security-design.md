# Desenho de segurança: U2 `u2-invite-email`

Fontes: `security-requirements.md`, `reliability-requirements.md`, `tech-stack-decisions.md`, `functional-spec.md` F1 a F7, `contract-summary.md` C5, C7 e C12 e `nfr-design-questions.md`.

## SD-1. Emissão

- `InviteService.issue` recebe se o cadastro está ligado e o e-mail já normalizado por `EmailAddress`, a regra única da U1. A regra "ligado exige e-mail; desligado não o grava" fica nesse serviço, para valer nas duas entradas.
- A rota direta lê o e-mail como texto livre e o converte. Vazio, formato errado e mais de 254 caracteres dão o mesmo `422` em `email`. Com o cadastro desligado, um e-mail presente dá `400`. As duas recusas ficam dentro da operação com chave de repetição, depois da conferência da repetição: um convite emitido com o cadastro ligado continua sendo devolvido depois de desligar. Um `null` explícito conta como ausente.
- A lista de espera lê o pedido, apaga a linha e passa o e-mail lido. O corpo dela não muda.
- A ordem das recusas é a de F1: e-mail, tenant, validade.

## SD-2. Fim do e-mail

- `markRevoked` põe a situação e apaga o e-mail no mesmo comando. `markUsed` já faz isso.
- `eraseEmailOfClosedInvites(now, limit)` apaga o e-mail onde ele existe e o convite não está `PENDING` ou venceu antes de `now`. Escolhe até `limit` linhas, pula as travadas e devolve a contagem. A comparação do vencimento é a mesma de `Invite.statusAt`; um teste compara as duas no instante exato.
- `Invite.viewAt` continua a única porta de saída do e-mail e só o entrega com o convite aberto.

## SD-3. Resposta guardada

- `InviteView.email` já não vai para o JSON. O corpo HTTP usa um objeto próprio, que ganha `email`; o objeto guardado é outro e não tem o campo. Um teste lê a linha guardada das três rotas.
- `AdminWaitlistDtos` tem uma cópia do corpo `Invite`, que o contrato junta num esquema só. As duas ganham `email`, preenchido também na repetição.
- Na repetição, `IdentityAdministration.current(inviteId, admin)` lê o convite de novo e a resposta sai dele, sem o código [Q1]. A revogação não precisa: revogado é um estado final, sem e-mail.
- Uma resposta guardada pela versão anterior continua legível.

## SD-4. Marca do corpo

- A emissão direta troca a marca simples por `RequestDigest`, com a chave que a API já exige na subida, com o cadastro ligado ou desligado. A revogação e a lista de espera ficam como estão, porque os corpos delas não têm dado pessoal.
- Uma chave de repetição usada antes da atualização e repetida depois dela vira `409`. A janela é a da troca das tarefas, e só o fundador emite convites. A tela trata esse `409` como convite que pode já existir.

## SD-5. Nada em log, erro e auditoria

- O objeto da requisição esconde o e-mail em `toString()`. A mensagem do leitor de corpo não vai para o log nem para a resposta, como na U1.
- Banco fora do ar segue pelas exceções de hoje, que viram `503` e não citam valores. Uma violação de regra do banco, cuja mensagem pode citar a linha inteira, é convertida no repositório de convites numa exceção só com o código de estado e vira `500`. Na limpeza, o log leva só esse código. Um teste cobre os dois casos.
- Os eventos ficam com as chaves de hoje; `AuditEventValidator` já recusa um e-mail em qualquer evento.
- Os testes emitem, repetem, revogam, limpam e falham com a saída observada e procuram o e-mail com `SensitiveValueScanner`.

## SD-6. Acesso e cabeçalhos

- As rotas são as mesmas, com o papel ADMIN conferido duas vezes, e já saem com `no-store`. Os testes de 403 e do cabeçalho passam a olhar o campo novo.
- `GET /api/v1/invites/{code}` e a conferência do convidado não mudam. Um teste confere que o contrato do convidado não tem o e-mail do convite.
- `registrationRequired` na página da lista vem da mesma propriedade que a entrada usa. Não é segredo.

## SD-7. Navegador

- O e-mail digitado vive no estado do diálogo e some quando ele fecha. Nenhum armazenamento, endereço ou console.
- O e-mail na tabela é texto simples, sem link `mailto:`.
- O campo usa `type="text"` com `inputMode="email"`, `autocomplete="off"` e `spellcheck` desligado, para o navegador não guardar o e-mail de outra pessoa nem mostrar a mensagem dele no lugar da nossa.

## Conformidade

O prazo do C12 é cumprido por SD-2 e vigiado por OD-2. A finalidade é uma só. A linha do catálogo e o texto da v6 são da U3; antes disso nada é publicado.
