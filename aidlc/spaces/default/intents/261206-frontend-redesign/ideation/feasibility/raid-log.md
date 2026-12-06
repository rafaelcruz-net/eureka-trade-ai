# RAID — Novo visual do frontend

Base: `feasibility-assessment.md`, `constraint-register.md`, `ideation/intent-capture/intent-statement.md` e `feasibility-questions.md`.

## Riscos

| ID | Risco | Probabilidade | Impacto | Mitigação | Dono |
|---|---|---|---|---|---|
| R-1 | Componentes do shadcn/ui com estilo inline (menus, popovers, tooltips, selects) quebram em silêncio sob a CSP estrita | Alta | Médio | spec de ponta a ponta que abre esses componentes na primeira parte; afrouxar a CSP só com decisão do fundador (C-03) | fundador |
| R-2 | Um `data-testid`, papel, rótulo ou texto se perde na troca e quebra um spec | Média | Alto | manter os atributos (C-05); `verify.sh` ao fim de cada parte (C-17) | fundador |
| R-3 | A cobertura cai abaixo de 80% com os componentes copiados do shadcn | Média | Médio | testes dos componentes usados; o piso nunca baixa (C-06) | fundador |
| R-4 | O tema escuro novo perde contraste ou foco visível | Baixa | Médio | conferir contraste e foco nos mockups e em teste (C-15) | fundador |
| R-5 | Um aviso obrigatório some no redesenho (simulado, `unknown`, sem promessa de lucro) | Baixa | Alto | os specs que já conferem os avisos continuam verdes; a revisão dos mockups confere cada tela (C-12) | fundador |
| R-6 | O volume de telas (cerca de 190 componentes) faz o trabalho se arrastar e atrasar a publicação na AWS | Média | Médio | migração por partes, com cada parte entregável (C-17) | fundador |
| R-7 | Os dois estilos convivendo durante a migração deixam telas inconsistentes por um tempo | Alta | Baixo | aceito: só ambiente local até a AWS; o CSS antigo sai no fim de cada app (C-17) | fundador |

## Premissas

| ID | Premissa | Como confirmar |
|---|---|---|
| A-1 | O estilo calculado no navegador (posição de menus e popovers) é aplicado pelo Radix por JavaScript, o que a CSP permite | spec de ponta a ponta da primeira parte (R-1) |
| A-2 | Os componentes do Radix funcionam no jsdom do Jest com os ajustes conhecidos | testes de componentes da primeira parte |

## Problemas em aberto

Nenhum.

## Dependências

| ID | Dependência | Efeito |
|---|---|---|
| D-1 | Os mockups aprovados pelo fundador definem a paleta, a tipografia e os espaçamentos (C-14) | a base de tema só é escrita depois deles |
| D-2 | Este trabalho termina antes da publicação na AWS (intent `261201-mainnet-beta-launch`) | a publicação espera o novo visual |
| D-3 | O intent `261201-bot-delete-discovery` está pausado na validação local, com a correção do leitor de preços da CoinGecko ainda sem commit | as telas de descoberta e do filtro padrão são migradas com o código atual |

## Assumptions & Open Questions

- A-1 e A-2 são premissas técnicas, confirmadas na primeira parte da construção [assumption].
