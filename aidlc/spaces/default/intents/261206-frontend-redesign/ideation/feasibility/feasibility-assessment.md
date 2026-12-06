# Avaliação de viabilidade — Novo visual do frontend

Base: `ideation/intent-capture/intent-statement.md` (Problem Statement, Success Metrics, Initial Scope Signal), `feasibility-questions.md` (Q1 a Q6), as regras do projeto e uma leitura do código em 2026-12-06.

## Conclusão

**Viável, com um risco técnico a provar cedo:** a política de conteúdo (CSP) estrita do `apps/web` em convívio com os componentes do shadcn/ui que usam estilo inline.

O resto do trabalho é uma troca de camada visual sobre telas que já existem. Não muda nenhuma regra de negócio nem contrato da API, e os specs de ponta a ponta não dependem de classe CSS.

## Viabilidade técnica

| Ponto | Situação hoje | Avaliação |
|---|---|---|
| Base dos apps | Next.js 15.5, React 19.2, TypeScript 5.9 `strict`, nos dois apps | compatível com Tailwind CSS v4 e com o shadcn/ui atual, que já trabalha com React 19 (Q1) |
| Estilo atual | CSS escrito à mão: cerca de 900 linhas no `apps/web` e 460 no `apps/admin`; nenhuma biblioteca de componentes | a troca é grande em volume (cerca de 130 componentes no `apps/web` e 63 no `apps/admin`), mas simples por componente; a migração por partes (Q6) limita o risco |
| Specs de ponta a ponta | 79 specs; localizam por `data-testid` (572 usos), papel (35) e rótulo ou texto (9); nenhum por classe CSS | o visual pode mudar sem mexer nos specs, desde que `data-testid`, papéis, rótulos e textos fiquem iguais (Q4) |
| Testes de componentes (Jest + jsdom) | piso de 80% de linhas em cada app | o Jest precisa ignorar os imports de CSS (mapeamento de módulo). Os componentes do Radix funcionam no jsdom, com alguns ajustes conhecidos (ponteiro e `ResizeObserver`) |
| CSP do `apps/web` | `style-src 'self' 'nonce-…'`, sem `'unsafe-inline'` (`apps/web/src/middleware.ts`) | **risco principal**: um atributo `style="…"` vindo do HTML do servidor é bloqueado. O estilo aplicado por JavaScript no navegador é permitido. A decisão é manter a CSP estrita e provar no primeiro conjunto de componentes (Q2) |
| Contrato e tipos | tipos gerados a partir do OpenAPI | não são tocados |
| Compartilhamento entre apps | dois `package.json` e dois lockfiles, sem workspace | cópia dos componentes em cada app, no modelo do próprio shadcn, com o mesmo arquivo de tema (Q3); a CI não muda |

## Análise de risco (resumo)

- **CSP e estilo inline** — Alta probabilidade e impacto médio. Os componentes com posicionamento (menus, popovers, tooltips, selects) podem quebrar em silêncio no navegador. A mitigação é um spec de ponta a ponta que abre esses componentes já na primeira parte. Qualquer afrouxamento da CSP volta para o fundador decidir (Q2).
- **Regressão nos specs** — Média probabilidade e impacto alto. Um `data-testid` ou um texto perdido na troca quebra um spec. A mitigação é manter os atributos (Q4) e rodar o `verify.sh` ao fim de cada parte (Q6).
- **Cobertura abaixo de 80%** — Média probabilidade e impacto médio. Os componentes copiados do shadcn contam na cobertura (Q4) e ganham testes quando o app os usa; o piso não baixa.
- **Acessibilidade** — Baixa probabilidade e impacto médio. O Radix já traz teclado e ARIA, mas o tema escuro novo precisa manter contraste legível e foco visível (intent-statement, Success Metrics).
- **Avisos obrigatórios perdidos no redesenho** — Baixa probabilidade e impacto alto. O aviso de dinheiro simulado, o `unknown` com fonte e horário e a ausência de promessa de lucro precisam continuar em cada tela (intent-statement, Initial Scope Signal).

O registro completo está em `raid-log.md`.

## Prazo, custo e equipe

- **Prazo:** não há prazo fixo; o trabalho só precisa terminar antes da publicação na AWS (Q5).
- **Custo:** zero em bibliotecas. Tailwind, shadcn/ui, Radix e lucide têm licença MIT (Q5).
- **Equipe:** um desenvolvedor, o fundador, com o AI-DLC; a revisão acontece nos gates (`team.md`, Way of Working).
- **Nuvem:** nenhum ambiente provisionado, e este trabalho não usa a AWS.

## Regulatório e conformidade

Nenhum requisito novo. As telas não passam a coletar nenhum dado. Continuam valendo:

- os textos legais e as telas de termos e privacidade, que ficam fora do redesenho (intent-statement, Initial Scope Signal);
- a regra de nunca expor segredo em `NEXT_PUBLIC_*` (`project.md`, Forbidden);
- a regra de nunca prometer lucro em telas (`project.md`, Forbidden).

## Assumptions & Open Questions

None.
