# Requisitos de confiabilidade: U1 `u1-site-skeleton`

Fontes: `requirements.md` NFR3, NFR4 e NFR8, `functional-spec.md` F2 a F5, `rules.md` BR1.4, BR1.6, BR3.2, BR4.4 e BR4.6, `contract-summary.md` C1 e C5 e o resumo confirmado em `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR8.1 | Disponibilidade da rota | 99,5% das chamadas sem 5xx em 30 dias corridos, com a trava ligada; acompanha a disponibilidade da API | métrica de resultados da rota |
| NFR8.2 | API fora do ar | a página abre inteira e o formulário mostra a mensagem de falha em até 10 s, sem perder o e-mail digitado | spec com a API parada ou bloqueada |
| NFR8.3 | Sem repetição automática | o navegador nunca reenvia sozinho; tentar de novo é seguro, porque o pedido é único por e-mail | teste do formulário; teste do pedido repetido |
| NFR8.4 | Pedido e total do dia juntos | os dois são gravados ou nenhum é; envios simultâneos do mesmo e-mail criam um pedido e somam 1 | teste de integração com envios simultâneos e com falha no segundo passo |
| NFR8.5 | Limpeza | roda no processo da API, até 1 minuto depois da partida e a cada hora, em um processo por vez; um lote que falha não desfaz os anteriores, e a próxima execução retoma | teste com falha no segundo lote; teste com duas execuções ao mesmo tempo |
| NFR8.6 | Prazo de apagamento | sem falha, o e-mail sai da tabela até 1 hora depois de completar o prazo | relógio injetável |
| NFR8.7 | Voltar atrás | desligar a trava para a coleta sem implantar código novo; voltar a imagem anterior da API funciona com a migração `0038` aplicada | teste da migração; a imagem anterior ignora as tabelas novas |

## Cópia e recuperação

As tabelas entram na cópia de segurança do banco de hoje, com o mesmo prazo. Uma restauração pode trazer de volta um pedido já apagado; a primeira limpeza depois dela remove os vencidos. Um pedido que tinha virado convite antes da restauração volta à lista, e o fundador o apaga à mão. Se o pedido se perder, a pessoa pode pedir de novo.
