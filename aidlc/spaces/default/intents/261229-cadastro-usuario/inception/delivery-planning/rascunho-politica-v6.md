# Rascunho para o advogado: cadastro do usuário na política de privacidade

**Situação**: rascunho, ainda sem análise do advogado. A política que vale hoje é a versão 5. Estes trechos entram numa versão 6, que só passa a valer depois da aprovação, e então todos aceitam de novo.

## O que muda no produto

Hoje o MemeTrade conhece a pessoa só pela carteira. Com a mudança:

- O convite passa a ser emitido para um e-mail, e só quem informa esse e-mail entra com ele.
- Antes de criar a conta, a pessoa informa nome completo, e-mail, país onde mora, data de nascimento e, se mora no Brasil, CPF. Quem já tem conta informa os mesmos dados no próximo acesso.
- Menor de 18 anos não entra. Se a pessoa ainda não tem conta, nada do que ela digitou é guardado. Se já tem, guardamos só que o cadastro foi recusado e o motivo.
- Conferimos só se os dígitos do CPF são válidos e se ele já está em outra conta. Não consultamos a Receita Federal nem outro serviço, e não confirmamos o e-mail.
- O CPF fica cifrado. O administrador vê só os números do meio.
- O administrador pode corrigir um dado e bloquear uma conta, sempre com um motivo escrito. Quem é bloqueado ainda encerra posições e saca.

## Trechos novos

Em 2026-12-30 entraram dois acréscimos, marcados abaixo como novos: o que acontece com quem tem o cadastro recusado e a base legal de cada dado. O texto completo da versão 6, com todos os trechos no lugar, está em `apps/api/src/main/resources/terms/v6/privacy.txt`. Ele não vale e não aparece para ninguém antes da sua aprovação.

### Em "Dados que tratamos e finalidade"

> Dados do cadastro: nome completo, e-mail, país onde você mora, data de nascimento e, para quem mora no Brasil, CPF. Usamos esses dados para saber quem usa a plataforma, impedir o uso por menores de 18 anos, manter uma conta por pessoa e falar com você sobre a sua conta. Não usamos esses dados para publicidade.

> Do CPF, guardamos o número cifrado e um código derivado dele, que serve só para impedir que o mesmo CPF abra duas contas.

> E-mail do convite: para que só a pessoa convidada use o convite.

> Situação da conta: se o cadastro foi recusado, se a conta está bloqueada e o motivo que o administrador escreveu ao bloquear, desbloquear ou corrigir um dado.

> **[novo]** Se o seu cadastro for recusado, a sua conta e os seus bots deixam de comprar até você enviar um cadastro válido. Você ainda pode parar os bots, encerrar posições e vender, pelas regras dos termos de uso, e sacar para a sua carteira principal.

### Em "Base legal"

As quatro frases abaixo são a nossa proposta. A resposta à pergunta 1 confirma ou troca cada uma.

> **[novo]** Tratamos o nome, o e-mail e o país do cadastro, e o e-mail do convite, para executar o contrato de uso do beta e os passos que você pede antes dele.

> **[novo]** Tratamos a data de nascimento para executar o contrato, que só maiores de 18 anos podem aceitar.

> **[novo]** Tratamos o CPF, cifrado, e o código derivado dele por legítimo interesse em manter uma conta por pessoa e impedir abuso.

> **[novo]** Tratamos a situação da conta e o motivo escrito pelo administrador por legítimo interesse na segurança da plataforma.

### Em "Compartilhamento"

> Os dados do cadastro são vistos só por você e pelos administradores do MemeTrade. O CPF aparece sempre com parte dos números escondida, inclusive para os administradores. Nenhum dado do cadastro é enviado à Jupiter, à Helius nem à QuickNode.

### Na tabela de prazos

| Dado | Finalidade | Prazo | No fim do prazo |
|---|---|---|---|
| Cadastro (nome, e-mail, país, data de nascimento e CPF) | Saber quem usa a plataforma, idade mínima e uma conta por pessoa | Enquanto a conta existir | Apagar |
| E-mail do convite | Só a pessoa convidada usar o convite | Até o convite ser usado, cancelado ou vencer; no vencimento, em até 24 horas | Apagar |
| Cadastro recusado | Pedir um cadastro válido | Até o cadastro ser aceito ou a conta ser excluída | Apagar |
| Bloqueio da conta e motivo | Segurança da plataforma | Até o desbloqueio ou a exclusão da conta | Apagar |
| Motivo de correção e de desbloqueio | Saber por que um dado ou a situação da conta mudou | **A decidir**: proposta, enquanto a conta existir | Apagar |

### Em "Retenção"

> Depois de apagados, os dados do cadastro e o e-mail do convite ainda podem ficar nas cópias de segurança do banco por até 30 dias, até elas vencerem. Essas cópias servem só para recuperar o sistema depois de uma falha.

### Em "Seus direitos e como pedir"

> Na Conta, você vê os dados do cadastro e muda nome, e-mail e país. Para corrigir o CPF ou a data de nascimento, escreva para administrativo@cubotecnologia.com.br. Os dados do cadastro entram na cópia que você pode pedir, com o CPF parcialmente escondido, e são apagados quando você exclui a conta.

### Em "Menores de idade"

> Conferimos a data de nascimento no cadastro. Quem tem menos de 18 anos não pode criar conta, e os dados digitados não são guardados. Se a pessoa já tem conta, guardamos só que o cadastro foi recusado e o motivo.

### Em "Armazenamento no navegador"

> O que você digita no cadastro não fica guardado no navegador. Se você recarregar a página, precisa preencher de novo.

### No resumo da política

> Guardamos nome, e-mail, país, data de nascimento e, para quem mora no Brasil, CPF, enquanto a sua conta existir. O CPF fica cifrado.

### Frase curta no formulário

> Usamos estes dados para saber quem usa a plataforma e manter uma conta por pessoa. Veja a Política de privacidade.

## Perguntas para o advogado

1. Qual é a base legal de cada dado, em especial do CPF: execução do contrato, legítimo interesse ou obrigação legal?
2. Apagamos tudo quando a conta é excluída. Existe algum dado do cadastro que precisamos guardar por mais tempo, por exemplo por causa das operações com SOL real?
3. Quem foi bloqueado pode excluir a conta e voltar com um convite novo, porque nada fica guardado. Podemos guardar algo para impedir isso? Hoje a decisão é não guardar.
4. Quando o CPF já está em outra conta, dizemos só "Não foi possível concluir o cadastro com estes dados. Fale com o suporte." Essa mensagem basta?
5. A cópia dos dados mostra o CPF parcialmente escondido. Precisamos entregar o número completo?
6. Por quanto tempo devemos guardar o motivo de uma correção ou de um desbloqueio?
7. Quem mora fora do Brasil também informa os dados. A política precisa de algum texto para outros países?
8. Alguma frase dos trechos acima precisa mudar?
9. A política de hoje diz: "Se soubermos de uma conta de menor de idade, ela é encerrada." Com o cadastro, uma conta que já existe e informa uma data de menor de idade fica com o cadastro recusado: não compra mais, mas ainda vende e saca. A frase antiga continua no texto. Ela serve assim ou precisa mudar?
