# Desenho de confiabilidade: U6 `u6-registration-care`

Fontes: `reliability-requirements.md`, `functional-spec.md` F2, F4, F5 e F6, `contract-summary.md` C8 e C12, `tech-stack-decisions.md` e `nfr-design-questions.md`.

## RD-1. Mudança pela pessoa

1. Uma transação toma a chave de repetição. Repetida: devolve o `204` guardado, antes de qualquer conferência e sem contar tentativa.
2. Trava a conta (exclusiva, até 2 s) e só então lê o cadastro, em dois comandos.
3. Confere, na ordem de F2: existe, versão, campos, tentativa, se algo mudou.
4. Grava com a condição da versão lida. A marca do CPF decide a corrida no índice único.
5. Grava o evento e a resposta vazia, e confirma.

A trava vem antes das conferências, então não há segunda leitura da versão: os passos `e` e `i` de F2 viram um só, com a mesma resposta. Uma recusa desfaz a transação, inclusive a chave de repetição.

CPF em outra conta: a própria gravação confere que nenhuma outra conta tem a marca, e nenhuma linha gravada vira "CPF em outra conta", sem erro de banco. Se duas contas gravam no mesmo instante, o índice único recusa a segunda; essa violação vira o mesmo resultado. Para isso, só o comando de gravação roda num ponto de salvamento (transação aninhada, como `RealEligibilityReader` já faz). O armazenamento reconhece o nome do índice antes de esconder o erro, e a transação de fora continua boa para soltar a chave de repetição. Qualquer outra violação segue como falha. O teste põe duas contas nesse ponto ao mesmo tempo e confere a resposta e o evento. Nesse caso raro, o log do próprio PostgreSQL pode trazer a marca, nunca o CPF. A transação é desfeita, e outra, nova, grava só o evento. Se ela falha: `503`.

Nada mudou: a resposta `204` fica guardada, sem versão, evento nem motivo.

## RD-2. Correção pelo admin

Os mesmos passos, guiados por `CorrectRegistration`:

1. `administration` abre a transação e toma a chave de repetição, do administrador.
2. `identity` trava a conta, confere e grava cadastro e evento.
3. "Corrigido": `administration` grava o motivo na mesma transação.
4. Menor de 18 ou CPF em outra conta: a transação é desfeita, e `RegistrationCorrections.recordRefusal` grava o evento numa nova. Falha nela: `503`.

O motivo e os campos errados voltam juntos na mesma resposta: a administração confere o motivo e entrega o problema, se houver, antes de `identity` responder pelos campos.

## RD-3. Travas e exclusão

| Quem | Ordem |
|---|---|
| Mudança e correção | chave de repetição, conta (exclusiva), cadastro |
| Exclusão | pedido, sessões, conta (exclusiva), carteira do bot, dono, bots, pedidos da pessoa, cadastro, motivos |
| Cópia dos dados | pedido, leitura do cadastro sem trava |

- A mudança espera a exclusão, e depois dela acha a conta fora de uso: `404`, ou a recusa de sessão de hoje.
- **Cópias em dois comandos.** A exclusão primeiro trava todos os pedidos da conta e só depois tira o cadastro deles, apagando o campo. Num comando só, uma cópia gravada durante a espera poderia não ser vista, e o cadastro ficaria para trás. A cópia que espera o pedido travado acha depois a conta sem cadastro e sem carteira.
- A cópia não trava a conta, e a exclusão não espera nada que a cópia já não vá soltar: não há espera em círculo.
- Saque, venda e saída não pedem a trava exclusiva e seguem, como na U4. Os ciclos esperam no máximo o tempo da gravação.

## RD-4. Banco

Migração `0042-admin-action-reason.sql`, com `--rollback`:

- tabela `admin_action_reason`, com as colunas de C12, a lista das duas ações, o tamanho do motivo, as chaves para a conta alcançada e a do administrador, o índice de ED-3 e as permissões das demais;
- sem permissão de mudar linha: a aplicação só grava, lê e apaga.

O cadastro e os pedidos não mudam de forma. A versão anterior não lê a tabela nova. Ela lê uma cópia com o cadastro, porque procura os campos pelo nome e ignora os outros; um teste fixa isso.

## RD-5. Falhas

| Falha | Efeito |
|---|---|
| Banco fora | `503`; a tela mantém o digitado |
| CPF ilegível | máscara inteira, e o alarme da U1 |
| Resposta perdida depois de gravar | a pessoa repete com a mesma chave e recebe `204` |
| Exclusão feita por uma versão anterior, depois de uma volta | repetir a exclusão pela versão nova apaga cópias e motivos; o runbook traz a consulta que acha os casos, e um teste a executa (NFR8.11) |

O app usa a mesma chave enquanto o que foi digitado é o mesmo, e outra quando muda.
