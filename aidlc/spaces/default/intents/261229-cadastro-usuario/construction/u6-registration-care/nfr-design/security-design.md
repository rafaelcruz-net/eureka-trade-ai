# Desenho de segurança: U6 `u6-registration-care`

Fontes: `security-requirements.md`, `reliability-requirements.md`, `tech-stack-decisions.md`, `functional-spec.md` F1 a F6, `contract-summary.md` C3, C4, C6, C8, C12 e C13 e `nfr-design-questions.md`.

## SD-1. Ver e mudar o próprio cadastro

- `GET` e `PUT /api/v1/registration`, em `RegistrationController`. A trava de rotas da U4 já as fecha para conta pendente ou recusada, porque só `POST registration` está na lista; o teste que percorre o registro ganha as duas na lista das fechadas.
- `RegistrationEntryFilter` passa a atender também o `PUT`: desligado é `404`, limite por endereço no contador comum, corpo de até 4 KiB. O `GET` tem só a conferência da chave ligada, no controlador, e não conta.
- `RegistrationChange` guia a mudança, no modelo de `RegistrationCompletion` (RD-1). O limite por conta é a mesma instância de `AccountAttemptWindows`.
- Os campos são conferidos por `RegistrationChecks`, com uma entrada nova que recebe o que já está guardado: se há CPF e qual a data de nascimento. As regras de nome, e-mail, país, idade e dígitos do CPF continuam numa cópia só.
- As recusas saem de `RegistrationProblems`; a de CPF usa o mesmo texto neutro.

## SD-2. Papel de administrador em três lugares

1. A regra das rotas `/api/v1/admin/**`, como hoje.
2. `AdminAccess` no controlador, que audita a recusa.
3. `UserDirectory` e `RegistrationCorrections`, em `identity.api`, recebem quem pede e recusam outro papel antes de qualquer leitura.

As rotas entram no `route-registry.yml` como globais do admin, com o teste negativo.

## SD-3. Lista e busca

- `POST /api/v1/admin/users/search`, em `administration.web`. O corpo tem lista fechada de campos; campo desconhecido, termo, filtro, tamanho ou posição fora do formato é `400`.
- A consulta usa parâmetros; `%`, `_` e a barra invertida do termo são escapados. A carteira é comparada por igualdade.
- A posição da página leva só a hora de entrada e o id da última linha, sem o termo.
- A linha traz o papel, o uso, a existência do cadastro e a recusa, e `StandingRule` decide a situação [Q1]. O filtro fica na consulta, e um teste cruza os dois em todas as combinações.
- **Desligado**, há uma consulta própria, que não lê o cadastro nem a recusa: só conta, carteira e data de entrada, com a situação sempre ativa. A busca compara só a carteira, e filtrar por pendente ou recusada devolve vazio sem ir ao banco. `StandingRule` não é usada nesse caso, porque daria "pendente" a todos. Um teste roda com cadastros e recusas guardados e a chave desligada.
- A chave de repetição é exigida pelo filtro de hoje e não chega ao registro.
- O tipo público `UserRow` não tem campo para o CPF inteiro, a cifra ou a marca, e o seu texto padrão não mostra nada da pessoa.

## SD-4. CPF mascarado

- `CpfMasker`, porta nova do domínio: devolve a máscara do meio, ou a inteira quando não consegue ler. A lista, a tela Conta, o diálogo e a cópia usam só ela.
- Ligado, a implementação é o cofre da U1. Uma leitura que falha conta na métrica dele e devolve a máscara inteira (NFR8.10).
- Desligado, com a chave da cifra configurada e válida, uma peça que só mascara. Uma chave válida mas diferente falha na leitura: máscara inteira, e conta como falha. Sem a chave, ou com ela malformada, a máscara é sempre inteira, sem contar falha e sem impedir a API de subir [Q2]. O log da subida diz só que não há chave, sem valor.
- O que muda no código: `RegistrationKeys` ganha uma leitura só da chave da cifra para o caso desligado, que nunca lança erro. `CpfMasker` fica fora de `RegistrationConfig.WhenEnabled`, com uma implementação para cada estado, e não depende de `CpfVault` nem de `RegistrationService`. A leitura do cadastro pelo armazenamento já existe nos dois estados.
- Trocar o CPF compara a marca nova com a guardada; ninguém compara números. Marca igual e cifra ilegível: o admin regrava o mesmo CPF, que é cifrado de novo e conta como mudança (BR2.2).

