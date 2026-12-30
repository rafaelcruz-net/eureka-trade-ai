# Requisitos de segurança: U2 `u2-invite-email`

Fontes: `requirements.md` NFR1 a NFR6, `functional-spec.md`, `rules.md`, `contract-summary.md` C5, C7 e C12 e `nfr-requirements-questions.md`.

## Dados e ameaças

O único dado pessoal é o e-mail do convite. O CPF não passa por esta parte, e nenhum dinheiro se move.

| Ameaça | Resposta |
|---|---|
| O e-mail ficar guardado além do prazo | NFR2.1, NFR2.2, NFR2.3 |
| O e-mail sobrar numa cópia, no log ou na auditoria | NFR2.4, NFR2.5, NFR2.6 |
| Outra pessoa que não o ADMIN ver o e-mail | NFR4.1, NFR4.2 |
| Convite emitido para o e-mail errado a partir de um pedido | NFR4.5 |
| E-mail guardado antes de a política cobrir | NFR2.7 |

## Vida do e-mail

| ID | Requisito | Como se confere |
|---|---|---|
| NFR2.1 | Uso e revogação apagam o e-mail na mesma transação, com o cadastro ligado ou desligado | teste antes do código, com falha provocada |
| NFR2.2 | O e-mail de um convite vencido é apagado em até 24 horas; a limpeza roda a cada hora | teste antes do código, com relógio injetável |
| NFR2.3 | A limpeza nunca apaga o e-mail de um convite aberto | teste no instante exato do vencimento, um antes e um depois |

## Cópias

| ID | Requisito | Como se confere |
|---|---|---|
| NFR2.4 | A resposta guardada da emissão direta, da emissão pela lista e da revogação não tem o e-mail nem o código | teste lê a linha guardada |
| NFR2.5 | A marca do corpo da emissão direta usa HMAC-SHA-256 com a chave da U1 | teste: difere da marca simples e muda com a chave |
| NFR2.6 | Log, auditoria, métrica, erro e endereço não têm o e-mail, em sucesso, recusa e falha do banco | teste com a saída observada; teste do evento; nome do campo no erro, sem o valor |
| NFR2.7 | Com o cadastro desligado, nenhum convite novo tem e-mail | teste das duas emissões |

## Acesso

| ID | Requisito | Como se confere |
|---|---|---|
| NFR4.1 | Só o papel ADMIN recebe o e-mail; as demais contas recebem 403 | testes de rota de hoje, com o campo novo |
| NFR4.2 | As rotas do convidado não devolvem o e-mail do convite | contrato do convidado sem o campo; teste da consulta do convite |
| NFR4.3 | As respostas do admin com e-mail saem com `no-store` | teste do cabeçalho |
| NFR4.4 | O e-mail passa pela regra única da U1, com até 254 caracteres; um campo desconhecido no corpo é recusado | tabela de casos |
| NFR4.5 | Na emissão pela lista, o e-mail vem só do pedido guardado; o corpo não o aceita | teste com o campo no corpo |
| NFR3.1 | O e-mail digitado no admin fica só na memória da tela e some ao fechar o diálogo | Jest |

NFR1 (CPF), NFR5 (saque) e NFR6 (limite de tentativas) não têm trabalho aqui: esta parte não lê CPF, não toca rota de carteira e não cria rota pública.

## Pontos da revisão

A revisão deu os requisitos como prontos, com um ponto maior e quatro menores, todos corrigidos: o tamanho do agendador na AWS, os números de tempo, como se mede o prazo, onde fica a regra de alerta e a numeração dos dois itens de validação.

## Conformidade

- **LGPD**: a finalidade do e-mail é ligar o convite à pessoa convidada. O prazo é o da vida do convite. O texto entra na v6, e nada é guardado antes de ligar o cadastro.
- **Risco aceito**: o e-mail fica legível no banco enquanto o convite está aberto [Q1]. A mesma proteção já vale para a lista de espera, com prazo maior.
- **Risco aceito**: as cópias de segurança guardam o e-mail apagado por até 7 dias.
