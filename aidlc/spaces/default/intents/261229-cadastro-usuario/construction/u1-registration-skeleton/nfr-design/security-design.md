# Desenho de segurança: U1 `u1-registration-skeleton`

Fontes: `security-requirements.md`, `tech-stack-decisions.md`, `functional-spec.md` F1 a F8, `rules.md`, `contract-summary.md` C1, C8, C11, C12 e C13 e `nfr-design-questions.md`.

## SD-1. Entrada da conferência

Um filtro novo, `RegistrationCheckGateFilter`, fica depois do CORS e antes da autenticação, com posição própria no `FilterOrder`. Só age no `POST` de `/api/v1/invites/{code}/registration-check`.

| Ordem | Conferência | Quem faz | Recusa |
|---|---|---|---|
| 1 | Origem | política de CORS do app, de hoje | `403` |
| 2 | Caminho na forma normal | filtro novo | `404 NOT_FOUND` |
| 3 | Cadastro ligado | filtro novo | `404 NOT_FOUND` |
| 4 | Limite por IP | filtro novo (SD-2) | `429` com `Retry-After` |
| 5 | Corpo de até 4 KiB | filtro novo | `400` |
| 6 | Modo e chave de repetição | filtros de hoje | `403`, `400` |
| 7 | Convite, campos, idade, e-mail | controlador e domínio | `404`, `422` |

- O corpo declarado acima do limite é recusado sem leitura. Sem tamanho declarado, a leitura para no primeiro byte além dele. O leitor de corpo limitado do pedido de convite passa a ser comum em `shared.web`, sem mudar o comportamento dele.
- A rota entra na lista de rotas públicas só para `POST`. Um token enviado é ignorado.
- Na criação, `verify` já passa pelo limite de login. O cadastro dentro do corpo não muda o tamanho máximo de hoje do servidor.

## SD-2. Limites

| Limite | Peça | Conta | Padrão |
|---|---|---|---|
| Conferência por IP | `OriginWindows`, com contagem própria | toda chamada que passou da trava | 10 por minuto |
| Criação por convite | `InviteAttemptWindows`, nova, no mesmo desenho, com janela de 1 hora | tentativa que passou de idade e e-mail | 5 por hora |

- O IP vem de `ClientOrigin`, que só aceita o cabeçalho de um proxy confiável. IPv6 conta por bloco /64.
- A chave do limite por convite é o identificador do convite, não o código.
- A tentativa é contada em memória antes da gravação. Por isso continua contada quando a transação é desfeita.
- As duas guardam até 10.000 entradas. Cheia, sai a de tentativa mais antiga. A tarefa de 1 minuto de hoje limpa as duas pela interface `ExpiringWindows`.
- `memetrade.registration.check-rate-limit-per-minute` tem padrão 10. O perfil de carga e o arquivo de composição do ambiente de teste o elevam. Um teste sobe a configuração sem nenhuma variável e confere 10 e 5.

## SD-3. Cifra do CPF

`CpfVault` é a única peça que lê os dígitos.

| Item | Desenho |
|---|---|
| Algoritmo | AES-256-GCM do Java, marca de 128 bits |
| Valor aleatório | 12 bytes de `SecureRandom`, novo a cada cifra |
| Guardado | valor aleatório, texto cifrado e marca, juntos numa coluna binária; versão da chave em outra coluna |
| Preso a | texto fixo do uso, identificador da conta e versão da chave, na autenticação |
| Versão | começa em 1; a peça conhece só as versões configuradas, e outra falha |
| Marca | HMAC-SHA-256 dos 11 dígitos com chave própria, com índice único |
| Saída | `CpfVault.masked(...)` devolve só `***.123.456-**` |
| Falha | exceção própria, sem valor nem causa original no texto; soma 1 na métrica |

- `Cpf` é um tipo do domínio. O texto padrão dele é a máscara, e ele não vai para JSON. O domínio só conhece a interface `CpfProtector`; `CpfVault`, na infraestrutura, a implementa.
- `Cpf` tem um método que entrega os dígitos, `revealForProtection()`. Uma regra do ArchUnit falha se qualquer classe além de `CpfVault` chamar esse método, e outra falha se um controlador depender de `CpfVault` ou de `CpfProtector`.
- Os dígitos existem na memória do processo durante a chamada. O Java não garante apagá-los antes; isso fica aceito, e nenhum despejo de memória automático é ligado.

## SD-4. Chaves

- `RegistrationKeys` lê as três variáveis na subida, decodifica e confere o tamanho. Depois só `CpfVault` e `RequestDigest` recebem as chaves.
- Conferências, na ordem de BR5.2: a da marca do corpo existe e tem 32 bytes ou mais, sempre. Com o cadastro ligado, a da cifra tem exatamente 32 bytes, a do HMAC tem 32 ou mais, e nenhuma é igual à outra nem às demais chaves da API (token de acesso e auditoria), comparadas em bytes.
- A falha impede a subida e diz só o nome da variável. A página de gestão esconde os três valores, no padrão do `WalletHmacKeySanitizer`.
- A conferência roda só no processo `api`. A migração e o worker sobem sem as chaves.
- **Política vigente**: com o cadastro ligado e sem o perfil `test`, a subida compara a versão vigente com a v6. A comparação usa a ordem do catálogo de textos, não a do nome.

