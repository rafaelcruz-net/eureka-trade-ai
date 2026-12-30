# Descoberta de práticas — perguntas

Estas perguntas tratam só de como vamos construir, testar e publicar o cadastro. O que o cadastro faz (por exemplo, CPF de quem mora fora do Brasil) fica para os requisitos. As práticas que você já afirmou continuam valendo. A primeira opção de cada pergunta é a recomendada.

## Q1. [Engenharia] Construir primeiro uma fatia fina de ponta a ponta?

Um "walking skeleton" é uma versão mínima que atravessa todas as partes, feita antes do resto para provar que elas se ligam. Aqui seria: a pessoa abre um convite ligado a um e-mail, preenche o formulário, aceita os textos, assina com a carteira, e a conta nasce junto com o cadastro, com o CPF cifrado no banco.

A. (Recomendado) Sim, com essa fatia. A tela de usuários do admin, o bloqueio, a trava de quem já tem conta e a política v6 vêm depois que você aprovar. Motivo: prova logo o que é mais arriscado, o CPF protegido e a conta criada numa vez só.
B. Sim, mas a fatia já inclui a tela de usuários do admin com o CPF mascarado. Mostra mais, mas demora mais para o primeiro ponto de aprovação.
C. Sim, mas começando por quem já tem conta e completa o cadastro no próximo login.
D. Não. Construir as partes em sequência, sem esse primeiro ponto de aprovação.
X. Other (please specify)

[Answer]: A

## Q2. [Qualidade] Como os testes automáticos de hoje passam pelo cadastro obrigatório?

Quase todos os testes de ponta a ponta (os que usam o site como uma pessoa usaria) entram com a mesma conta de teste. Sem cadastro, essa conta ficaria presa na tela nova.

A. (Recomendado) A conta de teste já nasce com um cadastro inventado, os testes que entram por convite passam a preencher o formulário, e um teste novo cria a própria conta para provar o cadastro. Os CPFs, nomes e e-mails de teste são sempre inventados. Motivo: os testes passam pela mesma regra que as pessoas de verdade.
B. A exigência do cadastro fica desligada no ambiente de teste, e só o teste novo a liga. Dá menos trabalho, mas os outros testes deixam de provar o produto real.
C. Cada teste preenche o cadastro ao entrar. É o mais fiel, mas deixa todos os testes mais lentos.
X. Other (please specify)

[Answer]: A

## Q3. [Qualidade] Quais regras do cadastro têm o teste escrito antes do código?

Escrever o teste antes evita que ele só confirme o que o código já faz. Hoje fazemos isso com dinheiro e com dados pessoais.

A. (Recomendado) Só as regras que protegem a pessoa: 18 anos, CPF válido e único, e-mail igual ao do convite, cifra, exclusão, cópia dos dados, prazos de guarda, cadastro pendente e bloqueio sem cortar o saque. As telas e o resto têm o teste logo depois do código. Motivo: um erro nessas regras não aparece na tela.
B. Tudo do cadastro, inclusive as telas.
C. Só a cifra, a exclusão e o bloqueio.
D. Nada antes: todos os testes depois do código.
X. Other (please specify)

[Answer]: A

## Q4. [Design] Como aprovamos o visual das telas novas?

O canvas (as pranchetas de referência do visual) não tem o formulário, a tela de completar o cadastro nem a tela de usuários do admin. As fotos automáticas das telas ("captures") levam cerca de 40 minutos por execução.

A. (Recomendado) As pranchetas das telas novas são feitas e aprovadas por você antes do código. As fotos rodam uma vez só, no fim, e você compara as duas. Motivo: foi assim nos últimos intents, e a prancheta aprovada antes evita refazer tela.
B. As pranchetas são aprovadas antes, e as fotos rodam no fim de cada parte.
C. Sem pranchetas: as telas seguem o visual de hoje, e você aprova só pelas fotos, no fim.
X. Other (please specify)

[Answer]: A

## Q5. [Segurança] Onde ficam as chaves que protegem o CPF, e quando elas são trocadas?

