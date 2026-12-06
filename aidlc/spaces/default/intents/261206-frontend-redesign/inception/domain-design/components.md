# Componentes — Novo visual do frontend

Base:

- `inception/requirements-analysis/requirements.md` (FR1 a FR5, NFR1 a NFR10);
- `inception/user-stories/stories.md` (US1.1 a US5.2);
- `inception/refined-mockups/design-system-mapping.md` e `mockups.md`;
- `inception/practices-discovery/team-practices.md`;
- `aidlc/spaces/default/codekb/eureka-trader-ai/architecture.md` e `component-inventory.md`;
- `domain-design-questions.md` (Q1 a Q3).

Este trabalho não cria entidade de negócio, regra nem contrato. Os componentes abaixo são blocos de interface e de proteção dos dois apps Next.js, organizados por app e por camada, na ordem tema, componentes base, moldura e telas (Q1). Backend, TxSigner e contratos ficam como estão.

```yaml
components:
  - name: ThemeSystem
    summary: Tema escuro único (variáveis CSS) copiado igual nos dois apps.
    behaviour: >
      Define os papéis de cor, raio, fontes e regras globais (movimento reduzido) num único arquivo de variáveis CSS
      por app, com conteúdo idêntico nos dois apps. Um teste Jest de cada app compara o arquivo com o do outro app e
      falha se forem diferentes (Q2). O teste de contraste lê este arquivo e exige 4,5:1 para texto e 3:1 para borda
      de campo e anel de foco. Substitui o tokens.ts e o :root antigo de cada app.
    responsibilities:
      - papéis de cor, raio e escala do tema escuro
      - regra global de prefers-reduced-motion
      - paridade do arquivo entre os dois apps
      - base do teste de contraste
    depends_on: []
    dependents:
      - component: WebUiKit
        interaction: lê as variáveis do tema nas classes dos componentes
      - component: AdminUiKit
        interaction: lê as variáveis do tema nas classes dos componentes
    external_dependencies:
      - name: Tailwind CSS v4 (@tailwindcss/postcss)
        kind: other
        purpose: processa o arquivo de tema e as classes utilitárias no build
    entities:
      - name: ThemeTokens
        identifier: tokenName
        attributes: [tokenName, value, role]

  - name: WebCspPolicy
    summary: Política de conteúdo estrita do apps/web, com nonce por pedido.
    behaviour: >
      Mantém style-src 'self' 'nonce-…' sem 'unsafe-inline' (NFR3, project.md Forbidden). Gera o nonce por pedido e o
      repassa em x-nonce para o layout. Nenhum afrouxamento sem decisão registrada do fundador.
    responsibilities:
      - cabeçalho Content-Security-Policy do apps/web
      - nonce por pedido disponível para os componentes que injetam <style>
    depends_on: []
    dependents:
      - component: WebUiKit
        interaction: obtém o nonce para o <style> da trava de rolagem do Radix
    external_dependencies: []
    entities: []

  - name: WebUiKit
    summary: Componentes base do apps/web (shadcn/ui copiados, controles nativos estilizados e diálogos base).
    behaviour: >
      Contém os componentes do shadcn/ui em src/components/ui que o app usa, o helper cn(), as classes dos controles
      nativos que os testes dirigem (select, checkbox, radio) e os dois componentes base de diálogo que ficam onde estão
      hoje (features/bots/Dialog.tsx e features/real/components/ModalDialog.tsx), agora com o Dialog/AlertDialog do
      Radix por dentro e a mesma interface pública, títulos, papéis e data-testid de hoje (Q3). Sem propriedade style,
      sem texto de interface próprio. A dica de valor do scanner continua própria (MarketValueCell, RiskCell).
    responsibilities:
      - componentes visuais base do apps/web
      - controles nativos com o visual do tema onde um teste dirige o campo
      - diálogos base com foco preso e devolvido
      - aplicação do nonce no <style> injetado pelo Radix
    depends_on:
      - component: ThemeSystem
        interaction: usa as variáveis de cor, raio e fontes
        style: sync
      - component: WebCspPolicy
        interaction: lê o nonce do pedido para os componentes com trava de rolagem
        style: sync
    dependents:
      - component: WebShell
        interaction: monta a moldura com Sheet, Badge, Button e Separator
      - component: WebScreens
        interaction: monta as telas com Card, Table, Badge, Tabs, Alert, Skeleton e os diálogos base
    external_dependencies:
      - name: Radix UI (@radix-ui/*), lucide-react, clsx, tailwind-merge, class-variance-authority
        kind: other
        purpose: primitivas acessíveis, ícones e composição de classes
    entities: []

  - name: WebShell
    summary: Moldura do apps/web (barra lateral, topo, painel em tela estreita, avisos, pular para o conteúdo).
    behaviour: >
      Barra lateral fixa de 240 px a partir de 1280 px com os itens e a ordem de hoje e aria-current no item atual;
      "Carteira do bot" com o selo REAL só com o REAL ligado. Topo com o selo Simulado e o selo da carteira (sem menu,
      como hoje). Abaixo de 1280 px, a navegação abre num Sheet com foco preso. Mantém o link de pular para o conteúdo,
      o aviso de computador (exceto termos e privacidade) e a região de avisos.
    responsibilities:
      - navegação principal do apps/web
      - topo com selos Simulado e carteira
      - comportamento em tela estreita
    depends_on:
      - component: WebUiKit
        interaction: usa Sheet, Badge, Button e Separator
        style: sync
    dependents:
      - component: WebScreens
        interaction: envolve cada tela logada
    external_dependencies: []
    entities:
      - name: NavigationItem
        identifier: section
        attributes: [section, href, label, visibleWhenRealOn]

  - name: WebScreens
    summary: As 20 telas do apps/web com o visual novo, nas features de hoje.
    behaviour: >
      Migra cada tela (W1 a W20) para os componentes e o tema novos sem mudar conteúdo, rotas, textos, data-testid,
      papéis, rótulos nem comportamento. Cartões Simulado e Real nunca somados; unknown nunca zero; avisos obrigatórios
      mantidos; estados de carregando, erro e vazio com visual próprio; valores do REAL só por features/real/money.ts.
      Remove o CSS antigo do apps/web no fim da parte B3.
    responsibilities:
      - telas do apps/web (entrar, painel, scanner, bots, P&L, conta, convite, novo aceite, termos, privacidade, REAL)
      - estados de tela e avisos obrigatórios
      - remoção do CSS antigo do apps/web
    depends_on:
      - component: WebShell
        interaction: renderizadas dentro da moldura
        style: sync
      - component: WebUiKit
        interaction: compõem as telas com os componentes base
        style: sync
    dependents: []
    external_dependencies:
      - name: API Spring Boot (/api/v1)
        kind: third-party-api
        purpose: dados das telas, pelos mesmos clientes gerados do OpenAPI de hoje
    entities: []

  - name: WebDependencyGuard
    summary: Lista fechada de dependências do apps/web (real-lint.test.ts).
    behaviour: >
      Aceita as dependências de hoje e os pacotes de interface usados, pelo nome exato; continua recusando o SDK Solana
      e qualquer biblioteca de transação (NFR4).
    responsibilities:
      - lista fechada de dependencies do apps/web
    depends_on: []
    dependents: []
    external_dependencies: []
    entities:
      - name: AllowedDependency
        identifier: packageName
        attributes: [packageName, reason]

  - name: AdminUiKit
    summary: Componentes base do apps/admin (cópia dos componentes do web que o admin usa e o diálogo base do admin).
    behaviour: >
      Mesmas regras do WebUiKit para o admin. O diálogo base fica onde está (admin/src/components/Dialog.tsx), com o
      Radix por dentro e a mesma interface. O elemento com data-state da tela de estado do sistema nunca vira componente
      do Radix (FR1.8).
    responsibilities:
      - componentes visuais base do apps/admin
      - diálogo base do admin
    depends_on:
      - component: ThemeSystem
        interaction: usa as variáveis de cor, raio e fontes
        style: sync
    dependents:
      - component: AdminShell
        interaction: monta a moldura do admin
      - component: AdminScreens
        interaction: monta as telas do admin
    external_dependencies:
      - name: Radix UI (@radix-ui/*), lucide-react, clsx, tailwind-merge, class-variance-authority
        kind: other
        purpose: primitivas acessíveis, ícones e composição de classes
    entities: []

  - name: AdminShell
    summary: Moldura do apps/admin (barra lateral, topo "Administração", painel em tela estreita).
    behaviour: >
      Mesmo layout do web com os itens do admin; sem aviso de computador (o admin não tem hoje); termos e privacidade
      continuam fora da moldura; usável e sem rolagem lateral em 360 px.
    responsibilities:
      - navegação do apps/admin
      - comportamento em tela estreita do admin
    depends_on:
      - component: AdminUiKit
        interaction: usa Sheet, Badge, Button e Separator
        style: sync
    dependents:
      - component: AdminScreens
        interaction: envolve cada tela do admin
    external_dependencies: []
    entities:
      - name: AdminNavigationItem
        identifier: href
        attributes: [href, label, group]

  - name: AdminScreens
    summary: As 17 telas do apps/admin com o visual novo.
    behaviour: >
      Migra A1 a A17 sem mudar conteúdo, rotas, textos, data-testid, papéis, rótulos nem comportamento; kill switch e
      ações do REAL mantêm os diálogos de hoje; remove o CSS antigo do apps/admin no fim da parte B4.
    responsibilities:
      - telas do apps/admin
      - remoção do CSS antigo do apps/admin
    depends_on:
      - component: AdminShell
        interaction: renderizadas dentro da moldura
        style: sync
      - component: AdminUiKit
        interaction: compõem as telas
        style: sync
    dependents: []
    external_dependencies:
      - name: API Spring Boot (/api/v1/admin)
        kind: third-party-api
        purpose: dados das telas, pelos mesmos clientes gerados do OpenAPI de hoje
    entities: []

  - name: AdminDependencyGuard
    summary: Lista fechada de dependências do apps/admin (real-lint.test.ts).
    behaviour: >
      Mesma regra do WebDependencyGuard, com os pacotes de interface que o admin usa.
    responsibilities:
      - lista fechada de dependencies do apps/admin
    depends_on: []
    dependents: []
    external_dependencies: []
    entities:
      - name: AdminAllowedDependency
        identifier: packageName
        attributes: [packageName, reason]
```

