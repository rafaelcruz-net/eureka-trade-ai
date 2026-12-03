# Análise de Requisitos — Perguntas

As decisões da Ideação e das práticas já valem. As perguntas abaixo fecham as pendências que a Ideação levou para esta etapa (`approval-handoff/initiative-brief.md`).

## Q1. [Produto] Quais são os valores iniciais do filtro padrão da descoberta automática?

O filtro padrão é o que um bot sem mint nem regra usa para escolher tokens. Ele usa os cinco campos que o scanner já tem: liquidez, volume em 24 h, holders, idade e pontuação de risco (quanto maior, mais arriscado). O administrador pode ajustar esses valores depois.

A. Equilibrado: liquidez ≥ US$ 50.000, volume 24 h ≥ US$ 100.000, holders ≥ 200, idade ≥ 60 minutos e risco até o limite da faixa MÉDIA
B. Restrito: liquidez ≥ US$ 200.000, volume 24 h ≥ US$ 500.000, holders ≥ 1.000, idade ≥ 24 horas e risco só na faixa BAIXA
C. Mínimo: só liquidez ≥ US$ 50.000 e risco até o limite da faixa MÉDIA
X. Other (please specify)

[Answer]: A

## Q2. [Produto] O que o P&L mostra de um bot excluído?

O ledger nunca muda, então o resultado do bot excluído continua existindo. A pergunta é como ele aparece na tela de P&L do modo dele (PAPER ou REAL).

A. Continua na lista por bot, com o nome e a marca "Excluído", e entra no total do próprio modo
B. Sai da lista por bot, mas entra no total do próprio modo numa linha única "Bots excluídos"
X. Other (please specify)

[Answer]: A

## Q3. [Produto] Um bot PAPER ativo ou com posição aberta pode ser excluído?

Para o REAL, a regra já está decidida: só parado e sem posição aberta. Para o PAPER ainda falta decidir.

A. Igual ao REAL: só parado e sem posição aberta. O diálogo explica que é preciso parar o bot antes de excluir
B. Em qualquer estado: excluir para o bot, e as posições abertas ficam abertas e aparecem no P&L do modo
C. Em qualquer estado: excluir fecha antes as posições abertas a preço de mercado simulado
X. Other (please specify)

[Answer]: A

## Q4. [Produto] O que conta como "rascunho que nunca operou", o único bot apagado de verdade?

No banco, a versão dos limites de um bot fica travada quando ele é validado. Só um bot ainda em rascunho pode ser apagado sem mexer nesse registro.

A. Só o bot no estado rascunho (`DRAFT`), que nunca foi validado nem ativado. Todos os outros são só marcados como excluídos
B. O rascunho e também o bot validado (`VALIDATED`) que nunca gerou ordem
X. Other (please specify)

[Answer]: A

## Q5. [Produto] Por quanto tempo o aviso "Desfazer" fica na tela, e como ele funciona para quem usa teclado ou leitor de tela?

A. 10 segundos. O botão "Desfazer" é alcançável pelo teclado, o aviso é lido pelo leitor de tela, e a contagem pausa enquanto o foco ou o mouse estão no aviso
B. 5 segundos, com as mesmas regras de acessibilidade
C. 30 segundos, com as mesmas regras de acessibilidade
X. Other (please specify)

[Answer]: A

## Q6. [Produto] Para onde o usuário vai depois de excluir um bot pela tela do próprio bot?

A. Volta para a lista de bots, com o aviso "Desfazer"
B. Fica na tela do bot, que passa a ser só leitura, com o aviso "Desfazer"
X. Other (please specify)

[Answer]: A

## Q7. [Produto] Como avisar que um bot REAL em descoberta automática escolhe sozinho o que compra?

É o risco R1, aceito pelo fundador com as mitigações. O aviso aparece no assistente quando o usuário escolhe REAL e descoberta automática.

A. Aviso fixo e uma caixa obrigatória: "Entendo que o bot escolhe sozinho os tokens que compra com o meu SOL"
B. Só o aviso fixo, sem caixa de confirmação
C. Sem aviso próprio: valem os avisos que o REAL já tem
X. Other (please specify)

[Answer]: A

## Q8. [Produto] Quando o administrador muda o filtro padrão, a mudança vale para os bots que já estão em descoberta?

A. Vale a partir do próximo ciclo para todos os bots que usam o filtro padrão (os que trocaram para filtros próprios não mudam). A tela do bot mostra a versão do filtro em uso
B. Vale só para os bots criados depois. Cada bot guarda uma cópia do filtro do dia em que foi criado
X. Other (please specify)

[Answer]: A

## Q9. [Produto] Um token com dado `unknown` num campo que o filtro não usa fica de fora da descoberta?

