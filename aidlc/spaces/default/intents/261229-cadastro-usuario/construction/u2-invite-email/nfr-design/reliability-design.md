# Desenho de confiabilidade: U2 `u2-invite-email`

Fontes: `reliability-requirements.md`, `functional-spec.md` F2, F3, F5, F6 e F7, `contract-summary.md` C5 e C12, `tech-stack-decisions.md` e `nfr-design-questions.md`.

## RD-1. Pedido e convite numa transação

A transação é a de hoje, aberta por `WaitlistAdministration.invite`: ler, apagar, emitir, registrar e guardar a resposta. O e-mail é lido antes de apagar. Um teste provoca a falha em cada gravação e confere o pedido de volta, com o e-mail, e nenhum convite. Dois envios ao mesmo tempo disputam a linha do pedido; quem perde recebe `404`.

## RD-2. Limpeza

- `InviteEmailPurgeJob`, só no processo da API, 30 s depois da subida e a cada hora. Trava única entre processos, com no máximo 10 minutos.
- O instante é lido no começo da rodada. Lotes de 500, cada um na própria transação, até um lote vir incompleto.
- Uma linha travada por uso ou revogação é pulada: essa operação já apaga o e-mail, e, se ela falhar, a hora seguinte pega a linha.
- Falha: a rodada termina, conta e escreve o estado do banco no log. Os lotes feitos ficam.
- A limpeza não consulta se o cadastro está ligado.
- **Prazo declarado**: identificador `invite-email-purge`, 24 horas, contadas do vencimento (`EXPIRED`), em `IdentityRetentionDeclarationConfig`, nos dois processos, como as outras. O valor vem de `memetrade.identity.purge.invite-email-retention`, de no máximo 24 horas, e o intervalo, de `invite-email-interval`, de no máximo 1 hora; valor fora da faixa impede a subida. A limpeza apaga logo depois do vencimento: as 24 horas são o teto prometido, não uma espera. A U3 usa os mesmos três valores na linha do catálogo, e `RetentionEnforcerDeclarationTest` ganha a declaração nova.

## RD-3. Falhas

| Falha | Efeito |
|---|---|
| Banco fora na emissão | `503`; nada é gravado, e a tela mantém os campos |
| Resposta perdida na emissão | o reenvio é o mesmo pedido, com a mesma chave e a mesma validade, enquanto e-mail, tenant e horas não mudarem [Q2]. Contam como resposta perdida a falta de resposta e os códigos 500, 502, 503 e 504, como no diálogo da lista de espera. Se o convite existia, ele volta sem o código, e a tela manda revogar e emitir outro |
| Reenvio enquanto a primeira tentativa ainda roda | `409` com motivo `IN_PROGRESS`; a tela deixa tentar de novo o mesmo pedido |
| Reenvio com campo mudado depois de resposta perdida | `409` de conteúdo diferente; o formulário se encerra, a tela diz que um convite pode já existir e relê a lista |
| Limpeza parada | alerta em 3 horas; o e-mail continua escondido |

## RD-4. Volta

Sem migração, a volta é só da imagem. O corpo guardado não muda de forma, e a versão anterior o lê como hoje. Ela não limpa: numa volta de mais de 24 horas, os e-mails de convites encerrados saem à mão, com o comando do runbook da U3.

## RD-5. Ligar e desligar

A chave é lida na subida. O teste usa a mesma base com ela ligada e desligada: o convite emitido desligado não abre a entrada depois de ligar; o emitido ligado mantém o e-mail depois de desligar, e a revogação e a limpeza o apagam.
