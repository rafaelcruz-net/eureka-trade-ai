# Desenho de escalabilidade — U2 `u2-scanner-trend`

Base: `nfr-requirements/scalability-requirements.md` (NFR5.1 a NFR5.5, NFR6.1), `functional-design/entities.md` (`ObservationSample`), `inception/contract-design/contract-summary.md` (C3, C6) e `nfr-design-questions.md` (sem limitador de concorrência próprio).

- **Sem estado novo nas instâncias:** a variação e a tendência são calculadas no instante da leitura e não ficam em memória. O único estado é o do limitador do scanner, que já existe e vale por instância.
- **Sem dado novo (NFR5.1):** nenhuma tabela, changeset do Liquibase, passada no agendador nem limpeza nova. A tabela `observation_sample` e a retenção de 24 h não mudam, então o volume gravado não cresce por causa da Unit. O `worker` não muda.
- **Volume lido (NFR5.2, NFR5.3):**
  - tendência: cerca de 28 800 amostras de preço para 100 tokens na mainnet (uma fonte) e cerca de 57 600 no ambiente local (duas fontes simuladas); o banco devolve no máximo 2 400 linhas, e a resposta tem no máximo 100 itens com 24 pontos (cerca de 170 KB);
  - variação: de 1 a 4 amostras por token, no máximo 400 linhas por página.
- **Carga esperada (NFR5.4):** 20 pessoas, com a lista relida a cada 15 s (cerca de 80 pedidos por minuto no total) e a tendência a cada 5 min ou na troca de página, filtro ou ordem; tudo dentro do limite comum de 60 por minuto por pessoa.
- **Conexões (NFR5.5):** o pool de 20 conexões da API não muda. A tendência segura uma conexão por no máximo 2 s. Na lista, a referência da variação roda depois da leitura da lista, na mesma requisição, e as duas usam a conexão uma depois da outra, sem conexão a mais ao mesmo tempo. O cenário de carga confere que não há espera por conexão.
- **Sem limitador de concorrência próprio para a tendência:** a concorrência fica contida pelo limite de 60 por minuto por pessoa, pelo teto de 100 tokens e pelo tempo máximo de 2 s. Um limitador a mais criaria `503` falso com carga normal; ele só entra se a medida pedir, depois da ordem de correção de NFR1.7 (`performance-design.md`).
- **Fornecedor (NFR6.1):** a variação e a tendência leem só as amostras já guardadas e não chamam a CoinGecko; o orçamento de 250 chamadas por minuto e 450 000 por mês não muda.

## Limites e gatilhos

| Sinal | Limite | Ação |
|---|---|---|
| p95 da tendência no cenário | 1 s | aplicar a ordem de correção de NFR1.7: índice parcial, depois cache de 5 min |
| Espera por conexão no cenário | qualquer espera registrada | rever o tempo máximo e o limitador de concorrência, com nova medida |
| Pessoas convidadas | 20 | nova medida de capacidade antes de passar (`team.md`) |
| Fontes de preço na mainnet | 1 | uma segunda fonte dobra o volume lido por token e pede nova rodada do cenário antes da implantação |
| Tamanho da página do scanner | 100 tokens | acima disso, mudar o contrato C3 e medir de novo |

## Assumptions & Open Questions

None.
