# Histórias de usuário — Gráficos do canvas

Base:
- `inception/requirements-analysis/requirements.md` (FR1 a FR5, NFR1 a NFR13);
- `ideation/rough-mockups/wireframes.md` (E1, E2, E3 e as regras comuns);
- `personas.md`;
- `user-stories-questions.md`.

As histórias são divididas por item do backlog [Q1]. As regras do servidor são critérios de aceite das histórias de tela, e os jobs e as limpezas ficam no grupo 4 [Q2]. Todas são Must [scope Q1]. A ordem de entrega é o grupo 1, que é a fatia de ponta a ponta, depois o grupo 2 e o grupo 3. O grupo 4 acompanha cada grupo na parte do servidor.

## Grupo 1 — Gráfico do P&L PAPER no painel (B1)

### US1.1 — Ver a evolução do P&L PAPER

Como **convidado**, quero ver no painel um gráfico do meu P&L PAPER em 1D, 7D e 30D, para saber se meus bots vão bem ao longo do tempo.

- **Prioridade:** Must.
- **Dependências:** US4.1, para os retratos gravados.
- **INVEST:** é independente das histórias do scanner e testável pelo Jest e pelo spec da fatia.

Critérios de aceite:
- **AC1.1.1:** Dado que tenho retratos gravados, quando abro o painel, então o gráfico abre no 1D, com as 24 horas fechadas mais recentes, e os botões 1D, 7D e 30D, com o escolhido marcado por `aria-pressed` (FR1.7, FR1.12).
- **AC1.1.2:** Dado o 7D, quando o escolho, então vejo 168 pontos de 1 h. Dado o 30D, vejo 180 blocos de 4 h alinhados em 00:00, 04:00, 08:00, 12:00, 16:00 e 20:00 UTC (FR1.7, FR1.9).
- **AC1.1.3:** Dado um retrato da hora `hh`, então o valor é o mesmo total do bloco PAPER do painel calculado no mesmo instante: realizado mais não realizado menos taxas, em US$, exato, com os bots excluídos (FR1.1, NFR2).
- **AC1.1.4:** Dado que tenho bots REAL, então nada do REAL entra no gráfico nem na rota, e nenhuma tela soma os dois modos (FR1.5, NFR3).
- **AC1.1.5:** Dado que são 10:05 UTC, quando abro o 1D, então o último ponto é a hora 09:00, e a hora 10:00 aparece a partir de 10:15. Uma hora lida como `UNKNOWN` nunca vira `KNOWN` depois (FR1.7, FR1.11).
- **AC1.1.6:** Dado o gráfico, então ele é um SVG do próprio app, com as cores do tema nos dois temas, sem `style` e sem pacote novo (FR4.4, NFR11).

### US1.2 — Nunca ler falta de dado como resultado

Como **convidado**, quero que uma hora sem dado apareça como `unknown`, e nunca como zero ou soma parcial, para não confundir falta de preço com perda ou ganho.

- **Prioridade:** Must.
- **Dependências:** US1.1 e US4.1.
- **INVEST:** os casos são pequenos e determinísticos, com relógio fixo, e o teste é escrito antes do código.