Isso importa quando o usuário troca o filtro padrão por um filtro próprio com menos campos. A regra do projeto proíbe classificar um token com dado `unknown` como seguro.

A. Sim: na descoberta automática, `unknown` em qualquer um dos cinco campos ou na avaliação de risco tira o token do ciclo
B. Não: só os campos que o filtro usa contam. Os controles de risco continuam valendo
X. Other (please specify)

[Answer]: A

## Q10. [Desenvolvimento] Tentar excluir ou desfazer a exclusão de um bot de outra conta deve gerar registro de auditoria, além do 404?

Hoje só o caminho do 404 da leitura de bot pode consultar fora da conta (`BotDirectory.ownedByAnotherTenant`), para auditar a tentativa (`TENANT_MISMATCH`). Uma regra ArchUnit restringe essa consulta a esse caminho.

A. Sim: estender a mesma exceção às rotas de excluir e desfazer, com a regra ArchUnit ampliada só para esses caminhos do 404. A consulta continua devolvendo só sim ou não
B. Não: essas rotas respondem 404 sem auditoria da tentativa
X. Other (please specify)

[Answer]: A

## Q11. [Produto] Como tratar o bot validado (`VALIDATED`) e o critério de "apagar de verdade"?

A revisão mostrou que um bot `VALIDATED` não pode ser parado nem excluído pela regra de Q3, e que um `DRAFT` que voltou de `VALIDATED` pela edição já tem a versão de limites gravada, que o banco não deixa apagar.

A. O bot `VALIDATED` (nunca ativado, sem posição) pode ser excluído e é marcado como excluído. Só é apagado de verdade o bot sem versão de limites gravada e sem nenhuma ordem; qualquer outro é marcado
B. O bot `VALIDATED` precisa voltar a `DRAFT` pela edição antes de ser excluído; o critério de apagar continua pelo estado
X. Other (please specify)

[Answer]: A

## Q12. [Produto] Uma posição aberta num token que sai da seleção do ciclo continua sendo avaliada para saída?

Um token pode deixar de passar no filtro (liquidez cai, dado vira `unknown`, sai dos 10 primeiros). Se a posição deixar de ser avaliada, ela nunca fecha, e isso trava a exclusão e o fechamento pendente.

A. Sim: toda posição aberta continua avaliada para saída (saídas, stop e fechamento) em todo ciclo, esteja o token na seleção ou não, no PAPER e no REAL. A seleção decide só as compras novas
B. Não: o bot só gerencia tokens da seleção do ciclo
X. Other (please specify)

[Answer]: A

## Q13. [Operações] Como garantir que a fonte real de mercado entrega os cinco campos do filtro?

A fonte da mainnet é o CoinGecko. Se holders, idade ou risco vierem `unknown`, o filtro padrão devolve zero tokens quase sempre e a meta de primeira operação no mesmo dia falha sem aviso.

A. Requisito de verificação antes do lançamento: com uma amostra gravada da fonte real, pelo menos 1 token passa no filtro v1; e um alerta quando um bot em descoberta passa 24 horas seguidas sem nenhum token selecionado. Se a amostra mostrar que a fonte não cobre um campo, o fundador decide o ajuste antes dos convites
B. Só a métrica de ciclos com zero tokens, sem verificação prévia nem alerta
X. Other (please specify)

[Answer]: A

## Q14. [Produto] Que limites o administrador tem ao mudar o filtro padrão?

Sem limites, zerar os campos afrouxa o filtro de todos os bots REAL em descoberta no ciclo seguinte, e o aceite do usuário foi dado sobre o filtro v1.

A. Mínimos fixos que a API recusa abaixo deles: liquidez ≥ US$ 10.000, volume 24 h ≥ US$ 10.000, holders ≥ 50, idade ≥ 10 minutos e risco nunca acima do limite da faixa MÉDIA. Uma mudança que afrouxa qualquer campo pede confirmação mostrando quantos bots PAPER e REAL serão afetados. O aceite do REAL não é refeito
B. Sem mínimos; só a confirmação ao afrouxar
C. Mínimos e, quando afrouxar com bots REAL afetados, os bots REAL em descoberta pausam até o usuário aceitar de novo
X. Other (please specify)

[Answer]: A

## Q15. [Desenvolvimento] Como o limite de risco fica guardado em cada versão do filtro padrão?

O v1 diz "até o limite da faixa MÉDIA", mas essa faixa depende do conjunto de pesos do risco, que pode mudar.

