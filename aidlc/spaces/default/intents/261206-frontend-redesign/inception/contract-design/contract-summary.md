# Resumo dos contratos — Novo visual do frontend

Base: `inception/units-generation/unit-of-work.md` e `unit-of-work-dependency.md`, `inception/domain-design/components.md` e `decisions.md`, `inception/requirements-analysis/requirements.md` e `contract-design-questions.md` (Q1, Q2).

Nenhum contrato externo muda. A API continua descrita por `apps/api/openapi/openapi-guest.yaml` e `openapi-admin.yaml`, e os tipos do frontend continuam gerados desses arquivos (C-11, NFR10). Os contratos abaixo são as fronteiras de código entre as Units, dentro do mesmo repositório, e a fronteira interna do nonce.

## Contratos

| # | Provider Unit | Consumer | Mechanism | Owner |
|---|---|---|---|---|
| C1 | U1 `u1-web-foundation` (ThemeSystem) | U2, U3, U4 | shared schema: nomes das variáveis CSS do tema | U1 |
| C2 | U1 (WebUiKit) | U2, U3 | shared schema: interface pública dos componentes base do `apps/web` | U1 |
| C3 | U1 (WebUiKit) | U2, U3 (todos os diálogos do web) | shared schema: interface dos diálogos base (`features/bots/Dialog.tsx`, `features/real/components/ModalDialog.tsx`) | U1 |
| C4 | U1 (WebShell) | U2, U3 | shared schema: interface da moldura (`AppShell`, `ShellSection`) | U1 |
| C5 | U1 (WebCspPolicy) | U1 (WebUiKit), por dentro do `apps/web` | cabeçalho HTTP de pedido (`x-nonce`) + contexto React | U1 |
| C6 | U4 `u4-admin` (AdminUiKit) | U4 (telas do admin) | shared schema: interface do diálogo base do admin (`admin/src/components/Dialog.tsx`) | U4 |
| C7 | API Spring Boot (sem mudança) | External: `apps/web` e `apps/admin` | REST/HTTP, OpenAPI de hoje | backend (fora deste trabalho) |

## C1 — Variáveis do tema

```yaml
# shared-schema: arquivo de tema (o mesmo nos dois apps; teste de paridade em cada app)
theme:
  file:
    web: apps/web/src/app/theme.css
    admin: apps/admin/src/app/theme.css
  variables:            # nomes estáveis; valores em design-system-mapping.md
    - --background
    - --foreground
    - --card
    - --card-foreground
    - --popover
    - --popover-foreground
    - --muted
    - --muted-foreground
    - --border
    - --input
    - --primary
    - --primary-foreground
    - --ring
    - --destructive
    - --gain
    - --loss
    - --real
    - --unknown
    - --radius
  rules:
    - contrast test reads this file (4.5:1 text, 3:1 input border and ring)
    - parity test fails if web and admin files differ byte for byte (after line-ending normalization)
    - prefers-reduced-motion rule lives here
```

## C2 — Componentes base do `apps/web`

```yaml
# shared-schema: src/components/ui (shadcn/ui copiado) e helpers
components:
  cn: "(...inputs: ClassValue[]) => string"        # clsx + tailwind-merge
  Button:
    props: { variant?: default|secondary|outline|ghost|destructive|link, size?: default|sm|lg|icon, asChild?: boolean, ...ButtonHTMLAttributes }
  Card: { parts: [Card, CardHeader, CardTitle, CardDescription, CardContent, CardFooter] }
  Table: { parts: [Table, TableHeader, TableBody, TableRow, TableHead, TableCell, TableCaption], markup: native table/thead/tbody/tr/th/td }
  Badge:
    props: { variant: simulated|real|unknown|state, children: ReactNode }
  Alert: { props: { variant?: default|destructive|real }, parts: [Alert, AlertTitle, AlertDescription] }
  Skeleton: { props: { className?: string } }
  Tabs: { parts: [Tabs, TabsList, TabsTrigger, TabsContent] }
  Tooltip: { parts: [TooltipProvider, Tooltip, TooltipTrigger, TooltipContent], use: only where no spec reads the tooltip }
  Sheet: { parts: [Sheet, SheetTrigger, SheetContent, SheetTitle] }
  Select: { use: only where no test drives the field }
  Switch: { use: only where no test drives the field }
  Input: { props: InputHTMLAttributes }
  Label: { props: LabelHTMLAttributes }
  Separator: { props: { orientation?: horizontal|vertical } }
  nativeControlClasses:
    select: string      # classes for native <select> driven by tests
    checkbox: string
    radio: string
rules:
  - no `style` prop anywhere (ESLint)
  - no UI text inside components (texts come from the message catalogs)
  - every existing data-testid, role and label passed through unchanged by the screens
```

