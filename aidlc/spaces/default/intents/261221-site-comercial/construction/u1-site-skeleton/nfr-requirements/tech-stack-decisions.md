# Decisões de tecnologia: U1 `u1-site-skeleton`

Fontes: `technology-stack.md`, `requirements.md` NFR1, NFR9 e NFR10, `functional-spec.md` F6, `rules.md` BR5 e BR6.2, `contract-summary.md` C8, `team.md` ("Site estático com CSP por hash") e `nfr-requirements-questions.md` Q1.

## TS-1. Vite com React gera o site

- **Contexto**: a CSP autoriza scripts por hash, e o site segue o visual e os testes dos outros apps (NFR1, NFR9). Um gerador fora do Next.js exige decisão registrada do responsável.
- **Decisão**: Vite com React. O build gera o HTML da página a partir dos componentes, e o navegador ativa a mesma página com um script externo. Decidido pelo fundador em 2026-12-22 [Q1].
- **Consequências**: o único script inline é o do tema, com texto fixo, então a CSP tem um hash só, que não muda entre publicações. Entram o Vite e o plugin de React em `devDependencies`. O site não usa `next/font` nem `next/jest`: as fontes são declaradas no CSS próprio do site, e o Jest precisa de um transformador de TypeScript.
- **Alternativas rejeitadas**: Next.js exportado, que põe vários scripts inline novos a cada build e obrigaria a mudar a CSP em toda publicação; Astro, com 52 dependências diretas e outro formato de componente.

## Demais escolhas

| Assunto | Escolha | Motivo |
|---|---|---|
| Linguagem | TypeScript estrito, na versão do `apps/web` | regra do time |
| Interface | React e React DOM na versão do `apps/web` | mesmos componentes e testes |
| Estilo | Tailwind CSS v4 por `@tailwindcss/postcss`, com a cópia do `theme.css` e um `site-theme.css` próprio | regra do time; paridade |
| Classes e ícones | `clsx`, `tailwind-merge`, `class-variance-authority` e `lucide-react`, só os que a página usar | já aceitos nos outros apps |
| Pacotes de produção | lista fechada: `react`, `react-dom` e os da linha acima que forem usados | teste da lista fechada (NFR10.4) |
| Testes | Jest com Testing Library, com `@swc/jest` como transformador | piso de 80% igual ao dos outros apps |
| Acessibilidade | `@axe-core/playwright`, só no desenvolvimento, no pacote que roda o spec da fatia | decisão registrada na descoberta de práticas |
| Ponta a ponta | Playwright, na versão do `apps/web` | o spec roda pelo `verify.sh` |
| Servidor local da fatia | programa pequeno em Node, sem pacote, que serve a saída do build e manda a CSP do arquivo | a mesma CSP em todo ambiente (C8) |
| API | Java e Spring Boot de hoje, módulo `waitlist` novo, PostgreSQL e Liquibase | monólito modular do projeto |
| Limite por IP | código próprio em memória, no padrão do limite dos textos legais | sem serviço novo nem custo |
| Gerenciador | pnpm e Node 24 LTS, com as versões fixadas dos outros apps | regra do time |

## Versões

Cada pacote novo entra com versão exata, com pelo menos 5 dias de publicada e sem achado alto ou crítico no `pnpm audit` (NFR10.5, NFR10.6). As versões escolhidas ficam registradas no resumo da Unit. Os pacotes comuns usam a versão que o `apps/web` já tem.
