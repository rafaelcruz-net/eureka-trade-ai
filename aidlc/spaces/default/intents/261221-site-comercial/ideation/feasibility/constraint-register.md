# Registro de restrições: site comercial público do MemeTrade

## Sources

- Entrada: `intent-statement.md` (estágio `intent-capture/`) e `feasibility-assessment.md` deste estágio.
- Respostas: `feasibility-questions.md`, Q1 a Q10.
- Regras do projeto: `aidlc/spaces/default/memory/project.md` e `team.md` (citadas por linha abaixo).
- Código lido no commit `cbb6f99` (ver `feasibility-assessment.md`).

## Restrições técnicas

| ID | Restrição | Origem |
|---|---|---|
| C-01 | O site é estático, servido por S3 com CloudFront, fora do `apps/web`. | [Q1] |
| C-02 | O site fica no domínio raiz; o `www` redireciona para ele. | [Q2] |
| C-03 | Sem `'unsafe-inline'` em `script-src` nem em `style-src`: a CSP do site autoriza scripts por hash, e nenhum elemento usa o atributo `style`. | `project.md#Forbidden` (CSP), `team.md#Code Style` (sem estilo inline) |
| C-04 | Nenhum script, fonte ou pixel de terceiro; fontes e imagens servidas pelo próprio site. | [Q3], [Q4], `team.md#Code Style` (fontes) |
| C-05 | Os dois temas do canvas, com o tema claro na primeira visita, a escolha guardada no aparelho e aplicada antes da primeira pintura, sem piscar. | `intent-statement.md`, `team.md#Code Style` (tema) |
| C-06 | Plus Jakarta Sans e JetBrains Mono, as fontes do canvas, como arquivos WOFF2 locais com a licença. | canvas, `team.md#Code Style` |
| C-07 | Textos de interface em português do Brasil, num catálogo, cobertos pela varredura de termos proibidos. | `team.md#Code Style`, [Q10] |
| C-08 | O pedido de convite e a contagem de visitas são rotas públicas novas da API, com CORS só para o domínio raiz e só nessas rotas. | [Q3], [Q4] |
| C-09 | Limite de pedidos por IP e por e-mail na rota do pedido; o mesmo e-mail não gera um segundo pedido. Sem CAPTCHA. | [Q3] |
| C-10 | A contagem de visitas não grava cookie nem guarda IP e conta visitas por dia. | [Q4] |
| C-11 | "Entrar" e os links legais apontam para o app; o site não tem login nem páginas legais próprias. | `intent-statement.md` |
| C-12 | Rotas novas entram no contrato OpenAPI e nas listas fechadas de rotas conferidas pelos testes. | `team.md#Code Style` (contrato), `project.md#Testing Posture` |

## Restrições regulatórias e de produto

| ID | Restrição | Origem |
|---|---|---|
| C-13 | A política de privacidade ganha a finalidade "pedido de convite" e o prazo de guarda, com revisão do advogado, antes de o site ir ao ar; o formulário mostra uma frase com o link da política. | [Q5] |
| C-14 | O pedido de convite é apagado 90 dias depois de feito, ou quando vira convite. | [Q6] |
| C-15 | Nenhum texto promete lucro ou garantia de detecção de fraude. | `project.md#Forbidden` |
| C-16 | Pedir convite não envia convite: os pedidos além de 20 ficam numa lista de espera, e o fundador escolhe no admin quem convida. A primeira leva vai a no máximo 20 pessoas, só PAPER. | [Q7], `project.md#Mandated` |
| C-17 | Nenhum convite sai antes da fatia verde na mainnet e das pendências SP-09, SP-10, SP-16, SP-17 e SP-18 fechadas. | `project.md#Forbidden` |
| C-18 | Só a página única do canvas, só em português do Brasil. | [Q10 da captura] |
| C-19 | O visual do `apps/admin` não muda por efeito do site (a lista de pedidos usa o kit do admin como está). | `project.md#Forbidden` |

## Restrições organizacionais

| ID | Restrição | Origem |
|---|---|---|
| C-20 | O custo novo na AWS cabe no teto de US$ 400 por mês da conta `mainnet`. | [Q9], `team.md#Deployment` |
| C-21 | Nenhum recurso fora da conta `mainnet` e da região `us-east-1`; nenhuma conta `devnet`. | `team.md#Deployment`, `project.md#Forbidden` |
| C-22 | Os workflows (`ci`, `captures`, publicação) mudam só pelas mãos do fundador, a partir de texto pronto entregue pelo AI-DLC. | `team.md#Way of Working` |
| C-23 | A prova de cada ponto de controle é o run verde do `ci` do commit; a troca de visual fecha cada parte com o run do `captures` nos dois temas, comparado com as pranchetas e aprovado pelo fundador. | `team.md#Walking Skeleton`, `project.md#Mandated` |
| C-24 | Sem data fixa; pronto antes da publicação na AWS e dos convites. | [Q10] |
| C-25 | O fundador decide sozinho; as aprovações nos pontos de controle bastam. | `stakeholder-map.md` (estágio `intent-capture/`) |

## Assumptions & Open Questions

- [assumption] O domínio raiz está na mesma zona de DNS do `app` e da `api` [Q2].
- C-03 depende do gerador do site (R-01 no `raid-log.md`).
