# Análise de viabilidade: site comercial público do MemeTrade

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- Entrada: `intent-statement.md` (estágio `intent-capture/`), aprovado em 2026-12-21.
- Respostas: `feasibility-questions.md`, Q1 a Q10, confirmadas pelo fundador.
- [memory:M1] `project.md#Forbidden`: CSP do `apps/web` só é afrouxada com decisão registrada do fundador.
- [memory:M2] `team.md#Deployment`: orçamento de US$ 400 por mês na conta `mainnet`.
- [memory:M3] `team.md#Way of Working`: nenhum workflow muda pelas mãos do AI-DLC.
- [memory:M4] `project.md#Mandated`: primeira leva de convites com no máximo 20 pessoas, só PAPER.
- [memory:M5] `project.md#Forbidden`: nenhuma promessa de lucro ou de detecção de fraude em telas ou comunicações.
- [memory:M6] `project.md#Forbidden`: nenhum convite antes da fatia verde na mainnet e das pendências SP-09, SP-10, SP-16, SP-17 e SP-18 fechadas.
- Código lido no commit `cbb6f99`: `apps/web/src/middleware.ts` (CSP com nonce por requisição), `infra/terraform/modules/services/alb.tf` (regras por host `api`, `web`, `admin`), `apps/api/.../identity/web/GuestCorsPolicy.java` (CORS do convidado), os filtros de limite de pedidos do scanner e das páginas legais, `apps/api/src/main/resources/terms/v4/privacy.txt` (política v4) e o canvas `docs/design/site-comercial/canvas/Main.dc.html`.

## Veredito

**Viável, com condições.** Nada no pedido exige tecnologia nova para o time: o site é uma página única, estática, com dois temas, um formulário de pedido de convite e uma contagem própria de visitas. As condições são três:

1. A CSP estrita precisa sobreviver ao site estático (sem nonce por requisição). É o maior risco técnico (R-01 no `raid-log.md`).
2. A política de privacidade precisa ganhar a finalidade "pedido de convite", com revisão do advogado, antes de o site ir ao ar [Q5]. É o caminho crítico fora do código.
3. A API ganha rotas públicas novas (pedido de convite e contagem de visitas), com limite de pedidos e CORS para o domínio raiz [Q3, Q4].

## Viabilidade técnica

### Onde o site roda

O site é estático, servido por S3 com CloudFront, fora do `apps/web` [Q1], no domínio raiz, com o `www` redirecionando [Q2]. Isso separa a página pública do app com login (cujo `/` é o painel) e não muda o balanceador nem os serviços no ECS.

Consequências:

- **CSP sem nonce.** A CSP do `apps/web` usa um nonce novo a cada requisição. Um site estático não tem requisição ao servidor da aplicação, então a CSP vem de um cabeçalho fixo do CloudFront e precisa autorizar scripts por hash (`'sha256-…'`), sem `'unsafe-inline'`. O script do tema, de texto fixo, cabe nisso. O ponto aberto é o que o gerador do site coloca na página: uma exportação estática do Next.js insere scripts inline próprios, que mudam a cada build; um gerador que não insere scripts inline deixa só o hash do tema. A escolha do gerador fica para o desenho, com este critério.
- **Formulário e contagem chamam a API de outro site.** O domínio raiz passa a ser uma origem nova para a API. Já existe uma política de CORS do convidado (`GuestCorsPolicy`), que ganha essa origem só para as rotas novas.
- **Sem dependência do `apps/web`.** O site não carrega o pacote do convidado nem o código de login; "Entrar" e os links legais apontam para o host do app [intent-statement.md].

### Temas claro e escuro

O canvas define as duas paletas e um botão "Tema escuro". O comportamento afirmado nos apps (tema claro na primeira visita, escolha guardada no `localStorage`, aplicada antes da primeira pintura por um script pequeno de texto fixo) é reproduzível no site estático, com o script autorizado por hash em vez de nonce.

### Fontes

O canvas usa Plus Jakarta Sans e JetBrains Mono, as mesmas fontes dos apps, que já existem como arquivos WOFF2 com a licença `OFL.txt`. O site serve as próprias cópias (a CSP aceita fonte só do próprio site).

### Pedido de convite

