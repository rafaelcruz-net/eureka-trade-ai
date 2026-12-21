# Especificação funcional da U3 (u3-resto-paper)

Entradas:
- `inception/units-generation/unit-of-work.md` e `unit-of-work-story-map.md`;
- `inception/user-stories/stories.md` (US3.1 a US3.10);
- `inception/requirements-analysis/requirements.md`;
- `inception/domain-design/components.md` (WebBots, WebPnl, WebAccount, WebPublicScreens e PnlModule);
- `inception/contract-design/contract-summary.md` (C2);
- as pranchetas WebBots, WebBotNovo, WebBot, WebPnl, WebConta, WebConvite, WebNovoAceite, WebTermos e WebRealModo;
- `rules.md`, `frontend-components.md` e `functional-design-questions.md` desta pasta.

Não há prancheta escura própria dessas telas: as cores vêm das duas paletas do tema, e a estrutura, os tamanhos e os espaçamentos são os mesmos nos dois temas.

## Fluxos

### F1 Comparação com o período anterior (US3.5; BR3.1 a BR3.5)

1. Na tela `/pnl`, a pessoa marca "Comparar com o período anterior" em Hoje ou 7 dias. Em 30 dias e Tudo, a caixa fica desabilitada, com a explicação "A comparação vale para Hoje e 7 dias." (BR3.4).
2. O app calcula as duas janelas no fuso da pessoa e as manda em UTC:
   - Hoje: atual = [meia-noite de hoje, agora]; anterior = [meia-noite de ontem, agora − 24 h];
   - 7 dias: atual = [agora − 168 h, agora]; anterior = [agora − 336 h, agora − 168 h].
3. O app pede `GET /api/v1/pnl` com `from`, `to`, `previousFrom` e `previousTo`. Sem a caixa marcada, essa leitura não é feita.
4. O controlador valida a janela anterior sem o banco (BR3.3). A lista fechada de parâmetros aceitos ganha `previousFrom` e `previousTo`. Um caso inválido responde 400 em `ProblemDetail`.
5. O módulo `pnl` lê os retratos horários da conta pelo `JdbcPnlSnapshotStore` (`range` e `firstSnapshotAt`), filtrados pelo tenant e pela pessoa do contexto de autenticação. Para cada janela, toma o retrato da hora cheia em ou antes de cada ponta (arredondamento para baixo em UTC), igual nas duas janelas. Isso responde à pergunta aberta C2 do contrato. Os dois totais da comparação vão até a última hora cheia, enquanto o "Total do período" do ledger vai até o instante; a tela diz isso no rótulo.
6. Cada total é `KNOWN` com retrato(fim) − retrato(início), em decimal exato, ou `UNKNOWN` com o motivo (BR3.2). Nada vem do REAL.
7. A resposta traz `comparison` (`current` e `previous`) só quando os dois parâmetros vieram. O "Total do período" principal continua vindo do ledger, como hoje.
8. O app mostra, só no cartão "Total do período", a linha "Período anterior (até a última hora cheia): +US$ X" ou "… desconhecido" (Q8, BR3.23). Num dia de mudança de horário, a janela de ontem em Hoje pode ter 23 ou 25 horas; o app não a corrige, e o teste de resultado conhecido cobre o caso.
9. Os cenários de resultado conhecido são escritos antes do código, porque a comparação é P&L, do núcleo financeiro:
   - janela em hora cheia;
   - janela fora da hora cheia;
   - retrato ausente numa ponta;
   - retrato `unknown`;
   - início antes do primeiro retrato;
   - total negativo;
   - janela de Hoje num dia de mudança de horário (23 e 25 horas);
   - outra conta nunca entra.
10. `openapi-guest.yaml` recebe os dois parâmetros e os esquemas `PnlPeriodComparison` e `PnlSnapshotTotal`. Depois disso, os tipos do app são gerados de novo, o `check:api` e o `GuestOpenApiContractTest` passam e a rota mantém o teste de isolamento no `route-registry.yml`.
11. `PnlPeriodComparison`, `PnlSnapshotTotal` e a contagem `paperOrders` (F2) entram nas listas PAPER do `NeverSumModesArchitectureTest`, por decisão do fundador (Q14).

