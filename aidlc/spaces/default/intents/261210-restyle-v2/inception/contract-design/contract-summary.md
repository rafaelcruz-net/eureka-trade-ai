# Resumo dos contratos — Reestilização v2

Base: `inception/units-generation/unit-of-work.md` e `unit-of-work-dependency.md` (U1 a U5; U2, U3, U4 e U5 dependem da U1), `inception/domain-design/components.md` (ThemeTokens, ThemeRuntime, UiKit; entidades Palette, ThemePreference e BadgeVariant), `inception/requirements-analysis/requirements.md` (FR1 a FR5, NFR2, NFR3, NFR13), `inception/refined-mockups/design-system-mapping.md` e `interaction-spec.md`, `contract-design-questions.md` (Q1 a Q3) e o `theme.css` atual do `apps/web` (as variáveis de hoje).

Nenhuma Unit expõe nem muda API. As rotas e os contratos `apps/api/openapi/openapi-guest.yaml` e `openapi-admin.yaml` continuam iguais (C-15), e o `check:api` dos dois apps continua passando sem mudança. Os contratos abaixo são de código, entre a U1, que cria a base do tema, e as Units que a usam.

## Contratos

| # | Unidade provedora | Consumidor | Mecanismo | Dono |
|---|---|---|---|---|
| C1 | U1 `u1-theme-base` (ThemeTokens) | U2, U3, U5; U4 (cópia no admin) | esquema compartilhado: variáveis CSS do `theme.css` e o seletor do tema escuro | U1 |
| C2 | U1 `u1-theme-base` (ThemeRuntime) | U4 (cópia no admin); a moldura do web dentro da U1 | interface de módulo TypeScript em `src/lib/theme/` | U1 |
| C3 | U1 `u1-theme-base` (UiKit, `Badge`) | U2, U3, U4 (cópia), U5 | props de componente React (`components/ui/badge.tsx`) | U1 |
| C4 | `apps/api` (fora deste intent) | External: `apps/web` e `apps/admin` | REST, `openapi-guest.yaml` e `openapi-admin.yaml` | `apps/api`; sem mudança |

## C1 — Variáveis do tema e seletor do tema escuro

As variáveis de hoje ficam com o mesmo nome; muda só o valor e entra a paleta escura (Q1). As variáveis novas são acréscimos. A paleta clara fica no bloco padrão e a escura no bloco do seletor, com o mesmo conjunto de nomes (NFR2).

