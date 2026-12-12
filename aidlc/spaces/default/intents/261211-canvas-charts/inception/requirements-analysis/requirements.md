# Requisitos — Gráficos do canvas

Base:
- o pedido inicial (`project-description.json`) [desc];
- `ideation/intent-capture/intent-statement.md`;
- `ideation/scope-definition/scope-document.md` e `intent-backlog.md` (B1, B2, B3);
- `ideation/feasibility/constraint-register.md` (C-01 a C-19) e `raid-log.md`;
- `ideation/rough-mockups/wireframes.md` (E1, E2, E3 e as regras comuns);
- a base de conhecimento do código (`business-overview.md`, `architecture.md`, `code-structure.md`) e `inception/reverse-engineering/developer-scan.md`;
- `inception/practices-discovery/team-practices.md`;
- `requirements-analysis-questions.md` (Q1 a Q5).

## Intent Analysis

- **Objetivo:** o convidado do beta passa a ver a evolução do próprio resultado PAPER e a tendência dos tokens, antes dos convites (`intent-statement.md`).
- **Tipo:** melhoria de um produto que já existe, com trabalho novo no servidor (duas séries guardadas, rotas de leitura e jobs) e no `apps/web` (três gráficos).
- **Alcance:** vários componentes:
  - os módulos `pnl` e `marketdata` da API, as migrações e o contrato OpenAPI do convidado;
  - o painel e o scanner do `apps/web`;
  - um cenário de carga.
- **Complexidade:** padrão. **Profundidade:** Standard.
- **Ordem de entrega:** B1 (o P&L, com o cenário de carga) é a fatia de ponta a ponta; depois vêm B2 (scanner) e B3 (detalhe) (`scope-document.md`; `team-practices.md`, Walking Skeleton).

## Functional Requirements

### FR1 — Série horária do P&L PAPER (B1)

- **FR1.1:** O valor de cada ponto é o total do P&L PAPER da conta, pelo mesmo cálculo do bloco PAPER do painel (`PaperModeBlockReader`), reaproveitado e nunca copiado:
  - é realizado mais não realizado menos taxas, a partir do ledger PAPER inteiro da conta;
  - inclui os bots excluídos;
  - é exato, em US$;
  - é desconhecido quando o não realizado é desconhecido, por exemplo quando uma posição aberta não tem preço com no máximo 5 minutos (`Freshness`) [Q1; C-02].
- **FR1.2:** O servidor grava um retrato por conta e por hora cheia UTC. O retrato da hora `hh` usa o primeiro valor conhecido calculado entre `hh:00` e `hh:15` UTC:
  - o job calcula em `hh:00`;
  - para as contas ainda desconhecidas, calcula de novo a cada 5 minutos até `hh:15`;
  - se não houver valor conhecido até `hh:15`, grava o ponto `UNKNOWN`.

  Nunca é soma parcial nem zero [Q2, Q4; C-03].

  Ajuste da Q4: a resposta falava em "marcação dos últimos 15 minutos". Como o total do painel já exige preço com no máximo 5 minutos, a janela de 15 minutos da Q4 passa a ser o prazo de novas tentativas dentro da hora. O sentido da resposta não muda: o ponto nunca usa dado velho e vira `UNKNOWN` se não houver dado fresco até `hh:15`.
