# Desenho funcional — U1 `u1-theme-base` — Perguntas

Base: `inception/units-generation/unit-of-work.md` (U1) e `unit-of-work-story-map.md` (US1.1 a US1.7), `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md`, `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md` (C1 a C3, com os pontos da revisão) e o código de hoje do `apps/web` (`theme.css`, `components/ui/badge.tsx` e os usos de `bg-real` e das variantes do selo).

A revisão dos contratos deixou pontos para este desenho. Estas perguntas fecham os que tocam a U1; as cores do item ativo do admin ficam para a U4.

## Q1. [Selo] Onde ficam as cores das seis variantes do selo?

A. Como variáveis do `theme.css` nas duas paletas (`--badge-paper-fg`, `--badge-paper-bg` e assim por diante, 12 por paleta), ligadas ao Tailwind no `@theme` como `--color-badge-*`; o `badge.tsx` usa só essas classes, sem hex (Recomendada: o teste de contraste e o de igualdade das paletas só enxergam o que está no tema, e a FR1.3 proíbe cor fora dele)
B. Como constantes dentro do `badge.tsx`
X. Other (please specify)

[Answer]: A

## Q2. [Selo] Como as variantes de hoje viram as novas, e o `variant` fica obrigatório?

A. `simulated` → `paper`, `real` → `real`, `unknown` → `neutral` (sem o itálico e sem ícone, com o texto do estado), `state` → escolhida pelo sentido de cada uso (ativo, confirmado, concluído → `success`; pausado, em conferência, parcial → `warning`; falhou, vencido → `error`; rascunho, encerrado, excluído → `neutral`); o padrão do `cva` passa a ser `neutral`, então um uso sem `variant` continua funcionando; a lista dos usos trocados fica no resumo da Unit (Recomendada: segue o sentido único de cada cor do canvas e não quebra nenhum uso)
B. `variant` obrigatório, sem padrão
X. Other (please specify)

[Answer]: A

## Q3. [Tema] O que acontece com `--radius` e com `--real`?

A. `--radius` sai e os quatro raios passam a ser valores fixos (`--radius-sm` 6 px, `--radius-md` 12 px, `--radius-lg` 20 px, `--radius-xl` 24 px); `--real` passa a ser cor de texto (violeta) e os usos de `bg-real` como fundo trocam para o fundo do selo REAL (`bg-badge-real-bg`) com o texto `text-badge-real-fg`, nos arquivos que a U1 toca, e os demais na Unit dona da tela (Recomendada: os raios do canvas não seguem uma conta só; o âmbar como fundo some e o par novo passa no contraste)
B. Manter `--radius` com o `calc` e só mudar o valor base
X. Other (please specify)

[Answer]: A

## Q4. [Script] Como o `ThemeScript` lida com a hidratação e com a falta do nonce?

A. O `<html>` recebe `suppressHydrationWarning` (a classe `dark` entra antes do React); sem nonce na requisição (por exemplo em testes), o script não é emitido e o tema fica claro, sem erro; o aviso de falha ao gravar só aparece fora de produção (Recomendada: evita aviso falso do React e nunca põe na página um script sem nonce, que a CSP bloquearia)
B. Emitir o script sem nonce quando ele faltar
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: as cores dos seis selos viram variáveis do `theme.css` nas duas paletas (`--badge-*-fg` e `--badge-*-bg`), ligadas ao Tailwind como `--color-badge-*`; o `badge.tsx` não tem hex.
- Q2: `simulated` vira `paper`, `real` fica `real`, `unknown` vira `neutral` (sem itálico nem ícone), `state` vira a variante do sentido de cada uso; o padrão passa a ser `neutral`; a lista dos usos trocados vai no resumo da Unit.
- Q3: `--radius` sai e os raios ficam fixos (6, 12, 20 e 24 px); `--real` vira cor de texto, e `bg-real` como fundo troca para o par do selo REAL.
- Q4: o `<html>` leva `suppressHydrationWarning`; sem nonce, o script não é emitido e o tema fica claro; o aviso de falha ao gravar só aparece fora de produção.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
