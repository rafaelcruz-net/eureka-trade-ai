# Desenho de segurança: U5 `u5-exits-only-screens`

Fontes: `security-requirements.md`, `performance-requirements.md`, `tech-stack-decisions.md`, `functional-spec.md`, `frontend-components.md`, `contract-summary.md` C2 e C4 e `nfr-design-questions.md`.

A API decide tudo. O desenho abaixo evita que a tela atrapalhe, minta ou guarde o que não deve.

## SD-1. Situação na sessão

- A sessão lê a situação logo depois de ter o token, pela API sem tratamento, e a guarda na memória ao lado do estado da sessão.
- Cada leitura leva um número. Só a mais nova vale, e nenhuma vale depois de sair ou trocar de conta.
- Releituras pedidas ao mesmo tempo viram uma só. A exceção é depois de um envio ou de um aceite: a leitura em andamento é abandonada e começa uma nova, para uma resposta velha não devolver a pessoa ao formulário.
- A resposta do envio do cadastro entra como situação conhecida, e a releitura a confirma. Se a releitura chega com "pendente" depois de um envio aceito, ela vale: a API manda.
- `403` do novo aceite vira "aceite pendente". `404` vira ativa. `401` segue o caminho de hoje da sessão vencida. O resto é "sem resposta", se nada era conhecido.

## SD-2. Recusa com a tela aberta

- A camada da API ganha um segundo tratamento, para os dois códigos de situação. Um lugar só o registra, nas duas versões da API: a principal e a sem tratamento do novo aceite. Assim a recusa ao assinar uma compra também chega nele.
- Ele só pede a releitura. Quem muda de tela é a peça que lê a situação, então a mesma regra vale na abertura e no meio do uso.
- Depois de uma releitura que diz "ativa", uma recusa nos 5 segundos seguintes é ignorada; a tela mostra o próprio erro, e a próxima recusa depois disso pede outra leitura. Isso impede um círculo se a API responder de dois jeitos.
- O canal ao vivo trata os dois códigos como fim, não como queda, e pede a releitura.

## SD-3. Escolha da tela

- `StandingSwitch` fica em cada página [Q2]. A tela de hoje e a de saída nunca estão montadas juntas, então nenhuma chamada fechada sai por engano.
- `/cadastro` é a única tela que manda para o painel, e só com a situação ativa, com aceite pendente ou sem resposta. As outras só mandam para `/cadastro` nas três situações de só saídas. Os dois conjuntos não se cruzam, e por isso não há círculo.
- Um teste percorre as páginas de `src/app` e falha se uma página nova não usa a peça e não está na lista das públicas.

## SD-4. Dados do cadastro

- Os valores vivem no estado de `RegistrationPage`. Sucesso, recusa e saída da página os apagam; nada os copia para outra peça.
- O envio não fica guardado em cache nem se repete sozinho. A chave de repetição é nova em cada envio.
- O erro de campo leva só o nome do campo. Um motivo de recusa que o app não conhece usa o texto neutro.
- `/cadastro` entra em `isPrivatePage`. O endereço não leva nenhum valor.

## SD-5. Dinheiro à vista

- O menu e a lista só escondem o saque quando a API respondeu que não há carteira (`404`). Qualquer outra falha o mantém.
- O cartão Sacar é o mesmo nos dois modos, com as mesmas conferências e a mesma chave de repetição.
- A procura de vendas pede até 50 ordens à espera, escolhe a venda mais antiga e ignora compras. O navegador não julga o prazo pelo próprio relógio: a API tira da lista a que venceu, em até 1 segundo, e o tempo que falta vem da hora do servidor, no detalhe da venda, como hoje. Se o detalhe diz que a venda acabou, o app passa para a seguinte na mesma volta. Uma venda que a pessoa já assinou ou recusou não é oferecida de novo.
- Uma venda aberta no diálogo não é trocada pela próxima leitura. Ela só fecha por ação da pessoa, pelo fim do prazo ou se a API disser que acabou.

## SD-6. Rotas liberadas

Um teste lê `AccountStandingRoutes.java` e monta as telas de saída com uma API de mentira que anota cada chamada e o seu endereço. Uma chamada fora da lista falha o teste [Q1].

## SD-7. Navegador e leitura

- A CSP, os cabeçalhos e a lista de pacotes não mudam. Nenhum estilo dentro do elemento.
- Títulos recebem o foco na troca de tela; avisos usam as regiões anunciadas de hoje.
- Tabelas largas rolam dentro de `TableScroll`.

## Pontos da revisão

A revisão deu o desenho como não pronto, com oito pontos, todos corrigidos aqui, em `performance-design.md` e em `traceability.json`: um grave (o prazo da venda julgado pelo relógio do navegador, SD-5), quatro médios (resposta velha depois do envio, SD-1; resposta atrasada depois de sair, PD-2; tempos da procura com falha, PD-3; recusa ao assinar uma compra, SD-2) e três menores (como chegar aos tempos limite, PD-1; a recusa dentro dos 5 segundos, SD-2; requisitos de teste fora da lista).