- **FR1.3:** Ganha retrato toda conta não anonimizada que tem ou já teve um bot PAPER. O bot excluído continua no total pelo resultado final que deixou no ledger. Um bot excluído ou parado sem posição aberta não precisa de preço, então não torna o ponto `UNKNOWN`. Uma posição aberta precisa de preço fresco em qualquer estado do bot (ativo, parado ou excluído), e sem ele o ponto é `UNKNOWN`, pela mesma regra do total do painel. Se todos os bots forem excluídos, a série continua com o total final da conta [Q3; `team.md`, testes obrigatórios de exclusão].
- **FR1.4:** Há um retrato só por par conta e hora, com chave única. Repetir o job, reiniciar a instância ou rodar duas instâncias nunca grava um segundo retrato nem troca um que já foi gravado. Um retrato gravado nunca muda [C-04].
- **FR1.5:** O retrato soma só o ledger PAPER. Nenhum valor REAL entra na série, na rota ou no gráfico [C-01].
- **FR1.6:** Os retratos são guardados por 31 dias. Uma limpeza em lotes apaga os retratos com mais de 31 dias [C-04].
- **FR1.7:** Uma rota nova de leitura do contrato do convidado devolve a série da conta autenticada para o período pedido. Todos os instantes ficam alinhados em UTC:
  - **1D:** as 24 horas fechadas mais recentes;
  - **7D:** as 168 horas fechadas mais recentes;
  - **30D:** 180 blocos de 4 h, alinhados em 00:00, 04:00, 08:00, 12:00, 16:00 e 20:00 UTC, terminando no bloco que contém a última hora fechada.

  Uma hora `hh` está fechada quando a janela de gravação dela acabou, a partir de `hh:15` UTC. Assim, entre 10:00 e 10:15 o 1D termina na hora 09:00, e a hora 10:00 entra a partir de 10:15. Uma hora fechada nunca muda de `UNKNOWN` para `KNOWN` depois de lida (NFR7).

  Cada ponto traz o instante de início e o valor `KNOWN` com o número exato, ou `UNKNOWN`. A resposta traz também o instante do primeiro retrato da conta, que é a base de "histórico desde", ou nenhum instante se a conta ainda não tem retrato [C-04, C-07, C-12, C-13].
- **FR1.8:** Uma hora sem retrato gravado, por exemplo porque o servidor ficou fora do ar, é lida como `UNKNOWN`. Nenhum valor é inventado nem interpolado [C-03].
- **FR1.9:** No 30D, o bloco usa as horas dele que já passaram:
  - é `KNOWN` quando todas essas horas são `KNOWN`, e o valor é o da última delas;
  - é `UNKNOWN` quando alguma delas é `UNKNOWN`.

  O bloco corrente, ainda incompleto, segue a mesma regra só com as horas já fechadas [C-03].
- **FR1.10:** O passado antes do primeiro retrato não é preenchido. As horas anteriores ao primeiro retrato são pontos `UNKNOWN` [C-07].
- **FR1.11:** O último ponto do gráfico é a última hora fechada, então ele pode diferir do número ao vivo do painel. A diferença é só de momento: os dois usam o mesmo cálculo, e a tela não tenta igualá-los.
- **FR1.12:** O gráfico do P&L PAPER fica no cartão do painel:
  - tem os botões 1D, 7D e 30D e abre no 1D;
  - segue a prancheta `Main` e os estados de E1: sem nenhum ponto, histórico mais curto que o período, ponto `unknown` no meio, carregando e erro [wireframes E1; rough-mockups Q1, Q3].
- **FR1.13:** Uma falha ao ler a série mostra o erro dentro do cartão e nunca derruba o painel nem os outros cartões (wireframes, regras comuns).

Critérios de teste do FR1, todos com relógio fixo e escritos antes do código:
- **Conta com três bots:** um ativo com preço, um excluído sem posição e um ativo com posição sem preço. O ponto é `UNKNOWN`. Quando o preço volta antes de `hh:15`, o ponto é o total da conta, igual ao total do bloco PAPER no mesmo instante.
- **Bot excluído:** sem o bot ativo sem preço, o ponto é `KNOWN` e soma o resultado final do bot excluído.
- **Repetição:** o job rodando duas vezes na mesma hora deixa um só retrato.
- **Blocos de 4 h:** a hora 05:00 UTC cai no bloco das 04:00.
- **Bloco corrente:** às 06:20 UTC, o bloco corrente tem as horas 04:00, 05:00 e 06:00, e é `KNOWN` só se as três forem. Às 06:10 UTC, ele tem só 04:00 e 05:00.
- **Hora ainda aberta:** às 10:05 UTC, o 1D termina na hora 09:00, e a hora 10:00 não aparece.
- **Posição aberta de bot parado:** um bot parado com posição aberta sem preço deixa o ponto `UNKNOWN`.
- **Hora sem retrato:** a hora sem retrato é lida como `UNKNOWN`.
- **Limpeza:** o retrato de 31 dias e 1 hora atrás é apagado, e o de 30 dias e 23 horas atrás fica.

