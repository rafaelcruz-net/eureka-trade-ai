# Planejamento da entrega: perguntas

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `unit-of-work.md` e `unit-of-work-dependency.md` (estágio `units-generation/`), `contract-summary.md` (estágio `contract-design/`), `intent-backlog.md` (estágio `scope-definition/`) e `raid-log.md` (estágio `feasibility/`).

## Contexto

- Um Bolt é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda.
- A U1 vem primeiro porque é o esqueleto, a menor fatia que funciona de ponta a ponta (navegador, página do site, API e banco). As demais dependem dela.
- O WSJF (valor, urgência e redução de risco divididos pelo tamanho) já foi calculado no backlog: textos legais 10,5; lista de espera no admin 5,0; infraestrutura 4,3; página completa 2,6; contagem de visitas 2,0. Infraestrutura e contagem são Should; as outras são Must.
- A v4 dos textos entra em vigor em 2027-01-01. Se o advogado aprovar a finalidade "pedido de convite" antes disso, ela entra na v4; depois, vira v5, com novo aceite.
- A revisão das Units e dos contratos deixou aberto em qual Unit entra a linha do pedido de convite no catálogo de retenção.

## Q1. [Entrega] Em que ordem construir depois do esqueleto?

A. Must antes de Should e, dentro de cada classe, o WSJF: U1 esqueleto, U2 textos legais, U3 lista de espera no admin, U4 página completa, U5 infraestrutura, U6 contagem de visitas (Recomendado)
B. A página completa antes do admin: U1, U2, U4, U3, U5, U6
C. Só pelo WSJF: U1, U2, U3, U5, U4, U6
X. Other (please specify)

[Answer]: A

## Q2. [Entrega] Qual o tamanho de cada Bolt, e eles andam juntos ou em fila?

A. Um Bolt por Unit, um de cada vez, porque os commits entram direto em `main` e cada ponto de controle pede a CI verde (Recomendado)
B. Um Bolt por Unit, mas com a U1 dividida em dois: primeiro a API do pedido, depois o site
C. Um Bolt por Unit, com U2 a U5 em paralelo depois da U1
X. Other (please specify)

[Answer]: A

## Q3. [Jurídico] Quando o texto da política vai para o advogado?

A. Agora: eu entrego o rascunho do texto junto com este planejamento, para você mandar ao advogado já; a U2 aplica a versão aprovada (Recomendado)
B. Na U2, depois do esqueleto; provavelmente depois de 2027-01-01, e então como v5, com novo aceite de todos
X. Other (please specify)

[Answer]: A

## Q4. [Arquitetura] Em qual Unit entra a linha do pedido de convite no catálogo de retenção?

A. Na U1, junto com o expurgo: a U1 cria o campo da versão e a linha, marcada para a próxima versão dos textos, então v2, v3 e v4 continuam conferindo; a U2 fixa a versão definitiva com o texto aprovado (Recomendado)
B. Na U2, e a U1 fica sem declarar o expurgo no catálogo até lá
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Ordem: B1 (U1 esqueleto), B2 (U2 textos legais), B3 (U3 lista de espera no admin), B4 (U4 página completa), B5 (U5 infraestrutura), B6 (U6 contagem de visitas e conversão) [Q1].
- Um Bolt por Unit, um de cada vez; cada um fecha com a CI verde do commit e, quando muda tela, com as capturas comparadas com as pranchetas e aprovadas pelo fundador [Q2].
- O rascunho do texto da política para o advogado sai junto com este planejamento; a U2 aplica a versão aprovada: v4 se a aprovação e a mudança no repositório saírem antes de 2027-01-01, senão v5 com novo aceite [Q3].
- A linha do pedido de convite no catálogo de retenção e o campo da versão entram na U1, junto com o expurgo, marcados para a próxima versão dos textos; a U2 fixa a versão definitiva [Q4].
- Dependências externas: o advogado (política), o fundador aplicando os textos prontos dos workflows e a linha do `verify.sh`, o domínio e o certificado, e o primeiro `apply` da mainnet; nenhuma, além dos textos prontos da CI, trava a construção.

- Looks correct
- Request changes

[Answer]: Looks correct