## Diagrama dos componentes

```mermaid
graph LR
  ThemeSystem
  WebCspPolicy
  WebUiKit -->|usa o tema| ThemeSystem
  WebUiKit -->|nonce do pedido| WebCspPolicy
  WebShell -->|componentes base| WebUiKit
  WebScreens -->|moldura| WebShell
  WebScreens -->|componentes base| WebUiKit
  AdminUiKit -->|usa o tema| ThemeSystem
  AdminShell -->|componentes base| AdminUiKit
  AdminScreens -->|moldura| AdminShell
  AdminScreens -->|componentes base| AdminUiKit
  WebDependencyGuard
  AdminDependencyGuard
```

Em texto: no `apps/web`, as telas dependem da moldura e dos componentes base, a moldura depende dos componentes base, e os componentes base dependem do tema e da CSP (pelo nonce). No `apps/admin` é igual, sem a CSP. As duas listas fechadas de dependências não chamam ninguém.

## Resumo

| Component | Purpose | Depends On | Dependents | Entities Owned |
|---|---|---|---|---|
| ThemeSystem | tema escuro único nos dois apps | — | WebUiKit, AdminUiKit | ThemeTokens |
| WebCspPolicy | CSP estrita com nonce | — | WebUiKit | — |
| WebUiKit | componentes base do web | ThemeSystem, WebCspPolicy | WebShell, WebScreens | — |
| WebShell | moldura do web | WebUiKit | WebScreens | NavigationItem |
| WebScreens | 20 telas do web | WebShell, WebUiKit | — | — |
| WebDependencyGuard | lista fechada do web | — | — | AllowedDependency |
| AdminUiKit | componentes base do admin | ThemeSystem | AdminShell, AdminScreens | — |
| AdminShell | moldura do admin | AdminUiKit | AdminScreens | AdminNavigationItem |
| AdminScreens | 17 telas do admin | AdminShell, AdminUiKit | — | — |
| AdminDependencyGuard | lista fechada do admin | — | — | AdminAllowedDependency |