### FR2 — Variação de 24 h e tendência no scanner (B2)

- **FR2.1:** O scanner ganha duas colunas, "24h" e "Tendência", como na prancheta `Scanner` [scope Q3].
- **FR2.2:** Uma amostra válida é um preço resolvido de uma coleta aceita pela validação de hoje (`ObservationValidator` e `FieldResolver`), num balde de 5 min.
- **FR2.3:** A variação de 24 h é `(preço atual − preço de referência) / preço de referência`, exata, com duas casas na tela:
  - o preço atual é o preço resolvido de hoje do scanner, com o frescor de 5 minutos;
  - a referência é a amostra válida mais antiga com idade entre 23 h 50 min e 24 h, dentro da retenção de 24 h; a idade é medida do instante da leitura, pelo relógio injetável;
  - a variação é `unknown` se faltar o preço atual ou a referência, ou se a referência não for positiva;
  - na tela, ela leva o sinal escrito ("▲ +" ou "▼ −") além da cor (wireframes E2).

  Exemplo: preço atual 0,0110, referência 0,0100, variação "▲ +10,00%".
- **FR2.4:** A tendência é uma série de até 24 pontos: as 23 horas UTC fechadas mais recentes e a hora corrente, para que a linha termine no momento da leitura. Cada ponto é a última amostra válida da hora até o instante da leitura, e uma hora sem amostra fica sem ponto e sem linha. Sem nenhum ponto, a célula mostra o `unknown` no selo neutro (wireframes E2; D-18).
- **FR2.5:** A direção compara o primeiro e o último ponto da tendência:
  - "estável" quando a diferença relativa é menor que 1% em valor absoluto;
  - "em alta" ou "em baixa" a partir de 1% exato;
  - "sem dados suficientes" com menos de dois pontos ou com o primeiro preço não positivo.

  A direção vai no texto só para leitor de tela da célula [Q5].
- **FR2.6:** A variação de 24 h vem na lista do scanner. A tendência vem numa leitura separada, que recebe os tokens da página visível, no máximo 100 (o limite da página do scanner), e devolve até 24 pontos por token. Assim, a lista não cresce, e uma falha da tendência não derruba a lista (wireframes E2).
- **FR2.7:** Uma falha na leitura da tendência mostra "—" na coluna "Tendência" e o aviso "Não foi possível carregar a tendência.", com "Tentar de novo". O resto do scanner continua funcionando, e a falha nunca vira `unknown`. Uma falha da lista segue o erro de hoje do scanner (wireframes E2).
- **FR2.8:** Os testes Jest e os specs de `apps/web/e2e` que contam colunas ou leem a ordem do Tab são ajustados para as colunas novas, conferem o mesmo comportamento e são listados no resumo da Unit. As linhas do `verify.sh` não mudam [scope Q3].

Critérios de teste do FR2, escritos antes do código:
- **Variação positiva:** o exemplo de FR2.3 dá "+10,00%".
- **Referência ausente:** sem amostra entre 23 h 50 min e 24 h, a variação é `unknown`.
- **Referência não positiva:** com referência zero, a variação é `unknown`.
- **Limite de 1%:** a diferença de 0,99% dá "estável", e a de 1,00% dá "em alta".
- **Um ponto só:** a tendência com um ponto dá "sem dados suficientes".
- **Hora sem amostra:** a hora sem amostra fica sem ponto.

### FR3 — Preço no detalhe do token (B3)

