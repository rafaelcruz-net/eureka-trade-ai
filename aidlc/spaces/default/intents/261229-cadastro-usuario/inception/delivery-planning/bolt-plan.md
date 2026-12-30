# Plano de Bolts

## Sources

- Etapas anteriores, em `inception/`: `requirements.md`, `stories.md`, `mockups.md`, `components.md`, `unit-of-work.md`, `unit-of-work-dependency.md`, `unit-of-work-story-map.md`, `contract-summary.md` e `team-practices.md`.
- Respostas: `delivery-planning-questions.md`, Q1 a Q5.

Um Bolt é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda. Há um Bolt por Unit, um de cada vez [Q2, Q3].

| Bolt | Unit | Histórias | Depende de |
|---|---|---|---|
| B1 (esqueleto) | U1 `u1-registration-skeleton` | US1.2, US2.1, US2.2, US2.3, US2.4 (parte), US2.5, US7.1, US8.2 e US8.3 (parte) | — |
| B2 | U2 `u2-invite-email` | US1.1 | B1 |
| B3 | U3 `u3-publication-readiness` | US8.1, US8.2 e US8.3 (parte) | B1, B2 |
| B4 | U4 `u4-account-standing` | US3.1, US3.2 e US3.3 (na API), US2.4, US7.1, US8.2 e US8.3 (parte) | B1 |
| B5 | U5 `u5-exits-only-screens` | US3.1, US3.2 e US3.3 (nas telas) | B4 |
| B6 | U6 `u6-registration-care` | US4.1, US4.2, US5.1 (parte), US5.2, US5.3, US7.1 (parte), US7.2 | B3, B4 |
| B7 | U7 `u7-account-block` | US6.1, US6.2, US6.3, US5.1, US7.1, US8.2 e US8.3 (parte) | B5, B6 |

## Pronto quando, em todo Bolt

- O `ci` do commit está verde, com o piso de 80% de cobertura em cada app tocado, e o fundador aprovou o ponto de controle.
- Os casos do `verify.sh` foram contados contra a referência medida no commit de partida do B1, sem perda.
- O que a parte passa a guardar já sai na exclusão da conta.
- Telas novas entraram na suíte de capturas. O run e a comparação com as pranchetas acontecem uma vez só, depois do B7.

## B1. Entrada com cadastro, do convite ao painel

- **Esqueleto** (a menor fatia que funciona de ponta a ponta): sim. Navegador → formulário → aceites → assinatura → API → banco → painel.
- **Pronto quando**:
  - conta e cadastro nascem na mesma transação, ou nada fica gravado;
  - o CPF de teste não aparece legível em nenhuma coluna, log ou resposta;
  - menor de 18 anos e e-mail diferente do convite são recusados sem gravar nada;
  - com o cadastro desligado, a entrada funciona como hoje;
  - os specs, os testes da API e os cenários de carga que criam conta usam cadastro inventado;
  - o fundador aplicou, no mesmo commit, os textos prontos do `ci.yml` e do `verify.sh`.
- **O que prova**: que dá para exigir o cadastro sem expor o CPF e sem quebrar a entrada atual.
- **Demo**: entrar com um convite de teste, preencher, assinar e chegar ao painel; tentar com uma data de menor de idade.
- **Verificação**: o comando do intent, que confere o run do `ci` do commit. O job `smoke` desse run executa o `verify.sh` com o spec `e2e/user-registration`.

## B2. Convite emitido para um e-mail

- **Pronto quando**: a emissão exige o e-mail com o cadastro ligado; a lista de espera leva o e-mail do pedido ao convite; o e-mail some no uso, na revogação e em até 24 horas depois do vencimento; os specs que emitem convite foram ajustados.
- **O que prova**: que só a pessoa convidada entra, sem e-mail guardado além do necessário.
- **Demo**: emitir um convite no admin e entrar com ele.

## B3. Textos v6 e preparação para ligar

- **Pronto quando**: a v6 está no repositório sem vigorar; as linhas de prazo batem com o catálogo; os testes do Terraform, o `terraform validate` e o Checkov passaram à mão; o alarme e o runbook existem. Nenhum `plan` contra a conta real e nenhum `apply`.
- **O que prova**: que o que o texto promete é o que o sistema faz.
- **Demo**: ler a v6 e a tabela de prazos; a saída dos testes do Terraform.
- **Se o advogado ainda não respondeu**: o Bolt fecha com o texto do rascunho, porque a v6 não vigora aqui. Uma mudança pedida depois vira um ajuste antes da vigência. Se ela mudar um prazo ou um dado, o fundador decide se volta à parte que o construiu.

## B4. Situação da conta e trava

- **Pronto quando**: o teste percorre todas as rotas registradas e nenhuma escapa da trava; compras são recusadas onde os contratos pedem; saque, leitura da carteira do bot e saídas automáticas funcionam em todas as combinações de cadastro pendente, REAL desligado e kill switch.
- **O que prova**: que uma conta sem cadastro não opera e que ninguém fica com o dinheiro preso.
- **Demo**: as respostas da API para uma conta de teste sem cadastro: painel recusado, saque aceito.

## B5. Completar o cadastro e telas só de saída

- **Pronto quando**: o spec com uma conta sem cadastro para um bot, saca e depois completa o cadastro; o fundador aplicou a linha dele no `verify.sh`.
- **O que prova**: que quem já usa o produto passa pela mudança sem ajuda.
- **Demo**: entrar com a conta sem cadastro, sacar, completar e voltar ao painel.

## B6. Ver e corrigir o cadastro

- **Pronto quando**: a pessoa vê e muda os próprios dados; o admin lista, busca e corrige, com o CPF só mascarado; a cópia dos dados traz o cadastro; a exclusão o tira das cópias guardadas.
- **O que prova**: que o fundador sabe quem usa o produto sem ver um CPF inteiro.
- **Demo**: buscar uma pessoa no admin, corrigir um dado e ver a mudança na Conta dela.

## B7. Bloquear e desbloquear

- **Pronto quando**: a conta bloqueada não compra em PAPER nem em REAL e ainda saca; o desbloqueio deixa os bots pausados; excluir uma conta bloqueada apaga o bloqueio.
- **O que prova**: que o fundador consegue parar uma conta sem prender o dinheiro dela.
- **Demo**: bloquear, tentar comprar, sacar, desbloquear.

## Depois do B7, no SHA final

1. Run completo do `captures`, com o admin, comparado com as pranchetas e aprovado pelo fundador.
2. Runs verdes dos cenários de carga `u3`, `charts` e `real`, exigidos para publicar.

A publicação, a vigência da v6 e a ligação do cadastro não acontecem neste intent. As condições estão em `external-dependency-map.md`.