```yaml
# shared-schema: apps/web/src/app/theme.css (cópia igual em apps/admin, só a marca difere)
schema: theme-variables
version: 2
dark_selector:
  html_class: dark                       # <html class="dark">
  tailwind: "@custom-variant dark (&:where(.dark, .dark *));"
blocks:
  light: ":root"                         # padrão, primeira visita
  dark: ":root.dark"                     # mesmo conjunto de variáveis
color_scheme:
  light: light
  dark: dark
variables:
  # nomes de hoje (valor novo, mesmo papel)
  - { name: --background, role: fundo da página, light: "#F6F7F9", dark: "#0A0B0D" }
  - { name: --foreground, role: texto, light: "#0B0D12", dark: "#F2F3F5" }
  - { name: --card, role: superfície, light: "#FFFFFF", dark: "#141519" }
  - { name: --card-foreground, role: texto sobre superfície, light: "#0B0D12", dark: "#F2F3F5" }
  - { name: --popover, role: superfície de diálogo e menu, light: "#FFFFFF", dark: "#141519" }
  - { name: --popover-foreground, role: texto sobre popover, light: "#0B0D12", dark: "#F2F3F5" }
  - { name: --sidebar, role: superfície do menu, light: "#FFFFFF", dark: "#141519" }
  - { name: --primary, role: primária (web) / grafite (admin), light: "#3B5BFD", dark: "#6F86FF", admin_light: "#0B0D12", admin_dark: "#F2F3F5" }
  - { name: --primary-foreground, role: texto sobre primária, light: "#FFFFFF", dark: "#0A0B0D" }
  - { name: --secondary, role: chip e campo neutro, light: "#F1F3F7", dark: "#1E2025" }
  - { name: --secondary-foreground, role: texto sobre chip, light: "#0B0D12", dark: "#F2F3F5" }
  - { name: --muted, role: chip neutro e item ativo do admin, light: "#F1F3F7", dark: "#1E2025", admin_dark: "#24262C" }
  - { name: --muted-foreground, role: texto de apoio, light: "#5B6170", dark: "#9399A5" }
  - { name: --accent, role: item ativo do menu (web), light: "#EEF1FF", dark: "#1B2240" }
  - { name: --accent-foreground, role: texto do item ativo, light: "#1F33B0", dark: "#A9B8FF" }
  - { name: --destructive, role: baixa e perigo, light: "#B42318", dark: "#FF7A6B" }
  - { name: --border, role: linha de cartão, light: "#E6E8EE", dark: "#26282E" }
  - { name: --input, role: borda de botão e campo (3:1), light: "#D5D9E2", dark: "#33363D" }
  - { name: --ring, role: anel de foco (3:1), light: "#3B5BFD", dark: "#6F86FF", admin_light: "#0B0D12", admin_dark: "#F2F3F5" }
  - { name: --gain, role: alta, light: "#067A55", dark: "#3DD68C" }
  - { name: --loss, role: baixa, light: "#B42318", dark: "#FF7A6B" }
  - { name: --warning, role: texto de aviso, light: "#5C4300", dark: "#F5D27A" }
  - { name: --real, role: cor do modo REAL, light: "#5B21B6", dark: "#C9B8FF" }
  - { name: --unknown, role: texto do dado ausente, light: "#3D4350", dark: "#C5C9D2" }
  # acréscimos
  - { name: --text-secondary, role: texto secundário, light: "#3D4350", dark: "#C5C9D2" }
  - { name: --divider, role: divisória interna, light: "#EEF0F4", dark: "#1E2025" }
  - { name: --link, role: link, light: "#3047D9", dark: "#A9B8FF" }
  - { name: --warning-background, role: fundo de aviso, light: "#FFF8E6", dark: "#2A2108" }
  - { name: --warning-border, role: borda de aviso, light: "#F3DDA6", dark: "#4A3A10" }
  - { name: --overlay, role: sobreposição de diálogo, light: "rgb(11 13 18 / 0.45)", dark: "rgb(0 0 0 / 0.6)" }
  - { name: "--badge-<variante>-fg / --badge-<variante>-bg", role: pares dos seis selos, values: "ver C3" }
fonts:
  --font-sans: Plus Jakarta Sans (next/font, Plus_Jakarta_Sans)   # sai a Inter
  --font-mono: JetBrains Mono (next/font, JetBrains_Mono)
radii:
  --radius-sm: 6px      # selo
  --radius-md: 12px     # campo
  --radius-lg: 20px     # cartão e diálogo
  --radius-xl: 24px     # cartão central
```

Regras do C1:
- Os pares de contraste conferidos pelo teste (NFR1) usam estes nomes. A paleta escura entra no leitor de `lib/theme/contrast.ts`.
- A única diferença aceita entre os arquivos dos dois apps são as linhas marcadas `admin_*`.
- Nenhuma tela usa cor fora destas variáveis (FR1.3).

## C2 — Interface do ThemeRuntime

```yaml
# shared-schema: interface de módulo em src/lib/theme/ (cópia igual nos dois apps)
schema: theme-runtime
version: 1
storage:
  medium: window.localStorage
  key: memetrade.theme
  values: [light, dark]
  fallback: light            # ausente, inválido, ilegível ou armazenamento bloqueado
exports:
  - name: THEME_STORAGE_KEY
    type: "'memetrade.theme'"
  - name: Theme
    type: "'light' | 'dark'"
  - name: readTheme
    signature: "() => Theme"
    behaviour: lê a chave; devolve 'light' em qualquer falha; nunca lança
  - name: applyTheme
    signature: "(theme: Theme) => void"
    behaviour: põe ou tira a classe 'dark' do <html>; troca imediata, sem animação
  - name: saveTheme
    signature: "(theme: Theme) => void"
    behaviour: grava a chave; uma falha ao gravar é engolida com registro de aviso no console de desenvolvimento, sem erro na tela
  - name: useTheme
    signature: "() => { theme: Theme; toggle: () => void }"
    behaviour: estado do botão "Tema escuro"; toggle aplica e grava
  - name: ThemeScript
    signature: "(props: { nonce: string }) => JSX.Element"
    behaviour: >
      <script nonce={nonce}> com texto fixo que, antes da primeira pintura, lê a chave e põe a classe 'dark'
      no <html> só quando o valor é 'dark'; envolve a leitura em try/catch; é o único uso de
      dangerouslySetInnerHTML do app (teste de guarda); não pede nada à rede.
consumers:
  - WebShell: app/layout.tsx (ThemeScript no <head>, nonce de x-nonce), ThemeToggle (useTheme)
  - AdminShell (U4): o mesmo, com o layout do admin passando a ler x-nonce
```