Critérios de aceite:
- **AC1.2.1:** Dado um bot ativo com posição aberta sem preço fresco às `hh:00`, quando o preço não volta até `hh:15`, então o ponto da hora é `UNKNOWN`, sem linha. Quando o preço volta antes de `hh:15`, o ponto é o total da conta (FR1.2).
- **AC1.2.2:** Dado um bot excluído ou parado sem posição aberta, então ele entra no total pelo resultado final e não torna o ponto `UNKNOWN`. Um bot parado ou excluído com posição aberta sem preço torna o ponto `UNKNOWN` (FR1.3).
- **AC1.2.3:** Dado que todos os meus bots PAPER foram excluídos, então a série continua com o total final da conta (FR1.3).
- **AC1.2.4:** Dado uma hora sem retrato, por exemplo com o servidor fora do ar, então ela é lida como `UNKNOWN` e nunca é preenchida nem interpolada (FR1.8).
- **AC1.2.5:** Dado um bloco de 4 h com uma hora `UNKNOWN`, então o bloco é `UNKNOWN`. Com todas as horas fechadas `KNOWN`, o valor é o da última delas. Às 06:20 UTC, o bloco corrente usa 04:00, 05:00 e 06:00; às 06:10, usa só 04:00 e 05:00 (FR1.9).
- **AC1.2.6:** Dado um histórico mais curto que o período, então as horas antes do primeiro retrato aparecem como `unknown`, no selo neutro e com o mesmo texto do `unknown` de hoje, sem linha, com "histórico desde HH:mm" no 1D e "histórico desde dd/mm" no 7D e no 30D, no meu fuso (FR1.10, FR4.1, FR4.2).

### US1.3 — Entender o gráfico quando ainda não há dado, quando carrega e quando falha

Como **convidado**, quero mensagens claras quando o gráfico ainda não tem histórico, está carregando ou falhou, para saber o que esperar sem perder o resto do painel.

- **Prioridade:** Must.
- **Dependências:** US1.1.

Critérios de aceite:
- **AC1.3.1:** Dado que tenho um bot PAPER e minha conta ainda não tem retrato, então vejo "Ainda não há histórico. O primeiro ponto aparece em até 1 hora.", com os botões visíveis (FR4.3).
- **AC1.3.2:** Dado que a série está carregando, então vejo, no texto de apoio dentro do cartão, uma frase de carregamento do catálogo `lib/i18n/messages.ts` no padrão das que já existem ("Carregando a lista…"), por exemplo "Carregando o gráfico…" (FR1.12).
- **AC1.3.4:** Dado que minha conta nunca teve bot PAPER, então o cartão mostra "Crie um bot PAPER para ver a evolução do seu resultado.", sem a promessa de um ponto em até 1 hora, e os botões de período ficam visíveis (FR1.3).
- **AC1.3.3:** Dado que a leitura da série falha, então vejo o selo de erro dentro do cartão, e o resto do painel continua funcionando (FR1.13).

### US1.4 — Ver só a minha série

Como **convidado**, quero que o gráfico mostre só a minha conta, para que ninguém veja o meu resultado e eu não veja o de ninguém.

- **Prioridade:** Must.
- **Dependências:** US1.1.

Critérios de aceite:
- **AC1.4.1:** Dado que estou autenticado, então a rota da série usa a conta do contexto de autenticação, e não existe parâmetro de conta (NFR4).
- **AC1.4.2:** Dado outra conta com retratos, quando leio a minha série, então nenhum ponto dessa conta aparece, e o teste de isolamento confere isso (NFR4).

### US1.5 — Usar o gráfico com teclado, leitor de tela e no celular

Como **convidado**, quero usar o gráfico com teclado, leitor de tela e numa tela de 360 px, nos dois temas, para ter a mesma informação de qualquer jeito.

- **Prioridade:** Must.
- **Dependências:** US1.1.

Critérios de aceite:
- **AC1.5.1:** Dado o gráfico, então ele tem `role="img"` e um nome acessível com o período e a direção, por exemplo "Gráfico do P&L PAPER no último dia, em alta". A direção compara o primeiro e o último ponto `KNOWN` da janela: "em alta" quando o último é maior, "em baixa" quando é menor e "estável" quando são iguais, sem limite percentual, porque o P&L pode passar pelo zero. Com menos de dois pontos `KNOWN`, o nome termina em "sem dados suficientes" (NFR9).
- **AC1.5.2:** Dado os botões de período, então eles ficam num grupo com o rótulo "Período", são alcançáveis pelo teclado e mostram o escolhido com `aria-pressed` (NFR9).
- **AC1.5.3:** Dado os dois temas, então o texto tem contraste de pelo menos 4,5:1, e a linha e o anel de foco têm pelo menos 3:1, conferidos pelos testes de contraste (NFR9).
- **AC1.5.4:** Dado uma tela de 360 px, então o gráfico ocupa a largura do cartão, e a página não rola para o lado (NFR10).
- **AC1.5.5:** Dado o painel aberto no navegador, então não há nenhuma violação de CSP. O spec da fatia confere isso (NFR11).

