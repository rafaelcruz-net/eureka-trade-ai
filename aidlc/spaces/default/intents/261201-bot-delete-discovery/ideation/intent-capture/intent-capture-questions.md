# Captura da Intenção — Perguntas

## Sources

- [desc] Initial description: "Novo intent (escopo feature), a partir do teste local do fundador: (1) Excluir bot — o usuário convidado pode excluir um bot próprio; tirar da lista mantendo o histórico (ledger append-only, P&L reconciliável), bot REAL só STOPPED e sem posição aberta, rascunho talvez apagado de verdade, exclusão auditada, id de outro tenant responde 404. (2) Descoberta automática pelo scanner — criar bot sem informar mint nem regra; seleção vazia passa a aplicar um filtro padrão automático e o bot descobre operações pelos sinais do scanner a cada ciclo (hoje BR1.3 exige pelo menos um token ou uma regra); mostrar os filtros em uso, permitir trocar pelos do usuário, no máximo 10 tokens por ciclo, token com dado unknown fica de fora. Decisões a pedir: valores do filtro padrão, se vale para o REAL ou só PAPER no começo, o que o P&L mostra de um bot excluído."
- [scope] Workflow-selected scope: `feature`.
- [memory:M1] `aidlc/spaces/default/memory/project.md#Mandated`: "ALWAYS registrar o ledger como append-only, corrigindo erros apenas com lançamentos compensatórios. (origem: PRD §13) (affirmed 2026-10-26)"
- [memory:M2] `aidlc/spaces/default/memory/project.md#Mandated`: "ALWAYS manter REAL e PAPER estritamente separados em fundos, ordens, ledger, posições e P&L. (origem: C-03, PRD §15 US12) (affirmed 2026-10-26)"
- [memory:M3] `aidlc/spaces/default/memory/project.md#Mandated`: "ALWAYS representar dado de mercado ausente como `unknown`, nunca como zero, exibindo fonte, timestamp, frescor e cobertura. (origem: C-05, PRD §4) (affirmed 2026-10-26)"
- [memory:M4] `aidlc/spaces/default/memory/project.md#Mandated`: "ALWAYS validar o tenant no servidor em toda leitura e escrita de dados de cliente. (origem: PRD §11 e §16) (affirmed 2026-10-26)"
- [memory:M5] `aidlc/spaces/default/memory/project.md#Mandated`: "ALWAYS enviar a primeira leva de convites do beta a no máximo 20 pessoas e só para o modo PAPER (simulado), e liberar o REAL a convidados só depois, pelas etapas do rollout do REAL já afirmadas. (origem: pedido do fundador e Q9 do intent 261201-mainnet-beta-launch) (affirmed 2026-12-01)"

## Q1. [Produto] Qual problema pesa mais para o usuário hoje?

Hoje um bot parado fica na lista para sempre, e criar um bot exige informar um mint ou montar uma regra do scanner.

A. Criar bot exige conhecer mint ou regras do scanner, e isso trava quem está começando
B. A lista de bots acumula bots que não servem mais e não há como tirá-los
C. Os dois pesam igual
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Para quem é esta mudança, em primeiro lugar?

A. Os convidados do beta PAPER (até 20 pessoas)
B. Os convidados e o fundador, igualmente
C. Só o fundador, por enquanto (testes antes dos convites)
D. Not yet defined
X. Other (please specify)

[Answer]: B

## Q3. [Produto] Como você vai saber que deu certo? (select all that apply)

A. A maioria dos bots novos é criada sem informar mint nem regra
B. Um convidado cria o primeiro bot em poucos minutos, sem ajuda
C. Um bot criado em descoberta automática faz a primeira operação PAPER no mesmo dia
D. Excluir um bot nunca muda o P&L já registrado nem quebra a reconciliação
E. Not yet defined
X. Other (please specify)

[Answer]: A, B, C

## Q4. [Produto] Por que fazer isto agora?

A. Foi encontrado no teste local do fundador e precisa entrar antes dos convites do beta
B. Pode entrar depois dos convites, como melhoria do beta
C. Veio de pedido de convidados
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q5. [Produto] Quem está envolvido e o que cada um quer? (select all that apply)

A. O fundador, que decide, opera e responde pelo produto
B. Os convidados do beta, que criam e excluem bots
C. O administrador (hoje o próprio fundador), que acompanha bots e auditoria no admin
D. Not identified
X. Other (please specify)

[Answer]: A, B, C

## Q6. [Produto] Quem decide o escopo e a prioridade?

A. O fundador, sozinho
B. O fundador, ouvindo os convidados
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q7. [Produto] Precisa comunicar a mudança a alguém?

A. Não, além das aprovações deste fluxo
B. Uma nota curta aos convidados quando entrar
C. Um aviso dentro do app (por exemplo, na tela de criação do bot)
D. Not applicable
X. Other (please specify)

[Answer]: A

## Q8. [Produto] O que esta primeira versão deixa de fora? (select all that apply)

A. Descoberta automática no REAL: na primeira versão ela vale só para bots PAPER
B. Exclusão de bot REAL: na primeira versão só bots PAPER e rascunhos podem ser excluídos
C. Ajuste do filtro padrão pelo administrador: os valores ficam fixos no sistema
D. Desfazer uma exclusão (recuperar um bot excluído)
E. None
X. Other (please specify)

[Answer]: E (Não deixar nada de fora)

## Q9. [Produto] O que precisa estar pronto antes dos convites?

A Q4 diz que esta mudança entra antes dos convites do beta, e a Q8 diz que a primeira versão não deixa nada de fora (descoberta e exclusão também no REAL, ajuste do filtro pelo administrador e desfazer exclusão). A primeira leva de convites é só PAPER, então as partes do REAL não chegam aos convidados nessa fase.

A. Tudo, inclusive as partes do REAL, antes dos convites
B. Só a parte que os convidados usam (PAPER, rascunho e criação sem mint/regra) antes dos convites; as partes do REAL, o ajuste pelo administrador e o desfazer entram depois, neste mesmo trabalho
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Problema principal: criar bot exige conhecer mint ou regras do scanner (Q1)
- Para quem: convidados do beta e fundador, igualmente (Q2)
- Sucesso: a maioria dos bots novos sem mint nem regra; primeiro bot em poucos minutos, sem ajuda; primeira operação PAPER no mesmo dia (Q3)
- Por que agora: encontrado no teste local; entra antes dos convites do beta (Q4)
- Envolvidos: fundador, convidados do beta e administrador (Q5)
- Decide escopo e prioridade: o fundador, sozinho (Q6)
- Comunicação: nenhuma além das aprovações deste fluxo (Q7)
- Fora da primeira versão: nada (Q8)
- Antes dos convites: tudo, inclusive as partes do REAL, o ajuste pelo administrador e o desfazer (Q9)

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
