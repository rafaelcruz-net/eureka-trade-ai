# Especificação funcional — U4 `u4-admin`

Base: `inception/units-generation/unit-of-work.md` (U4), `unit-of-work-story-map.md` (US4.1 a US4.3), `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md`, `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md`, `inception/refined-mockups/mockups.md`, as pranchetas `Admin*` e `Estilo.dc.html`, `functional-design-questions.md` (Q1 a Q4), `rules.md` desta Unit e o código de hoje do `apps/admin`.

A U4 leva ao `apps/admin` o tema, o script do tema, o botão "Tema escuro" e o kit da U1, com a marca grafite. Depois passa ao visual do canvas a entrada, o acesso restrito e as telas A1 a A17, nos dois temas. Rotas, contratos, textos, `data-testid` e regras de negócio ficam como estão. A U4 implementa US4.1, US4.2 e US4.3 de `inception/user-stories/stories.md`.

## Entidades da Unit

A U4 não cria entidade. Ela usa cópias das três entidades da U1, sem mudar a forma delas:

| Entidade | Dona | O que muda no admin |
|---|---|---|
| Palette | ThemeTokens (U1, contrato C1) | a cópia do admin troca `--primary` e `--ring` pelo grafite nas duas paletas e `--muted` no escuro (BR1.1) |
| ThemePreference | ThemeRuntime (U1, contrato C2) | nada; a chave `memetrade.theme` fica guardada na origem do admin, separada da do web (premissa de `requirements.md`) |
| BadgeVariant | UiKit (U1, contrato C3) | nada; o admin passa a usar as seis variantes (BR2.1) |

```mermaid
erDiagram
  Palette ||--o{ BadgeVariant : "dá as cores de"
  Palette ||--o{ ThemePreference : "é escolhida por"
```

<!-- Text fallback: uma paleta dá as cores de várias variantes do selo e é a escolha de várias preferências guardadas; as três entidades são da U1 e o admin usa cópias. -->

## Telas da Unit

| Tela | Rota | Prancheta | h1 de hoje (não muda) |
|---|---|---|---|
| Entrada | `/` sem sessão | `AdminEntrar` | o de hoje da entrada |
| Acesso restrito | `/` com sessão sem papel ADMIN | sem prancheta (guia de estilo) | "Acesso restrito" |
| A1 Estado do sistema | `/` | `AdminEstado` | o de hoje |
| A2 Convites | `/convites` | `AdminConvites` | o de hoje |
| A3 Feedback | `/feedback` | `AdminFeedback` | o de hoje |
| A4 Filtro padrão | `/filtro-padrao` | `AdminFiltro` | o de hoje |
| A5 Metas | `/metas` | `AdminMetas` | o de hoje |
| A6 Kill switch | `/kill-switch` | `AdminKillSwitch` | o de hoje |
| A7 Pedidos | `/pedidos` | `AdminPedidos` | o de hoje |
| A8 Novo pedido | `/pedidos/novo` | `AdminPedidoNovo` | o de hoje |
| A9 Pedido | `/pedidos/[id]` | `AdminPedido` | o de hoje (recebe o foco) |
| A10 Usuários do REAL | `/real` | `AdminRealUsuarios` + `AdminRealTabs` | o de hoje, com "◆ REAL" |
| A11 Usuário do REAL | `/real/usuarios/[id]` | `AdminRealUsuario` + `AdminRealTabs` | o de hoje, com "◆ REAL" |
| A12 Divergências | `/real/divergencias` | `AdminRealDivergencias` + `AdminRealTabs` | o de hoje, com "◆ REAL" |
| A13 Kill switch REAL | `/real/kill-switch` | `AdminRealKillSwitch` + `AdminRealTabs` | "Kill switch REAL", com "◆ REAL" |
| A14 Restauração | `/real/restauracao` | `AdminRealRestauracao` + `AdminRealTabs` | o de hoje, com "◆ REAL" |
| A15 Tokens | `/real/tokens` | `AdminRealTokens` + `AdminRealTabs` | o de hoje, com "◆ REAL" |
| A16 Termos | `/termos` | `AdminTermos` | o de hoje |
| A17 Privacidade | `/privacidade` | leiaute de `AdminTermos` | o de hoje |

O h1 fica na tela e não no topo (Q2, BR4.1). A moldura (menu e topo) vale para A1 a A15; a entrada, o acesso restrito, A16 e A17 ficam sem ela, com o cabeçalho da entrada (Q4, BR4.4).

## Selos de estado (Q1)

| Estado | `success` | `warning` | `error` | `neutral` | Regra |
|---|---|---|---|---|---|
| Convite | Usado | Pendente | — | Expirado, Revogado | BR3.1 |
| Pedido LGPD | Concluído | Aguardando verificação, Em andamento | Recusado | Recebido | BR3.2 |
| Prazo do pedido | — | Vence em N dias | Vencido | — | BR3.2 |
| Kill switch (destaque) | Desligado | — | Acionado, Ligado | — | BR3.3 |
| Liberação REAL | Ativa | Em quarentena | Bloqueada, Revogada | Sem liberação | BR3.4 |
| Divergência | Resolvida | — | Aberta | Compensada | BR3.5 |
| Fonte de dados | OK | Degradada, Aguardando a primeira coleta | Falhou | — | BR3.6 |
| Meta | Atingida | — | Não atingida | Sem dados, Sem limite definido | BR3.7 |

