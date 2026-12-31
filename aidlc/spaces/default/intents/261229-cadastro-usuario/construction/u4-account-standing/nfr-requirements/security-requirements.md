# Requisitos de segurança: U4 `u4-account-standing`

Fontes: `requirements.md` NFR1 a NFR6, `functional-spec.md` F1 a F10, `rules.md`, `contract-summary.md` C2, C4, C8, C9, C12 e C13 e `nfr-requirements-questions.md`.

## Dados e ameaças

Passam por aqui o nome, o e-mail, o país, a data de nascimento e o CPF, só durante a requisição e a gravação da U1. A recusa guarda só um código. As compras em REAL movem dinheiro.

| Ameaça | Resposta |
|---|---|
| Rota nova ou caminho escrito de outro jeito escapar da trava | NFR4.1, NFR4.2 |
| Conta recusada comprar por um caminho esquecido | NFR4.3, NFR4.4 |
| A trava prender o dinheiro de alguém | NFR5.1, NFR5.2, NFR5.3 |
| Descobrir se um CPF tem conta | NFR1.2, NFR6.1 |
| Dado pessoal em cópia, log, auditoria ou erro | NFR2.1, NFR2.2, NFR2.3 |
| Ver ou mudar a situação de outra conta | NFR4.5 |
| Dado que sobra depois da exclusão | NFR2.4 |

## CPF e dados pessoais

| ID | Requisito | Como se confere |
|---|---|---|
| NFR1.1 | O CPF de quem já tem conta é cifrado e marcado pela mesma peça da U1 | teste procura o CPF em todas as colunas do banco |
| NFR1.2 | A resposta, a situação e o erro nunca dizem que o CPF existe em outra conta | teste compara textos e códigos das duas recusas |
| NFR2.1 | A resposta guardada é vazia, e a marca do corpo é HMAC-SHA-256 com a chave da U1 | teste lê a linha guardada |
| NFR2.2 | Log, auditoria, métrica, erro e endereço não têm nenhum valor do cadastro, em sucesso, recusa e falha do banco | teste com a saída observada; `SensitiveValueScanner`; `verify.sh` |
| NFR2.3 | A recusa guarda só conta, tenant, motivo e hora | teste das colunas |
| NFR2.4 | A exclusão apaga a recusa, também quando repetida e com o cadastro desligado | teste antes do código |
| NFR3.1 | As respostas novas saem com `no-store` | teste do cabeçalho |

## Quem pode o quê

| ID | Requisito | Como se confere |
|---|---|---|
| NFR4.1 | Toda rota do convidado está classificada; a não classificada é recusada e derruba a CI | teste percorre o registro de rotas nos dois estados |
| NFR4.2 | Barra dupla, barra final, letras codificadas e método trocado não abrem rota fechada | tabela de casos |
| NFR4.3 | Nenhuma compra de conta recusada passa da barreira, em PAPER e REAL | teste antes do código, nos dois modos |
| NFR4.4 | No REAL, a recusa gravada em cada intervalo entre dois passos impede o envio, mesmo que a assinatura já tenha sido pedida | teste antes do código, um caso por intervalo, inclusive a repetição de assinatura |
| NFR4.5 | Situação, cadastro e posições de outra conta não aparecem: `404`, ou não há como pedir | teste negativo de cada rota |
| NFR4.6 | Falha ao ler a situação nunca libera rota nem compra | teste com o banco em falha |

## Dinheiro sempre disponível

| ID | Requisito | Como se confere |
|---|---|---|
| NFR5.1 | Leitura da carteira do bot e saque respondem com a conta pendente e recusada, com o kill switch, com o REAL desligado e com a leitura da situação em falha, isolados e combinados | teste da matriz |
| NFR5.2 | Todas as ações de saída da lista respondem com a conta pendente e recusada | teste de cada uma |
| NFR5.3 | Nenhuma venda lê a situação. Se a linha da conta estiver travada no começo do ciclo, ele para, como já acontece com a linha do bot, e o ciclo seguinte vende | teste com a leitura em falha: stop, alvo, fechamento e "vender tudo e sacar" seguem; teste com a linha travada num ciclo e livre no outro |

## Tentativas

| ID | Requisito | Como se confere |
|---|---|---|
| NFR6.1 | 5 tentativas por hora por conta, contando as recusadas por idade | teste com relógio injetável; a sexta é `429` com `Retry-After` |
| NFR6.2 | 10 envios por minuto por endereço de rede, somados aos da conferência do convite | teste das duas rotas juntas |
| NFR6.3 | Corpo de até 4 KiB; acima disso, `400` sem ler o resto | teste |
| NFR6.4 | O limite nunca alcança saque nem saída | teste |

## Conformidade

- **LGPD**: a finalidade da recusa é impedir compras de quem não pode usar o produto. O prazo é a vida da conta ou até um cadastro válido, como a v6 diz.
- **Risco aceito**: quem foi recusado por idade pode informar outra data. A auditoria guarda cada tentativa, sem a data.
- **Risco aceito**: reiniciar a API zera o contador de tentativas [Q2].

## Pontos da revisão

As duas revisões deram os requisitos como prontos, com três pontos maiores e nove menores, todos corrigidos: alerta para falha de leitura no worker, contagem das leituras, saque e ciclos durante a recusa, linha travada no começo do ciclo, indicadores sem fonte, o que falha numa volta de versão, repetição do envio, limites do painel ao vivo, volume dos testes de tempo e contagem parada.
