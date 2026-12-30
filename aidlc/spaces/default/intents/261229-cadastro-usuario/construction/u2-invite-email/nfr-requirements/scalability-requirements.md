# Requisitos de escala: U2 `u2-invite-email`

Fontes: `requirements.md` NFR7, `functional-spec.md` F4 e F6, `rules.md` BR3.2, `contract-summary.md` C5 e C12, `technology-stack.md` e `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR7.4 | Volume | dezenas de convites no beta; o desenho aceita 10.000 sem índice novo | teste de NFR7.2 |
| NFR7.5 | Lotes da limpeza | até 500 convites por transação | teste com mais de um lote |
| NFR7.6 | Mais de um processo da API | uma rodada por vez entre todos | teste com a trava ocupada |
| NFR7.7 | Agendador | uma linha de execução a mais, de 25 para 26, abaixo do máximo de 32, para nenhuma tarefa esperar outra. O valor é o mesmo no mínimo da API, na configuração dela, na composição e no código da infraestrutura; com 25 em qualquer um, a API não subiria | testes de configuração da API e das composições; um teste da API lê o valor do código da infraestrutura e o compara com o mínimo |

Na AWS, só o alarme da limpeza e a métrica que ele lê são novos (NFR10.5). Eles ficam escritos, sem ser aplicados.