As chaves são as do tipo gerado da API admin (`lib/api/schema.d.ts`): o pedido concluído é `DONE` e a liberação ausente é `NONE`; o teste do mapa usa esse tipo. Um estado fora do mapa usa `neutral` com o texto cru. A verificação do pedido, a ordem REAL no detalhe do usuário e os valores `unknown` do estado do sistema ficam como texto (BR3.8). O par Modo PAPER não aparece em nenhum estado do admin. O par Modo REAL fica só no "◆ REAL". O texto, o símbolo e o `data-testid` de hoje ficam (BR3.9).

## Fluxos

### F1 — Abrir o admin pela primeira vez (US4.1)

1. O navegador pede uma página; o middleware gera o nonce e o repassa em `x-nonce`.
2. O layout lê o nonce e põe o script do tema no `<head>` (BR1.4).
3. O script não acha escolha guardada e não põe a classe `dark`; a página pinta no claro, com o grafite (BR1.1, BR1.5).
4. A sessão decide a moldura: sem sessão, a entrada; sem papel ADMIN, o acesso restrito; com o papel, a moldura com o menu e o topo (AdminShell, sem mudança de lógica).

### F2 — Trocar o tema (US4.1)

1. O administrador ativa "Tema escuro" no topo, ou no cabeçalho de uma tela sem a moldura (BR4.1, BR4.4).
2. A página passa ao escuro na hora; o botão fica com `aria-pressed="true"`; a escolha é gravada no navegador; nada vai à API.
3. Ativar de novo volta ao claro e grava essa escolha.
4. Ao recarregar, a primeira pintura já está no tema escolhido (F1, passo 3, agora com a classe `dark`).

### F3 — Operar o dia a dia (US4.2)

1. O administrador abre A1 a A9 pelo menu.
2. Cada tela mostra o h1 de hoje, os cartões e as tabelas do kit e os estados nos selos da Q1 (BR3.1 a BR3.7, BR5.1).
3. O kill switch (A6) mostra o estado no selo de destaque e abre o diálogo de confirmação de hoje, com a sobreposição do tema (BR2.2, BR3.3).
4. Carregando, vazio, erro e `unknown` seguem o guia de estilo com o texto de hoje (BR5.2, BR3.8).

### F4 — Cuidar do REAL e dos textos legais (US4.3)

1. O administrador abre A10 pelo item REAL do menu e passa às demais telas pelas abas do REAL (BR4.3).
2. O h1 de cada tela do REAL leva o "◆ REAL" de hoje; os valores continuam formatados pelo `features/real/money.ts` do admin.
3. O kill switch REAL (A13) mostra o estado no selo de destaque e o efeito no mesmo elemento de hoje (BR3.3).
4. A16 e A17 abrem sem o menu, com o cabeçalho e o leiaute de documento; o texto legal não muda (BR4.4).

## Transições de tela

```mermaid
stateDiagram-v2
  [*] --> Entrada: sem sessão
  Entrada --> AcessoRestrito: sessão sem ADMIN
  Entrada --> Moldura: sessão ADMIN
  Moldura --> TelasA1A9: menu
  Moldura --> TelasREAL: item REAL
  TelasREAL --> TelasREAL: abas do REAL
  Moldura --> Entrada: Sair
  [*] --> Documento: /termos ou /privacidade
  state Tema {
    Claro --> Escuro: Tema escuro
    Escuro --> Claro: Tema escuro
  }
```

<!-- Text fallback: sem sessão abre a entrada; a entrada leva ao acesso restrito sem o papel ADMIN ou à moldura com ele; da moldura o menu abre A1 a A9 e o item REAL abre as telas do REAL, que trocam entre si pelas abas; Sair volta à entrada; termos e privacidade abrem direto o leiaute de documento. Em qualquer tela o botão Tema escuro alterna entre claro e escuro. -->

## Resumo das regras

Derivado de `rules.md`, que é a fonte:

- **Tema:** o grafite é a única diferença entre os temas dos dois apps e passa no contraste (BR1.1, BR1.2). O runtime é copiado do web (BR1.3), o script do tema leva o nonce (BR1.4) e uma falha na leitura vira claro (BR1.5). A CSP do admin não afrouxa (BR1.6).
- **Kit:** o selo de seis variantes e o kit são iguais aos do web (BR2.1, BR2.2), sem CSS à mão (BR2.3).
- **Estados:** a variante de cada estado vem da Q1 (BR3.1 a BR3.7). Os estados fora do mapa ficam como texto (BR3.8), e o texto e o símbolo de hoje ficam (BR3.9).
- **Moldura:** o h1 fica nas telas (BR4.1). O menu e as abas seguem as pranchetas sem mudar nomes (BR4.2, BR4.3). O cabeçalho com o "Tema escuro" vale nas telas sem moldura (BR4.4).
- **Telas:** seguem a prancheta sem mudar texto (BR5.1). Sem prancheta, seguem o guia de estilo (BR5.2). O `data-state` continua próprio (BR5.3) e nada rola para o lado em 360 px (BR5.4).
- **Prova:** o `captures` da parte B4 roda nos dois temas, junto com a lista do fundador (BR6.1).

## Fora desta Unit

- O `apps/web` (U1 a U3, U5) e o selo do web.
- A CSP mais estrita do admin, sem o `'unsafe-inline'` do `style-src`: fica nas pendências do fundador (AC4.1.4).
- Mudança de texto que as pranchetas sugerem ("Vigente", "Resolver", "Compra", "Confirmada", o motivo do `unknown` numa linha própria): vai para a lista do fundador (Q3).
- O h1 no topo, como na prancheta `AdminTop`: vai para a lista do fundador (Q2).
- As linhas de `scripts/verify.sh` e os workflows, que são do fundador.

## Histórias

US4.1, US4.2 e US4.3 de `inception/user-stories/stories.md`.

## Assumptions & Open Questions

None.
