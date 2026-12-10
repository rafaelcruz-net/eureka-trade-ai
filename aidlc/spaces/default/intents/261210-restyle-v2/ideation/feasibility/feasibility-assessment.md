# Avaliação de viabilidade — Reestilização v2

Base: `ideation/intent-capture/intent-statement.md`, `feasibility-questions.md` (Q1 a Q7), `constraint-register.md` e o canvas (`docs/design/reestilizacao-v2/canvas/`, decisões em `aidlc/spaces/default/knowledge/documents/reestilizacao-v2-canvas.md`).

## Veredito

**Viável, com risco baixo a médio.** A base técnica já existe: o intent `261206-frontend-redesign` deixou os dois apps em Tailwind CSS v4 e shadcn/ui, com o tema num arquivo só por app e o contraste lido desse arquivo. A reestilização troca valores de tema, acrescenta um segundo tema e um botão de troca, e ajusta selos, botões e cartões. Nada muda na API, no banco nem na AWS.

## Viabilidade técnica

| Parte | Como fazer | Avaliação |
|---|---|---|
| Duas paletas | As variáveis do tema ganham um bloco claro (padrão) e um escuro (classe `dark` no `<html>`), com os mesmos nomes de papel; o Tailwind v4 usa as variáveis pelo `@theme` (C-02) | baixo esforço; as telas já usam só cores do tema |
| Tema sem piscar | Script próprio e pequeno no `<head>`, com o nonce da requisição que o middleware já repassa em `x-nonce`, lendo o `localStorage` e pondo a classe no `<html>` antes da pintura (Q3, C-03) | viável sem afrouxar a CSP; precisa de teste que prove o nonce e a ausência de violação |
| Botão "Tema escuro" | Componente no topo, com `aria-pressed`, que troca a classe e grava a escolha (Q1, Q2) | baixo esforço; precisa de nome acessível e foco visível |
| Fonte | Plus Jakarta Sans pelo `next/font`, servida pelo app, no lugar da Inter; JetBrains Mono continua (C-06) | baixo esforço; o tamanho das fontes entra na medida de JS e CSS por rota |
| Selos | Componente `Badge` com as seis variantes do canvas (`cva`), sem ícone; o símbolo sai só onde nenhum teste lê o texto (Q5, C-13) | médio: cada selo de hoje precisa ser conferido contra os specs e os testes Jest |
| Admin | Mesmo mecanismo de tema e marca grafite (Q4, C-12) | baixo esforço; os dois apps compartilham o código copiado |
| Telas fora do canvas | Herdam o tema e os componentes, sem layout novo (C-14) | baixo esforço; a revisão das capturas confirma |
| Capturas nos dois temas | A suíte `apps/web/e2e-captures` ganha uma passada no tema escuro (Q7, C-18) | médio: dobra o tempo do run; só código de teste, fora do `verify.sh` |

## Riscos principais

Os riscos estão no `raid-log.md`. Os maiores: contraste de alguma cor do canvas abaixo de 4,5:1 num dos temas (R-01), o script do tema bloqueado pela CSP ou piscando (R-02) e selos cujo texto um spec lê (R-03).

## O que não muda

Regras de negócio, rotas, contrato da API, os textos e `data-testid` que os specs leem, a CSP e a lista fechada de dependências (C-05, C-07, C-15).

## Assumptions & Open Questions

None.
