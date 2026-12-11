# Componentes de interface — U4 `u4-admin`

Base: `functional-spec.md` e `rules.md` desta Unit, `inception/domain-design/components.md` (ThemeTokens, ThemeRuntime, UiKit, AdminShell, AdminScreens), `inception/contract-design/contract-summary.md` (C1 a C3), as pranchetas `Admin*` e o código de hoje do `apps/admin` e do `apps/web` (a moldura e o kit da U1).

## Hierarquia

```
app/layout.tsx  (lê x-nonce; ThemeScript no <head>; fontes)          BR1.4
└── AdminSessionProvider
    └── AdminShell  (decide entrada, acesso restrito ou moldura)
        ├── AdminEntryHeader  (novo: marca + ThemeToggle)             BR4.4
        │   ├── AdminSignIn               (entrada)
        │   └── RestrictedAccess          (403)
        └── AdminLayout  (moldura)
            ├── AdminNav  (menu, item ativo em --muted, ícones aria-hidden)   BR4.2
            ├── topo: "Administração", admin-no-personal-data,
            │        ThemeToggle, menu < 1280 px, Sair                BR4.1
            ├── KillSwitchBanner
            ├── telas A1 a A9 (h1 na tela)                            BR5.1
            ├── RealSection (abas do REAL em trilho) → A10 a A15      BR4.3
            └── SiteFooter
app/termos e app/privacidade → LegalPage, com AdminEntryHeader e sem menu   BR4.4
```

<!-- Text fallback: o layout raiz lê o nonce e põe o script do tema; o AdminShell escolhe entre a entrada ou o acesso restrito, ambos com o cabeçalho novo da entrada, e a moldura com menu, topo, aviso do kill switch, telas e rodapé; as telas do REAL ficam dentro do RealSection com as abas; termos e privacidade usam o cabeçalho da entrada, sem menu. -->

## O que muda por componente

| Componente | Arquivo | Mudança | Regra |
|---|---|---|---|
| Tema | `app/theme.css` | grafite nas linhas `admin_*` | BR1.1 |
| Contraste | `lib/theme/contrast.ts` | cópia do web, que lê as duas paletas | BR1.2 |
| Runtime do tema | `lib/theme/theme.ts`, `useTheme.ts`, `ThemeScript.tsx` | novos, cópia do web | BR1.3, BR1.5 |
| Botão do tema | `features/layout/ThemeToggle.tsx` | novo, cópia do `ThemeToggle` do web | BR1.3 |
| Layout raiz | `app/layout.tsx` | lê `x-nonce` e põe o `ThemeScript` | BR1.4 |
| ESLint | `eslint.config.mjs` | exceção da `react/no-danger` só para `ThemeScript.tsx` | BR1.4 |
| Selo | `components/ui/badge.tsx` | cópia do selo de seis variantes do web | BR2.1 |
| Kit | `components/ui/*` | igual ao do web; a sobreposição sai de `bg-black/60` | BR2.2 |
| Mapa de estados | `lib/status-variants.ts` (novo) | funções puras estado → variante, uma por família | BR3.1 a BR3.7 |
| Cabeçalho sem moldura | `features/layout/AdminEntryHeader.tsx` (novo) | marca + `ThemeToggle` | BR4.4 |
| Topo e menu | `AdminLayout.tsx`, `AdminNav.tsx` | visual de `AdminTop` e `AdminNav`; `ThemeToggle` no topo | BR4.1, BR4.2 |
| Abas do REAL | `features/real/components/RealSection.tsx` | trilho de pílulas | BR4.3 |
| Telas | `features/*/` | prancheta sem mudar texto; estados nos selos | BR5.1, BR3.9 |
| Estado do sistema | `features/status/SystemStatusPage.tsx` | superfície do kit; `data-state` e `dl` de hoje | BR5.3 |
| Classes das telas | `components/screen-classes.ts` | só cores do tema | BR2.3 |

O nome do arquivo do mapa e o do cabeçalho são o ponto de partida; a geração de código confirma o nome conforme o padrão do código.

## Estado e dados

- O único estado novo é o tema, dentro do `useTheme` (contrato C2). Nenhuma tela guarda estado novo, e nenhuma chamada à API muda.
- O mapa de estados (BR3.1 a BR3.7) é uma função pura do valor que a tela já recebe, sem efeito colateral. Um valor fora do mapa vira `neutral` com o texto cru.
- O `KillSwitchContext` continua como está; o aviso e o selo leem o mesmo valor de hoje.

## Validação de formulário

Nenhuma regra muda. Os formulários de convite, filtro padrão, novo pedido, kill switch e REAL mantêm as validações, as mensagens e os campos nativos que os testes dirigem (`team.md`, "Controles que os testes dirigem"). Só o visual dos campos passa ao do kit.

## Testes Jest que a U4 deve ajustar ou criar

| Teste | O que faz | Regra |
|---|---|---|
| `app/theme.test.ts` (admin e web) | a paridade passa a aceitar só as linhas `admin_*`; o contraste confere o grafite nas duas paletas | BR1.1, BR1.2 |
| testes do runtime e do script (cópia do web) | claro por padrão, falha vira claro, troca e grava, nonce, guarda de `dangerouslySetInnerHTML`, paridade com o web | BR1.3 a BR1.5 |
| `app/layout.test.tsx` | o layout lê `x-nonce` e põe o script | BR1.4 |
| `middleware.test.ts` | continua verde, sem diretiva nova | BR1.6 |
| `components/ui/badge-alert.test.tsx` | passa a conferir as seis variantes, com o mesmo comportamento | BR2.1 |
| teste do kit e da sobreposição | o kit igual ao do web e nenhuma cor fora do tema | BR2.2, BR2.3 |
| teste novo do mapa de estados | uma linha por estado de cada família, mais o valor fora do mapa | BR3.1 a BR3.7 |
| testes das telas | só onde a marcação que leem muda; o ajuste confere o mesmo comportamento e entra no resumo da Unit | BR5.1 |
| `AdminFrame.test.tsx`, `layout.test.tsx` | o botão "Tema escuro" no topo e no cabeçalho sem moldura; o resto continua igual | BR4.1, BR4.4 |

## Assumptions & Open Questions

None.
