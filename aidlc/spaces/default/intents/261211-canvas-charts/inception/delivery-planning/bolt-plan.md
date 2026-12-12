# Plano de Bolts — Gráficos do canvas

Base:
- `inception/units-generation/unit-of-work.md`, `unit-of-work-dependency.md` e `unit-of-work-story-map.md`;
- `inception/contract-design/contract-summary.md`;
- `inception/requirements-analysis/requirements.md` (FR1 a FR5, NFR1 a NFR13);
- `inception/domain-design/components.md` (os 15 componentes de cada Unit);
- `inception/user-stories/stories.md`;
- `team-practices.md` (Way of Working, Walking Skeleton, Testing Posture e Deployment);
- `delivery-planning-questions.md` (Q1, Q2).

Um Bolt é uma passada de construção sobre uma parte do trabalho que termina em algo que roda e é verificado. Há um Bolt por Unit, em série, na ordem da cadeia U1 → U2 → U3 [Q1].

Como trabalhamos:
- os commits vão direto em `main`, sem branch nem worktree por Bolt, em inglês e com prefixo do tipo (`team.md`, Way of Working);
- cada Bolt fecha num ponto de controle com a CI verde no mesmo commit;
- a verificação é `bash scripts/verify-checkpoint.sh`, que roda primeiro o `verify.sh` local. Se a máquina não aguentar, vale o run verde do `ci` do mesmo commit (`team.md`, Walking Skeleton).

| Bolt | Unit | Fatia de ponta a ponta | Histórias |
|---|---|---|---|
| B1 | U1 `u1-pnl-chart` | Sim | US1.1 a US1.5, US4.1, US4.2 (P&L), US4.3 (início), US4.4 |
| B2 | U2 `u2-scanner-trend` | Não | US2.1 a US2.3, US4.3 (lista e tendência) |
| B3 | U3 `u3-token-price-chart` | Não | US3.1, US3.2, US4.5, US4.2 (preço), US4.3 (rota de preço) |

## B1 — Gráfico do P&L PAPER (fatia de ponta a ponta)

- **Unit:** U1 `u1-pnl-chart`.
- **Fatia de ponta a ponta:** a fatia é uma versão mínima que atravessa o caminho inteiro para provar que as peças se ligam. Ela prova:
  - a passada no `worker`, com o agendador e o ShedLock;
  - o cálculo do total PAPER reaproveitado numa tarefa de fundo;
  - a tabela nova com a chave única;
  - a rota nova no contrato do convidado;
  - o tipo gerado no `apps/web`;
  - o SVG próprio sob a CSP estrita.
- **Definição de pronto:**
  - os testes escritos antes do código passam: retrato, `unknown`, agrupamento de 4 h, fechamento da hora em `hh:20` e limpeza;
  - os testes de isolamento, de separação de modos (`NeverSumModesArchitectureTest`), de dados pessoais e de conformidade do catálogo passam;
  - as regras ArchUnit novas passam: a consulta do `bots` e o `shared.scheduling`;
  - o piso de 80% vale no backend e no `apps/web`;
  - o spec novo de ponta a ponta (pasta `zz-`) passa e confere a lacuna `unknown` e nenhuma violação de CSP;
  - **ação do fundador:** acrescentar a linha do spec ao `verify.sh` com o texto pronto. O ponto de controle só fecha com ela [Q2];
  - o texto do cenário de carga inicial e o trecho do `load-test.yml` saem prontos;
  - a CI fica verde no commit do ponto de controle.
- **Hipótese de confiança:** o total PAPER calculado uma vez por hora para cada conta cabe em menos de 5 min por passada e grava retratos iguais ao total do painel no mesmo instante, sem nenhum zero no lugar de `unknown`.
- **Demonstração:** no ambiente local, com o mercado simulado e o intervalo curto do perfil de teste:
  - entrar com a conta do smoke;
  - ver o cartão "P&L PAPER" abrir no 1D com pontos e uma lacuna `unknown`;
  - trocar para 7D e 30D;
  - recarregar no tema escuro.
- **Verificação real:** `bash scripts/verify-checkpoint.sh`, com o spec novo já no `verify.sh`.

## B2 — Variação de 24 h e tendência no scanner

- **Unit:** U2 `u2-scanner-trend`.
- **Definição de pronto:**
  - os testes escritos antes do código passam: variação de 24 h, tendência e direção de 1%, com os exemplos numéricos dos requisitos;
  - o campo `change24h` está no contrato, e a rota `/api/v1/scanner/trends` está no contrato e no registro de rotas;
  - as fixtures e os testes que montam `ScannerRow` foram ajustados e listados no resumo da Unit;
  - os specs atuais continuam verdes, e as linhas do `verify.sh` não mudam;
  - o piso de 80% vale;
  - o cenário de carga foi ampliado com a lista e a leitura da tendência de 100 tokens, inclusive a conferência de que 5 KB de endereço passam pelo balanceador (questão aberta do C3);
  - a CI fica verde no commit do ponto de controle.
- **Hipótese de confiança:** a leitura separada da tendência, com 100 tokens e 24 pontos cada, responde com p95 de no máximo 1 s, sem deixar a lista do scanner mais lenta.
- **Demonstração:** no ambiente local, o scanner com as colunas "24h" e "Tendência", um token `unknown`, a falha simulada da tendência com "Tentar de novo" e a tela de 360 px.
- **Verificação real:** `bash scripts/verify-checkpoint.sh`.

## B3 — Gráfico de preço no detalhe do token

- **Unit:** U3 `u3-token-price-chart`.
- **Definição de pronto:**
  - os testes escritos antes do código passam: ponto horário, série por janela e limpeza de 7 dias;
  - a segunda passada está registrada no agendador sem mudá-lo;
  - a rota de preço está no contrato, com 404 `TOKEN_NOT_FOUND`, 200 com lacunas e 400;
  - o piso de 80% vale;
  - o cenário de carga foi ampliado com a rota de preço;
  - **ações do fundador:**
    - subir o `timeout-minutes` do `captures.yml` de 90 para 180 e rodar o `captures` nos dois temas, para a revisão visual dos três gráficos;
    - rodar o `load-test` com o cenário completo antes da publicação [Q2];
  - a CI fica verde no commit do ponto de controle.
- **Hipótese de confiança:** derivar o preço horário das amostras de 5 min, sem chamada nova à CoinGecko, dá um 1D coerente com o 1h e o 4h, e o volume fica em 168 linhas por token.
- **Demonstração:** no ambiente local, o detalhe de um token com 1h, 4h e 1D, um token sem histórico e a falha simulada do gráfico.
- **Verificação real:** `bash scripts/verify-checkpoint.sh`, mais o run do `captures` para a revisão visual.

## Assumptions & Open Questions

- [assumption] Este intent não publica na AWS. A carga verde de cada Bolt prepara o portão de publicação, que segue depois pelo fluxo de `## Deployment` (practices Q4).