## Grupo 2 — Variação de 24 h e tendência no scanner (B2)

### US2.1 — Ver a variação de 24 h de cada token

Como **convidado**, quero ver no scanner quanto cada token variou nas últimas 24 h, para escolher tokens sem abrir um por um.

- **Prioridade:** Must.
- **Dependências:** nenhuma nova, porque usa as amostras de 5 min que já existem.
- **INVEST:** o teste é escrito antes do código, a partir de exemplos numéricos.

Critérios de aceite:
- **AC2.1.1:** Dado o scanner, então a tabela tem a coluna "24h", com cabeçalho `columnheader` (FR2.1).
- **AC2.1.2:** Dado o preço atual de 0,0110 e a referência de 0,0100, então a célula mostra "▲ +10,00%", com o sinal escrito além da cor. O cálculo é exato (FR2.3, NFR2).
- **AC2.1.3:** Dado que não há amostra válida com idade entre 23 h 50 min e 24 h, medida do instante da leitura, então a variação é `unknown` no selo neutro. Também é `unknown` quando falta o preço atual ou quando a referência não é positiva (FR2.2, FR2.3).
- **AC2.1.4:** Dado os testes Jest e os specs que contam colunas ou leem a ordem do Tab, então eles são ajustados para as colunas novas, conferem o mesmo comportamento e são listados no resumo da Unit. As linhas do `verify.sh` não mudam (FR2.8).

### US2.2 — Ver a tendência de cada token

Como **convidado**, quero ver no scanner um desenho da tendência de cada token nas últimas 24 h, com a direção dita em texto, para perceber de relance se ele sobe, cai ou está estável.

- **Prioridade:** Must.
- **Dependências:** US2.1, para a coluna da tabela.

Critérios de aceite:
- **AC2.2.1:** Dado o scanner, então a coluna "Tendência" mostra até 24 pontos: as 23 horas UTC fechadas mais recentes e a hora corrente. Cada ponto é a última amostra válida da hora, e uma hora sem amostra fica sem ponto e sem linha (FR2.4).
- **AC2.2.2:** Dado uma diferença de 0,99% entre o primeiro e o último ponto, então a direção é "estável". Com 1,00%, a direção é "em alta". Com menos de dois pontos, ou com o primeiro preço não positivo, é "sem dados suficientes" (FR2.5).
- **AC2.2.3:** Dado a célula da tendência, então o desenho tem `aria-hidden`, e a direção vai em texto só para leitor de tela. A coluna nunca é lida como vazia (FR2.5, NFR9).
- **AC2.2.4:** Dado um token sem nenhuma amostra nas 24 h, então a célula mostra o `unknown` no selo neutro, sem linha plana (FR2.4, FR4.1).
- **AC2.2.5:** Dado a página visível do scanner, com no máximo 100 tokens, então a tendência vem numa leitura separada da lista, com até 24 pontos por token, e a lista não cresce (FR2.6).
- **AC2.2.6:** Dado uma tela de 360 px, então as duas colunas novas rolam dentro do `TableScroll`, e a página não rola para o lado (NFR10).

### US2.3 — Continuar usando o scanner se a tendência falhar

Como **convidado**, quero que uma falha da tendência não tire o scanner do ar, para continuar escolhendo tokens.

- **Prioridade:** Must.
- **Dependências:** US2.2.