Regras do C2:
- Só este módulo acessa a chave `memetrade.theme` (ADR-001). O ESLint continua proibindo `localStorage` nas pastas do REAL.
- O texto do script e a lógica de `readTheme` aplicam a mesma regra; o teste de guarda compara o texto aprovado.
- Outra aba só segue a escolha quando carrega de novo; o módulo não escuta o evento `storage` (FR2.5).

## C3 — Props do selo (`Badge`)

```yaml
# shared-schema: props de components/ui/badge.tsx (cópia igual nos dois apps)
schema: badge
version: 2
props:
  variant:
    type: "'paper' | 'real' | 'success' | 'warning' | 'error' | 'neutral'"
    required: true
  size:
    type: "'default' | 'highlight'"
    default: default            # highlight = 16 px, raio de 8 px
  children:
    type: ReactNode             # texto do catálogo de mensagens; o componente não tem texto próprio
variants:
  paper:   { light: { fg: "#1F33B0", bg: "#EEF1FF" }, dark: { fg: "#A9B8FF", bg: "#1B2240" } }
  real:    { light: { fg: "#5B21B6", bg: "#F1EBFF" }, dark: { fg: "#C9B8FF", bg: "#2A2045" } }
  success: { light: { fg: "#065F43", bg: "#E3F7EE" }, dark: { fg: "#86EFAC", bg: "#123323" } }
  warning: { light: { fg: "#5C4300", bg: "#FFF8E6" }, dark: { fg: "#F5D27A", bg: "#2A2108" } }
  error:   { light: { fg: "#8F1D12", bg: "#FDECEA" }, dark: { fg: "#FFB4A9", bg: "#3A1512" } }
  neutral: { light: { fg: "#3D4350", bg: "#F1F3F7" }, dark: { fg: "#C5C9D2", bg: "#1E2025" } }
migration:
  removed_variants: [simulated, real, unknown, state]   # variantes de hoje
  mapping: { simulated: paper, real: real, unknown: neutral, state: "success | warning | error | neutral, conforme o estado" }
  keeps: [data-slot="badge", data-testid de quem usa o selo, texto que os specs leem]
```

Regras do C3:
- O selo não leva ícone. Um glifo que um spec lê fica no texto, com `aria-hidden` no glifo (FR5.2, FR5.3).
- O `SimulatedBadge` e o `RealBadge` passam a usar `paper` e `real`, sem mudar `data-testid` nem texto.

## C4 — API (sem mudança)

```yaml
# OpenAPI: nenhum arquivo muda neste intent
openapi:
  - path: apps/api/openapi/openapi-guest.yaml
    change: none
  - path: apps/api/openapi/openapi-admin.yaml
    change: none
check: "pnpm check:api nos dois apps continua verde sem regenerar tipos"
note: >
  Os gráficos da U5 usam só séries que essas respostas já trazem (FR11). Um gráfico que precisaria
  de campo ou rota nova fica fora deste intent.
```

## Regras de dono

- **Dono:** a U1 é dona de C1, C2 e C3. A U4 recebe cópias iguais; as cópias não são donas e não mudam sozinhas.
- **Mudança aditiva:** acrescentar uma variável, uma variante ou um export é seguro, desde que entre nos dois apps no mesmo commit, com os testes de paridade, contraste e guarda verdes (Q3).
- **Mudança que quebra:** renomear ou remover uma variável, uma variante ou um export exige atualizar todas as Units que a usam e as duas cópias no mesmo commit. Mudar a chave ou os valores da escolha guardada também quebra, porque a escolha guardada de quem já usa o app é perdida e volta ao claro; isso só acontece com decisão registrada do fundador.
- **C4:** fora do intent. Qualquer necessidade de mudança na API fica para um intent futuro.

## Perguntas em aberto

| Contrato | Pergunta | Bloqueia |
|---|---|---|
| C1 | Os valores do `--overlay` passam no critério de leitura do conteúdo atrás do diálogo? É visual, conferido nas capturas | nenhuma (ajuste no tema) |
| C4 | Quais séries do painel e do scanner a API já entrega para os gráficos | U5 (desenho funcional) |

## Assumptions & Open Questions

As perguntas em aberto estão na tabela acima. Nenhuma bloqueia a U1.
