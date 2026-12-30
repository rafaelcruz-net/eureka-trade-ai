# Partes do trabalho: cadastro do usuário

## Sources

- `components.md` e `decisions.md` (etapa `domain-design/`), `requirements.md`, `stories.md`, `mockups.md`, `interaction-spec.md` e `team-practices.md` (fatia do intent).
- Respostas: `units-generation-questions.md`, Q1 a Q5.

## Units

| Unit ID | Directory | O que entrega | Kind | Complexidade |
|---|---|---|---|---|
| U1 | `u1-registration-skeleton` | Entrada com cadastro, do convite ao painel | service | XL |
| U2 | `u2-invite-email` | Convite emitido para um e-mail | service | S |
| U3 | `u3-publication-readiness` | Textos v6 e preparação para ligar | packaging | M |
| U4 | `u4-account-standing` | Situação da conta e trava de quem não tem cadastro | service | L |
| U5 | `u5-exits-only-screens` | Completar o cadastro e telas só de saída | ui | L |
| U6 | `u6-registration-care` | Ver e corrigir o cadastro | service | L |
| U7 | `u7-account-block` | Bloquear e desbloquear uma conta | service | M |

**Implantação**: todas são compartilhadas: entram em `main` pela mesma CI e vão juntas na publicação única do repositório. Nenhuma é publicada neste intent, e o cadastro fica desligado por padrão fora do teste.

**Vale para todas**: cada parte apaga na exclusão o que passa a guardar, põe as próprias rotas no contrato e no registro de rotas, acrescenta as próprias ações de auditoria, sem dado pessoal, atualiza as listas fechadas de testes e, se tem tela, acrescenta as capturas. O run único das capturas e os três cenários de carga (`u3`, `charts` e `real`) ficam para o SHA final.

## U1. `u1-registration-skeleton`: entrada com cadastro, do convite ao painel

- **Descrição**: A menor fatia que funciona de ponta a ponta: convite com e-mail (vindo do semeador de teste) → formulário → aceites → assinatura → conta e cadastro na mesma transação → painel.
- **Componentes**: CpfProtection, UserRegistration (gravação), GuestEntry, RequestDeduplication, Privacy (exclusão), AuditTrail, GuestWebApp (entrada).
- **Responsabilidades**:
  - Migração `0040`, só de expansão e com `--rollback`: tabela do cadastro e e-mail opcional no convite.
  - Regras do cadastro: campos, idade, CPF, país e um CPF por conta; cifra, marca e texto mascarado do CPF.
  - Conferência antes da assinatura, com limite por IP, e repetição de todas as conferências na criação da conta. Uma transação só.
  - Regra única de normalizar e-mail no `shared`, usada também pela lista de espera.
  - Chave do cadastro, desligada por padrão, e as conferências na subida da API.
  - Exclusão do cadastro, do e-mail do convite usado e do texto livre dos pedidos sobre os dados. O e-mail do convite também some no uso.
  - Marca contra envio repetido com chave e resposta guardada sem dado pessoal, na entrada.
  - Telas 1 a 7 e a parte de entrada da 18.
  - Contas e convites de teste com cadastro inventado, nos testes da API, nos specs de hoje e nos cenários de carga que criam conta.
  - Validador da auditoria que recusa CPF, e-mail, nome e data de nascimento, as ações de auditoria da entrada e os mesmos tipos de valor no `SensitiveValueScanner` dos testes.
  - Métricas de cadastros concluídos, de recusas por motivo e de falha ao decifrar.
  - Spec novo `e2e/user-registration` e os textos prontos do `ci.yml` e do `verify.sh`, que o responsável aplica no mesmo commit.
- **Notas e restrições**: Testes antes do código em todas as regras acima, menos telas, controladores e migração. Conta que já existe continua entrando como hoje, sem trava, até a U4. O R-07 das histórias (nome de uma palavra só) é decidido no desenho desta parte.
- **Onde muda**: `apps/api`, `apps/web`, `scripts`, `docs`.

## U2. `u2-invite-email`: convite emitido para um e-mail

