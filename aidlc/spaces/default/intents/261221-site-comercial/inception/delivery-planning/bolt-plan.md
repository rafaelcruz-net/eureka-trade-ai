# Plano de Bolts

Entradas: `requirements.md`, `stories.md`, `mockups.md`, `components.md`, `unit-of-work.md`, `unit-of-work-dependency.md`, `unit-of-work-story-map.md`, `contract-summary.md` e `team-practices.md`, todos em `inception/`. Respostas: `delivery-planning-questions.md` Q1 a Q4.

Um Bolt é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda. Aqui há um Bolt por Unit, um de cada vez [Q2].

| Bolt | Unit | Histórias | MoSCoW | Depende de |
|---|---|---|---|---|
| B1 (esqueleto) | U1 `u1-site-skeleton` | US1.1 a US1.7 (parte), US2.1 a US2.4, US3.1, US6.2, US8.1 a US8.3 | Must | — |
| B2 | U2 `u2-legal-texts` | US6.1 | Must | B1 |
| B3 | U3 `u3-admin-waitlist` | US4.1 a US4.3 | Must | B1 |
| B4 | U4 `u4-full-page` | US1.1, US1.3 a US1.6 (o resto) | Must | B1 |
| B5 | U5 `u5-site-infra` | US7.1, US7.2 | Should | B1 |
| B6 | U6 `u6-visits-conversion` | US5.1, US5.2, US2.4 e US8.3 (a parte da contagem) | Should | B1, B3 |

## Pronto quando, em todo Bolt

- O `ci` do commit está verde, com o piso de 80% de cobertura em cada app tocado, e o ponto de controle foi aprovado pelo fundador.
- Os casos do `verify.sh` foram contados contra a referência medida no commit de partida do B1, sem perda.
- Se o Bolt muda uma tela, as capturas nos dois temas foram comparadas com as pranchetas, numa tabela no resumo da Unit, e aprovadas pelo fundador.

## B1. Esqueleto do site e do pedido de convite

- **Esqueleto**: sim. É a menor fatia que funciona de ponta a ponta: navegador → página estática com a CSP por hash → rota pública → banco.
- **Pronto quando**:
  - a página mínima abre nos dois temas, sem piscar e sem violação de CSP, com o axe sem violações;
  - o formulário grava o pedido, e o segundo envio do mesmo e-mail recebe a mesma resposta;
  - a trava, os limites, o CORS, a limpeza de 90 dias e a migração `0038` têm os seus testes;
  - a linha do pedido no catálogo de retenção e o campo da versão entraram junto com o expurgo, marcados para a próxima versão dos textos, e a conformidade da v2, da v3 e da v4 continua verde [Q4];
  - o job `site` já está no `ci`, e o spec novo já está no `verify.sh`, os dois aplicados pelo fundador;
  - as capturas do site foram aprovadas.
- **O que prova**: que a CSP por hash funciona na página gerada (R-01) e que o pedido chega ao banco sem revelar quem já pediu.
- **Demo**: abrir a página local, trocar o tema, recarregar, pedir um convite e repetir o pedido.
- **Verificação**: o comando de verificação do intent, que confere o run do `ci` do commit. O job `smoke` desse run executa o `verify.sh` com o spec da fatia.

## B2. Textos legais

- **Pronto quando**: o texto aprovado pelo advogado está na versão certa, a linha de retenção aponta para essa versão, a conformidade está verde e a frase do formulário é a final.
- **O que prova**: que o app declara a coleta do e-mail antes de ela existir em produção.
- **Demo**: a página da política com a finalidade "pedido de convite" e a linha de 90 dias na tabela.
- **Se o advogado ainda não respondeu**: o B2 prepara a mudança e espera a aprovação para fechar. O B3 não depende dele, mas passar o B3 à frente é uma decisão do fundador nesse momento.

## B3. Lista de espera no admin

- **Pronto quando**: listar, apagar e emitir funcionam pelas rotas do admin; os testes provam que uma falha na emissão mantém o pedido; a tela foi capturada nos dois temas e o resto do admin não mudou de visual.
- **O que prova**: que um pedido vira convite sem sobrar e-mail guardado.
- **Demo**: emitir um convite a partir de um pedido e ver o pedido sair da lista.

## B4. Página completa

- **Pronto quando**: todas as seções do canvas estão na página, de 320 px a 1440 px, sem rolagem lateral, com o axe sem violações nos dois temas, inclusive em 360 px, e a tabela de comparação lista todos os desvios.
- **O que prova**: que a página inteira segue o canvas com a CSP estrita.
- **Demo**: a página nos dois temas ao lado das pranchetas.

## B5. Infraestrutura do site

- **Pronto quando**: os testes do Terraform, o `terraform validate` e o Checkov passaram à mão, com o resultado no resumo da Unit, e o texto pronto da publicação foi entregue. Nenhum `plan` contra a conta real e nenhum `apply`.
- **O que prova**: que a CSP do build chega ao cabeçalho do CloudFront sem cópia à mão.
- **Demo**: a saída dos testes e a leitura do texto da publicação.
- **Limite da verificação**: a CI não roda Terraform hoje; por isso o resultado à mão faz parte da prova.

## B6. Contagem de visitas e conversão

- **Pronto quando**: a visita é contada por dia, sem cookie e sem IP; o resumo mostra hoje, 7 e 28 dias; o cenário de carga cobre as duas rotas públicas.
- **O que prova**: que dá para medir a conversão sem dado pessoal.
- **Demo**: abrir a página algumas vezes e ver o resumo mudar no admin.

## Fora dos Bolts

A publicação do site, a ligação da trava do pedido em produção e o envio dos convites não acontecem neste intent. As condições estão em `external-dependency-map.md`.
