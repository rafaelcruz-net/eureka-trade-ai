# Personas — Fidelidade ao canvas

Respostas Q1 a Q3 com A e resumo confirmado em 2026-12-13 [Q1] [Q3].

Base: a descrição inicial do intent [desc], `ideation/intent-capture/intent-statement.md`, `ideation/intent-capture/stakeholder-map.md`, `inception/requirements-analysis/requirements.md` e `user-stories-questions.md` (Plano e Q1) [Q1]. As duas personas repetem as do intent `261210-restyle-v2`, ajustadas a este intent.

## P1 — Clara, a convidada do beta

| Campo | Descrição |
|---|---|
| Papel | convidada do beta fechado; usa o `apps/web` (entrada, painel, scanner, bots PAPER, P&L, conta e, depois do rollout do REAL, as telas do REAL) |
| Objetivos | entender o produto já na entrada; achar rápido um token pelo nome ou pelo mint; criar um bot PAPER a partir de um token que achou; acompanhar bots e P&L sem confundir PAPER com REAL |
| Dores | hoje a entrada não explica o produto (falta o painel "Sobre o MemeTrade"); no scanner não há busca e ela precisa rolar a lista; para usar um token que achou, precisa copiar o mint e abrir o assistente à mão; textos como `unknown` aparecem em inglês no meio da tela (Q3, Q5 e Q7 da captura) |
| Familiaridade com tecnologia | média: usa carteira Phantom e conhece memecoins, mas não é desenvolvedora |
| Frequência | algumas vezes por semana, quase sempre no computador; às vezes abre no celular |
| Contexto | entra por convite, só no PAPER na primeira leva (até 20 pessoas); alterna o tema claro e o escuro |

## P2 — Rafael, o fundador

| Campo | Descrição |
|---|---|
| Papel | fundador e responsável único do projeto; usa o `apps/admin` e aprova, no fim de cada parte, a comparação lado a lado das pranchetas e o run do `captures` |
| Objetivos | publicar na AWS e mandar os convites com os dois apps iguais ao canvas que ele aprovou [desc]; operar o admin (estado, convites, feedback, filtro padrão, kill switch, pedidos LGPD e o REAL) com o mesmo visual; não perder nenhum caso de teste na troca |
| Dores | 41 pranchetas para conferir sozinho; textos lidos pelos testes travavam a fidelidade nos intents anteriores; uma diferença fora da lista pode passar sem ninguém notar (R-04, R-05) |
| Familiaridade com tecnologia | alta |
| Frequência | todo dia no admin; no fim de cada parte, revisa a comparação e as capturas dos dois temas |
| Contexto | trabalha sozinho; é o único que altera o `verify.sh` e os workflows (`captures.yml`, `load-test.yml`) |

## Relação e prioridade

1. **Clara (P1)** é a persona principal: os grupos 1 a 4 (B1 a B4) mudam o que ela vê, e a busca e o botão são para ela (`intent-backlog.md`, "Valor").
2. **Rafael (P2)** é a segunda: o grupo 5 (B5) é a ferramenta dele, e a história transversal de qualidade é a régua com que ele fecha cada parte.

O fundador também usa o `apps/web` com a conta de teste, mas as histórias do web são escritas para a Clara.

## Assumptions & Open Questions

None.
