# Requisitos de confiabilidade: U6 `u6-registration-care`

Fontes: `requirements.md` NFR5 e NFR8, `functional-spec.md` F2, F4, F5 e F6, `rules.md` BR1.3, BR1.6, BR2.1, BR3.5, BR4.6 e BR5.1 a BR5.3, `contract-summary.md` C8 e C12 e `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR8.1 | Mudança ou correção completa, ou nada | falha em qualquer gravação deixa cadastro, evento, motivo e resposta como estavam | teste antes do código, com falha em cada gravação |
| NFR8.2 | Duas gravações ao mesmo tempo sobre a mesma versão | uma é gravada e a outra recebe `REGISTRATION_CHANGED` | teste de concorrência, pessoa contra pessoa e pessoa contra admin |
| NFR8.3 | Mesmo CPF em duas contas ao mesmo tempo | uma é gravada e a outra é recusada, sem mudar nada | teste de concorrência |
| NFR8.4 | Exclusão contra mudança, correção e cópia | depois da exclusão não sobra cadastro, motivo nem cópia; nenhuma espera cruzada | teste de concorrência, nas duas ordens |
| NFR8.5 | Espera pela trava da conta | até 2 s; depois `503`, e nada muda | teste com a linha travada |
| NFR8.6 | Saque, venda e saída durante uma mudança | seguem sem esperar | teste de concorrência |
| NFR8.7 | Banco compatível | a migração só acrescenta; a versão anterior cria conta, faz login, exclui e saca com o banco novo | `MigrationsBackwardCompatIT` e teste da migração |
| NFR8.8 | Ligar e desligar | a tela Usuários responde nos dois estados; mudar, ver e corrigir seguem a chave; exclusão e cópia funcionam nos dois. Desligado, com a chave da cifra ausente ou malformada, a API sobe e a máscara é inteira; com uma chave válida mas diferente, a máscara é inteira e conta como falha de leitura | teste nos dois estados e nos três casos da chave |
| NFR8.9 | Repetição do envio | mesma chave e mesmo corpo devolvem o mesmo `204`, sem contar no limite da conta; outro corpo é `409`; recusa não fica guardada | teste antes do código |
| NFR8.10 | Um CPF ilegível | não derruba a lista, a tela Conta, o diálogo nem a cópia | teste com o valor adulterado |
| NFR8.11 | Exclusões feitas por uma versão anterior | uma consulta do runbook acha as contas excluídas com motivo ou cópia de cadastro, e repetir a exclusão limpa as duas | teste cria o caso, roda a consulta e repete |

## Volta e recuperação

A volta começa por desligar o cadastro. Se for preciso voltar a imagem, a versão anterior ignora a tabela nova e lê uma cópia de dados com a parte do cadastro sem falhar; um teste confere isso. Uma exclusão feita pela versão anterior deixaria motivos e cópias para trás. Por isso, depois de voltar a versão nova, as exclusões desse período são repetidas (NFR8.11). Hoje nenhuma versão está publicada.
