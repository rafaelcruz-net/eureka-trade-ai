# Testes de desempenho: intent `261221-site-comercial`

## Cenário `waitlist`

Mede juntas a rota do pedido de convite e a da contagem de visitas, com 20 pessoas por 5 minutos.

**Como rodar:** workflow manual `load-test`, opção `waitlist`. Só com a autorização do fundador, porque os minutos do Actions são dele.

```bash
gh workflow run load-test --ref main -f scenario=waitlist
```

**Lógica do cenário, sem carga:**

```bash
node --test scripts/load/load-test-waitlist.test.mjs
```

| Medida | Limite |
|---|---|
| Tempo de resposta de cada rota (p95) | 1 s |
| Resposta 5xx, falha de rede ou fora do esperado | nenhuma |
| Visitas contadas | iguais ao número de respostas `204` |
| Memória do contêiner da API | abaixo de 900 MB |
| Espera por conexão do banco | até 2 s |
| Pausas do coletor de memória e heap | registradas, sem limite |

A publicação da API exige este run verde no mesmo SHA.

## Outras medidas

- **Peso da página:** o build do site falha acima de 100.000 bytes de JavaScript, 20.000 de CSS e 122.880 de fontes.
- **Resumo do admin em até 1 s:** `AdminWaitlistSummaryIT`.
- **Limpeza em lotes de 500:** `WaitlistPurgeIT`.
