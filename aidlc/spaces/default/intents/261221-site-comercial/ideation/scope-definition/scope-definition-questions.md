# Definição do escopo — perguntas

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- Entradas: `intent-statement.md` (estágio `intent-capture/`), `feasibility-assessment.md`, `constraint-register.md` e `raid-log.md` (estágio `feasibility/`).
- [memory:M1] `aidlc/spaces/default/memory/team.md#Walking Skeleton`: "construímos primeiro uma fatia fina de ponta a ponta. A primeira Unit é a menor fatia integrada que funciona de verdade e passa por todos os estágios por Unit, inclusive geração de código, antes das demais."
- [memory:M2] `aidlc/spaces/default/memory/team.md#Deployment`: os intents de troca de visual não implantam nada; a publicação na AWS segue o fluxo do `deploy.yml` com a aprovação do fundador.

Contexto lido no código (commit `cbb6f99`): o admin já emite convites (`AdminInviteController`); o código do convite aparece uma vez e o fundador o entrega à pessoa por fora, porque o projeto não envia e-mail.

Capacidades levantadas a partir das entradas:

- P1. Página do site no canvas, nos dois temas, estática, com a CSP por hash.
- P2. Pedido de convite: formulário, rota pública na API, limite de pedidos, guarda de 90 dias.
- P3. Lista de pedidos (lista de espera) no admin.
- P4. Contagem própria de visitas e a conversão.
- P5. Política de privacidade com a finalidade "pedido de convite".
- P6. Infraestrutura do site na AWS (S3, CloudFront, certificado, DNS, `www`) e o texto pronto dos workflows.

## Q1. [Escopo] O que é Must nesta primeira versão?

A. P1, P2, P3 e P5 são Must; P4 (contagem de visitas) é Should e pode entrar depois da publicação, porque a meta só é definida depois de 4 semanas (Recomendado)
B. Todas (P1 a P6) são Must
C. Só P1 e P2 são Must; o resto é Should
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Escopo] O que o fundador faz com um pedido na lista do admin?

A. Vê a lista (e-mail, data, situação) e, num botão, emite um convite a partir do pedido; o código aparece uma vez para ser entregue por fora, e o pedido é apagado (Recomendado)
B. Só vê a lista e copia o e-mail; o convite continua sendo emitido na tela de convites que existe hoje
C. Vê a lista e pode apagar um pedido à mão, além de emitir o convite
D. Not yet defined
X. Other (please specify)

[Answer]: C

## Q3. [Sequência] Por onde começamos (a primeira fatia de ponta a ponta)?

A. Risco primeiro: a fatia é a página mínima no visual do canvas, estática, com o tema e a CSP por hash (R-01), e o formulário de pedido chegando à API e ao banco; o resto da página, a lista no admin e a contagem vêm depois (Recomendado)
B. Valor primeiro: o pedido de convite completo (site, API, admin), com a página no visual do canvas só no fim
C. Dependência primeiro: a infraestrutura na AWS e a política antes do código
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Escopo] A infraestrutura do site na AWS (P6) entra neste trabalho?

A. Entra o código Terraform (S3, CloudFront, certificado, DNS e `www`) e o texto pronto da publicação, sem `apply`; a publicação segue o fluxo de implantação de hoje (Recomendado)
B. Fica fora: um trabalho próprio de publicação cuida dela depois
C. Entra com o `apply` na conta `mainnet`
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q5. [Escopo] Como a mudança da política de privacidade (P5) entra?

A. Este trabalho escreve o texto da finalidade "pedido de convite" e do prazo, nos lugares da política que mudam, e entrega ao advogado; o site só vai ao ar depois da aprovação dele (Recomendado)
B. Fica com você e o advogado, fora deste trabalho; o site só espera a aprovação
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Must: a página nos dois temas (P1), o pedido de convite (P2), a lista no admin (P3) e a política de privacidade (P5); Should: a contagem de visitas (P4), que pode entrar depois da publicação [Q1].
- No admin, você vê a lista, emite o convite a partir de um pedido (o código aparece uma vez e o pedido é apagado) e pode apagar um pedido à mão [Q2].
- A primeira fatia é de risco: a página mínima no visual do canvas, estática, com o tema e a CSP por hash, e o formulário chegando à API e ao banco [Q3].
- A infraestrutura na AWS (P6) entra como código Terraform e texto pronto da publicação, sem `apply`, como Should, porque a Q1 não a listou entre as Must [Q4].
- Este trabalho escreve o texto da política nos trechos que mudam e o entrega ao advogado; o site só vai ao ar depois da aprovação dele [Q5].

- Looks correct
- Request changes

[Answer]: Looks correct