- **FR3.1:** O ponto horário do token é a última amostra válida da hora UTC, ou seja, o fechamento da hora. Ele é derivado das amostras de 5 min, sem chamada nova à CoinGecko [C-05; developer-scan].
  - O job grava a hora `hh` em `hh+1:05` UTC, antes da limpeza de 24 h.
  - Ele grava só os tokens que estão na lista do scanner nesse momento (A-02).
  - Há uma chave única por par token e hora.
  - Exemplo: amostras de 0,0100 às 10:05 e de 0,0104 às 10:55 dão o ponto 0,0104 para a hora 10:00.
- **FR3.2:** Uma hora sem amostra válida grava o ponto `UNKNOWN` [C-03].
- **FR3.3:** Os pontos horários são guardados por 7 dias. Uma limpeza em lotes apaga os pontos com mais de 7 dias [C-05].
- **FR3.4:** Uma rota nova de leitura do contrato do convidado devolve a série de preço de um token por janela:
  - **1h:** 12 pontos de 5 min, das amostras;
  - **4h:** 48 pontos de 5 min, das amostras;
  - **1D:** 24 pontos de 1 h, da tabela horária, terminando na última hora gravada.

  Os pontos são `KNOWN` com o preço exato ou `UNKNOWN`, e o instante do primeiro ponto existente vem junto. Os casos especiais respondem assim:
  - **Token que o servidor nunca viu**, ou seja, sem registro nos dados de mercado (nenhuma coleta o trouxe): `404` em `ProblemDetail`, com código de erro próprio.
  - **Token conhecido que está ou já esteve fora da lista:** `200`, com os pontos que existirem e o resto `UNKNOWN`.
  - **Janela fora da lista 1h, 4h e 1D:** `400` em `ProblemDetail`.

  Os critérios de teste são um caso para cada uma dessas três situações [C-06, C-13].
- **FR3.5:** O gráfico de preço fica no painel de detalhe do token:
  - tem os botões 1h, 4h e 1D, sem o 5m;
  - segue os estados de E3;
  - o preço atual e a avaliação do token aparecem sem esperar o gráfico, e uma falha do gráfico não derruba o painel de detalhe [wireframes E3; C-06].

### FR4 — Regras comuns aos três gráficos

- **FR4.1:** Nenhum gráfico desenha linha onde não há dado, nem plana, nem no zero. O trecho sem dado aparece como `unknown`, com o selo neutro e o texto de hoje [C-03; wireframes].
- **FR4.2:** "Histórico desde HH:mm" aparece nas janelas de até 1 dia, e "histórico desde dd/mm" nas maiores, no fuso do usuário (wireframes).
- **FR4.3:** O estado sem nenhum ponto mostra "Ainda não há histórico. O primeiro ponto aparece em até <prazo>.", com o prazo "1 hora" no P&L e "5 minutos" no detalhe [rough-mockups Q3; wireframes].
- **FR4.4:** Os gráficos são desenhados em SVG pelo próprio app, com as cores do tema, nos dois temas, sem pacote novo de produção e sem `style` [C-09; `team.md`, Code Style].

### FR5 — Prova de carga

- **FR5.1:** Um cenário de carga novo cobre a rota da série do P&L, a lista do scanner com a variação de 24 h, a leitura da tendência de 100 tokens e a rota de preço do detalhe. As metas são 20 pessoas, p95 ≤ 1 s e contêiner abaixo de 900 MB.
  - O cenário entra no B1 e cresce no B2 e no B3.
  - O texto do `load-test.yml` sai pronto para o fundador colar [C-08, C-16; practices Q3].

## Non-Functional Requirements

- **NFR1 — Desempenho:**
  - cada rota de série, a lista do scanner e a leitura da tendência respondem com p95 ≤ 1 s no cenário de carga, com 20 pessoas, e com cada contêiner abaixo de 900 MB [C-08];
  - o relatório do cenário registra as pausas do GC e o heap usado, sem portão (`project.md`, Testing Posture).
