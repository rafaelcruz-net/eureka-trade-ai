# CI e entrega: U1 `u1-site-skeleton`

Fontes: `security-design.md` SD-8 e SD-12 a SD-15, `performance-design.md` PD-5 e PD-6, `scalability-design.md`, `reliability-design.md` RD-6, `observability-design.md` OD-5, `logical-components.md`, `components.md`, `functional-spec.md` F6, `contract-summary.md` C1, C8 e C9 e `infrastructure-design-questions.md`.

O AI-DLC não altera `.github/` nem o `verify.sh`. Ele entrega os textos prontos, e o responsável os aplica.

## Textos prontos

Ficam em `code-generation/textos-prontos/`, um arquivo por destino, com o lugar exato de cada trecho.

| Destino | Mudança | Quando |
|---|---|---|
| `.github/workflows/ci.yml` | job `site`; `waitlist-alerts` na lista do `promtool`; `site` na lista de espera do job `e2e` | no commit da Unit |
| `.github/workflows/security.yml` | `pnpm audit` do `apps/site`, com o mesmo corte (alto ou crítico) | no commit da Unit |
| `.github/dependabot.yml` | entrada npm de `/apps/site` com espera de 5 dias; `/apps/site` na lista de imagens | no commit da Unit |
| `scripts/verify.sh` | esperar o `site` saudável; `SITE_BASE_URL`; spec `e2e/site-waitlist` | no commit da Unit |
| `.github/workflows/site-captures.yml` | workflow novo e manual | no commit da Unit, antes do primeiro run de capturas |
| `.github/workflows/load-test.yml` | opção `waitlist` | antes da publicação da API |

O `WorkflowsTest` da API confere as permissões e as ações fixadas por SHA nos arquivos de workflow, inclusive no novo. Antes da entrega, o teste roda sobre uma cópia com os textos aplicados.

## Job `site`

Só leitura do conteúdo, sem segredo, com as mesmas ações fixadas do job `admin`:

1. instalar pelo lockfile;
2. lint, formatação e tipos;
3. Jest com o piso de 80%;
4. build, que inclui a guarda da CSP e o orçamento de peso.

O build usa os endereços locais. Paridade, contraste, fontes, termos proibidos e lista de pacotes são testes do Jest.

## O que barra o commit

| Etapa | Barra quando |
|---|---|
| `backend` | teste, cobertura, formatação, ArchUnit, composição ou regra de alerta falha |
| `frontend` | teste do `apps/web` ou do cenário de carga falha |
| `site` | qualquer passo acima falha |
| `contract` | o contrato gerado ou os tipos do `apps/web` divergem |
| `smoke` e `e2e` | o ambiente não sobe com o `site` ou um spec falha, inclusive o novo |
| `security` | segredo, achado alto ou crítico |

## Capturas do site

- A suíte fica em `apps/site/captures`, com o `@playwright/test` só no desenvolvimento, na versão do `apps/web`.
- O workflow é manual, só de leitura e sem segredo. Ele instala os três navegadores, gera o site, sobe só o servidor local e fotografa a página em 1280 px e 360 px, nos dois temas: 12 fotos por estado.
- Os estados são padrão, erro no campo, falha e recebido, com respostas simuladas. A API não sobe, e o run é curto.
- Ele falha se a página rolar para o lado em 360 px. As fotos ficam como artefato por 14 dias.

## Fechamento da Unit

1. Código, testes locais e textos prontos entregues.
2. O responsável aplica os textos e pede o commit e o push em `main`.
3. O `ci` do commit fica verde, com a árvore sem mudança fora dos registros. Essa é a prova do ponto de controle; o `verify.sh` não roda na máquina local.
4. O responsável dispara as capturas do site e compara com a prancheta, pela tabela do resumo da Unit.
5. O responsável aprova o ponto de controle.

Um erro 429 do Maven Central se resolve repetindo só o job que falhou.

## Carga

O cenário `waitlist` roda à mão no `load-test`. Ele não fecha a U1, mas a API com esta rota só é publicada com um run verde no mesmo SHA.

## Publicação e volta

Nada é publicado nesta Unit. Quando a API for publicada, vale o fluxo do projeto: `ci` e `security` verdes, carga verde, aprovação do fundador e atualização gradual. A migração só acrescenta, então a volta é só da imagem. A trava é ligada depois, numa implantação própria, com as condições de `infrastructure-specification.md`.

## Segredos

Nenhum segredo novo. Os endereços do build são públicos por natureza e ficam na página entregue.