### F2 Ordens PAPER do período (US3.4; BR3.6)

1. O bloco PAPER de `GET /api/v1/pnl/by-mode` ganha `paperOrders`: a contagem das execuções PAPER da conta no período.
2. A contagem vem de uma leitura nova do `LedgerReadModel`, filtrada pelo tenant e pela pessoa: tudo em `ALL`, ou só a janela `[from, to)` em `RANGE`.
3. Os testes de resultado conhecido vêm antes do código. Eles cobrem:
   - sem execução;
   - execuções dentro e fora da janela;
   - execução de bot excluído (conta);
   - execução REAL (não conta);
   - outra conta (não conta).
4. O cartão "Taxas" sai da tela. As taxas continuam dentro do total do período.

### F3 Tokens do último ciclo sem a coluna "Decisão" (US3.3; BR3.7)

1. A prancheta WebBot desenha a coluna "Decisão" em cada token do último ciclo, mas o sistema não tem esse dado. A tabela de decisões guarda uma só decisão por ciclo, com no máximo um token (nenhum em HOLD e NO_TRADE), e só no PAPER. O registro de seleção do ciclo também não guarda o ciclo.
2. Por decisão do fundador (Q13), a coluna sai e a tabela fica com Token, Liquidez e Holders. A rota do último ciclo e o contrato não mudam.
3. O desvio entra na lista de desvios (D3-12).

### F4 Símbolo do token no ledger e data de criação da conta (US3.4, US3.6; BR3.8, BR3.9)

1. `LedgerEntry` ganha `tokenSymbol` opcional: uma união `KNOWN` com o símbolo ou `UNKNOWN`, ausente quando o ativo é US$. O ledger pede o símbolo ao módulo de dados de mercado pela interface pública dele, numa leitura em lote por página.
2. `Account` ganha `createdAt` obrigatório, a hora de criação da pessoa em UTC (já gravada pelo módulo `identity`).
3. As duas mudanças entram no `openapi-guest.yaml`, nos tipos gerados do app e nos testes de contrato.

### F5 Lista de bots (US3.1; BR3.10, BR3.20)

1. `/bots` abre com o h1 "Bots", o selo do modo do filtro, "Filtrar por estado", o filtro por modo, a contagem "N de 3 bots ativos" e "Criar bot".
2. A tabela tem as colunas Nome, Modo, Estado (selo e nota), Seleção, P&L e Ações:
   - a nota do Estado é o motivo, por exemplo "drawdown atingido";
   - o P&L vem de `GET /api/v1/pnl/by-mode`, como hoje, só no próprio modo;
   - em Ações, "Abrir" leva ao detalhe e "Retomar" (só no rascunho) leva ao assistente.
3. Ao voltar do detalhe depois de excluir, a lista mostra o aviso do canvas com "Desfazer" enquanto a exclusão puder ser desfeita.

### F6 Novo bot (US3.2; BR3.11)

1. `/bots/new` mostra as pílulas das cinco etapas e a primeira etapa, com quatro partes:
   - o modo (Simulado ou Real) e a estratégia modelo, em cartões de opção;
   - "Como o bot escolhe os tokens", com três cartões;
   - "Nome do bot", com a ajuda "De 1 a 60 caracteres.";
   - "Voltar" e "Criar rascunho".
2. Escolher o modo Real abre a confirmação de hoje, no diálogo do canvas.
3. `/bots/new/[botId]` (etapas 2 a 5) usa as mesmas pílulas, cartões e botões. Os campos e as regras de cada etapa não mudam.

### F7 Detalhe do bot (US3.3; BR3.12, BR3.13)

