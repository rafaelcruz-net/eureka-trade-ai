# Análise de requisitos — perguntas

O fluxo do cadastro já foi aprovado na conversa. Estas perguntas tratam só do que ficou em aberto. As de 1 a 3 mudam quem entra, o dinheiro das pessoas ou o seu trabalho no admin, e por isso vão direto ao fundador. As demais seguem a opção recomendada, pela instrução permanente dele de 2026-12-14, e podem ser mudadas na aprovação da etapa.

## Q1. [Produto] Quem mora fora do Brasil precisa ter CPF?

Uma pessoa que mora em outro país pode não ter CPF. A escolha define quem pode entrar no beta.

A. (Recomendado) O CPF só é obrigatório para quem mora no Brasil. Quem escolhe outro país entra sem CPF e aparece no admin como "sem CPF (mora fora)". Motivo: não impede um convidado seu que more fora.
B. Só entra quem mora no Brasil. Outro país é recusado, e o campo país perde a função nesta fase.
C. CPF obrigatório para todos. Quem mora fora só entra se tiver CPF.
X. Other (please specify)

[Answer]: A (respondida pelo fundador em 2026-12-29)

## Q2. [Produto] O que uma conta bloqueada pode fazer?

O saque para a carteira principal e a leitura da carteira do bot continuam sempre. Falta decidir o resto, principalmente uma posição aberta no modo REAL: enquanto ela não é vendida, o dinheiro está em token e não pode ser sacado em SOL.

A. (Recomendado) Os bots param de comprar. As saídas automáticas (stop e alvo) das posições REAL abertas continuam, e a pessoa pode fechar posições, sacar, sair, ler os textos e fazer pedidos sobre os próprios dados. Motivo: ninguém compra mais nada, e ninguém fica com dinheiro preso.
B. Os bots param de comprar e as saídas automáticas também param. A pessoa só fecha posições à mão e saca.
C. No bloqueio, o sistema vende na hora todas as posições REAL, e a pessoa só saca.
X. Other (please specify)

[Answer]: A (respondida pelo fundador em 2026-12-29)

## Q3. [Produto] Como a pessoa corrige um dado errado do cadastro?

A lei dá o direito de corrigir. A tela de pedidos de titular já aceita um pedido de correção, mas hoje nada no admin muda um dado.

A. (Recomendado) A pessoa vê os próprios dados na tela Conta, com o CPF mascarado, e pede a correção por lá. Você corrige no admin, e a mudança fica na auditoria. Motivo: você controla quem é quem, e ninguém troca de identidade sozinho.
B. A pessoa muda sozinha o nome, o país e o e-mail. CPF e data de nascimento só com você.
C. A pessoa muda tudo sozinha.
X. Other (please specify)

[Answer]: B (respondida pelo fundador em 2026-12-29)

## Q4. [Produto] O que a pessoa lê quando o CPF já está em outra conta?

Dizer "este CPF já tem conta" confirma a qualquer um que tenha o CPF de alguém que essa pessoa usa o produto.

A. (Recomendado) Uma mensagem neutra: "Não foi possível concluir o cadastro com estes dados. Fale com o suporte." O admin vê o motivo certo na auditoria, sem o CPF. Motivo: protege a pessoa e mantém um caminho.
B. "Este CPF já está em outra conta."
X. Other (please specify)

[Answer]: A

## Q5. [Produto] E o que acontece com os convites emitidos sem e-mail?

Os convites de hoje não guardam e-mail, então não há com o que comparar.

A. (Recomendado) Com o cadastro ligado, um convite sem e-mail deixa de valer, e você emite outro com o e-mail. Motivo: nenhum convite foi enviado ainda, e a regra fica igual para todos.
B. Valem sem a conferência do e-mail até vencer.
X. Other (please specify)

[Answer]: A

## Q6. [Jurídico] Por quanto tempo o convite guarda o e-mail?

É um dado novo na política v6, e o advogado confirma o prazo.

A. (Recomendado) Até o convite ser usado, revogado ou vencer. Usado, o e-mail passa a existir só no cadastro. Motivo: é o menor prazo que ainda permite a conferência.
B. Mais 90 dias depois disso, para consulta no admin.
X. Other (please specify)

[Answer]: A

## Q7. [Produto] Para quem já tem conta, o que vem primeiro: o novo aceite ou o cadastro?

A. (Recomendado) O novo aceite da política v6, e logo depois o cadastro. Motivo: a pessoa lê para que servem os dados antes de entregá-los.
B. O cadastro primeiro.
C. Os dois na mesma tela.
X. Other (please specify)

[Answer]: A

## Q8. [Produto] O que acontece com os bots de quem ainda não completou o cadastro?

Hoje, quando falta o novo aceite dos termos, as telas ficam travadas e os bots seguem rodando.

A. (Recomendado) O mesmo de hoje: as telas ficam travadas até completar, e os bots continuam como estavam. Motivo: parar um bot REAL por falta de formulário poderia causar perda.
B. Os bots param de comprar até o cadastro ser completado.
X. Other (please specify)

[Answer]: A

## Q9. [Produto] Uma conta de administrador precisa do cadastro?

A. (Recomendado) Não. O cadastro vale para as contas de convidado; quem entra só pelo admin não passa por ele. Motivo: o objetivo é saber quem usa o produto.
B. Sim, todas as contas.
X. Other (please specify)

[Answer]: A

## Q10. [Produto] Depois que a conta é excluída, o que fica do cadastro?

A. (Recomendado) Nada: nome, e-mail, país, data de nascimento e CPF são apagados, e a mesma pessoa pode voltar com um convite novo. Motivo: você decide quem recebe convite, e guardar um CPF depois da exclusão pede uma base legal própria.
B. Fica só a marca do CPF (sem o número) das contas bloqueadas, para impedir a volta.
X. Other (please specify)

[Answer]: A