Critérios de aceite:
- **AC2.3.1:** Dado que a leitura da tendência falha, então a coluna "Tendência" mostra "—", e aparece o aviso "Não foi possível carregar a tendência.", com "Tentar de novo". O resto do scanner continua funcionando (FR2.7).
- **AC2.3.2:** Dado essa falha, então ela nunca aparece como `unknown`, que é dado ausente e não erro (FR2.7).
- **AC2.3.3:** Dado que a tendência está carregando, então a coluna mostra, em texto de apoio, uma frase de carregamento do catálogo no mesmo padrão, por exemplo "Carregando a tendência…", e o resto da linha já aparece (FR2.6).

## Grupo 3 — Gráfico de preço no detalhe do token (B3)

### US3.1 — Ver o preço do token no detalhe

Como **convidado**, quero ver no detalhe do token um gráfico do preço em 1h, 4h e 1D, para entender o movimento recente antes de decidir.

- **Prioridade:** Must.
- **Dependências:** US4.5, para os pontos horários do 1D.

Critérios de aceite:
- **AC3.1.1:** Dado o detalhe de um token, então o gráfico tem os botões 1h, 4h e 1D, sem o 5m, num grupo com o rótulo "Intervalo" e com `aria-pressed` (FR3.5, NFR9).
- **AC3.1.2:** Dado o 1h, vejo 12 pontos de 5 min. Dado o 4h, vejo 48 pontos de 5 min. Dado o 1D, vejo 24 pontos de 1 h, terminando na última hora gravada. Um balde de 5 min sem amostra válida no 1h ou no 4h é um ponto `UNKNOWN`, sem linha naquele trecho (FR3.4, FR4.1).
- **AC3.1.3:** Dado as amostras de 0,0100 às 10:05 e de 0,0104 às 10:55, então o ponto horário das 10:00 é 0,0104. Uma hora sem amostra válida é `UNKNOWN` (FR3.1, FR3.2).
- **AC3.1.4:** Dado um token que nenhuma coleta trouxe, então a rota responde `404` em `ProblemDetail`. Dado um token conhecido fora da lista, ela responde `200` com os pontos existentes e o resto `UNKNOWN`. Dado uma janela inválida, ela responde `400` (FR3.4).
- **AC3.1.5:** Dado o gráfico com nome acessível, então o nome traz o token, a janela e a direção. A direção segue a regra da tendência (FR2.5): compara o primeiro e o último ponto `KNOWN` da janela e diz "estável" abaixo de 1%, e o foco do painel de detalhe e o Esc continuam como hoje (NFR9).

### US3.2 — Entender o gráfico de preço sem dado, carregando e com falha

Como **convidado**, quero que o gráfico de preço mostre os estados sem dado, carregando e com falha sem atrapalhar o resto do detalhe, para ver o preço atual e a avaliação mesmo assim.

- **Prioridade:** Must.
- **Dependências:** US3.1.

Critérios de aceite:
- **AC3.2.1:** Dado um 1D com só 3 horas de histórico, então a linha começa no primeiro ponto, e o trecho anterior aparece como `unknown`, no selo neutro e com o mesmo texto do `unknown` de hoje, sem linha, com "histórico desde HH:mm" (FR4.1, FR4.2).
- **AC3.2.2:** Dado um token sem nenhum ponto, então vejo "Ainda não há histórico. O primeiro ponto aparece em até 5 minutos.", com os botões visíveis (FR4.3).
- **AC3.2.3:** Dado que o gráfico está carregando ou falhou, então o preço atual e a avaliação do token já aparecem. A falha mostra "Não foi possível carregar o gráfico de preço." e "Tentar de novo" (FR3.5).

## Grupo 4 — Operação do fundador

Entrega de cada história do grupo 4:
- **com o grupo 1 (B1):** US4.1, US4.2 na parte do job de retratos, US4.3 com a rota do P&L e US4.4;
- **com o grupo 2 (B2):** US4.3 com a lista do scanner e a leitura da tendência;
- **com o grupo 3 (B3):** US4.5, US4.2 na parte do job de preço e US4.3 com a rota de preço.

