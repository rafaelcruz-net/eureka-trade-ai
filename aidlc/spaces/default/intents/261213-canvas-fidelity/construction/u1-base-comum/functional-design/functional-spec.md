# Especificação funcional — U1 `u1-base-comum`

Histórias desta Unit (`inception/user-stories/stories.md`): US1.1, US1.2, US1.3, US1.4, US1.5 e US1.6 (esta compartilhada com as U2 a U5, que aplicam a régua que a U1 cria) [desc].

Base: `functional-design-questions.md` (Q1 a Q3 com A) [Q1] [Q2] [Q3], `rules.md` desta pasta, `inception/requirements-analysis/requirements.md` (FR1 a FR6; NFR1 a NFR4, NFR9 a NFR15), `inception/units-generation/unit-of-work.md` (U1), `inception/domain-design/components.md` (`ThemeTokens`, `UiKit`, `TextCatalog`, `ProhibitedTermsScan`, `WebShell`, `AdminShell`, `WebEntryScreen`, `SliceSpec`, `CapturesSuite`), `inception/contract-design/contract-summary.md` (C3, C4, C5) e `inception/refined-mockups/` (`interaction-spec.md`, `accessibility-checklist.md`) [scope].

Unit `ui`, sem entidade nova: esta especificação é autossuficiente para os fluxos de tela e as transições de estado. O resumo das regras no fim é derivado de `rules.md`, que é a fonte.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q3]: as perguntas de `functional-design-questions.md`, nesta pasta.

## Fluxos

### F1 — Entrada (`/entrar`, sem sessão) (US1.4; BR4.1 a BR4.3, BR2.8)

1. A pessoa abre `/entrar`; o tema guardado já vale na primeira pintura (script do tema de hoje).
2. A primeira parada do Tab é "Pular para o conteúdo".
3. A tela mostra o painel "Sobre o MemeTrade" (frases e pílulas da prancheta `Entrar`, marca "MemeTrade") e o cartão com o único h1 "Entrar", a lista "Carteiras disponíveis" e "Conectar Phantom" sempre visível; a frase "Ao entrar, você aceita…" não existe.
4. A pessoa ativa "Termos de uso" ou "Política de privacidade" → abre a página pública, sem sessão; voltar retorna à entrada.
5. A pessoa conecta a carteira → o fluxo de login de hoje segue sem mudança (nonce, assinatura, sessão) → tela com sessão (F2).
6. Em 360 px: painel compacto em cima, cartão embaixo, na ordem do HTML, sem rolagem lateral.

### F2 — Tela com sessão na moldura do web (US1.2; BR2.1 a BR2.9)

1. A tela monta `AppShell` com `current`, `titleId` e `title` (o h1 de hoje), e `titleTag`: um elemento quando tem selo próprio (assistente e detalhe do bot prontos, telas do REAL), `null` quando pede "sem selo" (lista e criação de bots), ou nada para o selo de modo da conta (BR2.7). No painel, o h1 sai do `DashboardHeader`, e "Atualizado às" (`dashboard-updated-at`) fica no conteúdo.
2. O `TopBar` desenha o único h1 com `PageHeading` (id e `data-testid` de hoje) e um único selo DENTRO do h1: o da tela, quando ela passa `titleTag`, ou o selo de modo da conta (`app-simulated-badge` / `app-mode-tags`), quando não passa (BR2.7); o `main` aponta o h1 por `aria-labelledby`.
3. Foco (BR2.11): `AccountScreen` e `BotsShell` passam `focusTitleKey` (foco no h1 ao abrir); `PnlScreen` passa `titleFocusable`; o `DashboardScreen` continua focando o título do primeiro cartão; os demais focos em h2, h3 e etapas não mudam.
4. O menu (`PrimaryNav`) desenha cada item com `NavItem` (ícone `aria-hidden`, texto do catálogo, `aria-current` no ativo); "Carteira do bot" com selo "REAL" só com o REAL ligado.
5. O rodapé legal fica num `footer` no fim do conteúdo.
6. Abaixo de 1280 px: botão do menu abre o `Sheet` de hoje; o topo quebra em duas linhas (BR2.9), sem `sticky`.
7. Título dinâmico (detalhe do bot): `title` = "Bots PAPER" enquanto carrega e no "não encontrado"; o nome do bot depois. Sempre um h1.

### F3 — Tela do admin na moldura (US1.2 aplicada ao admin por C4; BR2.10) [Q2]

1. A rota monta `AdminShell title=…` (título de hoje da tela, lista em BR2.10); o detalhe do pedido e as seis telas do REAL (`RealSection`, com `RealLabel` no `titleTag`) montam o próprio `AdminShell`; o detalhe do pedido passa `focusTitleKey`, que muda quando o pedido carrega. `AdminSignIn`, `RestrictedAccess` e as páginas legais públicas ficam fora da moldura, com o próprio h1.
2. `AdminShell` confere a sessão (carregando → "Acesso restrito" ou a tela) e repassa `title`, `titleId` e `titleTag` ao `AdminLayout`.
3. `AdminLayout` desenha o h1 com `PageHeading` no topo; "Administração" e a nota sem acesso a dado dos convidados ficam abaixo dele; o conteúdo da tela não tem h1.
4. O menu do admin passa a usar `NavItem` com os ícones de hoje.

### F4 — Troca de tema (US1.1, US1.5; BR6.1 a BR6.3)