São duas chaves: uma cifra o CPF (só quem tem a chave lê) e a outra gera uma marca que permite achar um CPF repetido sem ler o CPF. Trocar uma delas exige refazer todos os CPFs guardados. Perder a primeira é perder os CPFs.

A. (Recomendado) No cofre de segredos da AWS (Secrets Manager), como os outros segredos do projeto, entregues só à API. Elas ficam fora da troca de 90 dias e só são trocadas com um plano escrito e ensaiado. Motivo: usa o que já temos e não arrisca perder CPFs numa troca de rotina.
B. No KMS da AWS, o serviço que cifra sem nunca mostrar a chave. É mais forte, mas a API passaria a depender da AWS para ler cada CPF, e hoje só o serviço de assinatura usa o KMS.
C. No cofre de segredos, com troca a cada 90 dias como os outros, o que exige construir a troca automática dos CPFs já neste intent.
X. Other (please specify)

[Answer]: A

## Q6. [Publicação] Em que ordem entram o código, a política v6 e o cadastro obrigatório?

Pedir o CPF antes de a política nova valer seria coletar um dado sem aviso. E a política depende do advogado, que tem o próprio prazo.

A. (Recomendado) O código vai para o ar com o cadastro desligado. Quando o advogado aprovar, a política v6 entra em vigor num commit próprio. Só então o cadastro é ligado, numa publicação separada. A API se recusa a subir com o cadastro ligado e a política antiga. Motivo: o prazo do advogado não trava o código, e desligar o cadastro é a volta mais rápida se algo der errado.
B. Tudo de uma vez: nada do cadastro vai para o ar antes da aprovação do advogado. É mais simples, mas o código pronto fica parado, e a volta é mais lenta.
C. A política v6 primeiro, e o código depois, já ligado.
X. Other (please specify)

[Answer]: A

## Q7. [Desempenho] Quais testes de carga precisam passar antes de publicar a API com o cadastro?

O teste de carga simula 20 pessoas usando o produto ao mesmo tempo. O cadastro muda a entrada por convite e acrescenta uma conferência a cada pedido feito à API. O bloqueio também alcança os bots do modo REAL. Neste intent nada é publicado; a exigência vale para a próxima publicação.

A. (Recomendado) Os três testes que já existem para essas áreas, atualizados com o cadastro: entrada por convite (`u3`), painel e scanner (`charts`) e modo REAL (`real`). Motivo: cobre tudo o que muda sem criar teste novo, e o `charts` já era exigido.
B. Os três, mais um teste novo só para a tela de usuários do admin. Ajuda pouco com até 20 convidados.
C. Só a entrada por convite e o `charts`. Isso abriria uma exceção à sua regra de rodar o `real` quando a mudança toca o modo REAL.
X. Other (please specify)

[Answer]: A

## Q8. [Segurança] Quais regras viram permanentes para o projeto?

Uma regra permanente vale para todo trabalho futuro, não só para este. Estas seis saem do que você já pediu:

1. O CPF fica sempre cifrado no banco e mascarado no admin.
2. O saque e a leitura da carteira do bot continuam disponíveis com o cadastro pendente ou com a conta bloqueada.
3. Os dados do cadastro entram na exclusão, na cópia dos dados e nos prazos de guarda.
4. A política v6 só vale depois da aprovação do advogado.
5. O CPF nunca vai para os logs.
6. O CPF nunca fica guardado no navegador.

A. (Recomendado) As seis, mais uma: nunca usar dados de pessoas reais em testes, fotos de tela ou exemplos. Motivo: um CPF real num teste ficaria para sempre no histórico do repositório.
B. Só as seis.
C. As sete, e a regra dos logs e do navegador passa a valer também para nome, e-mail e data de nascimento.
D. Nenhuma permanente: valem só neste intent.
X. Other (please specify)

[Answer]: A

> Respostas preenchidas com a opção recomendada, pela instrução permanente do fundador ("Faça sempre todas as recomendadas", 2026-12-14); ele confirma ou muda na aprovação desta etapa.
