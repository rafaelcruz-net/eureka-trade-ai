# Requisitos de confiabilidade: U1 `u1-registration-skeleton`

Fontes: `requirements.md` NFR1 e NFR8, `functional-spec.md` F3 a F7, `rules.md` BR4.5, BR4.6, BR5.1, BR5.3 e BR5.6, `contract-summary.md` C8 e C12 e `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR8.1 | Tudo ou nada na criação | uma falha em qualquer gravação deixa zero linhas novas e o convite aberto, com o e-mail | teste antes do código, com falha provocada em cada gravação |
| NFR8.2 | Um CPF, uma conta | duas criações ao mesmo tempo dão uma conta, e o convite de quem perdeu continua aberto | teste de concorrência, repetido 20 vezes |
| NFR8.3 | Tentar de novo é seguro | depois de resposta perdida, a nova tentativa nunca cria outra conta | teste com a mesma assinatura e com uma nova |
| NFR8.4 | Banco compatível | a migração `0040` só acrescenta, tem `--rollback`, e a versão anterior cria convite e conta com ela aplicada | `Migration0040IT`, `MigrationsBackwardCompatIT` |
| NFR8.5 | Desligar e ligar | com cadastros gravados, desligar mantém entrada, login e saque; ligar de novo lê os CPFs gravados | teste com a mesma base nos dois estados |
| NFR8.6 | Exclusão inteira | a falha ao apagar o cadastro desfaz a exclusão; repetir uma exclusão limpa o que a versão anterior deixou | teste antes do código |
| NFR8.7 | Disponibilidade | 99,5% das chamadas da conferência e da criação sem 5xx em 30 dias corridos | métricas HTTP de hoje |
| NFR8.8 | Servidor sem resposta | a tela mostra a falha em até 15 s, mantém os dados e não reenvia sozinha | Jest |

## Volta e recuperação

A volta começa por desligar o cadastro. Depois, se preciso, volta a imagem anterior; o banco e as chaves ficam. Se a chave da cifra se perder, os CPFs gravados não voltam. A guarda dela é do runbook da U3.

Uma cópia de segurança restaurada pode trazer de volta um cadastro excluído. O runbook da U3 diz para repetir as exclusões feitas depois da cópia, e NFR8.6 garante que a repetição limpa.
