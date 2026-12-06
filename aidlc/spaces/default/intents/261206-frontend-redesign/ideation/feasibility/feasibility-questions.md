# Feasibility & Constraints — Perguntas

Base: `ideation/intent-capture/intent-statement.md`, as regras do projeto (`team.md`, `project.md`) e uma leitura do código.

O que o código mostra hoje:

- **Versões:** os dois apps usam Next.js 15.5, React 19.2, TypeScript 5.9 e Jest 30, cada um com o próprio `package.json` e lockfile. Não há workspace pnpm.
- **Specs de ponta a ponta:** localizam os elementos quase sempre por `data-testid` (572 usos), por papel (35) e por rótulo ou texto (9). Nenhum spec usa classe CSS.
- **CSP do `apps/web`** (`apps/web/src/middleware.ts`): `style-src 'self' 'nonce-…'`, sem `'unsafe-inline'`. Isso bloqueia o atributo `style="…"` que vem no HTML do servidor. Alguns componentes do shadcn/ui (os que usam Radix, como menus, popovers e tooltips) posicionam elementos com estilo inline.
- **Nuvem:** nenhum ambiente provisionado; a AWS vem depois deste trabalho.

## Q1. [Arquitetura] Quais versões de Tailwind e shadcn/ui usar?

A. Tailwind CSS v4 (configuração no CSS, sem `tailwind.config.js`) e a versão atual do shadcn/ui para React 19, com Radix UI e `lucide-react` para os ícones. Todas as versões são fixadas no `package.json` e no lockfile, como manda a regra do time (Recommended)
B. Tailwind CSS v3, que é mais antigo e tem mais exemplos prontos
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Segurança] Como tratar a política de conteúdo (CSP), que hoje bloqueia estilo inline?

A. Manter a CSP estrita. Os componentes ficam só com classes do Tailwind, e o estilo calculado no navegador (posição de menus e popovers) é aplicado por JavaScript, que a CSP permite. O primeiro conjunto de componentes prova isso em teste de ponta a ponta. Qualquer afrouxamento da CSP volta para você decidir (Recommended)
B. Acrescentar `'unsafe-inline'` em `style-src` para simplificar
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q3. [Arquitetura] Como os dois apps compartilham os componentes e o tema?

A. Cada app tem a própria cópia dos componentes do shadcn/ui em `src/components/ui`, que é o modelo do shadcn (o código é copiado para o projeto, não instalado como pacote). Os dois usam o mesmo arquivo de tema (cores, fontes, espaçamentos), mantido igual pelos dois. Isso não muda a estrutura do repositório nem a CI (Recommended)
B. Criar um pacote compartilhado `packages/ui` com workspace pnpm. Isso muda a instalação, os lockfiles e os workflows da CI, que são seus
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Qualidade] O que os testes precisam manter?

A. Todos os `data-testid`, papéis, rótulos e textos que os specs usam continuam iguais, então os 79 specs não mudam. O piso de 80% de cobertura do Jest continua em cada app, e os componentes do shadcn/ui copiados para o projeto contam na cobertura, com testes quando o app os usa (Recommended)
B. Iguais a A, mas os componentes do shadcn/ui ficam fora da cobertura, listados na configuração do Jest como código de terceiros
C. Os specs podem ser reescritos junto com as telas
X. Other (please specify)

[Answer]: A

## Q5. [Produto] Há prazo ou orçamento para este trabalho?

A. Não há prazo fixo; o trabalho só precisa terminar antes da publicação na AWS. O custo de bibliotecas é zero: Tailwind, shadcn/ui, Radix e lucide têm licença MIT (Recommended)
B. Há uma data limite (diga qual)
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q6. [Arquitetura] Em que ordem migrar as telas?

A. Por partes: primeiro a base (tema e componentes) e uma tela de ponta a ponta. Depois o restante do `apps/web` e então o `apps/admin`. Durante a migração os dois estilos convivem, e o CSS antigo sai no fim de cada app. Cada parte termina com o `verify.sh` verde (Recommended)
B. Tudo de uma vez, num único bloco de trabalho
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
