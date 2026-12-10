# Desenho de desempenho — U1 `u1-theme-base`

Base: `construction/u1-theme-base/nfr-requirements/performance-requirements.md` (NFR4.1 a NFR4.3, NFR6.1, NFR7.1, NFR12.1, NFR12.2) e `tech-stack-decisions.md`, `construction/u1-theme-base/functional-design/functional-spec.md`, `inception/contract-design/contract-summary.md` (C2) e `nfr-design-questions.md` (Q2).

## Primeira pintura sem piscar (NFR4.1, NFR4.2)

- O `ThemeScript` é um `<script nonce>` síncrono, o primeiro filho do `<head>` no `app/layout.tsx`, antes das folhas de estilo. Ele roda antes de qualquer pintura e só põe a classe `dark` no `<html>`.
- O texto é fixo, com menos de 1 KB. Não tem `src`, `import` nem `fetch`, então não espera rede.
- As duas paletas estão no mesmo `theme.css`, carregado de uma vez. A troca não baixa nada.

**Medição (Q2):** o spec novo de primeira pintura e CSP mede assim:
- Um `page.addInitScript` roda antes de qualquer script da página e põe um `MutationObserver` no `class` do `<html>`.
- No momento em que a classe `dark` aparece, ele registra se o `document.body` ainda não existe. Só o script do `<head>` pode pôr a classe antes de o `body` ser analisado; a hidratação e o `useTheme` rodam depois, com o `body` já presente.
- O mesmo script registra cada evento `securitypolicyviolation`.
- O spec troca para o escuro pelo botão, recarrega e lê os registros depois do `load`. Falha se a classe não apareceu antes do `body` ou se houve violação.
- Nada depende de tempo de espera nem da velocidade da hidratação.

```ts
// ilustrativo, ≤ 15 linhas
await page.addInitScript(() => {
  const w = window as any;
  w.__theme = { darkBeforeBody: false, cspViolations: [] };
  document.addEventListener('securitypolicyviolation', (e) => w.__theme.cspViolations.push(e.violatedDirective));
  new MutationObserver(() => {
    if (document.documentElement.classList.contains('dark') && document.body === null) {
      w.__theme.darkBeforeBody = true;
    }
  }).observe(document.documentElement, { attributes: true, attributeFilter: ['class'] });
});
```

## Troca imediata (NFR4.3)

`useTheme().toggle` muda a classe do `<html>` de forma síncrona no clique. Não há `transition` de cor no tema, e o `durations.test.ts` de hoje (animações até 200 ms) continua valendo.

## Fontes (NFR12.2)

`next/font/google` baixa a Plus Jakarta Sans e a JetBrains Mono no build e as serve do próprio app, com `display: swap` e só os pesos usados (400, 600 e 700 no texto; 400 e 600 nos números). A CSP `font-src 'self'` de hoje não muda.

## Cobertura e capturas (NFR6.1, NFR7.1, NFR12.1)

- O Jest do web cobre `theme.ts`, `useTheme.ts`, `ThemeScript.tsx`, `ThemeToggle.tsx` e o `badge.tsx` novo; o piso de 80% não muda.
- Os specs de largura de 320 e 360 px continuam; as tabelas do scanner seguem no `TableScroll`.
- A suíte `e2e-captures` percorre cada tela duas vezes, uma por tema, e grava a escolha antes de cada passada para o tema valer desde a primeira pintura. O limite do job é de 180 minutos.

## Assumptions & Open Questions

None.