### US4.1 — Ter os retratos do P&L gravados e limpos sozinhos (B1)

Como **fundador**, quero que os retratos horários do P&L PAPER sejam gravados e limpos sozinhos, sem duplicata, para o gráfico do painel ter dado sem eu operar nada à mão.

- **Prioridade:** Must.
- **Dependências:** nenhuma; é a base do grupo 1.
- **INVEST:** é a parte de servidor da fatia do B1, e os casos de gravação e limpeza são testados antes do código.

Critérios de aceite:
- **AC4.1.1:** Dado o job de retratos rodando duas vezes na mesma hora, ou em duas instâncias, então fica um só retrato por par conta e hora, e um retrato gravado nunca muda (FR1.4, NFR7).
- **AC4.1.2:** Dado uma conta que nunca teve bot PAPER, ou uma conta anonimizada, então o job não grava retrato para ela (FR1.3).
- **AC4.1.3:** Dado um retrato de 31 dias e 1 hora atrás e outro de 30 dias e 23 horas, então a limpeza, em lotes, apaga o primeiro e mantém o segundo (FR1.6, NFR5).
- **AC4.1.4:** Dado a falha de uma conta durante o job, então as outras contas são gravadas, e a hora perdida vira `UNKNOWN` na leitura sem ser preenchida depois (NFR7).
- **AC4.1.5:** Dado 1 000 contas, então uma passada do job de retratos termina em menos de 5 minutos, medida no cenário de carga (NFR7).
- **AC4.1.6:** Dado 31 dias de retratos, então o volume fica em 744 linhas por conta, sem recurso AWS novo (NFR5).

### US4.2 — Acompanhar os jobs pelas métricas

Como **fundador**, quero métricas e log de cada job novo, para montar alarmes e não ter falha silenciosa.

- **Prioridade:** Must.
- **Dependências:** US4.1 para o job de retratos e US4.5 para o job de preço.

Critérios de aceite:
- **AC4.2.1:** Dado cada execução de um job novo, então o registro de métricas do Micrometer, que hoje já publica métricas como `audit_job_duration` e `audit_job_deleted`, recebe a execução por resultado (sucesso ou falha), a duração, os pontos gravados por `KNOWN` e `UNKNOWN` e as linhas apagadas, com nomes no mesmo padrão. Os nomes finais são fixados no desenho não funcional (NFR8).
- **AC4.2.2:** Dado uma falha, então o log estruturado da aplicação registra a falha com o nome do job e o motivo, sem endereço de carteira nem outro dado pessoal (NFR8).

### US4.3 — Provar a carga das rotas novas

Como **fundador**, quero um cenário de carga para as rotas novas, para publicar com o portão do `load-test` verde no mesmo SHA.

- **Prioridade:** Must.
- **Dependências:** US1.1 para a rota do P&L, US2.2 para a lista e a leitura da tendência, e US3.1 para a rota de preço. O cenário entra com o grupo 1 e cresce com os grupos 2 e 3.

Critérios de aceite:
- **AC4.3.1:** Dado o cenário novo com 20 pessoas, então cada rota já entregue responde com p95 ≤ 1 s, e cada contêiner fica abaixo de 900 MB. No fim, as rotas são a série do P&L, a lista do scanner, a leitura da tendência de 100 tokens e a rota de preço (FR5.1, NFR1).
- **AC4.3.2:** Dado o relatório do cenário, então ele registra as pausas do GC, o heap usado e a duração da passada do job de retratos, sem portão (NFR1, NFR7).
- **AC4.3.3:** Dado o cenário pronto, então o texto do `load-test.yml` sai pronto para eu colar (FR5.1).

### US4.4 — Manter os dados pessoais protegidos

Como **fundador**, quero que os retratos não guardem dado pessoal e sigam a anonimização de hoje, para cumprir a política de privacidade sem processo novo.

