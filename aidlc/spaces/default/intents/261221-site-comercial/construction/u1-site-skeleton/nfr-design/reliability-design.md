# Desenho de confiabilidade: U1 `u1-site-skeleton`

Fontes: `reliability-requirements.md`, `functional-spec.md` F2 a F5, `rules.md` BR3 e BR4.4 a BR4.9, `contract-summary.md` C1 e C5, `tech-stack-decisions.md` e `nfr-design-questions.md`.

## RD-1. Falha da API vista pela página

A página não chama a API ao abrir. O envio tem tempo máximo de 10 s no navegador e é cancelado ao passar disso. Qualquer resultado diferente de `202`, inclusive falta de rede e resposta em formato inesperado, leva à mesma mensagem de falha, com o e-mail mantido no campo.

## RD-2. Sem repetição automática

O navegador não reenvia, e a API não repete a gravação. A pessoa tenta de novo, e o pedido único por e-mail evita a duplicata. Não há circuit breaker: a rota só depende do banco, e o tempo máximo de 2 s já limita a espera.

## RD-3. Pedido e total juntos

Os dois comandos de PD-1 ficam na mesma transação. A falha no segundo desfaz o primeiro, e a pessoa recebe falha. O teste provoca essa falha e também envia o mesmo e-mail de várias linhas de execução ao mesmo tempo.

## RD-4. Limpeza

| Item | Desenho |
|---|---|
| Onde roda | processo da API, com a trava da rota ligada ou desligada |
| Quando | 30 s depois da partida e a cada hora |
| Um por vez | ShedLock `waitlistRequestPurge`, com validade de 10 minutos |
| Lote | até 500, cada um na própria transação, com tempo máximo de 2 s no banco |
| Falha | encerra a rodada, conta a falha e espera a próxima hora; os lotes anteriores ficam |
| Prazo | lê o relógio injetável no começo da rodada |

A limpeza declara o próprio prazo ao catálogo de retenção com o nome `waitlist-request-purge`. A declaração lê a mesma configuração.

## RD-5. Interface para as outras Units

A lista, a busca, o apagamento e os totais exigem a transação de quem chama. O apagamento diz se a linha existia. Se a limpeza chegar primeiro, a U3 desfaz a emissão do convite.

## RD-6. Voltar atrás

1. **Desligar a coleta**: `memetrade.waitlist.enabled=false` e nova partida, sem código novo. Os pedidos guardados continuam sendo limpos no prazo.
2. **Voltar a imagem**: a migração `0038` só cria as duas tabelas, e a imagem anterior as ignora. Nesse caso a limpeza para, e a volta não pode durar além do prazo do pedido mais antigo sem apagar os vencidos à mão.
3. **Voltar a página**: publicar de novo a saída do build anterior.

## RD-7. Recuperação do banco

As tabelas seguem as cópias de hoje: 7 dias de recuperação pontual e uma cópia diária guardada por 30 dias. Depois de uma restauração, a primeira limpeza, 30 s após a partida, apaga os vencidos. Um pedido que já tinha virado convite volta à lista e é apagado à mão.

## RD-8. Saúde

A prontidão da API não depende da lista de espera, para uma falha aqui não derrubar o app. A saúde da limpeza aparece na métrica e no alerta.
