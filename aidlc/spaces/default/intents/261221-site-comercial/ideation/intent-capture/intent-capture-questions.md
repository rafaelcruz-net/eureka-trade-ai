# Captura da intenção — perguntas

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- [memory:M1] `aidlc/spaces/default/memory/project.md#Forbidden`: "NEVER prometer lucro ou garantia de detecção de fraude em telas ou comunicações. (origem: C-16) (affirmed 2026-10-26)"
- [memory:M2] `aidlc/spaces/default/memory/project.md#Forbidden`: "NEVER enviar convites antes de a fatia de ponta a ponta estar verde na mainnet e de as pendências SP-09, SP-10, SP-16, SP-17 e SP-18 estarem fechadas. (origem: Q6 e Q10 do intent 261201-mainnet-beta-launch) (affirmed 2026-12-01)"
- [memory:M3] `aidlc/spaces/default/memory/project.md#Mandated`: "ALWAYS enviar a primeira leva de convites do beta a no máximo 20 pessoas e só para o modo PAPER (simulado), e liberar o REAL a convidados só depois, pelas etapas do rollout do REAL já afirmadas. (origem: pedido do fundador e Q9 do intent 261201-mainnet-beta-launch) (affirmed 2026-12-01)"
- [memory:M4] `aidlc/spaces/default/memory/project.md#Forbidden`: "NEVER afrouxar a CSP do `apps/web` (por exemplo, `'unsafe-inline'` em `style-src`) sem uma decisão registrada do fundador. (origem: Q2 do Feasibility, C-03 e Q10 da descoberta de práticas do intent 261206-frontend-redesign) (affirmed 2026-12-06)"

## Q1. [Produto] Que problema o site comercial resolve?

Hoje o MemeTrade só tem o app (com login) e as páginas legais; o canvas desenha uma página pública com o pedido de convite. Qual é o problema principal que o site resolve?

A. Não existe uma página pública que explique o produto e colete pedidos de convite para o beta
B. Falta presença pública que passe confiança (o que o produto faz, segurança, risco) antes de alguém conectar a carteira
C. As duas coisas (A e B)
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Para quem é o site?

O canvas fala com quem opera memecoins da Solana, maiores de 18 anos, em português do Brasil.

A. Pessoas que ainda não conhecem o MemeTrade e podem pedir um convite
B. Pessoas que já receberam um convite e querem entender o produto antes de entrar
C. As duas (A e B)
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q3. [Produto] Por que agora?

O que dispara este trabalho neste momento?

A. Preparar a publicação na AWS e a primeira leva de convites do beta (só PAPER, até 20 pessoas)
B. Ter o site junto com os textos legais v4, que valem a partir de 2027-01-01
C. As duas (A e B)
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Produto] Como saber se o site deu certo? (select all that apply)

Medir visitas e conversão normalmente pede uma ferramenta de análise de acesso (e, com ela, aviso de cookies pela LGPD).

A. Número de pedidos de convite recebidos por semana
B. Taxa de visitantes que pedem convite (pede ferramenta de análise de acesso)
C. Nenhuma métrica nesta primeira versão; basta o site no ar, fiel ao canvas
D. Not yet defined
X. Other (please specify)

[Answer]: A, B

## Q5. [Produto] O que acontece com um pedido de convite?

O README do canvas deixa em aberto o destino do formulário "Pedir convite". O e-mail é dado pessoal (LGPD), então o destino decide onde ele fica guardado.

A. Fica guardado no próprio MemeTrade (API e banco), e o fundador vê a lista no app de administração
B. Vai por e-mail para o contato administrativo, sem guardar no MemeTrade
C. Vai para um serviço externo de formulário ou lista de e-mails
D. Not yet defined (decidir na análise de requisitos)
X. Other (please specify)

[Answer]: A

## Q6. [Produto] Para onde vão "Entrar" e os links legais?

O README também deixa em aberto o destino de "Entrar" e dos links Termos de uso, Política de privacidade e Aviso de risco.

A. "Entrar" abre a entrada do app; os links legais abrem as páginas públicas que o app já tem (versão vigente)
B. "Entrar" abre a entrada do app; os textos legais ganham páginas próprias dentro do site
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q7. [Produto] Quem são as partes interessadas? (select all that apply)

A. O fundador (responsável do projeto), que aprova o visual e o conteúdo
B. O advogado que aprovou os textos legais, para revisar as frases do site sobre risco, segurança e o que o produto promete
C. Os visitantes e os convidados do beta
D. Not identified (só o fundador)
X. Other (please specify)

[Answer]: A, C

## Q8. [Produto] Quem decide escopo e prioridade, e quem influencia?

A. O fundador decide sozinho; o advogado só influencia os textos
B. O fundador decide sozinho, sem ninguém que influencie
C. Not yet defined
X. Other (please specify)

[Answer]: B

## Q9. [Produto] Precisa de alguma comunicação além das aprovações de cada etapa?

A. Não; as aprovações nos pontos de controle bastam
B. Sim; os textos do site vão ao advogado antes da publicação
C. Not applicable
X. Other (please specify)

[Answer]: A

## Q10. [Produto] O que fica de fora desta primeira versão? (select all that apply)

O plano escolhido é o `mvp`. O canvas tem uma página única, só em português.

A. Outros idiomas (por exemplo, inglês)
B. Páginas além da página única do canvas (blog, preços, imprensa)
C. Ferramenta de análise de acesso e cookies de rastreamento
D. None (fica dentro tudo o que o canvas mostra, e nada além dele)
X. Other (please specify)

[Answer]: A, B

## Consolidated Summary Confirmation

- Problema (Q1): não existe uma página pública que explique o produto e colete pedidos de convite para o beta.
- Público (Q2): pessoas que ainda não conhecem o MemeTrade e podem pedir um convite.
- Por que agora (Q3): preparar a publicação na AWS e a primeira leva de convites do beta (só PAPER, até 20 pessoas).
- Sucesso (Q4): número de pedidos de convite por semana e taxa de visitantes que pedem convite (pede ferramenta de análise de acesso).
- Pedido de convite (Q5): fica guardado no próprio MemeTrade (API e banco), e o fundador vê a lista no app de administração.
- Links (Q6): "Entrar" abre a entrada do app; os links legais abrem as páginas públicas que o app já tem.
- Partes interessadas (Q7): o fundador e os visitantes e convidados do beta.
- Decisão (Q8): o fundador decide sozinho, sem ninguém que influencie.
- Comunicação (Q9): as aprovações nos pontos de controle bastam.
- Fora desta versão (Q10): outros idiomas e páginas além da página única do canvas; a análise de acesso fica dentro (por causa da Q4).

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