## SD-5. Criação da conta

1. O controlador confere BR4.8 e os campos antes de chamar o login.
2. `LoginVerificationService` segue como hoje até a criação por convite. Depois das conferências de hoje e **antes de gravar qualquer coisa da conta**, `InviteAccountCreation` confere idade e e-mail e conta a tentativa do convite (SD-2).
3. Tentativa acima do limite devolve um resultado próprio, `AttemptsExhausted`, com o tempo de espera. Nada da conta foi gravado, então a transação confirma só a mensagem gasta. O serviço não grava evento, e o controlador responde `429` com `Retry-After`.
4. Dentro do limite, a conta é criada como hoje, e `RegistrationService.create` cifra e grava com `on conflict (cpf_fingerprint) do nothing`. Zero linhas é CPF repetido.
5. CPF repetido lança a exceção que desfaz tudo. O caminho `rejectAfterRollback`, que já existe para a carteira, gasta a mensagem e grava o evento numa transação nova.
6. O tenant vem do convite, e a conta é a que acabou de nascer. O corpo não tem campo para nenhum dos dois, e um campo desconhecido é recusado.

O texto de `REGISTRATION_NOT_ACCEPTED` é fixo, sem motivo. O `reason` da resposta também não diz "CPF".

## SD-6. Nada pessoal fora do cadastro

- Os objetos de entrada e de domínio escondem os valores em `toString()`. Um teste percorre todos eles.
- O leitor do corpo que falha devolve só o nome do campo. A mensagem do leitor, que pode citar o valor, não vai para resposta nem log.
- Uma falha do banco vira uma exceção do módulo só com o código de estado. O banco continua sem registrar valores de parâmetros.
- O filtro novo deixa uma linha de log por chamada, com o modelo da rota, o resultado e a duração. A criação ganha uma linha própria (OD-2). O código do convite não aparece.
- `AuditEventValidator` recusa as chaves e os formatos de BR3.5. Para as ações do cadastro há uma lista fechada de chaves e de valores. Um número de 11 dígitos sem pontuação passa nas outras ações.
- `SensitiveValueScanner`, do código de teste, ganha CPF, e-mail e os valores sintéticos.

## SD-7. Respostas que não revelam

- As conferências ficam numa classe própria, `RegistrationChecks`, sem repositório nem cifra. `RegistrationService` a usa e acrescenta a gravação. O controlador da conferência só depende de `RegistrationChecks`, e uma regra do ArchUnit garante. O teste compara status, cabeçalhos e corpo para um CPF livre e um usado, sem a data e a correlação.
- `INVITE_EMAIL_MISMATCH` não leva o e-mail do convite, e nenhum objeto de resposta tem esse campo.

## SD-8. Navegador

- O formulário vive no estado do componente da página. Nenhum hook de armazenamento é usado; o ESLint proíbe `localStorage` e `sessionStorage` na pasta nova. As marcas dos aceites continuam onde estão.
- O formulário não tem `action`, o envio é sempre do script, e a chamada usa `cache: 'no-store'`. O nome e o e-mail usam `autocomplete="off"`, e o CPF também.
- Os dados são descartados ao criar a conta, ao sair e quando o convite perde o valor.
- O CPF não vai para a mensagem de erro nem para o console. A CSP não muda.
- Os campos usam o kit de hoje, com rótulo visível, erro ligado ao campo e foco no primeiro erro. O spec percorre a tela só pelo teclado, nos dois temas, e mede a rolagem em 360 px. As cores vêm só do tema, coberto pelo teste de contraste.
- As páginas de `/convite` já saem com `no-store`. As respostas das duas rotas também levam esse cabeçalho.

## SD-9. Exclusão

- `AnonymizationService` chama `RegistrationErasure.eraseRegistration(tenantId, userId)` e a limpeza dos pedidos na mesma transação. O caminho de repetição chama as duas também, sem evento nem data nova.
- Os textos trocados viram uma frase fixa, que cumpre os limites de tamanho da tabela.
- `DataRequestService.transition` lê se a conta do pedido foi excluída, com a linha travada. Se foi, grava a frase fixa no lugar da resposta e do motivo. `markReplySent` faz a mesma leitura e troca o contato ao marcar o envio. `registerEmail` também a faz: um pedido ligado a uma conta já excluída é gravado com a frase fixa na descrição.
- Um teste preenche todas as tabelas com os valores da pessoa e, depois da exclusão, procura cada valor em toda coluna de texto, JSON e binária. As cópias de segurança guardam o que foi excluído por até 7 dias; o texto da v6, na U3, diz isso.

## SD-10. Rotas, contrato e contas

- A rota nova entra no `openapi-guest.yaml`, no registro de rotas como `GLOBAL` com teste negativo e nas listas fechadas.
- Nenhuma rota devolve cadastro nesta Unit. Um teste lê os esquemas de resposta e procura os campos.
- `eraseRegistration` filtra por tenant e conta. O teste usa duas contas em tenants diferentes.
- O saque e a leitura da carteira do bot não mudam. Um teste da API usa uma conta sem cadastro, com o cadastro ligado.

## Conformidade

Finalidade e dado mínimo (campos de FR2.2), prazo e exclusão (SD-9), cifra e marca (SD-3) e consentimento por versão da política (SD-4) atendem ao que o rascunho da v6 declara.
