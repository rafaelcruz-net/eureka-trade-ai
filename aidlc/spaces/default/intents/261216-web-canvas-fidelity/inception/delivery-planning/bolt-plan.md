# Plano de Bolts

Entradas: `inception/units-generation/unit-of-work.md`, `unit-of-work-dependency.md` e `unit-of-work-story-map.md`, `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md`, `inception/refined-mockups/mockups.md`, `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md` e `inception/practices-discovery/team-practices.md`.

Um Bolt é uma passada de construção sobre uma Unit, que termina em algo que roda. Um Bolt por Unit, um por vez (Q2, Q3); a construção roda Unit por Unit, em série. Cada Bolt fecha com o run verde do `ci` do commit e o `captures` da parte comparado lado a lado com as pranchetas e aprovado pelo fundador (regra do projeto).

## B1 U1 u1-base (fatia fina)

- **Fatia fina**: sim. É a primeira versão mínima que atravessa o sistema de ponta a ponta: navegador → entrada e moldura no visual do canvas → telas atuais sobre o tema e o kit novos → API → banco, com o mercado simulado.
- **Histórias**: US1.1 a US1.6.
- **Pronto quando**: o `globals.css` só com a base mínima; o tema com os valores do canvas e as linhas de paridade no admin; o kit ajustado; a Plus Jakarta Sans 500; a moldura e a entrada das pranchetas; o filtro de telas na suíte do `captures` e o texto pronto do campo `screens`; os casos novos do `canvas-fidelity-slice`; a contagem de casos medida no commit de partida, sem perda; `ci` verde; run completo do `captures` (app e admin) nos dois temas, com a tabela por tela, aprovado pelo fundador.
- **O que prova**: que tirar as regras de base e mudar o tema e o kit deixa as telas no visual do canvas sem mudar o admin nem quebrar testes.
- **Demo**: a entrada, o menu e o topo iguais às pranchetas Entrar, WebNav e WebTop, nos dois temas, e o admin igual ao de antes.
- **Verificação**: o comando de verificação do intent, o run do `ci` do commit.

## B2 U2 u2-painel-scanner

- **Histórias**: US2.1 a US2.4.
- **Pronto quando**: painel e scanner iguais às pranchetas nos dois temas, com os estados; a última ordem no contrato (`lastOrder`), em lote por modo, com os testes de contrato, o isolamento por conta e o cenário de carga do painel; `ci` verde; `captures` das telas da parte, aprovado.
- **O que prova**: que a leitura nova da lista de bots aguenta o painel sem cruzar modos.
- **Demo**: o painel com "Seus bots" e a coluna "Última ordem", e o scanner, nos dois temas.

## B3 U3 u3-resto-paper

- **Histórias**: US3.1 a US3.10.
- **Pronto quando**: as telas de bots, P&L, conta, convite, novo aceite, termos, privacidade e a página não encontrada iguais às pranchetas nos dois temas; a comparação com o período anterior no contrato, calculada pelos retratos com testes de resultado conhecido antes do código; `ci` verde; `captures` das telas da parte, aprovado.
- **O que prova**: que a comparação do P&L é exata e nunca mostra zero no lugar de "desconhecido".
- **Demo**: o P&L com a caixa marcada em Hoje e 7 dias, e as demais telas do PAPER.

## B4 U4 u4-real

- **Histórias**: US4.1 a US4.6.
- **Pronto quando**: as telas do REAL iguais às pranchetas nos dois temas, com "Sacar" na cor principal (desvio registrado) e o saque como hoje; `ci` verde; `captures` das telas do REAL e o run completo final (app e admin), aprovados.
- **O que prova**: que o app inteiro segue o canvas e a publicação pode seguir.
- **Demo**: as telas do REAL e a comparação final de todas as telas.
