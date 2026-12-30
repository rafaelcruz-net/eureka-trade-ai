# Requisitos de escala: U1 `u1-registration-skeleton`

Fontes: `requirements.md` NFR6 e NFR7, `functional-spec.md` (Suposições), `rules.md` BR2.5 e BR4.4, `contract-summary.md` C12 e `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR7.7 | Volume | 20 convidados no beta; o desenho aceita 100.000 cadastros sem mudar os alvos | busca do CPF por índice único, no plano de consulta do teste |
| NFR7.8 | Conexões do banco | uma conexão por criação, sem aumentar o conjunto de hoje; a conferência faz só a leitura do convite | cenário `u3` sem espera por conexão |
| NFR7.9 | Disputa pelo mesmo CPF | a segunda criação espera só a transação da primeira, que é curta; nenhuma trava entre CPFs diferentes | teste com duas criações ao mesmo tempo |
| NFR6.6 | Memória dos limites | até 10.000 IPs e 10.000 convites, com menos de 10 MB cada; cheio, sai a janela mais antiga | teste do contador |

Os limites valem por processo. Hoje a API roda num só; passar para dois dobra o limite efetivo, e isso é revisto nessa mudança. Nenhum recurso novo na AWS nesta Unit.
