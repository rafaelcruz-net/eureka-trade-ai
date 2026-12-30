# Requisitos de desempenho: U1 `u1-registration-skeleton`

Fontes: `requirements.md` NFR7, `functional-spec.md` F2, F3 e F4, `rules.md` BR8.3, `contract-summary.md` C1, `technology-stack.md` e `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR7.1 | Criação da conta (`verify` com convite e cadastro) | p95 de até 500 ms com 20 pessoas ao mesmo tempo, medido no cliente | cenário `u3`, no SHA da publicação |
| NFR7.2 | Conferência do formulário | p95 de até 500 ms na mesma carga | cenário `u3`, com a conferência no caminho |
| NFR7.3 | Erros na carga | nenhum 5xx nem falha de rede; toda pessoa chega à conta | cenário `u3` |
| NFR7.4 | Custo da cifra e da marca | até 5 ms por cadastro | teste com 1.000 cifras, limite folgado para não falhar por acaso |
| NFR7.5 | Recursos na carga | contêiner da API abaixo de 900 MB; pausas do coletor e heap no relatório, sem portão | relatório do cenário |
| NFR7.6 | Rotas de quem já tem conta | nenhuma leitura nova por requisição nesta Unit; `charts` e `real` não mudam por causa dela | revisão do código; a leitura nova entra na U4 |

A espera da pessoa assinando na carteira não conta em nenhum alvo. Nada é publicado nesta Unit. A publicação exige `u3`, `charts` e `real` verdes no mesmo SHA (`team.md`, "Portão de carga do cadastro").
