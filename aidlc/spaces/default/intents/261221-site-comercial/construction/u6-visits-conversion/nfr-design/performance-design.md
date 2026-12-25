# Desenho de desempenho: U6 `u6-visits-conversion`

Fontes: `performance-requirements.md`, `security-design.md`, `functional-spec.md` F1 a F3, `contract-summary.md` C2 e C4 e `nfr-design-questions.md`.

## PD-1. Gravação

Um só comando: insere o dia com 1 ou soma 1 ao que existe. O banco resolve as chamadas simultâneas, inclusive a primeira do dia. O dia vem do relógio do servidor, lido depois da vaga de SD-5. Robô e recusa não tocam o banco.

## PD-2. Leitura do resumo

Uma transação só de leitura com duas consultas, uma por total, no intervalo dos 28 dias, pela chave primária. Os três períodos são somados em memória a partir dos dias lidos. Não há cache.

## PD-3. Página

A chamada sai depois da ativação da página, sem que nada espere por ela. Se o navegador preparou a página antes de mostrá-la, ela espera a página aparecer. O código novo é uma função pequena, sem pacote, e o orçamento de 100 KB do build continua valendo.

## PD-4. Cenário de carga

O cenário `waitlist` passa a medir as duas rotas: 20 pessoas por 5 minutos, cada uma com um pedido de convite e uma visita a cada 2 s, cerca de 10 por segundo em cada rota.

- As visitas levam um cabeçalho de navegador comum.
- Os dois limites por IP sobem só no perfil de carga.
- Reprova com p95 acima de 1 s em qualquer uma das rotas, resposta diferente da esperada, falha de rede, contêiner em 900 MB ou mais, ou métrica de visitas contadas diferente do número de `204`.
- As reprovações de hoje (espera por conexão e limpeza) continuam.
- O nome e o comando não mudam, então o `load-test.yml` só precisa do texto que a U1 já entregou.
