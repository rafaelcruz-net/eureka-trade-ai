# Dependências externas

Um Bolt é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda. Esta lista tem o que a construção não resolve sozinha.

## O que trava um Bolt

| Dependência | Quem | Prazo | Trava | Se atrasar |
|---|---|---|---|---|
| Aprovação do texto da política com o pedido de convite | Advogado, pelo fundador | Antes de 2027-01-01 para entrar na v4; o tempo de resposta não é conhecido | Fechamento do B2 | O texto vira v5, com novo aceite; a publicação do site espera |
| Job `site` no `ci`, `pnpm audit` do site no `security` e entrada do Dependabot | Fundador, com o texto pronto do B1 | Antes do ponto de controle do B1 | Fechamento do B1 | O B1 fica aberto, porque o `ci` não provaria o site |
| Spec da fatia no `verify.sh` | Fundador | Antes do ponto de controle do B1 | Fechamento do B1 | O B1 fica aberto |
| Workflow de capturas do site | Fundador, com o texto pronto do B1 | Antes do primeiro run de capturas do site | Fechamento do B1 e do B4 | A comparação com as pranchetas espera |
| Entrada `screens` no `captures.yml`, pendente do intent `261216-web-canvas-fidelity` | Fundador | Antes das capturas do B3 | Capturas do B3 e do B6 | Rodar a suíte completa, mais demorada |

## O que trava só a publicação

| Dependência | Quem |
|---|---|
| Política aprovada e em vigor com a finalidade "pedido de convite" | Advogado e fundador |
| API com as rotas novas na mainnet, com o run verde do cenário de carga no mesmo SHA | Fundador |
| Domínio raiz, certificado e `apply` do Terraform do site | Fundador |
| Workflow de publicação do site aplicado | Fundador |
| Trava do pedido de convite ligada, numa implantação própria, depois da política em vigor | Fundador |

O envio dos convites continua preso às condições do lançamento do beta: a fatia verde na mainnet e as pendências SP-09, SP-10, SP-16, SP-17 e SP-18 fechadas.

## O que mandar ao advogado agora

O rascunho está em `rascunho-politica-pedido-de-convite.md`, nesta pasta, com os trechos novos e as perguntas.
