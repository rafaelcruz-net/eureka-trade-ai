# Especificação de interação — Novo visual do frontend

Base: `mockups.md`, `design-system-mapping.md`, `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md` (FR1 a FR5, NFR3, NFR5, NFR7), `inception/practices-discovery/team-practices.md` e `refined-mockups-questions.md`.

As especificações seguem o modelo de componente do design. Cada uma diz também **como a regra é verificada**, para responder aos pontos das revisões das histórias (foco preso, movimento reduzido).

## Regras gerais

| Regra | Valor | Como é verificada |
|---|---|---|
| Transição | `150–200 ms`, `ease-out`, em abrir e fechar diálogos, menus, painel e mudanças de estado | spec da parte B1: com `emulateMedia({ reducedMotion: 'no-preference' })`, o `transition-duration` calculado do diálogo é no máximo `200ms` |
| Movimento reduzido | com `prefers-reduced-motion: reduce`, toda transição e animação tem duração 0 (variante `motion-reduce:` do Tailwind e regra global no arquivo de tema) | o mesmo spec com `emulateMedia({ reducedMotion: 'reduce' })` confere `transition-duration: 0s` no diálogo e no painel |
| Foco | anel de 2 px em `--ring` (`#ffd166`), com afastamento de 2 px, em todo elemento interativo (`focus-visible:`) | teste Jest dos componentes base: cada variante de `Button`, `Input` e dos controles nativos tem a classe do anel; spec de teclado de hoje (`keyboard.spec.ts`) continua verde |
| Foco preso | diálogo e painel prendem o foco (Tab e Shift+Tab circulam), Esc fecha sem efeito e o foco volta ao botão que abriu | testes Jest de hoje dos diálogos continuam verdes sobre os componentes base reescritos; spec da CSP da B1 abre e fecha um diálogo pelo teclado |
| CSP | nada de `style`; o `<style>` da trava de rolagem do Radix leva o nonce | ESLint (`react/forbid-dom-props`, `react/forbid-component-props`); spec da CSP da B1 falha em qualquer violação |

---

## AppShell (moldura)

| Field | Value |
|---|---|
| Component | AppShell |
| Description | moldura dos apps: barra lateral, topo, avisos e conteúdo |
| Category | layout |

### States

| State | Description | Trigger |
|---|---|---|
| default | barra lateral fixa e topo | a partir de 1280 px |
| narrow | botão de menu e painel (`Sheet`) | abaixo de 1280 px |
| real-on | item "Carteira do bot" com selo REAL | REAL ligado na sessão |
| notices | `Alert` no topo do conteúdo | aviso do sistema, termos, pausa |

### Props / Inputs

| Prop | Type | Required | Default | Description |
|---|---|---|---|---|
| current | `ShellSection` | yes | — | item ativo da navegação (como hoje) |
| children | ReactNode | yes | — | conteúdo da tela |

### Responsive Behaviour

| Breakpoint | Behaviour |
|---|---|
| mobile (<768px) | uma coluna, margem 16 px, menu em painel, aviso de computador (só no web) |
| tablet (768–1279px) | igual ao celular, com margem 24 px |
| desktop (≥1280px) | barra lateral de 240 px fixa e conteúdo até 1200 px |

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | `nav` com o `aria-label` de hoje; `main` com `id="conteudo"`; `footer` |
| Keyboard interaction | "Pular para o conteúdo" é o primeiro foco; Tab percorre a navegação na ordem visual |
| Label / aria-label | rótulos de hoje; o botão de menu tem rótulo visível ou `aria-label` do catálogo |
| Contrast ratio | WCAG AA (4.5:1 text, 3:1 UI components), conferido no teste de contraste |
| Screen reader | item atual anunciado por `aria-current="page"` |
| Focus management | ao abrir o painel, o foco vai ao primeiro item; ao fechar, volta ao botão de menu |

### Usage Example

```
<AppShell current="scanner">
  <ScannerScreen />
</AppShell>
```

---

## Dialog base (os 3 componentes de hoje, com o Radix por dentro)

| Field | Value |
|---|---|
| Component | `features/bots/Dialog`, `features/real/components/ModalDialog`, `admin/components/Dialog` |
| Description | diálogo modal; mantém a interface pública de hoje e passa a usar o Dialog ou o AlertDialog do Radix por dentro |
| Category | feedback |

### States

| State | Description | Trigger |
|---|---|---|
| closed | nada montado | estado inicial |
| open | sobreposição escurecida e painel em `--popover` | ação que abre o diálogo |
| busy | botões desabilitados e texto de andamento de hoje | operação em curso |
| error | `Alert` `destructive` dentro do diálogo, com a mensagem de hoje | falha da operação |

### Props / Inputs

| Prop | Type | Required | Default | Description |
|---|---|---|---|---|
| title | string | yes | — | título de hoje (vira o `Dialog.Title`) |
| testId | string | yes | — | `data-testid` de hoje, aplicado ao conteúdo do diálogo |
| onClose | () => void | yes | — | fecha sem efeito (Esc, "Cancelar" ou fora do painel conforme hoje) |
| returnFocusTo | HTMLElement \| null | no | — | botão que recebe o foco ao fechar |
| children | ReactNode | yes | — | conteúdo de hoje |

### Responsive Behaviour

