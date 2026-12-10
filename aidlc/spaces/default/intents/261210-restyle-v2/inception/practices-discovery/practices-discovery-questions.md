# Practices Discovery — Perguntas

Base: o rascunho em `team-practices.md`, `discovered-rules.md` e `evidence.md` desta pasta, as práticas afirmadas em `aidlc/spaces/default/memory/team.md`, a leitura do código (`aidlc/spaces/default/codekb/eureka-trader-ai/` e `inception/reverse-engineering/developer-scan.md`) e as decisões da viabilidade deste intent.

As práticas de hoje continuam (commits em `main`, CI, segredos, implantação, estilo de código). Estas perguntas tratam só do que o tema claro e escuro, a fonte nova e o selo novo precisam decidir.

## Q1. [Entrega] Construir primeiro uma fatia fina de ponta a ponta? Um esqueleto que anda é uma versão mínima que roda de ponta a ponta, feita primeiro para provar que as peças se conectam antes do resto. Aqui, a fatia seria a base do tema no `apps/web` com as telas entrar, painel e scanner.

A. Sim: a fatia é a base do tema (duas paletas, script do tema com o nonce, botão "Tema escuro", fontes, selo e componentes) mais entrar, painel e scanner. Um spec de ponta a ponta novo, só de leitura, troca para o escuro, recarrega, confere o escuro já na primeira pintura e falha em qualquer violação de CSP; você o acrescenta ao `verify.sh`; os specs atuais não mudam (Recomendada: prova logo os dois riscos do intent, o script sob a CSP e o contraste, antes das outras 34 telas)
B. Sim, a mesma fatia, mas sem spec novo: a prova é o Jest, o `verify.sh` de hoje e as capturas
C. Não: fazer as quatro partes em sequência, sem ponto de controle do esqueleto
X. Other (please specify)

[Answer]: A

## Q2. [Segurança] O script do tema precisa rodar antes de a página aparecer (para não piscar o claro), com o nonce da requisição. A regra do ESLint `react/no-danger`, que proíbe HTML ou script escrito como texto bruto dentro do React (`dangerouslySetInnerHTML`, uma porta comum de ataque), vale hoje em todo o código dos dois apps. Como o script entra?

A. Script embutido num único arquivo da moldura (por exemplo, `src/lib/theme/ThemeScript.tsx`), com o texto fixo, sem nenhum valor montado na hora, e com o nonce; o ESLint dos dois apps abre a exceção à `react/no-danger` só para esse arquivo, e um teste Jest confere que só ele usa `dangerouslySetInnerHTML` e que o texto não mudou (Recomendada: roda antes da primeira pintura sem pedido extra à rede, sem tocar na CSP, no Dockerfile nem nos workflows)
B. Arquivo de script separado, servido pelo próprio app e carregado com o nonce (`<script nonce src>`), sem exceção no ESLint; custa um pedido à rede antes de a página aparecer, e se ficar numa pasta `public/` o Dockerfile dos dois apps precisa copiá-la (o Dockerfile é seu)
C. Sem script: guardar a escolha num cookie e o servidor já mandar o `<html>` com o tema certo; muda a decisão Q2 da viabilidade (`localStorage`), embora nada seja guardado no servidor
D. Sem script antes da pintura: aplicar o tema depois de a página carregar, aceitando um piscar do claro (contraria a Q3 da viabilidade)
X. Other (please specify)

[Answer]: A

## Q3. [Qualidade] Hoje o teste de contraste (a conferência automática de que texto e fundo têm diferença de luz suficiente para leitura, pela regra WCAG) lê só a paleta escura atual. Com duas paletas, o que ele confere?

A. As duas paletas, com os mesmos pares e limites de hoje (texto 4,5:1; borda de campo e anel de foco 3:1), mais o texto e o fundo das seis variantes do selo e a cor grafite do admin, e um teste que confere que as duas paletas têm as mesmas variáveis (Recomendada: é o que o canvas pede e fecha o risco R-01 antes de qualquer tela mudar)
B. As duas paletas, só com os pares de hoje, sem os selos
C. Só a paleta clara; a escura é conferida a olho nas capturas
X. Other (please specify)

[Answer]: A

## Q4. [Qualidade] A prática diz que uma troca de visual mantém "os 79 specs" de ponta a ponta sem mudança, e este intent cita "105 casos". No commit de hoje, o `verify.sh` roda 29 arquivos com 125 casos (`test(`), e a pasta `apps/web/e2e/` inteira tem 31 arquivos e 127 casos (fora do `verify.sh` ficam `runner` e `zz-admin-default-filter`, que ficou com você no intent anterior). Qual é a referência?

A. Sem número fixo na prática: valem todos os specs que o `verify.sh` roda, sem mudança, e o número medido no commit de partida (125 casos em 29 arquivos) fica registrado no intent; o `zz-admin-default-filter` continua com você, fora do `verify.sh` (Recomendada: o número muda a cada intent e não envelhece mal)
B. Fixar 125 casos (os que o `verify.sh` roda hoje)
C. Fixar 127 casos e acrescentar o `zz-admin-default-filter` ao `verify.sh` neste intent (você altera o `verify.sh`)
X. Other (please specify)

[Answer]: A

## Q5. [Custo] As capturas de tela (o workflow manual `captures`, que fotografa todas as telas dos dois apps em 1280 e 360 px no Chromium, no Firefox e no WebKit) passam a ser feitas nos dois temas. O job tem hoje um limite de 90 minutos, e a viabilidade estimou de 1,5 a 2 h com os dois temas. Como fica?

A. A suíte fotografa cada tela nos dois temas num só run, e você sobe o `timeout-minutes` do `captures.yml` para 180 (Recomendada: mantém um run por parte, como decidido na viabilidade, com o mesmo gasto de minutos)
B. Uma escolha de tema na hora de disparar o workflow (claro ou escuro), com dois runs por parte, cada um dentro dos 90 minutos (você altera o workflow; a suíte lê a escolha)
C. O tema escuro só nas telas que o canvas desenhou; as demais só no claro
X. Other (please specify)

[Answer]: A

## Q6. [Implantação] A regra de implantação pede um run verde do `load-test` (o teste de carga manual) do mesmo commit quando a mudança "toca o REAL, o TxSigner ou uma leitura pesada". Este intent muda só o visual das telas do REAL nos apps web, sem mudar API, worker nem TxSigner. Essa mudança aciona o portão?

A. Não: o portão vale para código do servidor (API, worker, TxSigner e as leituras pesadas); uma mudança só de visual nos apps web não o aciona, e isso fica escrito na prática (Recomendada: o teste de carga mede o servidor, que esta mudança não toca)
B. Sim: qualquer mudança nas pastas do REAL dos apps web pede o run do `load-test` do mesmo commit
C. Decidir na hora de cada implantação
X. Other (please specify)

[Answer]: A

## Q7. [Regras] Alguma regra fixa nova entra no `project.md` (as regras que valem para todo trabalho futuro e só mudam com uma decisão sua)? A CSP do `apps/web` e a soma de PAPER com REAL já têm regra fixa, e a lista fechada de pacotes já é prática afirmada.

A. Nenhuma: as regras e práticas de hoje já cobrem este intent (Recomendada: a candidata abaixo repete a regra da CSP e a lista fechada)
B. Gravar como proibição: "NEVER aplicar o tema da interface por script sem o nonce da requisição, nem por pacote de tema de terceiros (por exemplo, `next-themes`), sem uma decisão registrada do fundador"
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