- **NFR2 — Exatidão:** os valores de P&L e de preço usam decimal exato, nunca ponto flutuante, do banco ao contrato [C-02].
- **NFR3 — Separação de modos:** a série do P&L é só PAPER. Nenhuma rota, tela ou relatório soma PAPER e REAL, e as regras ArchUnit de separação continuam verdes com os tipos novos nas listas fechadas [C-01, C-10].
- **NFR4 — Isolamento entre contas:**
  - a série do P&L vem só da conta autenticada, com o tenant do contexto de autenticação;
  - não existe parâmetro de conta na rota, e o teste confere que a série de outra conta nunca é devolvida;
  - a rota de preço e a leitura da tendência não trazem dado de conta [C-12].
- **NFR5 — Retenção e volume:**
  - as limpezas mantêm só 31 dias de retratos (744 linhas por conta) e 7 dias de preço horário (168 linhas por token);
  - com 1 000 contas e o limite de 5 000 tokens por coleta, isso dá no máximo 744 000 e 840 000 linhas, abaixo de 200 MB no total, dentro dos 20 GB do banco e sem recurso AWS novo [C-04, C-05; approval-handoff Q2].
- **NFR6 — Custo de fornecedor:** nenhuma chamada nova à CoinGecko. O orçamento de 250 chamadas por minuto e 450 000 por mês não muda (developer-scan).
- **NFR7 — Confiabilidade dos jobs:**
  - cada job novo roda uma vez por vez entre as instâncias, com ShedLock, e as chaves únicas de FR1.4 e FR3.1 impedem duplicata mesmo sem a trava;
  - cada conta tem uma transação curta, e a falha de uma conta não impede as outras;
  - uma hora perdida vira `UNKNOWN` na leitura e nunca é preenchida depois;
  - com 1 000 contas, uma passada do job de retratos termina em menos de 5 minutos, para caber três passadas na janela de `hh:00` a `hh:15`. Isso é medido no cenário de carga e registrado no relatório.
- **NFR8 — Observabilidade:** cada job novo publica, nas métricas de hoje:
  - as execuções por resultado (sucesso ou falha) e a duração;
  - os pontos gravados por `KNOWN` e `UNKNOWN`;
  - as linhas apagadas pela limpeza.

  O log de hoje registra cada falha, sem dado pessoal. Os nomes das métricas são fixados no desenho não funcional [practices Q4].
- **NFR9 — Acessibilidade:**
  - os gráficos têm `role="img"` e um nome acessível com o período e a direção;
  - o desenho da tendência fica escondido do leitor de tela, com a direção em texto;
  - os botões de período ficam em grupo com rótulo e `aria-pressed`;
  - a cor nunca é o único sinal;
  - nos dois temas, o texto tem contraste de pelo menos 4,5:1, e a linha do gráfico e o anel de foco têm pelo menos 3:1 contra o fundo, conferidos pelos testes de contraste [wireframes; `team.md`, contraste nos dois temas].
- **NFR10 — Telas estreitas:** em 360 px, os gráficos ocupam a largura do cartão, as colunas novas rolam dentro do `TableScroll`, e a página nunca rola para o lado (`project.md`, Code Style).
- **NFR11 — Segurança do navegador:** nenhuma violação de CSP. Nenhum `style` nem `<style>` sem o nonce da requisição [C-09; `project.md`, Forbidden].
- **NFR12 — Testes:**
  - o teste vem antes do código no retrato, no agrupamento de 4 h, no ponto `unknown`, no preço horário, na variação de 24 h, na tendência e nas limpezas, com os critérios de FR1, FR2 e FR3;
  - o resto tem teste logo depois;
  - o piso de 80% vale em cada parte;
  - o relógio é injetável, e os testes não usam rede real [practices Q1; C-11].