| Breakpoint | Behaviour |
|---|---|
| mobile (<768px) | largura total menos 32 px, botões empilhados |
| tablet (768–1024px) | largura de 480 px |
| desktop (>1024px) | largura de 480 px (560 px nos diálogos de valor) |

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | `dialog` (ou `alertdialog` nos de confirmação de dinheiro e exclusão, se hoje já forem `alertdialog`; senão continua `dialog`) |
| Keyboard interaction | Tab e Shift+Tab circulam; Esc fecha sem efeito |
| Label / aria-label | `aria-labelledby` no título de hoje |
| Contrast ratio | WCAG AA (4.5:1 text, 3:1 UI components) |
| Screen reader | título e descrição anunciados ao abrir |
| Focus management | ao abrir, primeiro elemento focável (como hoje); ao fechar, `returnFocusTo` |

### Usage Example

```
<Dialog title={m.deleteTitle} testId="bot-delete-dialog" onClose={close} returnFocusTo={button}>
  ...
</Dialog>
```

---

## Badge de estado (Simulado, REAL, unknown, estado do bot)

| Field | Value |
|---|---|
| Component | Badge |
| Description | selo curto com texto e, quando há cor de significado, ícone |
| Category | display |

### States

| State | Description | Trigger |
|---|---|---|
| simulated | borda `primary`, texto de hoje | PAPER |
| real | fundo `real` com 15% de opacidade, texto e ícone `Zap` | REAL |
| unknown | borda `unknown`, ícone `CircleHelp` e texto "unknown" | valor ausente |
| state | neutro, texto do estado de hoje | estado do bot |

### Props / Inputs

| Prop | Type | Required | Default | Description |
|---|---|---|---|---|
| variant | `'simulated' \| 'real' \| 'unknown' \| 'state'` | yes | — | significado |
| children | ReactNode | yes | — | texto de hoje |

### Responsive Behaviour

| Breakpoint | Behaviour |
|---|---|
| mobile (<768px) | igual; nunca quebra a linha do texto |
| tablet (768–1024px) | igual |
| desktop (>1024px) | igual |

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | texto comum (sem papel) |
| Keyboard interaction | não interativo |
| Label / aria-label | o texto visível é o rótulo; o ícone tem `aria-hidden` |
| Contrast ratio | ver `design-system-mapping.md`: mínimo 7,42:1 |
| Screen reader | lê o texto |
| Focus management | não recebe foco |

### Usage Example

```
<Badge variant="unknown">unknown</Badge>
```

---

## Controles que os testes dirigem (nativos com o visual do Tailwind)

| Field | Value |
|---|---|
| Component | `<select>`, `<input type="checkbox">`, `<input type="radio">` |
| Description | controles nativos com classes do tema, mantidos onde um spec ou teste os dirige (FR1.6) |
| Category | input |

### States

| State | Description | Trigger |
|---|---|---|
| default | borda `--input`, fundo `--background` | carregamento |
| hover | borda `--muted-foreground` | mouse |
| focus | anel `--ring` | teclado |
| disabled | 50% de opacidade, cursor proibido | `disabled` |
| error | borda `--destructive` e mensagem ligada por `aria-describedby` | validação de hoje |

### Props / Inputs

| Prop | Type | Required | Default | Description |
|---|---|---|---|---|
| (atributos de hoje) | — | — | — | `name`, `value`, `data-testid` e rótulos não mudam |

### Responsive Behaviour

| Breakpoint | Behaviour |
|---|---|
| mobile (<768px) | largura total; alvo de toque de pelo menos 40 px de altura |
| tablet (768–1024px) | como hoje |
| desktop (>1024px) | como hoje |

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | nativo |
| Keyboard interaction | nativa do navegador |
| Label / aria-label | `<label>` visível de hoje |
| Contrast ratio | borda 3,29:1 no pior fundo; texto 4.5:1 ou mais |
| Screen reader | nativo |
| Focus management | nativo, com o anel do tema |

### Usage Example

```
<select className={cn(selectClasses)} data-testid="scanner-filter-liquidity" />
```

---

## Dica de valor (`MarketValueCell`, `RiskCell`)

| Field | Value |
|---|---|
| Component | MarketValueCell / RiskCell |
| Description | célula do scanner com a dica própria dentro da célula (FR1.7) |
| Category | display |

### States

| State | Description | Trigger |
|---|---|---|
| default | valor ou selo `unknown` | carregamento |
| focus | anel `--ring` na célula focável | teclado |
| open | dica com `role="tooltip"` dentro da célula, fundo `--popover` | foco ou mouse |

### Props / Inputs

| Prop | Type | Required | Default | Description |
|---|---|---|---|---|
| (de hoje) | — | — | — | valor, fonte, horário e motivo do `unknown` |

### Responsive Behaviour

| Breakpoint | Behaviour |
|---|---|
| mobile (<768px) | a dica abre por toque e fecha por toque fora |
| tablet (768–1024px) | igual |
| desktop (>1024px) | foco ou mouse |

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | `tooltip` dentro da célula (lido pelos specs de hoje) |
| Keyboard interaction | foco abre e Esc fecha, como hoje |
| Label / aria-label | `aria-describedby` liga a célula à dica |
| Contrast ratio | WCAG AA (4.5:1 text, 3:1 UI components) |
| Screen reader | lê o valor e, ao focar, a dica |
| Focus management | não move o foco |

### Usage Example

```
<MarketValueCell value={price} />
```

## Padrões de estado por tela

| Estado | Componente | Regra |
|---|---|---|
| Carregando | `Skeleton` no formato do conteúdo e texto oculto "Carregando…" de hoje | aparece após 150 ms, para não piscar |
| Erro | `Alert` `destructive` com a mensagem e o `correlationId` de hoje; "Tentar de novo" só onde hoje existe | não esconde o conteúdo anterior quando ele já existe |
| Vazio | ícone, frase e ação principal de hoje | só quando a lista é vazia de verdade, nunca durante o carregamento |
| `unknown` | `Badge` `unknown` | nunca zero, nunca célula em branco |
