# Perguntas da Descoberta de Práticas

Contexto: o rascunho em `team-practices.md` repete as práticas já afirmadas e acrescenta o que este intent muda. Estas perguntas cobrem só o que ele não conseguiu decidir sozinho; o detalhe de cada uma está em `evidence.md`. Os desvios do intent anterior já foram decididos na Definição do escopo (Q2): deixam de valer.

## Q1. [CI] O texto da CI e das pendências já aplicadas deve ser atualizado?

No commit de partida, o job `frontend` também roda `node:test` e `check:bundle`, o `captures` já tem 180 minutos, o `charts` já está no `load-test.yml` e o `zz-admin-default-filter` já está no `verify.sh`.

A. Sim: o texto passa a dizer o que o repositório mostra e as pendências já aplicadas saem da lista; falta só o run do `charts` no SHA final
B. Não: manter o texto como está
X. Other (please specify)

[Answer]: A

## Q2. [CI] Como a lista de telas de uma parte chega ao run do `captures`?

A. Um campo `screens` no disparo manual do `captures.yml`, repassado à suíte, com a pasta de gravação apontando para o registro deste intent; o fundador aplica a mudança a partir de um texto pronto que a parte B1 entrega, antes do run da B2
B. Um arquivo versionado na suíte com a lista de telas da parte, trocado num commit, sem mudar o campo do workflow (o passo de coleta ainda precisa mudar)
X. Other (please specify)

[Answer]: A

## Q3. [Qualidade] O run do `captures` da primeira parte (B1) é completo?

Tirar as regras de base alcança todas as telas, e a paridade do kit e das fontes alcança o admin.

A. Sim: na B1, todas as telas do app e o `apps/admin` (para provar que o admin não mudou); da B2 em diante, só as telas da parte
B. Não: na B1, só as telas da parte (WebNav, WebTop, Entrar)
X. Other (please specify)

[Answer]: A

## Q4. [Qualidade] Como a fatia da B1 é provada no navegador?

A. Casos novos no spec só de leitura `canvas-fidelity-slice` (por exemplo, link com aparência de botão sem sublinhado e nenhuma violação de CSP, nos dois temas), sem pasta nova nem mudança no `verify.sh`
B. Uma pasta nova de spec, que o fundador acrescenta ao `verify.sh`
C. Nenhum spec novo: só testes Jest e o `captures`
X. Other (please specify)

[Answer]: A

## Q5. [Design] Como a comparação lado a lado chega ao fundador?

A. As capturas do run e as pranchetas abertas pelo fundador, com uma tabela por tela no resumo da Unit (captura, prancheta e desvios)
B. A suíte também fotografa cada prancheta e monta os pares lado a lado (mais trabalho na suíte)
X. Other (please specify)

[Answer]: A

## Q6. [Design] O que fazer com a prancheta Estilo, que não é uma tela?

A. É a referência dos valores comuns (fontes, cores, botões, selos, campo, cartão), conferida pelas telas da B1, sem captura própria
B. Vira uma tela de guia de estilo no app, fotografada pelo `captures`
X. Other (please specify)

[Answer]: A

## Q7. [Qualidade] O arquivo da Plus Jakarta Sans 500 passa do teto de bytes do teste de fontes. O que fazer?

Hoje os arquivos somam 101.108 bytes e o teto é 107.520; o arquivo novo tem cerca de 12 KB.

A. Subir o teto para 122.880 bytes (120 KiB); o arquivo entra também na pasta do admin e no `OFL.txt` dos dois apps, e o admin não carrega o peso 500, para o visual dele não mudar
B. Não acrescentar o arquivo e usar 600 onde a prancheta pede 500
X. Other (please specify)

[Answer]: A

## Q8. [Código] Como manter a paridade do tema com o admin?

A. Variáveis novas do canvas entram com a mesma linha no `theme.css` do admin (o arquivo dele muda, o visual não), as 5 diferenças aceitas continuam, nenhuma variável usada pelo admin muda de valor, e quando o app precisa de outro valor cria-se uma variável nova
B. O tema do app passa a divergir do admin e o teste de paridade aceita a diferença
X. Other (please specify)

[Answer]: A

## Q9. [Código] Onde ficam as variantes de componente que só o app usa?

A. Em arquivos só do app em `src/components/ui`, numa lista fechada do teste de paridade do admin
B. No mesmo arquivo do kit, como variante nova nos dois apps
X. Other (please specify)

[Answer]: A

## Q10. [Código] As larguras e alturas do canvas que se repetem entre telas viram variáveis do tema?

Por exemplo, o conteúdo de 1180 px, os formulários de 880 px, a conta de 960 px e o topo de 73 px.

A. Sim, as que se repetem; um valor de uma tela só pode ficar na classe dela
B. Não: ficam nas classes das telas
X. Other (please specify)

[Answer]: A

## Q11. [Código] O que fica na base do `globals.css` do app?

A. Só `html`, `body` e o foco visível (`:focus-visible`); o `h1` só se a prancheta não for atendida pelas classes das telas
B. Também os tamanhos de h2 e h3, como hoje
X. Other (please specify)

[Answer]: A

## Q12. [Produto] Estas regras viram regras permanentes do projeto?

(a) ALWAYS fechar cada parte de uma troca de visual que segue um canvas só depois do `ci` verde e do `captures` da parte comparado com as pranchetas e aprovado pelo fundador; (b) NEVER mudar o visual do `apps/admin` por efeito de uma mudança feita para o `apps/web`.

A. Sim, as duas
B. Só a (a)
C. Só a (b)
D. Nenhuma: ficam só como práticas da equipe
X. Other (please specify)

[Answer]: A

## Q13. [Qualidade] Como fica a referência de casos dos testes de ponta a ponta?

O intent anterior mediu 110 casos e deixou sem causa a diferença para os 125 de antes.

A. Medir de novo com `playwright test --list` no commit de partida da B1, registrar o número no resumo da Unit e, se a diferença antiga continuar sem causa, levá-la ao fundador junto
B. Usar os 110 casos do intent anterior como referência
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
