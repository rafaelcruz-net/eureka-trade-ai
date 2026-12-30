# Desenho de desempenho: U1 `u1-registration-skeleton`

Fontes: `performance-requirements.md`, `functional-spec.md` F2 a F4, `contract-summary.md` C1 e C8, `tech-stack-decisions.md` e `nfr-design-questions.md`.

## PD-1. Orçamento da criação

| Passo | Até |
|---|---|
| Campos, idade e e-mail | 1 ms |
| Assinatura e conferências de hoje | como hoje |
| Cifra, marca e contagem | 5 ms |
| Gravação do cadastro e do evento | 2 comandos a mais, 20 ms |
| Total no p95, com 20 pessoas | 500 ms |

O custo novo é pequeno perto do que a rota já faz. A cifra fica dentro da transação, porque o identificador da conta já existe ali [Q3].

## PD-2. Conferência

Uma leitura do convite pelo índice de hoje, fora de transação de escrita. O resto é conta em memória. Não há cache: a situação do convite precisa ser a do momento.

## PD-3. Cifra

`CpfVault` guarda as chaves já prontas e cria um `Cipher` e um `Mac` por chamada, porque eles não podem ser divididos entre linhas de execução. O teste faz 1.000 cifras depois do aquecimento e exige média de até 5 ms.

## PD-4. Carga

O cenário `u3` passa a: abrir o convite, conferir os dados e criar a conta com cadastro. Cada pessoa usa um convite e um CPF sintético próprios. O relatório separa o tempo da conferência e o da criação, e registra as pausas do coletor e o heap, sem portão. O limite de tentativas por IP sobe só no perfil de carga (SD-2). Os outros cenários que criam conta mandam o cadastro pelo mesmo ajudante.

## PD-5. Quem já tem conta

Nenhum filtro novo lê o banco nas rotas com sessão. O filtro da conferência compara só o caminho nas demais rotas.
