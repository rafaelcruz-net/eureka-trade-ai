# Units de trabalho: site comercial

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `components.md` e `decisions.md` (estágio `domain-design/`); `requirements.md`, `stories.md`, `mockups.md`, `interaction-spec.md`; `intent-backlog.md` (estágio `scope-definition/`, partes B1 a B6); `team.md` (fatia do intent `261221-site-comercial`).
- Respostas: `units-generation-questions.md` Q1 a Q4.

## Units

| Unit ID | Directory | Parte do backlog | Kind | Complexidade | Implantação |
|---|---|---|---|---|---|
| U1 | `u1-site-skeleton` | B1 | service | L | Compartilhada: site estático novo e o monólito da API |
| U2 | `u2-legal-texts` | B2 | spec | S | Embutida: textos versionados da API |
| U3 | `u3-admin-waitlist` | B3 | service | M | Compartilhada: monólito da API e `apps/admin` |
| U4 | `u4-full-page` | B4 | ui | L | Compartilhada: site estático da U1 |
| U5 | `u5-site-infra` | B5 | packaging | M | Própria: Terraform do site, sem `apply` |
| U6 | `u6-visits-conversion` | B6 | service | M | Compartilhada: monólito da API, site e admin |

A divisão segue uma Unit por parte do backlog [Q1]. Os tipos seguem Q3. Todas as Units ficam no mesmo repositório e entram em `main` pela mesma CI; nenhuma tem implantação independente neste intent.

## U1. `u1-site-skeleton`: esqueleto do site e do pedido de convite

- **Descrição**: a menor fatia integrada que funciona: navegador → página estática mínima do `apps/site` → rota pública do pedido → tabela nova no banco.
- **Componentes**: CommercialSite (parte mínima), SiteSecurityPolicy, Waitlist (recebimento, guarda e expurgo), Shared e Identity no que a rota pública precisa (CORS, limitador por IP, isenção da autenticação).
- **Responsabilidades**:
  - Criar o `apps/site` com pnpm próprio, Node 24, lockfile, ESLint, Prettier, TypeScript estrito e Jest com o piso de 80%.
  - Copiar do `apps/web` o tema, as fontes com o `OFL.txt`, o script do tema e o `cn()`, com o teste de paridade; criar o `site-theme.css`, o catálogo de textos, o `font-guard` e o teste de termos proibidos do site.
  - Construir a tela T1 mínima: o topo com a marca, o botão de tema e "Entrar"; a chamada principal com o formulário de pedido de convite (T5) e os estados enviando, recebido, erro de campo e falha; o link "Pular para o conteúdo".
  - Gerar a CSP por hash no build num arquivo único e rodar a guarda da CSP sobre a saída; servir a saída localmente com essa CSP no ambiente de teste.
  - Na API, criar o módulo `waitlist` com a rota pública do pedido, a trava por configuração, o CORS só da origem do site, o limite por IP, o pedido único por e-mail, a resposta igual, o total diário de pedidos novos, a guarda de 90 dias com a limpeza de hora em hora, a declaração do expurgo, a linha do pedido no `RetentionCatalog` com o campo da versão a partir da qual cada linha vale (marcada para a próxima versão dos textos, sem mudar a conformidade da v2, da v3 e da v4), as métricas e a migração `0038` com `--rollback`.
  - Entrar a rota no `openapi-guest.yaml`, no `tenancy/route-registry.yml` e nas listas fechadas de rotas.
  - Escrever o spec de ponta a ponta da fatia (tema escuro na primeira pintura depois de recarregar, nenhuma violação de CSP, pedido recebido, segundo pedido do mesmo e-mail, axe nos dois temas), que o responsável acrescenta ao `verify.sh`.
  - Entregar os textos prontos do job `site` do `ci`, do `pnpm audit` no `security`, da entrada do Dependabot, do workflow de capturas do site e do cenário de carga da rota do pedido.
  - Criar a suíte de capturas própria do `apps/site`.
- **Notas e restrições**: os testes do pedido único, da guarda de 90 dias e da limpeza vêm antes do código (lógica de dado pessoal). Nenhum log ou erro leva e-mail, IP ou corpo. O admin não muda.
- **Repos prováveis**: `apps/site`, `apps/api`, `scripts/load`, `apps/web/e2e` (spec da fatia).

## U2. `u2-legal-texts`: textos legais com a finalidade "pedido de convite"

- **Descrição**: o texto revisado da política para o advogado e a conformidade da retenção.
- **Componentes**: Identity (textos legais versionados), Privacy (catálogo de retenção e conformidade).
- **Responsabilidades**:
  - Acrescentar à política a finalidade "pedido de convite", o prazo de 90 dias, o apagamento ao virar convite e a frase da contagem de visitas, na v4 se o advogado aprovar antes de 2027-01-01, ou numa v5 com novo aceite.
  - Fixar na linha do pedido de convite, criada na U1, a versão definitiva dos textos (v4 ou v5) e pôr a mesma linha no `retention.tsv` dessa versão, sem mudar a v2 nem a v3 (decisão do planejamento da entrega, Q4).
  - Entregar o texto para o advogado e a lista do que muda.