## SD-5. Correção pelo admin

- `GET` e `PUT /api/v1/admin/users/{userId}/registration`, em `administration.web`.
- Um filtro de entrada próprio, na posição dos limites de corpo: desligado é `404` antes do corpo; corpo de até 8 KiB. O papel já foi conferido antes dele pela regra das rotas.
- `CorrectRegistration`, em `administration.application`, guia as transações [Q3] (RD-2). A marca do corpo vem de `RequestDigest`, exposta por `identity.api` como operação que recebe os bytes e devolve o texto; a chave não sai do módulo.
- `RegistrationCorrections.correct` devolve um tipo selado: corrigido, nada mudou, não existe, desatualizado, campos errados, menor de 18, CPF em outra conta.
- O motivo é conferido por `ActionReasonText`, do `administration`: corta os espaços, mede e procura CPF válido nos formatos de BR3.5. A conta dos dígitos vem de `identity.api`, sem outra cópia. O texto padrão desse tipo não mostra o motivo.
- `404` tem o mesmo corpo para conta inexistente, excluída, de administrador, sem cadastro e com ele desligado.

## SD-6. Cópia dos dados

- `PersonDataPort.personSummary` ganha o cadastro, lido na mesma leitura, com o CPF já mascarado. Uma falha do banco falha a cópia.
- `AccessSummary` guarda três casos: com cadastro, sem cadastro e cópia antiga. No armazenamento: objeto, `null` e campo ausente. Na resposta, igual.

## SD-7. Exclusão

`eraseWhatThePersonWrote`, que já roda também na repetição, ganha duas chamadas, na transação da exclusão:

- `DataRequestStore.eraseRegistrationCopies(tenantId, userId)`, no `privacy` (RD-3), que tira o campo inteiro, e não o troca por `null`: a cópia deixa de falar do assunto, em vez de dizer que não havia cadastro;
- `AdminActionReasons.erase(tenantId, userId)`, em `administration.api`.

As duas existem com o cadastro ligado ou desligado. O teste lê todas as tabelas do banco depois da exclusão.

## SD-8. Auditoria e registro

- Quatro ações entram na lista fechada do validador. `fields` só nos eventos de mudança feita; `reason` só nos de recusa. Nomes de campo fora da lista derrubam a operação.
- Quem age é a pessoa ou o administrador; o alvo é a conta.
- Todo comando novo que leva dado da pessoa ou o motivo (gravar, buscar, cópia, motivo) devolve a falha do banco só com o código dela, sem a mensagem nem a causa, como o armazenamento do cadastro já faz. Um teste provoca a falha em cada um e lê a saída.
- O log usa o modelo da rota. Nas rotas do admin, leva o id interno do administrador, a quantidade de linhas e, ao abrir ou corrigir um cadastro, o id interno da conta (NFR4.6). Nunca o termo, a carteira nem um valor.

## SD-9. Telas

- Nenhum dado vai para endereço, armazenamento do navegador ou log. O estado some ao sair da tela. O teste de código de cada app confere isso nas pastas novas.
- O React escreve tudo como texto; o admin usa `visibleText` para caracteres invisíveis.
- A Conta reusa os campos de `features/registration`. A tela Usuários segue a "Lista de espera" e não muda o kit.
- Os textos ficam nos catálogos, dentro da varredura de termos proibidos.

## Pontos da revisão

A revisão deu o desenho como pronto, com dois pontos maiores e três menores, todos corrigidos: a lista com o cadastro desligado, o CPF repetido no mesmo instante, as peças da máscara, o que fica na cópia depois da exclusão e o erro do banco nos comandos novos.