1. O topo mostra o nome do bot no h1 e o selo do modo.
2. O cartão "Estado do bot" mostra o selo, a seleção e o ciclo, e os botões Pausar ou Retomar, Encerrar, "Editar limites", "Editar seleção" e Excluir (em texto da cor de erro).
3. Os quatro números são Saldo virtual, P&L, Posições abertas e Ordens PAPER, ou "Ordens REAL" no bot REAL, como hoje.
4. "Filtros em uso" mostra o tipo e a versão do filtro e todas as regras em chips.
5. "Tokens do último ciclo" mostra a hora do ciclo, a nota "no máximo 10 por ciclo, nunca com dado desconhecido" e a tabela Token, Liquidez e Holders (sem "Decisão", F3).
6. Excluir e Encerrar abrem o diálogo no padrão de WebRealModo, com os mesmos nomes acessíveis de hoje. Depois de excluir, a pessoa volta à lista com o "Desfazer".

### F8 P&L (US3.4; BR3.14, BR3.15)

1. `/pnl` abre com o h1 "P&L PAPER", os períodos e a caixa de comparação.
2. Os quatro números vêm do bloco PAPER de `by-mode`.
3. "P&L por bot" mostra as linhas PAPER de hoje, inclusive as de bot excluído, com a nota "Simulado: não é dinheiro real.".
4. "Ledger e conciliação" mostra o selo da conciliação e a lista paginada do ledger PAPER com "Ver mais".
5. O endereço guarda o período e a caixa (`periodo` e `comparar`). Um endereço antigo com `periodo=intervalo` abre em Tudo.

### F9 Conta (US3.6; BR3.16)

1. `/conta` mostra "Seus dados" com três caixas (Carteira, Conta criada em e Termos aceitos, este com a versão e a data) e a frase "Leia os Termos de uso e a Política de privacidade.", com os dois links.
2. "Pedidos sobre os seus dados (LGPD)" tem "Tipo de pedido", "Texto do pedido" com o contador e "Fazer um pedido". Abaixo vem a lista "Tipo · Recebido em data · Situação", com "Abrir".
3. O detalhe do pedido mostra a situação, o prazo e a resposta.

### F10 Convite, página não encontrada, novo aceite e documentos (US3.7 a US3.9; BR3.17 a BR3.19)

1. O convite e a página não encontrada usam o cabeçalho simples, com a marca e "Tema escuro".
2. Sem código, o convite mostra "Entrar com convite", "Código do convite" e "Continuar".
3. Com o código válido, o convite mostra:
   - "Você foi convidado" e a validade;
   - os links dos documentos com a versão;
   - as duas caixas de hoje;
   - "Conectar Phantom" e a frase de segurança.
   Os estados de erro, de limite de tentativas e de instalação da carteira continuam, no aviso do canvas.
4. A página não encontrada mostra um cartão no padrão do convite, com h1 "Página não encontrada" e o link para a entrada.
5. O novo aceite mostra:
   - a coluna de 720 px e o h1 32/700;
   - os dois resumos com os links;
   - as duas caixas, a frase de bloqueio e "Aceitar e continuar".
6. Termos e privacidade mostram:
   - o cabeçalho com "Entrar";
   - o índice "Nesta página";
   - o artigo com o h1 36/700 e a linha da versão;
   - as seções em caixas, nesta ordem: Resumo, Aviso de risco, as seções do texto e os blocos jurídicos de hoje;
   - o rodapé.

## Estados das telas

| Tela | Estados |
|---|---|
| `/bots` | carregando, vazio ("Nenhum bot ainda" com "Criar bot"), vazio pelo filtro, erro com "Tentar de novo", depois de excluir (com "Desfazer") |
| `/bots/[botId]` | carregando, não encontrado (404 como hoje), erro, encerrado, rascunho |
| `/pnl` | carregando, sem operações, erro do bloco PAPER, comparação carregando, comparação `unknown`, conciliação `unknown` |
| `/conta` | carregando, erro, sem pedidos |
| `/convite` | sem código, código inválido ou vencido, válido, limite de tentativas, carteira ausente |
| `/novo-aceite` | caixas desmarcadas (botão bloqueado), enviando, erro |

## Diagrama