- **NFR13 — Dados pessoais:**
  - o retrato guarda só o identificador interno da conta, o instante e o valor, sem endereço de carteira nem outro dado pessoal;
  - na anonimização, os retratos ficam, como os lançamentos do ledger, porque nada neles identifica a pessoa;
  - o pedido de exclusão do titular (`DELETION`) é atendido pela anonimização, como hoje, então os retratos ficam sem vínculo com a pessoa, igual ao histórico PAPER, e o C-19 é atendido assim;
  - os retratos entram na linha "Bots e histórico de operações PAPER" (`PAPER_HISTORY`) do catálogo de retenção, com o prazo próprio de 31 dias, e o teste de conformidade do catálogo continua verde;
  - um teste confere que a tabela não tem coluna de dado pessoal;
  - o teste de anonimização de hoje continua verde com retratos gravados [C-19; A-03].

## Constraints

As restrições C-01 a C-19 de `constraint-register.md` valem inteiras. As que mais pesam são:
- PAPER e REAL nunca somados (C-01);
- decimal exato (C-02);
- `unknown` nunca zero (C-03);
- sem pacote novo e sem estilo inline (C-09);
- módulos só pela interface pública, com o `pnl` lendo o ledger por `LedgerReadModel` (C-10);
- só o fundador altera `.github/workflows/` e as linhas de spec do `verify.sh` (C-16);
- nada novo no `apps/admin` (C-18).

Da varredura do código, um job novo exige:
- subir o pool de agendamento;
- ajustar a `RuntimeSettingsGuard`;
- registrar o job e as rotas em `tenancy/route-registry.yml`.

## Assumptions

- Fato verificado no código: o total do bloco PAPER do painel vem do ledger PAPER inteiro da conta, com os bots excluídos, e vale realizado mais não realizado menos taxas (`PaperModeBlockReader`, BR6.3 do intent `261201-bot-delete-discovery`).
- [assumption] O retrato reaproveita o cálculo do total do bloco PAPER, e não o `equity_peak`. Isso substitui a premissa A-01 ("o retrato usa a marcação do `EquityMarkingJob`"): o patrimônio inclui o valor que entrou nos bots, e o painel mostra o resultado [Q1]. O desenho de domínio confirma o custo de calcular o total de cada conta uma vez por hora.
- [assumption] "Tokens do scanner" são os da lista no momento da coleta horária. Um token que sai da lista deixa de ganhar pontos novos, e os já gravados ficam até a limpeza (A-02).
- [assumption] A anonimização de hoje mantém os lançamentos do ledger, presos ao identificador interno, e remove só o dado pessoal. Os retratos seguem a mesma regra (NFR13). O desenho de domínio confirma que nenhum passo da anonimização precisa apagá-los (A-03).

## Out of Scope

- O gráfico do P&L REAL.
- O retrato e o gráfico por bot.
- Qualquer mudança no `apps/admin`.
- Preencher o passado antes da implantação.
- Pacote novo de gráfico e estilo inline.
- O 5m no gráfico de preço do detalhe.
- A publicação na AWS. Este intent deixa a publicação pronta, com a carga, os alarmes e o roteiro de volta [practices Q4].
- Chamadas novas à CoinGecko e histórico de preço de fornecedor.

## Open Questions

- O nome final da pasta do spec de ponta a ponta da fatia (`zz-pnl-chart` é exemplo) e o intervalo curto do job de retratos no perfil de teste ficam para a geração de código (`team-practices.md`).
- O desenho de domínio confere se pôr os retratos na linha `PAPER_HISTORY`, com o prazo de 31 dias, muda o texto da política de privacidade. Se mudar, isso exige uma versão nova dos termos, com novo aceite, e fica como decisão do fundador antes da geração de código. Dono: o fundador, com o desenho de domínio.
- A tendência com 24 pontos por hora, no lugar dos 288 de 5 min, e a leitura separada (FR2.4, FR2.6) vão para a lista de diferenças do fundador, porque a prancheta não fixa a resolução.