- **Prioridade:** Must.
- **Dependências:** US4.1.

Critérios de aceite:
- **AC4.4.1:** Dado a tabela de retratos, então ela guarda só o identificador interno da conta, o instante e o valor, e um teste confere que não há coluna de dado pessoal (NFR13).
- **AC4.4.2:** Dado uma conta anonimizada, ou um pedido de exclusão (`DELETION`), que é atendido pela anonimização, então os retratos ficam sem vínculo com a pessoa, como o histórico PAPER, e o teste de anonimização continua verde (NFR13).
- **AC4.4.3:** Dado o catálogo de retenção, então os retratos entram na linha `PAPER_HISTORY`, com o prazo de 31 dias, e o teste de conformidade continua verde. Se isso mudar o texto da política de privacidade, o que exige uma versão nova dos termos com novo aceite, o fundador decide antes da geração de código (NFR13; `requirements.md`, Open Questions).

### US4.5 — Ter os pontos horários de preço gravados e limpos sozinhos (B3)

Como **fundador**, quero que os pontos horários de preço dos tokens do scanner sejam gravados e limpos sozinhos, sem duplicata e sem custo de fornecedor, para o gráfico de preço do detalhe ter o 1D.

- **Prioridade:** Must.
- **Dependências:** nenhuma; é a base do 1D do grupo 3.
- **INVEST:** é independente do job de retratos, e os casos são testados antes do código.

Critérios de aceite:
- **AC4.5.1:** Dado o job de preço em `hh+1:05` UTC, então ele grava um ponto por token da lista do scanner para a hora `hh`, com chave única por par token e hora, sem nenhuma chamada à CoinGecko (FR3.1, NFR6).
- **AC4.5.2:** Dado um ponto de 7 dias e 1 hora atrás e outro de 6 dias e 23 horas, então a limpeza, em lotes, apaga o primeiro e mantém o segundo (FR3.3, NFR5).
- **AC4.5.3:** Dado 7 dias de preço, então o volume fica em 168 linhas por token, sem recurso AWS novo (NFR5).

## Dependências

```mermaid
flowchart LR
  US41["US4.1 retratos do P&L"] --> US11["US1.1 gráfico do P&L"]
  US11 --> US12["US1.2 unknown"]
  US11 --> US13["US1.3 estados"]
  US11 --> US14["US1.4 só minha série"]
  US11 --> US15["US1.5 acessível"]
  US21["US2.1 variação 24h"] --> US22["US2.2 tendência"]
  US22 --> US23["US2.3 falha da tendência"]
  US45["US4.5 preço horário"] --> US31["US3.1 preço no detalhe"]
  US31 --> US32["US3.2 estados do detalhe"]
  US41 --> US42["US4.2 métricas"]
  US45 --> US42
  US41 --> US44["US4.4 dados pessoais"]
  US11 --> US43["US4.3 carga"]
  US22 --> US43
  US31 --> US43
```

<!-- Texto alternativo: US4.1 (retratos do P&L) é a base de US1.1, que leva a US1.2, US1.3, US1.4 e US1.5. US2.1 leva a US2.2, que leva a US2.3. US4.5 (preço horário) é a base de US3.1, que leva a US3.2. US4.2 depende de US4.1 e US4.5. US4.4 depende de US4.1. US4.3 depende de US1.1, US2.2 e US3.1. -->

## Assumptions & Open Questions

- [assumption] Os achados menores da revisão dos requisitos ficam para o desenho de domínio: o fechamento da hora com a última tentativa às `hh:15`, e a duração do job no cenário de carga, já incluída em AC4.3.2 (`requirements.md`, Open Questions).
- [assumption] A frase "Crie um bot PAPER para ver a evolução do seu resultado." de AC1.3.4 e as regras de direção de AC1.5.1 e AC3.1.5 não têm prancheta e vão para a lista de diferenças do fundador.
