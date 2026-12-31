# Requisitos de confiabilidade: U4 `u4-account-standing`

Fontes: `requirements.md` NFR5 e NFR8, `functional-spec.md` F1, F2, F4, F5 e F10, `rules.md` BR1.3, BR2.3, BR5.7, BR5.8 e BR7.2, `contract-summary.md` C8, C9 e C12 e `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR8.1 | Cadastro completo ou nada | falha em qualquer gravação deixa a conta como estava | teste antes do código, com falha em cada gravação |
| NFR8.2 | Recusa e cadastro nunca juntos | dois envios da mesma conta ao mesmo tempo terminam com um só dos dois | teste de concorrência |
| NFR8.3 | Mesmo CPF em duas contas ao mesmo tempo | uma fica ativa e a outra, recusada | teste de concorrência |
| NFR8.4 | Compra contra recusa | confirmada a recusa, nenhuma compra nova é aprovada nem enviada; a recusa é gravada em até 2 s mesmo com vários bots da conta rodando sem parar | teste de concorrência, em PAPER e REAL |
| NFR8.5 | Exclusão contra ciclo, fila de ordens e saque | nenhuma espera cruzada; todos terminam | teste de concorrência |
| NFR8.6 | Espera pela trava da conta | até 2 s, o limite de hoje; depois `503` para a pessoa e nova tentativa para o bot | teste com a linha travada |
| NFR8.7 | Banco compatível | a migração só acrescenta e alarga listas; a versão anterior cria conta, faz login e saca com o banco novo | `MigrationsBackwardCompatIT` e teste da migração |
| NFR8.8 | Ligar e desligar | com a mesma base, a situação e as compras seguem a chave nos dois sentidos, na API e no worker | teste nos dois estados |
| NFR8.9 | Painel ao vivo | depois da mudança, nada mais é enviado; o canal fecha em até 15 s, o intervalo do sinal de vida | teste com relógio injetável |
| NFR8.10 | Recusa contra saque e venda | um saque e uma venda são gravados enquanto a recusa segura a trava da conta | teste de concorrência |
| NFR8.11 | Repetição do envio | mesma chave e mesmo corpo devolvem o mesmo `204`, sem contar no limite da conta; outro corpo é `409`; recusa não fica guardada; rota fechada não gasta a chave | teste antes do código |

## Volta e recuperação

A volta começa por desligar o cadastro, na API e no worker juntos: todas as contas voltam a ser tratadas como ativas, e as recusas ficam guardadas. Se for preciso voltar a imagem, a versão anterior não conhece o motivo novo: a lista de recusas, a de ordens REAL, o painel ao vivo dessa pessoa e a visão das ordens dela no admin podem falhar, se houver uma linha com ele. Saque, vendas e ciclos não leem essas listas, e a busca só das ordens à espera de assinatura não traz ordem encerrada. É uma exceção ao NFR8, levada ao fundador na aprovação do plano de código. Ela só existe se uma versão anterior a esta tiver sido publicada; hoje nenhuma foi. A alternativa é publicar antes uma versão que só saiba ler o motivo novo. O runbook diz isso.