- **Notas e restrições**: a frase provisória do formulário da U1 é trocada pela final depois da aprovação. A publicação espera a aprovação do advogado.
- **Repos prováveis**: `apps/api` (recursos de termos, `privacy`), `docs/privacy`.

## U3. `u3-admin-waitlist`: lista de espera no admin

- **Descrição**: a tela "Lista de espera" e as rotas do admin, com a conversão do pedido em convite.
- **Componentes**: Waitlist (rotas do admin, emissão e apagamento), AdminWaitlistScreen, Identity (emissão de convite e lista de contas), Audit.
- **Responsabilidades**:
  - Rotas do admin para listar os pedidos (mais antigos primeiro), apagar um pedido e emitir o convite, no `openapi-admin.yaml` e nas listas fechadas.
  - Emitir o convite e apagar o pedido na mesma transação, com auditoria só do identificador do pedido; os testes dessa regra vêm antes do código.
  - Tela T6 e T7: item no menu com ícone, tabela com e-mail, data e "até", carregando, vazio, erro, `TableScroll` em 360 px, diálogo de convite com o e-mail, "Copiar e-mail" e o aviso, e a confirmação de apagar.
  - A tela da lista de espera nas capturas do `apps/web/e2e-captures/` pelo filtro de telas, nos dois temas.
- **Notas e restrições**: usa o kit do admin como está; nenhum visual do admin muda.
- **Repos prováveis**: `apps/api` (`waitlist`), `apps/admin`.

## U4. `u4-full-page`: página completa do canvas

- **Descrição**: o resto da página do site, a partir das pranchetas.
- **Componentes**: CommercialSite (página completa).
- **Responsabilidades**:
  - Telas T1 a T4 completas: prévia do app (região de rolagem fora da imagem), recursos, passos, perguntas com o acordeão de uma pergunta por vez e todas abertas sem JavaScript, aviso de risco e maiores de 18 anos, rodapé com os links de Termos de uso e Política de privacidade apontando para o app.
  - Larguras de 320 px a 1440 px sem rolagem lateral, nos dois temas, com o spec e o axe.
  - A comparação das capturas do site com as pranchetas, numa tabela no resumo da Unit, com os desvios D1 a D8.
- **Notas e restrições**: todo script novo entra pelo hash; nada de terceiro; nenhum atributo `style`.
- **Repos prováveis**: `apps/site`.

## U5. `u5-site-infra`: infraestrutura do site

- **Descrição**: a infraestrutura do site escrita e testada à mão, sem `apply`.
- **Componentes**: nenhum componente de código; é a dependência externa S3 e CloudFront do CommercialSite.
- **Responsabilidades**:
  - Terraform do bucket S3 privado lido só pelo CloudFront, do CloudFront com a política de cabeçalhos que lê o arquivo de CSP do build, do certificado em `us-east-1` para o domínio raiz e o `www`, do DNS e do redirecionamento do `www`, dentro da conta `mainnet` e do teto de US$ 400 por mês.
  - Testes em `infra/terraform/tests/`, `terraform validate` e Checkov rodados à mão, com o resultado no resumo da Unit.
  - Texto pronto do workflow de publicação (envio ao S3 e invalidação, credencial por OIDC restrita ao bucket e à invalidação, marcação pelo SHA, rollback e smoke do site).
- **Notas e restrições**: nenhum `plan` contra a conta real e nenhum `apply` neste intent; nenhum workflow muda pelas mãos do AI-DLC.
- **Repos prováveis**: `infra/terraform`, `docs/runbooks`.

## U6. `u6-visits-conversion`: contagem de visitas e conversão

- **Descrição**: a contagem diária de visitas e o resumo de conversão no admin.
- **Componentes**: SiteVisits, Administration (resumo), CommercialSite (chamada da contagem), AdminWaitlistScreen (resumo no topo).
- **Responsabilidades**:
  - Na API, o módulo `sitevisits` com a rota pública da contagem (CORS só do site, 60 por minuto por IP, `Idempotency-Key`, robôs declarados fora, sem cookie nem IP), o escopo de idempotência público que ela usar (C7) e o total diário em UTC.
  - Na administração, o resumo de hoje, 7 dias e 28 dias, com conversão em decimal exato, "sem dados" com zero visitas e o valor real acima de 100%.
  - No site, a chamada da contagem a cada abertura, sem repetir em falha, com o `connect-src` da API.
  - No admin, a tabela de resumo no topo da lista de espera.
  - O cenário de carga ampliado com a rota da contagem.
- **Notas e restrições**: nunca grava cookie nem IP; a contagem não depende da trava do pedido.
- **Repos prováveis**: `apps/api` (`sitevisits`, `administration`), `apps/site`, `apps/admin`, `scripts/load`.