- **Descrição**: O fundador emite cada convite para um e-mail, direto ou pela lista de espera, e o e-mail some quando o convite termina.
- **Componentes**: GuestEntry (emissão e limpeza), Waitlist, RequestDeduplication, AdminWebApp (Convites e Lista de espera).
- **Responsabilidades**:
  - E-mail obrigatório na emissão direta; na lista de espera, ele vem do pedido, na mesma transação que o apaga.
  - E-mail na lista de convites abertos; apagado na revogação e, no vencido, por uma limpeza em até 24 horas.
  - Resposta guardada da emissão e da revogação sem o e-mail.
  - Tela 17 e o diálogo de emissão da tela 16.
- **Notas e restrições**: O R-03 das histórias (guardar o e-mail com o cadastro desligado) é decidido no desenho desta parte.
- **Onde muda**: `apps/api`, `apps/admin`, `apps/web/e2e-captures`.

## U3. `u3-publication-readiness`: textos v6 e preparação para ligar

- **Descrição**: Tudo o que precisa existir antes de o fundador ligar o cadastro em produção. Nada é publicado aqui.
- **Componentes**: LegalTexts, Privacy (prazos), CpfProtection e UserRegistration (configuração na AWS).
- **Responsabilidades**:
  - Política v6 para o advogado, com quais dados, para quê, por quanto tempo, quem vê e como corrigir ou excluir. A v5 não muda.
  - Linhas de prazo do cadastro, do e-mail do convite, da recusa, do bloqueio e dos motivos, iguais no texto e no catálogo.
  - As duas chaves do CPF no Terraform, sem valor, entregues só ao contêiner que as usa, e a chave do cadastro com o mesmo valor na API e no worker. Avaliação de risco dos papéis. Sem `apply`.
  - Alarme de falha ao decifrar um CPF, local e no CloudWatch.
  - Runbook: ordem de publicação, como guardar e recuperar as chaves, como voltar atrás.
- **Notas e restrições**: A v6 fica no repositório sem vigorar até a aprovação do advogado, em commit próprio. O R-05 é decidido no desenho desta parte. Os prazos usam o mecanismo que o código já tem: um dado guardado "enquanto a conta existir" (cadastro, recusa e bloqueio) entra no catálogo como `GUARD`, sem lista nenhuma; se o R-05 der um prazo fixo aos motivos, a linha entra como `PLANNED` em `PendingRetention`, com esta decisão registrada e o `RetentionCatalogTest`, que hoje exige a lista vazia, ajustado. A U6 e a U7 constroem a limpeza dos motivos que criam e tiram a linha da lista no mesmo commit.
- **Onde muda**: `apps/api`, `docs`, `infra/terraform`, `infra/observability`.

## U4. `u4-account-standing`: situação da conta e trava de quem não tem cadastro

- **Descrição**: O servidor passa a saber se a conta está ativa, pendente ou recusada, e a aplicar isso às rotas, às compras e às assinaturas.
- **Componentes**: AccountStanding (sem o bloqueio), AccountAccessGate, UserRegistration (recusa e conclusão), RiskControl, RealExecution, Bots, RequestDeduplication, AuditTrail.
- **Responsabilidades**:
  - Rotas para ler a própria situação e completar o cadastro.
  - Na rota de completar o cadastro, marca contra envio repetido calculada com chave e resposta guardada sem dado pessoal (ADR-009).
  - Auditoria do cadastro concluído e do recusado, só com o código do motivo.
  - Marca de recusa por idade ou por CPF repetido, apagada por um cadastro válido.
  - Trava de rotas depois da trava do novo aceite, com a lista de ações de saída; teste que percorre todas as rotas registradas.
  - Compra recusada na barreira, em PAPER e REAL, para conta recusada; no REAL, conferida de novo na reserva, antes de assinar e antes de enviar.
  - Assinatura de compra pela pessoa recusada com cadastro pendente ou recusado; a de venda continua.
  - Canal ao vivo do painel fechado quando a conta deixa de estar ativa.
  - Leitura das próprias posições no modo só saídas, na forma que o desenho dos contratos escolher.
  - Exclusão da marca de recusa, métrica de contas pendentes e a chave do cadastro lida também no worker.
