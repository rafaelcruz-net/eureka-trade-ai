# Requisitos de segurança: U6 `u6-visits-conversion`

Fontes: `requirements.md` NFR1, NFR3 a NFR6, NFR9 e NFR10, `functional-spec.md`, `rules.md` BR1 a BR4, `contract-summary.md` C2, C4, C7 e C10 e `project.md` (nunca gravar cookie nem guardar o IP na contagem).

## Dado e ameaças

A contagem não guarda dado pessoal: só um total por dia. Nela, o IP e o cabeçalho do navegador passam pela memória e não ficam.

Fora da contagem, os registros de acesso do balanceador guardam o IP e o cabeçalho do navegador de toda chamada à API por 90 dias, por segurança. Isso já existe, vale para todas as rotas e está declarado na política em vigor (v5). A U6 não muda esses registros e não os usa para contar visitas.

| Ameaça | Resposta |
|---|---|
| Identificar quem visitou | NFR3.1 a NFR3.4 |
| Inflar a contagem ou derrubar a rota | NFR4.1 a NFR4.5 |
| Prender o banco das outras rotas com uma enxurrada de visitas, que disputam a mesma linha do dia | NFR4.7 |
| Usar a rota a partir de outro site | NFR5.1, NFR5.2 |
| Ler o resumo sem ser administrador | NFR6.3 |
| Enfraquecer a página para poder contar | NFR1.1 |

Inflar a contagem continua possível a quem usa muitos endereços ou se passa por navegador comum. O número é indicativo e não decide nada sozinho, então o risco é aceito.

## Página

| ID | Requisito | Como se confere |
|---|---|---|
| NFR1.1 | A CSP não muda: nenhuma origem, hash ou liberação nova, e nenhum script de terceiro | guarda da CSP; comparação do `csp.json` antes e depois |
| NFR1.2 | A chamada não grava cookie, não manda credencial e não usa o armazenamento local | spec que lê cookies e armazenamento; teste da chamada |

## Dado de quem visita

| ID | Requisito | Como se confere |
|---|---|---|
| NFR3.1 | A tabela tem só o dia e o total | teste da estrutura |
| NFR3.2 | A resposta nunca leva `Set-Cookie` | teste em cada resultado da rota |
| NFR3.3 | IP, cabeçalho do navegador, chave e corpo não aparecem em log, métrica, auditoria ou resposta da API, em nenhum resultado, inclusive na falha do banco | teste com valores conhecidos |
| NFR3.4 | A chave de repetição não fica em nenhuma tabela | teste que procura a chave no banco |

## Rota pública

| ID | Requisito | Como se confere |
|---|---|---|
| NFR4.1 | 60 chamadas por minuto por IPv4 ou por bloco /64 de IPv6; a 61.ª recebe `429` com `Retry-After` e é aceita depois dele | relógio injetável |
| NFR4.2 | O limite da contagem e o do pedido de convite não se misturam | teste que esgota um e usa o outro, nos dois sentidos |
| NFR4.3 | O IP vem da regra de proxy confiável de hoje; no máximo 10.000 origens por rota | testes que já existem para a peça comum |
| NFR4.4 | O corpo é recusado no primeiro byte, com ou sem o tamanho declarado, antes de qualquer outra leitura | teste com corpo grande e com envio em partes |
| NFR4.5 | Só o caminho escrito na forma normal chega à rota | teste com cada grafia |
| NFR4.7 | No máximo 5 gravações de visita ao mesmo tempo, das 20 conexões do conjunto; a que espera mais de 2 s recebe `503`, sem usar conexão | teste com a linha do dia presa por outra transação |
| NFR5.1 | Só a origem do site é aceita, com `POST` e `Idempotency-Key`, sem credenciais | `GuestCorsPolicyTest` e teste da rota |
| NFR5.2 | Só as duas rotas públicas do site aceitam a origem dele | teste sobre o registro de rotas |
| NFR6.1 | As rotas estão nos contratos, no registro de rotas e nas listas fechadas; os tipos do admin são gerados do contrato | testes de contrato e de rotas; `check:api` |
| NFR6.2 | A migração `0039` só acrescenta, tem `--rollback` e dá à aplicação só ler, inserir e atualizar na tabela nova | `Migration0039IT` |
| NFR6.3 | O resumo exige o papel ADMIN na regra das rotas e na operação, e responde com `no-store` | testes sem sessão, com convidado e com administrador |

## Construção

| ID | Requisito | Como se confere |
|---|---|---|
| NFR2.1 | O site continua sem violação de WCAG 2.1 AA, e o resumo segue o nível básico do beta: texto, foco e nomes acessíveis | axe no spec do site; teste do bloco do resumo |
| NFR9.1 | Nenhum arquivo do kit nem do tema do `apps/admin` ou do `apps/web` muda | testes de paridade; diferença do commit; captura da "Lista de espera" no run único do fim do intent |
| NFR10.1 | Piso de 80% de linhas na API, no `apps/site` e no `apps/admin` | JaCoCo e Jest |
| NFR10.2 | Nenhum caso do `verify.sh` se perde | contagem no commit de partida e no fim |
| NFR10.3 | Os testes com listas fechadas que a mudança alcança rodam antes do envio, inclusive os que leem Terraform e Compose | resumo da Unit |

## Conformidade

**LGPD**: a política em vigor (v5) já diz que só o total de cada dia é guardado, sem cookie, sem IP e sem identificar quem visitou. NFR3.1 a NFR3.4 provam isso. Nenhum texto legal muda, e o total fica fora do catálogo de retenção por não ser dado pessoal.