## C3 — Diálogos base do `apps/web` (interface de hoje, Radix por dentro)

```yaml
# shared-schema: same public props as today; only the implementation changes
Dialog:                # apps/web/src/features/bots/Dialog.tsx
  props:
    title: string            # becomes Dialog.Title
    testId: string           # data-testid on the dialog content
    onClose: () => void      # Esc and "Cancelar" close without effect
    returnFocusTo?: HTMLElement | null
    children: ReactNode
  role: dialog
ModalDialog:           # apps/web/src/features/real/components/ModalDialog.tsx
  props:
    role?: dialog | alertdialog   # default dialog, as today
    # remaining props unchanged from today's file
  behaviour:
    - focus enters the dialog and stays inside (Tab / Shift+Tab cycle)
    - focus returns to the opener on close
    - scroll lock style element carries the request nonce (C5)
```

## C4 — Moldura do `apps/web`

```yaml
# shared-schema
AppShell:
  props:
    current: ShellSection     # dashboard | scanner | bots | pnl | account | real (as today)
    children: ReactNode
NAV_ITEMS: unchanged order and hrefs; REAL_NAV_ITEM only while the REAL is on
testIds: [app-primary-nav, app-wallet-badge, skip-to-content-link]   # kept as today
```

## C5 — Nonce da CSP até os componentes (fronteira interna)

```yaml
# shared-schema: request header + client registration
flow:
  - middleware.ts: generates a per-request nonce, sets Content-Security-Policy (style-src 'self' 'nonce-<n>') and request header x-nonce   # as today
  - app/layout.tsx (server): reads headers().get('x-nonce') and renders <NonceProvider nonce={n}>
  - NonceProvider (client): calls setNonce(n) from 'get-nonce' once, before any Radix component mounts
  - Radix scroll lock (react-remove-scroll / react-style-singleton): reads getNonce() and sets it on the injected <style>
dependency:
  get-nonce: exact version, added to the closed dependency list (real-lint.test.ts)
proof:
  - U1 CSP spec opens Select, Tooltip and a Dialog and fails on any securitypolicyviolation event or console CSP error
admin:
  - same NonceProvider code; apps/admin CSP already allows inline styles, so a missing nonce is harmless there
```

## C6 — Diálogo base do `apps/admin`

```yaml
# shared-schema: same public props as today
Dialog:                # apps/admin/src/components/Dialog.tsx
  props: unchanged from today's file
  role: dialog
  behaviour: same focus rules as C3; Radix inside
```

## C7 — API (sem mudança)

```yaml
# OpenAPI: unchanged; referenced, not redefined here
openapi:
  guest: apps/api/openapi/openapi-guest.yaml
  admin: apps/api/openapi/openapi-admin.yaml
consumers:
  web: apps/web/src/lib/api/schema.d.ts (generated)
  admin: apps/admin (generated types)
rule: no field, route or error code changes in this work; check:api stays green
```

## Regras de dono dos contratos

- **C1 a C5:** pertencem à U1, e o C6 pertence à U4. O C7 é do backend e não muda.
- **Mudança que quebra** (renomear variável, tirar propriedade, mudar papel ou `data-testid`): entra num único commit, junto com a mudança de todos os usos nos dois apps, o teste de paridade do tema verde e o `verify.sh` verde (Q1).
- **Mudança que só acrescenta** (variante nova, propriedade opcional): é segura, e quem usa ignora o que não conhece.
- **Nonce:** qualquer mudança no caminho do C5 precisa do spec da CSP verde. Afrouxar a CSP do `apps/web` é proibido sem uma decisão registrada do fundador (`project.md`, Forbidden).

## Perguntas em aberto

| Contract | Question | Blocks |
|---|---|---|
| C2 | lista final dos pacotes `@radix-ui/*` e versões exatas | U1 (geração de código) |
| C5 | versão exata do `get-nonce`, alinhada à que o Radix já instala | U1 (geração de código) |
| C1 | nome final do arquivo de tema (`theme.css` proposto) e onde o `globals.css` o importa | U1 (desenho funcional) |
