# Desenho de segurança — U1 `u1-theme-base`

Base: `construction/u1-theme-base/nfr-requirements/security-requirements.md` (NFR3.1 a NFR3.3, NFR9.1, NFR10.1, NFR11.1, NFR11.2) e `tech-stack-decisions.md`, `construction/u1-theme-base/functional-design/functional-spec.md` e `rules.md` (BR3.1 a BR3.5), `inception/contract-design/contract-summary.md` (C2) e `nfr-design-questions.md` (Q1 a Q3).

## Script do tema sob a CSP estrita (NFR3.1, NFR3.2, NFR3.3)

- O `app/layout.tsx` lê o nonce de `x-nonce`, como já faz, e o passa ao `ThemeScript`.
- Sem nonce, o `ThemeScript` devolve `null`: nenhum script sem nonce chega à página, e o tema fica claro.
- O `<script>` tem `nonce={nonce}` e o texto fixo abaixo. A CSP do web (`script-src 'self' 'nonce-…' 'strict-dynamic'`, sem `'unsafe-inline'`) não muda.

```js
// texto fixo do script, ilustrativo
(function () {
  try {
    if (localStorage.getItem('memetrade.theme') === 'dark') {
      document.documentElement.classList.add('dark');
    }
  } catch (_) { /* armazenamento bloqueado: fica claro */ }
})();
```

- O valor lido só é comparado com `'dark'`. Ele nunca vai ao DOM, não é avaliado e não é concatenado a nada.
- O script só lê a chave `memetrade.theme`. Nenhuma outra leitura ou escrita do armazenamento.
- O `catch` não deixa o erro aparecer na tela; o resultado é o tema claro.

## Exceção da `react/no-danger` (NFR11.2)

- Um bloco novo, o último do `eslint.config.mjs`, com `files: ['src/lib/theme/ThemeScript.tsx']` e `rules: { 'react/no-danger': 'off' }`. Os blocos de hoje continuam com a regra em `error`.
- O teste de guarda (`lib/theme/theme-script-guard.test.ts`):
  - procura o atributo JSX `dangerouslySetInnerHTML=` nos arquivos `*.ts` e `*.tsx` de `src/**`, sem os `*.test.*`, que citam o texto como dado (por exemplo, o `real-lint.test.ts`), e só aceita o `ThemeScript.tsx`;
  - compara o texto do script com o texto aprovado, guardado no teste;
  - confere que o texto tem menos de 1 KB e não tem `src`, `import` nem `fetch`.

Mudar o texto exige mudar o teste, o que fica visível no diff.

## Pacotes e estilo (NFR9.1, NFR10.1)

- Nenhuma dependência nova: o `ThemeToggle` usa o ícone `Moon` do `lucide-react`, que já está na lista fechada. O `real-lint.test.ts` não muda.
- Nenhum `style=`. A classe `dark` muda as variáveis do `theme.css`, e nenhum estilo inline é gerado.

## Testes de segurança que leem o código (NFR11.1)

`real-lint.test.ts`, `lint-rules.test.ts`, `prohibited-terms.test.ts` e `guest-bundle-test.mjs` continuam verdes sem mudança. O texto do botão ("Tema escuro") vem do catálogo `lib/i18n/messages.ts`, então entra na varredura do `prohibited-terms.test.ts`.

## Cópia do tema no admin (Q1)

O teste de paridade de hoje (`apps/web/src/app/theme.test.ts`, "is equal to the theme of apps/admin") compara os dois `theme.css` byte a byte. Para ele ficar como está, a U1 copia o `theme.css` novo para o `apps/admin` **igual byte a byte**, ainda com a primária azul do web. A cor grafite do admin entra na U4, junto com a mudança já prevista do teste, que passa a aceitar só as linhas de marca (NFR2, NFR13).

O `theme.css` novo liga `--font-sans` à Plus Jakarta Sans, e o admin precisa da mesma fonte para o arquivo igual funcionar. Por isso a U1 também mexe no admin, só na fonte:
- o `layout.tsx` do admin troca `Inter` por `Plus_Jakarta_Sans`, com a mesma variável do web;
- o mock de `next/font/google` do `jest.setup.ts` do admin passa a conhecer `Plus_Jakarta_Sans`;
- o `theme.test.ts` do admin passa a esperar a variável da Plus Jakarta Sans em `--font-sans`.

A troca da fonte é mudança de comportamento decidida no canvas (C-06), não um ajuste para o teste passar (`team-practices.md`, "Fontes nos testes").

A U1 não mexe no `middleware.ts` do admin, no script, no botão, no kit nem nas telas do admin. O admin abre no tema claro com o leiaute de hoje, sem botão, até a U4. A CSP do admin não muda.

## Hidratação e `<head>`

- O `<html>` do `layout.tsx` do web ganha `suppressHydrationWarning`, porque o script põe a classe `dark` antes do React.
- O layout passa a ter um `<head>` explícito, com o `ThemeScript` como primeiro filho, antes dos `<link>` que o Next injeta.

## Registro (Q3)

Nada novo é registrado em produção. `saveTheme` mostra um aviso no console só quando `process.env.NODE_ENV !== 'production'`. O tema não manda dado à API.

## Assumptions & Open Questions

None.
