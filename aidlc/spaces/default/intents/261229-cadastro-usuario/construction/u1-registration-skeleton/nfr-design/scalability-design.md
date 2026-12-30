# Desenho de escala: U1 `u1-registration-skeleton`

Fontes: `scalability-requirements.md`, `functional-spec.md` F4, `contract-summary.md` C12, `tech-stack-decisions.md` e `nfr-design-questions.md`.

| Tema | Desenho |
|---|---|
| ED-1. Tabela | chave primária na conta e índice único comum na marca do CPF. Linhas sem CPF têm a marca vazia, e o PostgreSQL aceita várias vazias. As duas buscas da Unit usam índice; o teste lê o plano com 10.000 linhas |
| ED-2. Conexões | uma por criação, pela transação que já existe; a conferência usa uma por uma leitura curta. O conjunto de 20 não muda |
| ED-3. Disputa | a trava é só na linha do convite e na marca do CPF. CPFs diferentes não esperam um pelo outro |
| ED-4. Memória | duas janelas de até 10.000 entradas, cada entrada com no máximo 10 instantes: menos de 10 MB cada |
| ED-5. Mais de um processo | os limites passariam a valer por processo. Antes disso, a contagem vai para um lugar comum; hoje a API roda num só |

Nada na conferência nem na criação guarda estado entre chamadas, fora os limites. Não há fila, partição nem cache novo.
