# Requisitos de confiabilidade: U2 `u2-invite-email`

Fontes: `requirements.md` NFR8, `functional-spec.md` F2, F3, F5, F6 e F7, `rules.md` BR2.1, BR3.1, BR3.2 e BR4.1, `contract-summary.md` C5 e C12 e `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR8.1 | Pedido e convite juntos | uma falha em qualquer gravação mantém o pedido com o e-mail e nenhum convite | teste antes do código, com falha provocada em cada gravação |
| NFR8.2 | Dois envios do mesmo pedido | nasce um convite só; o outro envio recebe a recusa de hoje | teste de concorrência |
| NFR8.3 | Limpeza contra uso ou revogação | o convite termina no estado certo e sem e-mail; ninguém espera a rodada inteira | teste com a linha travada |
| NFR8.4 | Falha da limpeza | os lotes feitos ficam, a falha é contada e a rodada seguinte completa | teste com falha no segundo lote |
| NFR8.5 | Banco compatível | nenhuma migração; a versão anterior da API lê e grava os mesmos convites | a coluna já existe e aceita vazio |
| NFR8.6 | Ligar e desligar | os convites existentes seguem F7 nos dois sentidos | teste com a mesma base nos dois estados |

## Volta e recuperação

A volta começa por desligar o cadastro e, se preciso, volta a imagem. A versão anterior não tem a limpeza: enquanto ela estiver no ar, um convite revogado ou vencido guarda o e-mail. A primeira rodada desta versão o apaga. Por isso, uma volta que dure mais de 24 horas pede apagar esses e-mails à mão; o runbook da U3 diz como. Uma cópia restaurada segue o mesmo caminho: a primeira rodada limpa.
