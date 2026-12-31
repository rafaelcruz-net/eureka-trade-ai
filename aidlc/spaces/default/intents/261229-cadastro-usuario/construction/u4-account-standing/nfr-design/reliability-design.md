# Desenho de confiabilidade: U4 `u4-account-standing`

Fontes: `reliability-requirements.md`, `functional-spec.md` F1, F2, F4, F5 e F10, `contract-summary.md` C8, C9 e C12, `tech-stack-decisions.md` e `nfr-design-questions.md`.

## RD-1. Completar em até duas transações

1. A primeira toma a chave de repetição, trava a conta, confere que ela está em uso e sem cadastro, conta a tentativa, confere idade e grava o cadastro. Aceito: apaga a recusa, grava o evento e a resposta vazia, e confirma.
2. Idade ou CPF recusado: a primeira é desfeita, inclusive a chave de repetição. A segunda trava a conta, confere de novo o cadastro e o uso da conta e grava a recusa e o evento.
3. Cadastro encontrado na segunda: `409 REGISTRATION_ALREADY_COMPLETE`. Conta fora de uso: a recusa de sessão de hoje.
4. Falha na segunda: `503`. A conta segue como estava, e a tentativa já contou.
5. A contagem das métricas acontece depois de confirmar.
6. Repetir com a mesma chave devolve o `204` guardado antes de contar a tentativa; outro corpo é `409`. O limite por endereço de rede conta toda chegada.

A marca do CPF decide a corrida entre duas contas, no índice único da U1. Cada conta trava só a própria linha, então as duas não se esperam em círculo.

## RD-2. Travas

| Quem | Ordem |
|---|---|
| Ciclo, PAPER e REAL | conta (compartilhada), pausa do sistema, dono, bot, pessoa |
| Fila de decisões REAL | decisão, pessoa, conta (compartilhada) |
| Assinatura e envio | conta (compartilhada), ordem |
| Completar e recusar | conta (exclusiva) |
| Exclusão | sessões, conta (exclusiva), carteira do bot, dono, bots |

- **Travar e ler são dois comandos, nesta ordem.** Num comando só, quem esperou a trava ainda veria a conta como ela era antes da espera, e a compra passaria depois da recusa. Vale para comprar, completar, recusar e tomar a ordem para assinar. O teste de concorrência faz a compra esperar uma recusa já em andamento.
- A compartilhada é `FOR SHARE`. A exclusiva passa a ser `FOR NO KEY UPDATE`, também na exclusão [Q1]: ela barra compradores e a renovação de sessão, mas não a gravação de uma linha que aponta para a conta. Por isso o saque, o fechamento, a liquidação e a saída automática seguem durante a recusa (NFR8.10). A venda decidida num ciclo espera, ou fica para o ciclo seguinte (NFR5.3).
- A trava da pessoa desiste em 1 segundo, e quem pede a exclusiva da conta nunca a pede. Por isso ela pode ficar antes ou depois da conta.
- `LockOrder` ganha o passo da conta antes dos três de hoje. Pedir a conta depois do bot é erro de programação, como nos demais.
- Na exclusão, `AnonymizationService` trava sessões e conta antes de fechar a carteira. Só a ordem muda; as gravações e as recusas dela são as de hoje.
- Bots da mesma conta rodando sem parar poderiam atrasar a exclusiva. O ciclo segura a compartilhada por pouco tempo, e um teste com ciclos contínuos prova que a recusa entra no limite. Se não entrar, a pessoa recebe `503` e envia de novo.
- Espera: o `lock_timeout` de 2 s que os ciclos já usam, também em completar e recusar.

## RD-3. Falhas

| Falha | Efeito |
|---|---|
| Situação ilegível na trava de rotas | `503` só nas rotas fechadas; carteira do bot, saque, sessão, ver posições, parar, vender e recusar assinatura seguem |
| Situação ilegível no ciclo, antes do bot | o ciclo é desfeito e contado como falha de banco; o próximo tenta. As saídas condicionais, que rodam em outra tarefa, seguem |
| Situação ilegível na barreira | igual, só em compra |
| Situação ilegível na fila, na assinatura ou no envio | a ordem fica como está, e a rodada seguinte tenta. Antes de assinada, o prazo de hoje a encerra. Já assinada, ela espera a leitura voltar e, até lá, segura as outras ordens do bot e a liquidação, como hoje numa falha do banco. O alerta de OD-4 avisa, e o runbook diz isso |
| Serviço de assinatura lento | nenhuma trava de conta presa [Q2] |
| API reinicia entre as duas transações da recusa | a conta fica pendente; a pessoa envia de novo |

O começo do ciclo trava a linha, mas não lê a situação. Uma venda decidida no ciclo só depende de a linha poder ser travada, como já depende da linha do bot; travada por mais de 2 s, a venda fica para o ciclo seguinte.

## RD-4. Banco

Migração `0041-account-standing.sql`, com `--rollback`:

- tabela `registration_refusal`, com as permissões das demais;
- `ACCOUNT_RESTRICTED` nas listas de `order_rejection`, `rejection_reason_detail`, `real_risk_evaluation`, `real_decision_request` e `real_order`, e `RESTRICTED` na medida do detalhe.

Cada lista troca a restrição por outra mais larga, no mesmo passo. A versão anterior grava os mesmos valores de sempre e passa. Voltar a migração não é previsto em produção; o `--rollback` das listas só funciona sem linhas com o valor novo, e o comentário diz isso.

A versão anterior falha ao ler uma linha com o valor novo na lista de recusas, na de ordens REAL, no painel ao vivo da pessoa e na visão do admin. O runbook avisa e manda desligar a chave antes, o que não resolve as linhas já gravadas, mas impede novas.

## RD-5. Ligar e desligar

A chave vale na subida. A API e o worker recebem a mesma variável, e uma implantação troca os dois. Enquanto um já trocou e o outro não, o lado ligado aplica a trava e o outro segue como hoje; nenhuma venda nem saque muda.
