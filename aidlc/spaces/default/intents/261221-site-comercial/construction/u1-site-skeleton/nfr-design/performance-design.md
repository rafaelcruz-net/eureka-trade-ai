# Desenho de desempenho: U1 `u1-site-skeleton`

Fontes: `performance-requirements.md`, `scalability-requirements.md`, `tech-stack-decisions.md`, `functional-spec.md` F1, F3 e F5, e `nfr-design-questions.md`.

## PD-1. Gravação numa transação curta

A gravação usa dois comandos na mesma transação, com tempo máximo de 2 s no banco:

1. Inserir o pedido. Se o e-mail já existe e o pedido dele venceu, a mesma instrução troca o identificador e a data. Se existe e não venceu, nada muda.
2. Se o primeiro comando criou ou trocou uma linha, somar 1 no total do dia.

```text
insert (id, e-mail, agora)
  em conflito de e-mail: atualizar id e data só se data <= agora - prazo
linhas afetadas = 1 -> somar 1 no total do dia UTC
```

Não há leitura antes da gravação, então dois envios simultâneos não precisam de trava na aplicação, e a colisão nunca vira erro do banco. Alternativa rejeitada: ler e depois gravar, que exige tratar a corrida e deixa o e-mail na mensagem de erro da unicidade.

A soma no total do dia faz os pedidos novos do mesmo dia esperarem uns pelos outros por poucos milissegundos. Com 10 envios por segundo na carga, isso cabe no alvo.

## PD-2. Índices

| Índice | Uso |
|---|---|
| chave primária do identificador | busca e apagamento da U3 |
| único no e-mail | PD-1 |
| data e identificador | lista por cursor e limpeza |

A lista lê uma linha além do limite para saber se há próxima página, no máximo 101.

## PD-3. Limpeza em lotes

Cada lote apaga até 500 pedidos pelo índice de data, na própria transação. Quando a U3 estiver mexendo num pedido, o lote pula essa linha e a execução seguinte a retoma. Um lote com menos de 500 linhas encerra a rodada.

## PD-4. Página pronta no HTML

- O build gera o HTML completo. O texto e o tema aparecem sem o script do site.
- O script do site ativa só duas partes: o formulário e o botão de tema. O restante do texto não viaja de novo no JavaScript.
- Um arquivo de JavaScript e um de CSS, com o hash do conteúdo no nome; as fontes usam `font-display: swap`, e só as duas da primeira tela são pedidas antes.
- Nenhuma dependência além das da lista fechada. React com React DOM ocupa cerca de 60 KB dos 100 KB comprimidos.

## PD-5. Orçamento da página no build

Depois do build, um passo soma os arquivos da pasta de saída: todo o JavaScript e todo o CSS, comprimidos com gzip, até 100 KB e 20 KB; e todas as fontes, até 122.880 bytes. Contar a pasta inteira inclui o que só o CSS pede. O Vite fica proibido de embutir arquivos pequenos como `data:`, que a CSP bloquearia. Acima disso o build falha e mostra o arquivo e o tamanho.

## PD-6. Cenário de carga `waitlist`

| Item | Valor |
|---|---|
| Pessoas | 20, durante 5 minutos |
| Ritmo | um envio a cada 2 s por pessoa (cerca de 10 por segundo) |
| E-mails | fictícios, no domínio reservado `example.com`; 1 em cada 5 repete um já enviado |
| Estado inicial | 100.000 pedidos semeados, 1.200 deles vencidos |
| Trava e limite | trava ligada pela composição de teste (SD-15); limite por IP de 100.000 só no perfil de carga, nunca por variável |
| Reprova | p95 acima de 1 s, qualquer resposta diferente de `202`, falha de rede, contêiner acima de 900 MB ou espera por conexão acima de 2 s |
| Só no relatório | pausas do coletor de memória e heap usado |

Os pedidos são semeados na partida da API por um semeador do perfil de carga, no padrão dos que já existem, com a quantidade em `LOADTEST_WAITLIST_SEED`. O padrão é zero, e só o caso novo `waitlist` do `scripts/load-test.sh` define 100.000. A limpeza da partida apaga os 1.200 vencidos durante a carga.

O programa fica em `scripts/load/`, com teste próprio, no padrão do cenário `legal`. O texto pronto para o `load-test.yml` acompanha a Unit, e o responsável o aplica.

## Sem cache

A rota só grava, e a página é estática. Um cache não reduziria trabalho.
