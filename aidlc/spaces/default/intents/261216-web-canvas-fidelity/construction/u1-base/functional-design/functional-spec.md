# Especificação funcional da U1 (u1-base)

Entradas: `inception/units-generation/unit-of-work.md` e `unit-of-work-story-map.md`, `inception/user-stories/stories.md` (US1.1 a US1.6), `inception/requirements-analysis/requirements.md`, `inception/domain-design/components.md` (WebTheme, WebUiKit, WebShell, WebPublicScreens, CapturesSuite) e `inception/contract-design/contract-summary.md` (a U1 não muda contrato), mais `rules.md` e `frontend-components.md` desta pasta.

A U1 é uma Unit de interface: não tem entidade de dados nem regra de negócio; as regras de `rules.md` são regras de interface conferidas por testes. Este arquivo descreve os fluxos e as transições de tela.

## Fluxos

### F1 Mudança da base visual (US1.1, US1.2, US1.3)

1. O tema ganha as variáveis do canvas nas duas paletas (BR1.3), com as mesmas linhas no tema do admin.
2. O `globals.css` perde as regras de elemento que mudam o visual (BR1.1).
3. Os componentes no visual do canvas entram em arquivos só do app (`src/components/ui/canvas/`); o kit compartilhado não muda, e o admin fica igual (BR1.2, BR1.4, BR1.5).
4. A Plus Jakarta Sans 500 entra nos dois apps; só o app a carrega (BR1.6).
5. Antes de tirar as regras, o inventário dos elementos que dependem delas; cada um recebe as classes da prancheta; o run completo do `captures` confere.

### F2 Moldura (US1.4)

1. Toda tela com login mostra o menu WebNav e o topo WebTop (BR1.7).
2. O topo mostra o selo da prancheta da tela, já nesta Unit, em todas as telas que existem: painel com PAPER e REAL; bots, novo bot, bot e P&L com "MODO PAPER (simulado)"; telas do REAL com "REAL"; scanner e conta sem selo (BR1.11).
3. "Carteira do bot" aparece sempre; sem o REAL disponível, a tela do REAL mostra "O REAL ainda não está disponível".

### F3 Entrada (US1.5)

1. A pessoa abre `/entrar` e vê o painel e o cartão da prancheta Entrar.
2. A linha de aceite informa os termos e a privacidade, com os dois links (BR1.8).
3. A pessoa conecta a carteira e assina; o login termina sem gravar aceite.

### F4 Comparação da U1 (US1.6)

1. A suíte do `captures` aceita a lista de telas (BR1.9); o texto pronto do campo `screens` é entregue ao fundador.
2. O spec `canvas-fidelity-slice` ganha os casos novos; a contagem de casos é medida no commit de partida.
3. O commit vai ao remoto e o `ci` fica verde.
4. O fundador dispara o run completo do `captures` (app e admin, dois temas).
5. O resumo da Unit traz a tabela por tela (captura, prancheta e desvios) com a lista de conferência; o fundador aprova (BR1.10).

## Transições de tela

| Tela | Estado | Vai para |
|---|---|---|
| Entrada | inicial | conectando (ao clicar em Conectar Phantom) |
| Entrada | conectando | assinando, carteira ausente ou recusado |
| Entrada | assinando | painel (login feito) ou recusado |
| Moldura | tema claro | tema escuro (Tema escuro), guardado no aparelho |
| Moldura abaixo de 1280 px | menu fechado | menu em painel lateral (Menu), Esc fecha |

## Diagrama

```mermaid
graph TD
  Tema[Tema e base] --> Kit[Kit]
  Kit --> Moldura[Menu e topo]
  Kit --> Entrada[Entrada]
  Moldura --> Telas[Telas atuais]
  Telas --> Captures[Run do captures]
  Entrada --> Captures
```

Texto: o tema e a base alimentam o kit; o kit alimenta a moldura e a entrada; as telas atuais usam a moldura; o `captures` fotografa a entrada e as telas para a comparação.

## Resumo das regras

| Regra | Onde |
|---|---|
| BR1.1 | globals.css |
| BR1.2 | botões e links |
| BR1.3 | tema e paridade |
| BR1.4 | borda e foco |
| BR1.5 | kit |
| BR1.6 | fontes |
| BR1.7 | moldura |
| BR1.8 | entrada |
| BR1.9 | captures |
| BR1.10 | fechamento da parte |
| BR1.11 | selo do topo por tela |

## Desvios aprovados nesta Unit

- Borda de campo sem a exigência de 3:1 (decisão do fundador, Q1).
- Nenhum outro desvio; o selo dentro do h1 é estrutura que os specs leem e mantém a aparência da prancheta.