- **Notas e restrições**: Testes antes do código. As saídas automáticas, o saque e a leitura da carteira do bot não passam por nenhuma conferência nova. As telas vêm na U5; até lá, com a chave desligada fora do teste, ninguém é afetado.
- **Onde muda**: `apps/api`, `scripts/load`.

## U5. `u5-exits-only-screens`: completar o cadastro e telas só de saída

- **Descrição**: O que a pessoa vê quando a conta não está ativa: completar o cadastro, entender a recusa e, enquanto isso, encerrar bots, vender e sacar.
- **Componentes**: GuestWebApp.
- **Responsabilidades**:
  - Escolha única de tela pela situação que o servidor informa, sem repetir a regra dele.
  - Telas 8, 9, 11, 19, 20, 21 e 22 e a parte de quem já tem conta na 18.
  - Menu reduzido e as telas de bot, saque, ordens e Conta com menos partes.
  - Spec com uma conta sem cadastro, criada só por ele: completa o cadastro e, antes disso, para um bot e saca. O texto pronto da linha do `verify.sh` vai junto, e o responsável o aplica no mesmo commit.
- **Notas e restrições**: O modo só saídas é feito para servir também à conta bloqueada da U7, que só acrescenta a situação e a tela 10. Página nova entra na lista das que saem com `no-store`.
- **Onde muda**: `apps/web`.

## U6. `u6-registration-care`: ver e corrigir o cadastro

- **Descrição**: A pessoa vê e muda os próprios dados; o fundador vê quem usa o produto, busca e corrige.
- **Componentes**: UserRegistration (mudança e correção), AccountDirectory, UserAdministration (lista e correção), RequestDeduplication, Privacy (cópia), GuestWebApp (Conta), AdminWebApp (Usuários).
- **Responsabilidades**:
  - Mudança de nome, e-mail e país pela pessoa e correção de qualquer dado pelo admin, com motivo, sobre as mesmas regras e a mesma proteção contra gravar por cima.
  - Lista, filtro e busca de usuários, com CPF só mascarado e as situações ativa, pendente e recusada.
  - Cadastro na cópia dos dados da pessoa, e a exclusão tirando-o das cópias já guardadas.
  - Guarda do motivo da correção, com o prazo e a exclusão decididos na U3, e a limpeza dele se o prazo for fixo.
  - Telas 12, 13, 14 e 15, o diálogo de correção da 16 e as partes de Conta e de correção da 18.
- **Notas e restrições**: O R-06 das histórias e o R-04 no que toca à tela Usuários (se ela funciona com o cadastro desligado) são decididos no desenho desta parte.
- **Onde muda**: `apps/api`, `apps/web`, `apps/admin`.

## U7. `u7-account-block`: bloquear e desbloquear uma conta

- **Descrição**: O fundador bloqueia uma conta; ela para de comprar, e a pessoa ainda encerra posições e saca.
- **Componentes**: AccountStanding (bloqueio), AccountAccessGate, UserAdministration (bloqueio), Bots (pausa no desbloqueio), GuestWebApp e AdminWebApp.
- **Responsabilidades**:
  - Bloqueio e desbloqueio com motivo e confirmação, só para o administrador e nunca contra uma conta de administrador.
  - Situação "bloqueada" na trava de rotas, na barreira de compras, na assinatura, no canal ao vivo, na lista de usuários e na métrica. Vale com o cadastro desligado.
  - Desbloqueio que pausa, na mesma transação, todo bot ativo ou pausado, para só a pessoa retomar.
  - Guarda do motivo do desbloqueio e a limpeza dele e do motivo do bloqueio, se o prazo for fixo.
  - Exclusão do bloqueio, e a volta de quem foi excluído bloqueado, com o mesmo CPF.
  - Tela 10 e os diálogos de bloqueio e desbloqueio da 16.
- **Notas e restrições**: Testes antes do código, com o saque provado com kill switch, REAL desligado e cadastro pendente. O R-04 das histórias, no que toca ao bloqueio, é decidido no desenho desta parte.
- **Onde muda**: `apps/api`, `apps/web`, `apps/admin`.