O pedido fica guardado no MemeTrade, e o fundador vê a lista no admin [intent-statement.md]. A rota é pública e sem login; a proteção é um limite por IP e por e-mail, e o mesmo e-mail não gera um segundo pedido [Q3]. O projeto já tem filtros de limite de pedidos (scanner, páginas legais) que servem de padrão. Os pedidos além de 20 ficam numa lista de espera, e o fundador escolhe quem convida [Q7] [memory:M4]. O pedido é apagado 90 dias depois, ou ao virar convite [Q6], o que pede uma limpeza por retenção no padrão das que existem.

### Contagem de visitas

A conversão é a razão entre pedidos e visitas, com uma contagem própria, sem cookie, sem terceiro e sem guardar IP [Q4]. Num site estático, a visita só chega ao MemeTrade se a página avisar a API (uma chamada pequena ao abrir) ou se os registros de acesso do CloudFront forem lidos. Os registros do CloudFront guardam o IP, então a chamada à API, que conta por dia sem guardar IP, é a opção que respeita a resposta Q4; a forma final fica para o desenho. Uma contagem assim conta aberturas da página, não pessoas.

### Rotas novas na API

As rotas públicas novas (pedido e contagem) entram no contrato do convidado e nas listas fechadas de rotas que os testes conferem (por exemplo, `RouteRegistryTest` e `U7ContractsTest`). A lista de pedidos no admin entra no contrato do admin. A API muda, então a publicação passa pelo portão de `ci` e `security` verdes e da aprovação do fundador; se a rota for considerada leitura pesada, também pelo `load-test`.

## Viabilidade regulatória

- **Dado pessoal novo.** O e-mail do pedido é dado pessoal e não está na política v4. A política ganha a finalidade e o prazo de guarda, com revisão do advogado antes da publicação; o formulário mostra uma frase curta com o link da política [Q5]. Os requisitos decidem a versão da política e o efeito no aceite dos usuários do app, porque uma versão nova hoje exige novo aceite.
- **Sem rastreamento.** A contagem própria mantém verdadeira a frase da política v4 sobre não usar ferramentas de análise de terceiros nem pixels de rastreamento [Q4]. Não há aviso de cookies, porque o site não grava cookie.
- **Textos do site.** Nenhum texto promete lucro ou detecção de fraude [memory:M5]. O canvas já traz o aviso de risco e o "maiores de 18 anos". O site convida para o beta, mas não envia convite: o envio continua preso às condições de [memory:M6].

## Viabilidade organizacional

- **Custo.** S3, CloudFront e o certificado do domínio raiz custam poucos dólares por mês no volume do beta e cabem no teto de US$ 400 [Q9] [memory:M2]. A estimativa é grosseira e é confirmada no desenho da infraestrutura.
- **Prazo.** Sem data fixa; o site precisa estar pronto antes da publicação na AWS e dos convites [Q10].
- **Pessoas.** O fundador decide sozinho; o advogado entra só na revisão da política [Q5].
- **Workflows.** O site novo precisa de lint, testes e build na CI, das capturas nos dois temas e, mais tarde, da publicação no S3. Pela regra do time, o AI-DLC entrega o texto pronto e o fundador altera os workflows [memory:M3].
- **Metas.** A meta das métricas é definida depois das 4 primeiras semanas de dados [Q8]; até lá, o sucesso é medido sem limite de aprovação.

## Alternativas consideradas

| Alternativa | Por que não | Fonte |
|---|---|---|
| App Next.js próprio no ECS, atrás do balanceador | Mantém o nonce por requisição, mas custa uma tarefa a mais e um serviço para operar; o fundador escolheu o estático | [Q1] |
| Dentro do `apps/web` | Mistura a página pública com o app de login e o pacote do convidado | [Q1] |
| CAPTCHA de terceiro | Exige abrir a CSP para um script de terceiro | [Q3] |
| Ferramenta de análise de terceiro | Contradiz a política v4 aprovada e exige abrir a CSP | [Q4] |

## Assumptions & Open Questions

- [assumption] O domínio raiz está na mesma zona de DNS do `app` e da `api`, na conta `mainnet` [Q2]; os requisitos confirmam o nome exato.
- O gerador do site estático (Next.js com exportação ou outro) fica para o desenho, com o critério de não pôr scripts inline além do script do tema (R-01).
- A versão da política com a finalidade "pedido de convite" e o efeito no aceite dos usuários do app ficam para os requisitos (I-01).