```mermaid
flowchart LR
  Pnl[apps/web /pnl] -->|GET /api/v1/pnl com previousFrom e previousTo| PnlMod[pnl]
  PnlMod -->|retratos horários| Snap[(pnl_snapshot)]
  Pnl -->|GET /api/v1/pnl/by-mode| PnlMod
  PnlMod -->|contagem de execuções PAPER| Ledger[ledger.api]
  Pnl -->|GET /api/v1/ledger| LedgerMod[ledger]
  LedgerMod -->|símbolo do token| Market[marketdata.api]
  Bot[apps/web /bots/id] -->|GET last-cycle, sem mudança| Bots[bots]
  Conta[apps/web /conta] -->|GET /api/v1/account| Identity[identity]
```

Texto: a tela de P&L lê a comparação (retratos horários do próprio módulo `pnl`), o P&L por modo com a contagem de ordens (pelo ledger) e o ledger com o símbolo do token (pelos dados de mercado). O detalhe do bot lê o último ciclo como hoje. A conta lê a data de criação (módulo `identity`). Nenhum módulo lê tabela de outro.

## Resumo das regras

Derivado de `rules.md`:
- comparação só PAPER pelos retratos, com `unknown` nunca zero, janela validada e calculada no fuso da pessoa (BR3.1 a BR3.5);
- três campos novos de leitura (BR3.6, BR3.8 e BR3.9) e o último ciclo sem a coluna "Decisão" (BR3.7);
- telas do PAPER (BR3.10 a BR3.15 e BR3.23);
- conta e telas sem login (BR3.16 a BR3.19);
- estados, casos apagados e carga (BR3.20 a BR3.22).

## Desvios e exceções desta Unit

| # | Desvio ou exceção | Motivo |
|---|---|---|
| D3-1 | Lista de bots com os dois modos, h1 "Bots", coluna Modo e filtro por modo | a lista é o único caminho até os bots REAL (Q1) |
| D3-2 | Modo e estratégia modelo na primeira etapa do novo bot; etapas 2 a 5 sem prancheta, no mesmo visual | sem eles não se cria bot REAL nem se escolhe a estratégia (Q2) |
| D3-3 | "Editar limites" e "Editar seleção" no cartão de estado; todas as regras em "Filtros em uso" | não há outro caminho para as funções; as regras são dado do bot (Q4) |
| D3-4 | Só "Total do período" mostra o período anterior, até a última hora cheia | o contrato C2 traz só o total (Q8); AC3.5.1 ("cada número") fica coberto em parte, por decisão do fundador (BR3.23) |
| D3-5 | Períodos com rádios nativos por baixo do controle segmentado | os specs os dirigem com `check()` (prática "Controles que os testes dirigem") |
| D3-6 | "Ver mais" no ledger | a lista do ledger é paginada (Q6) |
| D3-7 | Contador de caracteres e detalhe do pedido na conta | limite do campo e leitura da resposta LGPD (Q9) |
| D3-8 | Caixa do aviso de risco e versão única no convite e no novo aceite | aceite explícito e registro do aceite não mudam (Q10, FR3.3) |
| D3-9 | Conteúdo jurídico de hoje em caixas em termos e privacidade | LGPD (Q11) |
| D3-10 | Casos de teste apagados das funções que saem | decisão do fundador (Q12), exceção à prática "o ajuste nunca apaga caso" |
| D3-11 | Captures da parte adiados para o fim do intent (AC3.10.1) | decisão do fundador em 2026-12-17, como na U2; suspende nesta Unit a regra ALWAYS do `project.md` de fechar cada parte com o run do `captures` da parte; a mudança da regra vai ao ritual de aprendizado do fim do intent |
| D3-12 | Sem a coluna "Decisão" nos tokens do último ciclo | não existe decisão por token (Q13) |

## Antes do push

Rodar os testes de lista fechada que a mudança alcança:
- `GuestOpenApiContractTest`, `RouteRegistryTest` e `U7ContractsTest`;
- `NeverSumModesArchitectureTest` (com as três entradas da Q14) e as regras ArchUnit dos módulos `pnl` e `ledger`;
- a paridade entre `apps/web` e `apps/admin` (variante só do web do diálogo);
- `prohibited-terms.test.ts`, com os textos novos no catálogo.
