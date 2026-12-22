# Geração de Units: perguntas

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `components.md` e `decisions.md` (estágio `domain-design/`), `requirements.md`, `stories.md`, `mockups.md` e `interaction-spec.md`; `intent-backlog.md` (estágio `scope-definition/`), com as partes B1 a B6; `team.md` (esqueleto do intent: página mínima e pedido de convite de ponta a ponta).

## Contexto

- O backlog do escopo tem seis partes: B1 esqueleto (página mínima e pedido ponta a ponta), B2 texto da política para o advogado, B3 lista de espera no admin, B4 página completa do canvas, B5 infraestrutura na AWS e texto da publicação, B6 contagem de visitas e conversão.
- A prática do esqueleto está ligada: a primeira Unit é a menor fatia integrada que funciona (navegador → página estática do site → rota pública → banco).
- Pelo `team.md`, a API, o admin e o site saem no mesmo repositório e na mesma CI; não há implantação independente por Unit neste intent.

## Q1. [Arquitetura] Como dividir as Units?

A. Uma Unit por parte do backlog, seis no total: U1 esqueleto (site mínimo com tema, fontes, CSP por hash e formulário, e na API o módulo da lista de espera com a rota pública, a trava, os limites, a guarda de 90 dias e a migração `0038`); U2 textos legais (finalidade "pedido de convite", linha de retenção com a versão a partir da qual vale, conformidade); U3 lista de espera no admin (rotas do admin, emissão que apaga o pedido, tela); U4 página completa do canvas; U5 infraestrutura do site (Terraform e texto da publicação); U6 contagem de visitas e resumo de conversão (Recomendado)
B. Units por app: uma do site (U1 e U4 juntos), uma da API (pedido, admin e contagem), uma do admin, uma dos textos e uma da infraestrutura
C. Menos Units: esqueleto, resto do site, admin com a contagem, e textos com a infraestrutura
X. Other (please specify)

[Answer]: A

## Q2. [Arquitetura] Quais Units dependem de quais?

A. Só as dependências de código: U2, U3, U4 e U5 dependem de U1; U6 depende de U1 e de U3 (o resumo fica na tela da lista de espera). U2, U3, U4 e U5 podem ser feitas em paralelo depois do esqueleto (Recomendado)
B. Uma fila: cada Unit depende da anterior, na ordem do backlog
X. Other (please specify)

[Answer]: A

## Q3. [Arquitetura] Qual o tipo de cada Unit?

A. U1 `service` (site e API juntos na fatia), U2 `spec` (textos legais versionados e a conformidade), U3 `service` (rotas do admin e tela), U4 `ui`, U5 `packaging` (IaC e texto da publicação), U6 `service` (Recomendado)
B. Todas `service`, com todos os documentos de desenho em cada uma
X. Other (please specify)

[Answer]: A

## Q4. [Arquitetura] Onde fica o caminho da conversão de pedido em convite?

A. Na U3, junto com a tela: rota do admin, emissão na mesma transação e apagamento do pedido, e os testes antes do código da regra de apagamento ao virar convite; a U1 só recebe, guarda e expurga (Recomendado)
B. Na U1, com o resto da lógica de dado pessoal; a U3 fica só com a tela
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Seis Units, uma por parte do backlog [Q1]:
  - `u1-site-skeleton` (`service`): página mínima do `apps/site` (topo e chamada principal do canvas, os dois temas, fontes locais, script do tema, CSP por hash com a guarda do build, formulário) e, na API, o módulo da lista de espera com a rota pública do pedido, a trava, o CORS, os limites, o pedido único, a guarda de 90 dias e a migração `0038`, mais o spec de ponta a ponta da fatia.
  - `u2-legal-texts` (`spec`): finalidade "pedido de convite" e frase da contagem nos textos (v4 ou v5), linha de retenção com a versão a partir da qual vale e a conformidade.
  - `u3-admin-waitlist` (`service`): rotas do admin para listar, apagar e emitir convite, com a emissão e o apagamento na mesma transação, e a tela "Lista de espera".
  - `u4-full-page` (`ui`): a página completa do canvas, com prévia, recursos, passos, perguntas, aviso e rodapé, nos dois temas e em todas as larguras.
  - `u5-site-infra` (`packaging`): Terraform do S3, do CloudFront, do certificado, do DNS e do `www`, os testes da IaC e o texto pronto da publicação.
  - `u6-visits-conversion` (`service`): módulo da contagem de visitas, a chamada do site e o resumo de conversão na tela da lista de espera.
- Dependências só de código: U2, U3, U4 e U5 dependem de U1; U6 depende de U1 e de U3. Depois do esqueleto, U2 a U5 podem andar em paralelo [Q2].
- Tipos: U1, U3 e U6 `service`; U2 `spec`; U4 `ui`; U5 `packaging` [Q3].
- A conversão do pedido em convite (rota do admin, emissão e apagamento na mesma transação, testes antes do código) fica na U3; a U1 só recebe, guarda e expurga [Q4].
- Os textos prontos dos workflows (job `site`, `security`, Dependabot, capturas do site) saem com a U1; o da publicação, com a U5.

- Looks correct
- Request changes

[Answer]: Looks correct
