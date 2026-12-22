# Rascunho para o advogado: pedido de convite na política de privacidade

**Situação**: o advogado aprovou este rascunho como está, segundo o fundador em 2026-12-22. Quatro pontos dele não correspondem ao sistema construído ou faltavam, e o texto corrigido, que o advogado ainda precisa confirmar, está em `construction/u2-legal-texts/functional-design/texto-para-o-advogado.md`. Aquele arquivo substitui este.

**Prazo**: a versão 4 da política, já aprovada, entra em vigor em 1º de janeiro de 2027. Se estes trechos forem aprovados antes, eles entram na própria versão 4. Depois dessa data, entram numa versão 5, e quem já usa o app precisa aceitar de novo.

## O que muda no produto

O MemeTrade terá um site público. Nele, uma pessoa que ainda não tem conta informa o e-mail para pedir um convite do beta. O fundador lê a lista e manda o convite pela própria caixa de e-mail. O site também conta quantas vezes a página foi aberta por dia, sem identificar ninguém.

## Trechos novos

### Em "Dados que tratamos e finalidade"

Acrescentar:

> E-mail informado no pedido de convite, no site, e o horário do pedido: só para mandar o convite do beta a quem pediu. Não usamos esse e-mail para publicidade.

> Contagem de aberturas da página do site: guardamos só o total de cada dia, para saber quantas visitas viram pedidos. Não usamos cookie, não guardamos o endereço IP e não identificamos quem visitou.

### Em "Base legal"

Acrescentar, com a base a confirmar pelo advogado:

> Tratamos o e-mail do pedido de convite para atender ao pedido que você mesmo fez, antes de existir uma conta.

### Em "Retenção"

Acrescentar:

> O e-mail do pedido de convite é apagado 90 dias depois do pedido ou quando o convite é emitido, o que vier primeiro. Você pode pedir que ele seja apagado antes, pelo e-mail do encarregado de dados.

> Para impedir abuso, o site limita quantos pedidos cada endereço IP e cada e-mail podem fazer. Essa conferência usa o IP e um código derivado do e-mail só na memória do servidor, por no máximo uma hora, e não os grava em disco.

### Na tabela de retenção

Acrescentar uma linha:

| Dado | Finalidade | Prazo | No fim do prazo |
|---|---|---|---|
| Pedido de convite feito no site (e-mail e horário) | Mandar o convite do beta | 90 dias, ou até o convite ser emitido | Apagar |

### Em "Armazenamento no navegador"

Na frase sobre a escolha do tema, dizer que o app e o site guardam, cada um, a própria escolha no seu aparelho.

### No resumo da política

Acrescentar:

> No site, guardamos o e-mail de quem pede convite por até 90 dias, só para mandar o convite.

### Frase curta no formulário do site

> Usamos o seu e-mail só para mandar o convite. Veja a Política de privacidade.

## Perguntas para o advogado

1. Qual é a base legal do pedido de convite: procedimentos preliminares a um contrato, a pedido do titular (LGPD, art. 7º, V), ou consentimento (art. 7º, I)? Se for consentimento, o formulário precisa de uma caixa de marcar?
2. O convite sai da caixa de e-mail do fundador, então o e-mail do convidado também fica no provedor dessa caixa depois de apagado da lista. A política precisa citar esse provedor como operador e dizer por quanto tempo a mensagem fica lá?
3. O site avisa que o MemeTrade é só para maiores de 18 anos. O formulário precisa de uma confirmação de idade?
4. Alguma frase dos trechos acima precisa mudar?
