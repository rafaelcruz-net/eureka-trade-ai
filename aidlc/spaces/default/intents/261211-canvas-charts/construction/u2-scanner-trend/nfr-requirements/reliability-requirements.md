# Confiabilidade — U2 `u2-scanner-trend`

Base:
- `inception/requirements-analysis/requirements.md` (NFR1, NFR2, NFR12);
- `construction/u2-scanner-trend/functional-design/functional-spec.md` (F1 a F3, estados da coluna "Tendência") e `rules.md` (BR1.1 a BR1.5, BR2.1, BR2.2, BR4.2, BR4.3);
- `inception/contract-design/contract-summary.md` (C2, C3: `503 SERVICE_UNAVAILABLE`);
- `team.md` (Code Style: erros da API e `unknown` como tipo explícito; Testing Posture: ordem de testes e determinismo);
- os leitores de hoje que usam `set local statement_timeout` e a `RuntimeSettingsGuard`;
- `nfr-requirements-questions.md` (Q2).

A Unit não tem job nem passada (limite da Unit); a confiabilidade aqui é a das duas leituras e da tela.

| ID | Requisito | Como se confere |
|---|---|---|
| NFR1.11 | A lista nunca espera a tendência: as duas são pedidos separados, a lista aparece com a coluna "24h" pronta e a "Tendência" em carregamento, e uma falha, lentidão ou `429` da tendência não muda a lista nem a sua atualização de 15 s (BR4.2, BR4.3) | teste Jest com a tendência pendente e com a tendência falhando; spec do scanner ampliado |
| NFR1.12 | Tempo máximo da consulta da tendência: `set local statement_timeout` de 2 s numa transação só de leitura, com o valor numa propriedade de configuração (por exemplo, `memetrade.scanner.trends.statement-timeout`, padrão `2s`) validada pela `RuntimeSettingsGuard`, que recusa a subida com valor mal formado ou fora do intervalo aceito. Ao estourar (SQLState `57014`), a rota responde `503 SERVICE_UNAVAILABLE` em `ProblemDetail`, sem repetir no servidor; a tela mostra "—" e o aviso com "Tentar de novo". O valor fica acima do p95 de 1 s, para cortar só a consulta anormal [Q2] | teste de integração com consulta forçada a passar do limite (`503`, conexão devolvida ao pool); teste da `RuntimeSettingsGuard` com valor ausente, mal formado e fora do intervalo |
| NFR1.13 | Repetição só pela pessoa: o "Tentar de novo" repete só a leitura da tendência e tira o aviso quando ela dá certo; não há repetição automática nem no servidor nem na tela, além da releitura normal de 5 min (BR4.3) | teste Jest |
| NFR2.3 | Uma falha técnica nunca vira `unknown`: uma falha do banco na lista continua sendo `503`, como hoje, e nunca uma variação `UNKNOWN`; uma falha da tendência aparece como "—" e aviso, nunca como o selo do `unknown`. O `unknown` é só para dado de mercado ausente, com o motivo (`NO_CURRENT_PRICE`, `NO_REFERENCE`, `NON_POSITIVE_REFERENCE`), e nunca vira zero (BR1.2 a BR1.5, BR2.4) | teste de integração da lista com o banco falhando (`503`); teste Jest dos estados `error` e `none` |
| NFR2.4 | Leitura consistente: a variação e a tendência de um pedido usam um único instante `agora` do relógio injetável para todos os tokens, e a resposta da tendência devolve esse instante em `asOf` (C3) | teste de unidade com relógio fixo |
| NFR12.1 | O teste vem antes do código nas regras da variação de 24 h e da tendência: amostra válida, preço atual da própria linha, referência da mesma fonte na janela de 23 h 50 min a 24 h com as duas pontas, motivos de `unknown` em ordem, razão de 8 casas, última amostra de cada hora, lacuna sem ponto e direção de 1% sem divisão (BR1.1 a BR1.5, BR2.1, BR2.2), com os exemplos de cálculo do `functional-spec.md` | ordem dos commits e o plano da geração de código |
| NFR12.2 | Determinismo: relógio injetável (sem `now()` no domínio), seeds fixas e nenhum acesso de rede real; os testes de integração usam PostgreSQL real em contêiner (Testcontainers) com as migrações da aplicação, sem depender de estado compartilhado nem da ordem de execução; fixtures sem mint real | ArchUnit (sem `now()` no domínio) e revisão |
| NFR12.3 | O piso de 80% de linhas vale no backend e no `apps/web`, sem exclusão nova | JaCoCo e `coverageThreshold` |

## Recuperação

- **Backup:** a Unit não grava dado; as amostras seguem o backup do banco de hoje.
- **Perda de amostras:** se a coleta parar, as horas sem amostra ficam sem ponto e a variação vira `UNKNOWN(NO_REFERENCE)` ou `UNKNOWN(NO_CURRENT_PRICE)`; nada é preenchido depois.
- **Rollback:** sem migração nesta Unit, voltar a imagem basta. Se a correção de NFR1.7 trouxer o índice parcial, ele entra por migração aditiva, e o rollback continua voltando só a imagem (`team.md`, Rollback).

## Assumptions & Open Questions

- [assumption] O intervalo aceito pela `RuntimeSettingsGuard` para o tempo máximo (por exemplo, de 1 s a 5 s) e o nome final da propriedade são fixados no desenho não funcional, sem mudar o padrão de 2 s [Q2].
