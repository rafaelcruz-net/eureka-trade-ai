# Desenho de segurança: U6 `u6-visits-conversion`

Fontes: `security-requirements.md`, `functional-spec.md` F1 a F3, `tech-stack-decisions.md`, `contract-summary.md` C2, C4, C7 e C10 e `nfr-design-questions.md`.

## SD-1. Entrada da rota

Um filtro próprio, `VisitGateFilter`, é a porta de `POST /api/v1/site/visits`, depois do CORS e antes da autenticação. Ele faz, nesta ordem:

1. Grafia do caminho diferente da normal: `404`.
2. Limite por IP (SD-2): `429` com `Retry-After`.
3. Corpo: tamanho declarado maior que zero é `400` sem ler. Sem tamanho declarado, lê um byte; se ele chega, é `400`.
4. Modo diferente de PAPER no endereço: `403 REAL_MODE_UNAVAILABLE`, a mesma resposta da guarda comum, com a mesma leitura do endereço, mas sem auditoria.
5. Segue a cadeia de hoje: guarda de modo, que já não acha nada, chave de repetição e controlador.
6. Conta o resultado e escreve a linha de log (OD-1, OD-2).

A autenticação deixa passar só `POST` nesse caminho exato, e uma sessão enviada não é lida. A trava do pedido de convite não é consultada.

## SD-2. Limite por IP

A janela deslizante e a leitura do IP saem de `WaitlistIpLimiter` para uma classe comum em `shared.web`, `OriginWindows`, que recebe o limite e o relógio. O limitador do pedido de convite e o da contagem ficam como dois componentes finos sobre ela, cada um com as próprias janelas. O comportamento do pedido de convite não muda, e os testes dele continuam sem mudar o que conferem.

O limite da contagem é 60 por minuto, na configuração. O IP vem de `ClientOrigin`, com a regra de proxy confiável de hoje. As janelas vencidas saem na tarefa de um minuto que já existe.

## SD-3. CORS

Uma política própria, registrada antes da de `/api/v1/**` nos dois perfis: só a origem do site, só `POST`, só `Idempotency-Key`, sem credenciais, com `Retry-After` e `X-Correlation-Id` expostos e 10 minutos de validade. A do pedido de convite não muda. Um teste percorre o registro de rotas e confere que só essas duas aceitam a origem do site.

## SD-4. O que fica guardado

- A tabela `site_visit_day` tem duas colunas, `day` (chave) e `visits`, inteiro de 64 bits que não fica negativo.
- O controlador lê o cabeçalho do navegador, passa o texto à regra de robôs e o descarta. A chave de repetição é conferida pelo filtro comum e não chega ao controlador nem ao banco.
- O erro do banco vira uma exceção própria que leva só o código de estado, como no pedido de convite.
- A resposta é `204` sem corpo e sem `Set-Cookie`, igual para robô.
- Nenhuma recusa da rota grava auditoria. A guarda comum audita cada modo inválido no banco, e aqui isso deixaria qualquer pessoa sem sessão encher a tabela de auditoria. A rota não opera nada, a recusa continua e fica contada na métrica.

## SD-5. Enxurrada

Todas as visitas de um dia disputam a mesma linha. Para que elas nunca prendam as 20 conexões da API, no máximo 5 gravações acontecem ao mesmo tempo. A próxima espera até 2 s por uma vaga, antes de pegar conexão, e depois recebe `503`. A transação tem tempo máximo de 2 s. Com a espera por conexão, também de até 2 s, o pior caso fica perto de 6 s, dentro dos 10 s do site. As recusas e os robôs não usam conexão, e um teste confere cada um.

O limite por IP não segura uma enxurrada de muitos endereços. Nesse caso as visitas falham, o alerta de falhas dispara e as outras rotas mantêm 15 conexões. As linhas de atendimento do servidor continuam comuns a todas as rotas, risco igual ao do pedido de convite.

## SD-6. Resumo do admin

`GET /api/v1/admin/waitlist/summary` fica no módulo de administração. O papel é conferido pela regra de `/api/v1/admin/**` e de novo na operação, por `AdminAccess`. A resposta sai com `no-store`. O campo `conversion` sai sempre, com `null` quando não há visita, mesmo com a regra geral da API de omitir campos vazios. Uma recusa é auditada como nas demais rotas do admin.

## SD-7. Banco

A migração `0039` cria a tabela e repete o bloco de privilégios da `0038`: a aplicação só lê, insere e atualiza. Não há exclusão nem limpeza, porque o total não é dado pessoal e cresce uma linha por dia. O `--rollback` apaga só a tabela nova.

## SD-8. Página

A chamada usa a origem da API que a CSP já libera em `connect-src`. O script continua sendo o único arquivo externo da página, então nenhum hash muda. A chamada vai sem credenciais, sem corpo, sem `Referer` e sem seguir redirecionamento, e nada fica no navegador.

## SD-9. Listas fechadas e contratos

A rota pública entra em `openapi-guest.yaml` e no registro como `GLOBAL`; o resumo, em `openapi-admin.yaml` e no registro como `ADMIN`, com teste negativo. Mudam junto as listas de rotas, de migrações, de limitadores e de módulos dos testes. Os tipos do admin são gerados do contrato. Uma regra do ArchUnit cobre o módulo `sitevisits`, e outra deixa a administração usar só as interfaces públicas dele e do `waitlist`.

## SD-10. Tela e prova final

O bloco do resumo usa só peças do kit que já existem. Os testes de paridade e a diferença do commit provam que nenhum arquivo do kit ou do tema mudou. A captura da "Lista de espera" sai no run único do fim do intent, com a API real, e espera o bloco do resumo ficar pronto antes da foto.

O axe do spec do site roda com a contagem ativa. O bloco do admin tem teste de título, cabeçalhos, foco e anúncio do erro.

## SD-11. Verificação

- API: unidade e integração no JaCoCo; `apps/site` e `apps/admin`: Jest. Cada um mantém o piso de 80% de linhas, sem exclusão nova.
- Ponta a ponta, na pasta `site-waitlist` que o `verify.sh` já roda:
  - uma abertura com cabeçalho de navegador comum soma exatamente 1, lida no resumo do admin antes e depois;
  - a contagem bloqueada, recusada e presa não muda a página nem o formulário;
  - a chamada não deixa cookie nem dado no navegador.
- O limite de 60 por minuto é o de produção nesse ambiente. As aberturas da pasta ficam abaixo disso em qualquer minuto, e uma recusada só afetaria o caso da soma, que vem depois de poucas aberturas.
- Os casos do `verify.sh` são contados no commit de partida e no fim. Nenhum some.
