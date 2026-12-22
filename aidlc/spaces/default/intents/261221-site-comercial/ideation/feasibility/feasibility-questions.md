# Viabilidade e restrições — perguntas

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- [memory:M1] `aidlc/spaces/default/memory/project.md#Forbidden`: "NEVER afrouxar a CSP do `apps/web` (por exemplo, `'unsafe-inline'` em `style-src`) sem uma decisão registrada do fundador."
- [memory:M2] `aidlc/spaces/default/memory/team.md#Deployment`: "Orçamento de US$ 400 por mês na conta `mainnet`, com alertas a 80% e 100%."
- [memory:M3] `aidlc/spaces/default/memory/team.md#Way of Working`: "Nenhum workflow muda pelas mãos do AI-DLC."
- [memory:M4] `aidlc/spaces/default/memory/project.md#Mandated`: "ALWAYS enviar a primeira leva de convites do beta a no máximo 20 pessoas e só para o modo PAPER (simulado), e liberar o REAL a convidados só depois, pelas etapas do rollout do REAL já afirmadas."

Contexto lido no código (commit `cbb6f99`):

- O `/` do `apps/web` é o painel (tela com login); o app já tem as páginas públicas `/termos` e `/privacidade`.
- O balanceador na AWS encaminha por host: `api`, `web` e `admin`; um host desconhecido recebe 404.
- A CSP do `apps/web` é montada por requisição, com nonce em `script-src` e `style-src`, e `connect-src` só para o próprio site e a API.
- A política de privacidade v4 (aprovada pelo advogado, vigente em 2027-01-01) diz: "Não usamos cookies de publicidade, pixels de rastreamento nem ferramentas de análise de terceiros." Ela não cita o e-mail de um pedido de convite.
- O projeto não envia e-mail hoje (não há serviço de envio).

## Q1. [Arquitetura] Onde o site comercial roda?

A. Um app novo `apps/site` (Next.js, como os outros dois), num host próprio no mesmo balanceador, com a mesma CSP com nonce do `apps/web`. O painel continua no `/` do app. Custa uma tarefa pequena a mais no ECS. (Recomendado)
B. Dentro do `apps/web`, que passa a responder também no host do site. Não cria serviço, mas mistura a página pública com o app de login e com o pacote do convidado (`check:bundle`).
C. Páginas estáticas no S3 com CloudFront. É o mais barato por visita, mas sem nonce por requisição: o script do tema precisaria de hash na CSP, e o pedido de convite chamaria a API a partir de outro site.
D. Not yet defined
X. Other (please specify)

[Answer]: C

## Q2. [Infraestrutura] Em que endereço o site fica?

A. No domínio raiz, que já está na mesma zona de DNS do `app` e da `api`; o `www` redireciona para ele
B. O domínio raiz ainda não está comprado ou configurado; isso entra como dependência
C. Só no `www`, com o domínio raiz redirecionando
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q3. [Segurança] Como protegemos o formulário de pedido de convite contra abuso?

A rota do pedido é pública e sem login.

A. Limite de pedidos por IP e por e-mail na API; o mesmo e-mail não gera um segundo pedido. Sem CAPTCHA, sem script de terceiro e sem mudar a CSP. (Recomendado)
B. CAPTCHA de terceiro (por exemplo, Turnstile ou hCaptcha). Exige abrir a CSP para o script dele, com decisão registrada sua.
C. Confirmação por e-mail (o pedido só vale depois do clique no link). Exige um serviço de envio de e-mail, que o projeto não tem.
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Conformidade] Como medimos a conversão de visitantes?

A política v4 diz que o MemeTrade não usa ferramentas de análise de terceiros nem pixels de rastreamento.

A. Contagem própria, sem cookie e sem terceiro: o site conta as visitas por dia, sem guardar IP nem identificar a pessoa, e a conversão é a razão entre pedidos e visitas. A política não muda nessa parte. (Recomendado)
B. Ferramenta de terceiro sem cookies (por exemplo, Plausible). Exige mudar a política com o advogado e abrir a CSP.
C. Ferramenta com cookies (por exemplo, Google Analytics), com aviso de consentimento de cookies. Exige mudar a política com o advogado, abrir a CSP e ter o aviso no site.
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q5. [Conformidade] Como tratamos o e-mail do pedido de convite na política de privacidade?

O e-mail é dado pessoal, e a política v4 não cita essa finalidade.

A. A política ganha a finalidade "pedido de convite" e o prazo de guarda, com revisão do advogado antes da publicação do site; o formulário mostra uma frase curta com o link da política. A versão da política e o efeito no aceite dos usuários do app ficam para os requisitos. (Recomendado)
B. Só uma frase no formulário, sem mudar a política
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q6. [Conformidade] Por quanto tempo guardamos um pedido de convite?

A. Até 90 dias depois do pedido, e então ele é apagado; quando a pessoa recebe o convite, o pedido é apagado ao criar o convite (Recomendado)
B. Até o fim do beta
C. 12 meses
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q7. [Produto] O que acontece com os pedidos que passam de 20?

A primeira leva vai a no máximo 20 pessoas, só no PAPER.

A. Todos ficam numa lista de espera; você escolhe quem convida no admin, e o site não promete data de convite (Recomendado)
B. O formulário fecha quando chega a um número de pedidos que você define
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q8. [Produto] Qual é a meta das métricas de sucesso?

A. Sem meta numérica agora; você define a meta depois das 4 primeiras semanas de dados (Recomendado)
B. Uma meta já agora (diga qual, em Other)
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q9. [Organização] O custo novo na AWS cabe no orçamento?

Com o site estático (Q1 C), entram recursos novos na conta `mainnet`: um bucket S3, uma distribuição CloudFront e o certificado do domínio raiz. No volume do beta, a estimativa grosseira é de poucos dólares por mês, a confirmar no desenho da infraestrutura.

A. Sim, dentro do teto de US$ 400 por mês que já existe (Recomendado)
B. Não; o site não pode aumentar o custo mensal
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q10. [Organização] Existe data para o site ficar pronto?

A. Sem data fixa; ele precisa estar pronto antes da publicação na AWS e dos convites (Recomendado)
B. Data fixa (diga qual, em Other)
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- O site é estático (S3 com CloudFront), fora do `apps/web` [Q1], no domínio raiz, com o `www` redirecionando [Q2].
- O formulário de convite é protegido por limite por IP e por e-mail na API, sem CAPTCHA e sem script de terceiro [Q3].
- A conversão é medida por contagem própria de visitas, sem cookie, sem terceiro e sem guardar IP [Q4].
- A política de privacidade ganha a finalidade "pedido de convite" e o prazo de guarda, revisada pelo advogado antes da publicação [Q5]; o pedido é apagado em 90 dias ou ao virar convite [Q6].
- Os pedidos além de 20 ficam numa lista de espera, e o fundador escolhe quem convida no admin [Q7].
- A meta das métricas é definida depois das 4 primeiras semanas de dados [Q8].
- O custo novo (S3, CloudFront, certificado) cabe no teto de US$ 400 por mês [Q9]; não há data fixa, só "antes da publicação e dos convites" [Q10].

- Looks correct
- Request changes

[Answer]: Looks correct
