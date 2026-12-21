# Decisões de arquitetura

Entradas: `inception/requirements-analysis/requirements.md`, `inception/user-stories/stories.md`, `inception/practices-discovery/team-practices.md`, `codekb/eureka-trader-ai/architecture.md`, `codekb/eureka-trader-ai/component-inventory.md` e as respostas de `domain-design-questions.md`.

## ADR-001: O app em camadas (tema, kit, moldura, telas)

- **Context**: a causa principal do intent anterior foi o visual vir de regras soltas (base do `globals.css`) e de partes "de hoje" mantidas tela a tela. O kit é copiado igual no admin, que não pode mudar.
- **Decision**: o visual sai só do tema (`theme.css`) e do kit; a moldura e as telas usam só classes do tema e componentes do kit; variantes só do app ficam em arquivos só do app; o `globals.css` fica com a base mínima (Q4).
- **Consequences**: uma mudança do canvas entra num lugar só; a paridade com o admin fica testável; o custo é mexer em todas as telas para tirar as regras de base.
- **Alternatives Rejected**: estilo próprio por tela, sem camada de kit (repetiria o problema do intent anterior e quebraria a paridade).

## ADR-002: A última ordem entra como campo da lista de bots, preenchido por modo

- **Context**: a prancheta Main pede a coluna "Última ordem" em "Seus bots"; as ordens PAPER são do `ledger` e as REAL da execução REAL; os módulos só falam pela interface pública; os modos nunca se misturam.
- **Decision**: a resposta de `listBots` (módulo `bots`) ganha o campo da última ordem; o `bots` pergunta ao `ledger` para bot PAPER e à execução REAL para bot REAL, por leituras novas nas interfaces públicas; sem ordem, `unknown` (Q1).
- **Consequences**: o app não faz chamada nova; cada modo continua com o seu dono; a lista de bots fica um pouco mais pesada e entra no cenário de carga do painel; o contrato `openapi-guest.yaml` e os tipos do app mudam.
- **Alternatives Rejected**: rota nova no `ledger` com as ordens de todos os bots (o `ledger` não conhece ordens REAL, e o app faria uma chamada a mais).

## ADR-003: O total do período anterior é calculado no módulo pnl, a partir dos retratos horários

- **Context**: a caixa "Comparar com o período anterior" do P&L; os retratos horários guardam só o total por hora e ficam 31 dias; o P&L é núcleo financeiro (testes antes do código, decimal exato, `unknown` nunca zero).
- **Decision**: só o "Total do período" ganha a comparação (Q2); a rota do P&L aceita um parâmetro opcional e o `pnl` calcula o total do período anterior a partir dos retratos, só PAPER, em Hoje (mesmo trecho de ontem) e 7 dias (168 horas anteriores), com cortes no fuso do usuário; uma hora sem retrato ou `unknown` deixa o anterior `unknown` (Q3).
- **Consequences**: o cálculo fica no servidor, com testes de resultado conhecido; nenhuma tabela nova nem mudança de retenção; os outros três números não comparam.
- **Alternatives Rejected**: calcular no app a partir da série horária (cálculo financeiro fora do núcleo e sem os testes do núcleo); guardar realizado, não realizado e taxas nos retratos (mudança de tabela e de retenção fora do limite do intent).

## ADR-004: A suíte do captures é um componente à parte, com filtro de telas

- **Context**: cada parte fecha com a comparação lado a lado; um run completo leva de 1,5 a 2 h; só o fundador muda os workflows.
- **Decision**: a suíte aceita a lista de telas da parte e grava no registro do intent; o texto pronto do campo `screens` do `captures.yml` é entregue para o fundador aplicar.
- **Consequences**: runs por parte mais curtos; a B2 depende do fundador aplicar a mudança do workflow.
- **Alternatives Rejected**: run completo em cada parte (tempo e minutos do Actions); arquivo versionado com a lista (a coleta das capturas ainda teria de mudar no workflow).