A. Cada versão guarda o número do limite (a pontuação máxima) copiado do conjunto de pesos no momento em que a versão é criada. Uma mudança dos pesos não muda o filtro; o administrador cria uma versão nova se quiser acompanhar. O registro do ciclo guarda a versão usada
B. A versão guarda só a faixa, e o número é lido dos pesos vigentes a cada ciclo; o registro do ciclo guarda também o número usado
X. Other (please specify)

[Answer]: A

## Q16. [Produto] Como o bot excluído aparece nas leituras, e como o usuário fecha a posição de um bot REAL parado?

A. As contagens da lista de bots (ativos, total, filtrados) não contam bots excluídos. A leitura de um bot excluído pelo id responde 404 sem auditoria de divergência, e a linha "Excluído" do P&L não tem link para a tela do bot. Para um bot parado com posição aberta, o diálogo de exclusão leva ao caminho de encerrar as posições que o produto já tem; se o Functional Design mostrar que o REAL parado não tem esse caminho, este trabalho acrescenta a ação "Encerrar posições" para o bot parado
B. A leitura de um bot excluído pelo id responde só leitura; o resto igual à opção A
X. Other (please specify)

[Answer]: A

## Q17. [Produto] Como medir as metas de sucesso, e por quanto tempo guardar o registro de seleção de cada ciclo?

A. A criação do bot grava o modo de seleção (descoberta, filtros próprios ou tokens); as metas usam esse campo, o horário do primeiro login e o da primeira ordem PAPER do bot, consultados pelo administrador. O registro de seleção do ciclo fica 30 dias e depois é expurgado por tarefa, como os demais expurgos
B. Igual, com o registro de seleção guardado 90 dias
X. Other (please specify)

[Answer]: A

## Q18. [Desenvolvimento] O que responde a repetição da exclusão de um rascunho que já foi apagado de verdade?

A. 404, sem auditoria de divergência de conta (o bot não existe mais em nenhuma conta). A tela trata o 404 logo depois de um sucesso como já excluído
B. Sucesso sem efeito, guardando por um tempo o id dos rascunhos apagados
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Filtro padrão inicial: liquidez ≥ US$ 50.000, volume 24 h ≥ US$ 100.000, holders ≥ 200, idade ≥ 60 minutos e risco até o limite da faixa MÉDIA (Q1)
- O bot excluído continua na lista por bot do P&L do próprio modo, com a marca "Excluído", e entra no total desse modo (Q2)
- Bot PAPER segue a regra do REAL: só é excluído parado e sem posição aberta (Q3)
- Só é apagado de verdade o bot sem versão de limites gravada e sem nenhuma ordem; qualquer outro, inclusive o `VALIDATED` nunca ativado, é marcado como excluído (Q4, Q11)
- O aviso "Desfazer" fica 10 segundos, alcançável pelo teclado, lido pelo leitor de tela e com pausa com foco ou mouse (Q5)
- Depois de excluir pela tela do bot, o usuário volta para a lista de bots com o aviso "Desfazer" (Q6)
- REAL com descoberta automática exige aviso fixo e caixa obrigatória no assistente (Q7)
- A mudança do filtro padrão pelo administrador vale a partir do próximo ciclo para todos os bots que usam o padrão; a tela do bot mostra a versão em uso (Q8)
- Na descoberta, `unknown` em qualquer dos cinco campos ou na avaliação de risco tira o token do ciclo (Q9)
- Excluir ou desfazer em bot de outra conta responde 404 e audita a tentativa, com a exceção do `BotDirectory` e a regra ArchUnit ampliadas só para esses caminhos (Q10)
- Toda posição aberta continua avaliada para saída em todo ciclo, mesmo fora da seleção; a seleção decide só compras novas (Q12)
- Antes do lançamento, uma amostra gravada da fonte real precisa deixar pelo menos 1 token passar no filtro v1; alerta quando um bot em descoberta passa 24 horas sem token (Q13)
- O administrador tem mínimos por campo (liquidez e volume ≥ US$ 10.000, holders ≥ 50, idade ≥ 10 minutos, risco nunca acima da faixa MÉDIA) e confirma ao afrouxar vendo os bots afetados; o aceite do REAL não é refeito (Q14)
- Cada versão do filtro guarda o número do limite de risco copiado no momento da criação; o ciclo registra a versão usada (Q15)
- Contagens da lista sem bots excluídos; bot excluído pelo id responde 404; a linha "Excluído" do P&L sem link; o diálogo leva a encerrar posições de um bot parado, criando essa ação se o REAL parado não a tiver (Q16)
- O modo de seleção é gravado na criação para medir as metas; o registro de seleção do ciclo fica 30 dias (Q17)
- Repetir a exclusão de um rascunho já apagado responde 404 sem auditoria de divergência (Q18)

Does this all look correct before I generate the requirements artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
