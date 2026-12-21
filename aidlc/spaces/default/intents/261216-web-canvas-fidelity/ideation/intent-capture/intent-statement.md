# Declaração do Intent: fidelidade do app web ao canvas

## Problem Statement

O `apps/web` não segue o canvas aprovado: os links, as fontes e os quadros (cartões e layout) das telas estão diferentes das pranchetas, e por isso a reestilização do app não pode ser dada como entregue [Q1].

As pranchetas do app ficam em `docs/design/reestilizacao-v2/canvas/*.dc.html`: Main, Entrar, Estilo, Scanner, ScannerEscuro, PainelEscuro, WebNav, WebBots, WebBot, WebBotNovo, WebPnl, WebConta, WebConvite, WebNovoAceite e as telas WebReal* [desc].

O app precisa seguir o canvas de forma fiel, tela por tela, nos dois temas [desc].

## Target Customer

Os convidados do beta, que vão usar o app com o visual que não é o aprovado, e o fundador, que aprovou o canvas e não reconhece o app nele [Q2].

## Success Metrics

| Métrica | Critério | Fonte |
|---|---|---|
| Fidelidade por tela | Cada tela do `apps/web` listada no canvas fica igual à prancheta correspondente, nos dois temas, na comparação lado a lado aprovada pelo fundador | [Q3] |
| Testes de ponta a ponta | Nenhum caso dos testes de ponta a ponta se perde | [Q3] |
| Cobertura | A cobertura não baixa | [Q3] |
| Comparação por parte | Cada parte só fecha depois da comparação lado a lado com as pranchetas, nos dois temas, aprovada pelo fundador | [Q10] |

## Initiative Trigger

O intent `261213-canvas-fidelity` terminou e, na revisão do fundador em 2026-12-16, o app continuou diferente do canvas; a publicação na AWS e os convites esperam o fim da reestilização [Q4].

O `apps/admin` já está correto (fontes e telas); o intent anterior entregou a fidelidade no admin, mas não no app [desc].

## Por que o intent anterior não entregou a fidelidade no app

Três causas somadas [Q9]:

- O visual do app nunca foi comparado com as pranchetas durante o intent: o run do `captures` e a revisão lado a lado ficaram para o fim e não aconteceram, e cada parte fechou só com os testes verdes [Q9].
- No app, o trabalho partiu de uma lista de diferenças (entrada, menu, painel, scanner e bots, só conteúdo e estrutura) e manteve partes "de hoje" do visual anterior, em vez de refazer cada tela a partir da prancheta, como foi feito no admin [Q9].
- As regras de base do `globals.css` do app, que o admin não tem, sublinham todo link (inclusive os que parecem botões), dão margem a parágrafos, listas e tabelas e peso 700 ao negrito, e mudam o visual sem ninguém notar [Q9].

Para não repetir: cada tela do app é refeita a partir da sua prancheta, e cada parte só fecha depois da comparação lado a lado com as pranchetas, nos dois temas, aprovada pelo fundador [Q10].

## Initial Scope Signal

- Escopo do fluxo (workflow-selected): `mvp` [scope].
- Limite do produto confirmado: ficam fora o `apps/admin`, a API, o backend, o banco, os contratos e as regras de negócio; o intent muda só o visual do `apps/web`, em todas as telas do canvas, inclusive as do REAL [Q7].
- Quando o canvas muda um texto ou rótulo que um teste lê, o app segue o canvas e o teste é ajustado junto, sem apagar caso nem baixar a cobertura [Q8].

## Assumptions & Open Questions

None.