## Donos das entidades

| Entity | Owning Component | Identifier | Attributes | References |
|---|---|---|---|---|
| ThemeTokens | ThemeSystem | tokenName | tokenName, value, role | — |
| NavigationItem | WebShell | section | section, href, label, visibleWhenRealOn | — |
| AdminNavigationItem | AdminShell | href | href, label, group | — |
| AllowedDependency | WebDependencyGuard | packageName | packageName, reason | — |
| AdminAllowedDependency | AdminDependencyGuard | packageName | packageName, reason | — |

## Dependências externas

| Component | Dependency | Kind | Purpose |
|---|---|---|---|
| ThemeSystem | Tailwind CSS v4 (`@tailwindcss/postcss`) | other | processa o tema e as classes no build |
| WebUiKit, AdminUiKit | Radix UI, lucide-react, clsx, tailwind-merge, class-variance-authority | other | primitivas acessíveis, ícones e classes |
| WebScreens | API Spring Boot (`/api/v1`) | third-party-api | dados das telas pelos clientes gerados de hoje |
| AdminScreens | API Spring Boot (`/api/v1/admin`) | third-party-api | dados das telas pelos clientes gerados de hoje |

## Justificativa

| Component | Por que é um bloco separado |
|---|---|
| ThemeSystem | dado próprio (os tokens) e ritmo de mudança próprio; um único dono evita o tema duplicado de hoje (`tokens.ts` e `:root`) |
| WebCspPolicy | preocupação de segurança própria, com regra firme no `project.md` |
| WebUiKit / AdminUiKit | ciclo de vida próprio (cópia do shadcn/ui); um por app porque cada app tem o próprio `package.json` e lockfile, sem workspace (C-04) |
| WebShell / AdminShell | dono da navegação e do comportamento em tela estreita de cada app |
| WebScreens / AdminScreens | conteúdo das telas, que continua nas features de hoje |
| WebDependencyGuard / AdminDependencyGuard | proteção de segurança independente das telas (U6-NFR1.3) |

**Alternativas rejeitadas** (detalhes em `decisions.md`):

- divisão por área de funcionalidade, rejeitada em Q1;
- pacote compartilhado `packages/ui`, rejeitado no estudo de viabilidade (Q3 de lá);
- diálogo base unificado com troca de imports, rejeitado em Q3 desta etapa.
