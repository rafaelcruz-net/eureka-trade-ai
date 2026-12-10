# Riscos e razão da ordem — Reestilização v2

Base: `delivery-planning-questions.md` (Q1 a Q5), `bolt-plan.md`, `inception/units-generation/unit-of-work-dependency.md`, `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md`, `inception/refined-mockups/mockups.md`, `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md`, `inception/practices-discovery/team-practices.md`, o registro de riscos (`ideation/feasibility/raid-log.md`, R-01 a R-06) e o backlog (`ideation/scope-definition/intent-backlog.md`).

Um **Bolt** é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda e que o fundador aprova. O **esqueleto** é a menor fatia que funciona de ponta a ponta, construída primeiro para provar que as peças se conectam.

## Heurística

Esqueleto primeiro (Cockburn) e depois valor para os convidados, na ordem do backlog (Q1). Não usamos uma pontuação WSJF (valor e urgência divididos pelo tamanho). Todas as partes têm o mesmo valor de negócio, que só aparece quando o trabalho inteiro termina, antes da publicação na AWS (`intent-backlog.md`). Por isso a ordem segue o risco e a exposição aos convidados, não uma conta.

## Por que esta ordem

| # | Bolt | Razão |
|---|---|---|
| 1 | U1, esqueleto | concentra os dois riscos com impacto em todas as telas: o contraste das duas paletas (R-01) e o script sob a CSP sem piscar (R-02); todas as outras Units usam o que a U1 cria |
| 2 | U2, PAPER | são as telas que os convidados usam primeiro; o caminho de valor (convite → bot PAPER → resultado) fica pronto aqui |
| 3 | U3, REAL | o REAL chega aos convidados depois do PAPER (rollout do REAL em `team.md`); a U3 não depende da U2 na topologia, mas vem depois por valor |
| 4 | U4, admin | só o fundador usa; vem depois das telas dos convidados (Q3 do escopo) |
| 5 | U5, gráficos | desejável e condicional; pode terminar só com a lista para um intent futuro |

**Desvio da ordem do backlog:** nenhum. O backlog punha o B3 depois do B2 por dependência, e as Units mostraram que a dependência real é só da U1 (Q4 da geração de Units). A ordem B2 → B3 continua, agora como escolha de valor.

## Riscos e onde são atacados

| Risco | Onde | Como |
|---|---|---|
| R-01 contraste de uma cor do canvas | Bolt 1 | o teste lê as duas paletas antes de qualquer tela mudar; uma cor reprovada é ajustada no tema e vai ao fundador |
| R-02 script bloqueado pela CSP ou piscar | Bolt 1 | script com o nonce, teste de guarda e spec novo de primeira pintura e CSP |
| R-03 selo com símbolo lido por um spec | Bolts 1 a 4 | cada selo é conferido antes de tirar o símbolo; os casos lidos ficam com o texto e vão para a lista do fundador |
| R-04 componente do Radix fora do tema | Bolts 1 e 4 | o kit lê as variáveis; as capturas nos três navegadores conferem |
| R-05 run do `captures` passando do limite | Bolt 1 (primeiro run) | limite de 180 minutos; se passar, o caso vai ao fundador antes de dividir o run |
| R-06 tela fora do canvas quebrada | Bolts 2 a 4 | guia de estilo e revisão do fundador sobre as capturas |
| Pontos em aberto do contrato (cores do admin, selos como variáveis do tema, `--real` mudando de papel) | Bolt 1 (desenho funcional da U1) e Bolt 4 | fechados no desenho funcional antes do código |

## Assumptions & Open Questions

None.