1. A pessoa ativa "Tema escuro" → o seletor do tema muda no `<html>` e a escolha vai ao `localStorage`.
2. Recarregar → o script do tema aplica a escolha antes da primeira pintura, com o nonce.
3. As duas paletas declaram as mesmas variáveis, inclusive as seis novas; a tipografia (h1 700/−0,02em, 15 px, Mono 500) vale nos dois temas.

### F5 — Dado ausente (US1.3; BR3.1, BR3.2) [Q1]

1. A API entrega um campo de mercado como ausente → o app mantém o tipo `unknown`.
2. A tela mostra o texto do catálogo "desconhecido" no selo neutro (e a palavra em português nas frases), nos dois apps; nunca zero. É uma ampliação declarada do `unit-of-work.md` e do C5, que citavam só o scanner na U1; a lista dos textos a mais está em BR3.1 [Q1].
3. Os specs e os testes Jest que liam `unknown` como texto passam a ler "desconhecido", e as asserções negativas passam a negar "desconhecido" (BR3.3).

### F6 — Spec da fatia (US1.5; BR7.1, BR7.2) [Q3]

Roteiro em `apps/web/e2e/canvas-fidelity-slice/`, com a coleta de violações de CSP ligada do começo ao fim e uma única entrada da conta do smoke, por causa do limite de 10 entradas por minuto por IP (429):
1. Tema claro: abre `/entrar` → confere o painel "Sobre o MemeTrade".
2. Abre "Termos de uso" e "Política de privacidade" → confere as páginas públicas → volta.
3. Entra com a conta do smoke (a única entrada do spec) → confere o h1 no `header` com o selo de modo da conta dentro dele e a marca "MemeTrade" no menu.
4. Abre o scanner → confere "desconhecido" num campo ausente do adaptador simulado.
5. Ativa "Tema escuro" na sessão e recarrega → confere o tema escuro na primeira pintura e repete as conferências dos passos 3 e 4.
6. Sai → confere a entrada com o painel no tema escuro.
7. Termina sem nenhuma violação de CSP; qualquer violação falha o spec.

### F7 — Fechamento da parte (US1.6; BR7.3 a BR7.12)

1. Commit e push → run do `ci` (jobs `smoke` e `e2e`) verde → `bash scripts/verify-checkpoint.sh` confirma.
2. Contagem dos casos com `playwright test --list` (≥ 110, nenhum caso da base apagado).
3. Run do `captures` nos dois temas, com o admin → tempo registrado no resumo.
4. Comparação lado a lado de `Estilo`, `WebNav`, `WebTop` e `Entrar` → lista de diferenças vazia ou só com os desvios nº 1, 2, 7 e 8.
5. Resumo da Unit com os ajustes de texto em testes, a contagem, o tempo do `captures` e a causa de 110 × 125 → fundador aprova.

## Estados e transições

```mermaid
stateDiagram-v2
  [*] --> Entrada
  Entrada --> PaginaPublica: link legal
  PaginaPublica --> Entrada: voltar
  Entrada --> Carregando: carteira conectada
  Carregando --> TelaComSessao: sessao valida
  Carregando --> Entrada: sessao recusada
  TelaComSessao --> TelaComSessao: trocar tema
  TelaComSessao --> MenuEmPainel: menu abaixo de 1280 px
  MenuEmPainel --> TelaComSessao: Esc ou item
  TelaComSessao --> Entrada: Sair
```

Em texto: Entrada → (link legal) Página pública → (voltar) Entrada; Entrada → (carteira conectada) Carregando → Tela com sessão ou de volta à Entrada; na Tela com sessão, trocar o tema mantém a tela; abaixo de 1280 px o menu abre em painel e fecha com Esc ou ao escolher um item; Sair volta à Entrada. Em todos os estados da Tela com sessão há exatamente um h1, desenhado pela moldura.

## Resumo das regras (derivado de `rules.md`)

| Regra | Em uma linha |
|---|---|
| BR1.1–BR1.4 | h1 700/−0,02em, base 15 px, JetBrains Mono 500 local, testes de fonte mudam junto |
| BR2.1–BR2.3 | só a moldura desenha o h1 (telas sem moldura mantêm o próprio); `title` obrigatório; um h1 por estado; id e testid de hoje |
| BR2.4–BR2.7 | menu com `NavItem` e ícones; REAL condicional; rodapé no `footer`; um selo só, dentro do h1 |
| BR2.8–BR2.11 | pular para o conteúdo primeiro; topo em duas linhas abaixo de 1280 px; h1 e títulos do admin pelo `AdminShell`; foco de hoje mantido |
| BR3.1–BR3.3 | "desconhecido" na tela (ampliação declarada); `unknown` no código; asserções negativas trocadas |
| BR4.1–BR4.3 | painel "Sobre o MemeTrade"; links legais públicos; sem a frase do aceite |
| BR5.1–BR5.3 | textos só no catálogo; lista fechada com guarda; admin com a mesma varredura |
| BR6.1–BR6.3 | seis variáveis novas com paridade e contraste; sem `style` |
| BR7.1–BR7.12 | spec da fatia nos dois temas; prova pelo `ci`; régua comum de cada parte |

## Ações do fundador nesta Unit

- Subir o `timeout-minutes` do `captures.yml` de 90 para 180 antes do run da U1 (BR7.4).
- Acrescentar ao `verify.sh` a linha do spec `canvas-fidelity-slice` (BR7.1), com o texto pronto que a geração de código entrega.
- Aprovar a comparação lado a lado e o run do `captures`.

## Assumptions & Open Questions

None.
