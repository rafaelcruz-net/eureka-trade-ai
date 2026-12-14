# Perguntas — práticas da equipe (Fidelidade ao canvas)

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

Base: as práticas afirmadas em `aidlc/spaces/default/memory/team.md` e `project.md`, as etapas aprovadas deste intent (captura, viabilidade, escopo e esboços, todas com A e o resumo confirmado), a varredura `inception/reverse-engineering/developer-scan.md` e a codekb (seções de 2026-12-13), e a leitura do código no commit `6c27b4d` (commit de partida do intent: `0367a99`). A evidência está em `discovery-notes.md`, nesta pasta [desc] [scope].

O jeito de trabalhar já combinado continua igual: commits direto em `main`, a mesma CI, o piso de 80%, o Gitleaks, a implantação pelo `deploy.yml` e as regras de código de hoje. As perguntas abaixo são só o que este intent traz de novo e as etapas anteriores não decidiram. A opção recomendada vem primeiro.

**Já decidido (não é perguntado de novo; entra no texto das práticas na integração):**

- **Textos lidos pelos testes:** os textos que os specs e os testes Jest leem mudam junto com o canvas, sem apagar caso, sem baixar a cobertura e com cada ajuste listado no resumo da Unit (Q1, Q2 e Q8 da captura; C-06). Só a redação da prática é perguntada (Q1).
- **Referência de casos:** 110 casos em 31 arquivos (29 pastas) no `verify.sh`, no commit `0367a99`; a causa da diferença para os 125 do `team.md` sai na B1 e vai a você antes de a prática ganhar a referência nova (Q5 do escopo; I-04).
- **Prova dos pontos de controle:** só o run verde do `ci` do commit (jobs `smoke` e `e2e`), com a árvore limpa e o commit no remoto (`project.md`, 2026-12-13; C-21). O texto do `team.md` que ainda manda rodar o `verify.sh` local passa a dizer o mesmo.
- **Fontes:** a JetBrains Mono 500 entra como arquivo WOFF2 com a licença OFL, nos dois apps, não como pacote; as listas fechadas do `font-guard.test.ts` e do `layout.test.tsx` mudam junto, porque é uma mudança decidida no canvas (C-05). O texto do `team.md` que ainda fala do `next/font/google` passa a dizer `next/font/local`, como está no código desde o intent `261210-restyle-v2`.
- **Ícones e CSP:** os ícones do menu do web vêm do `lucide-react`, que o web já usa (a lista fechada de pacotes não muda); a CSP não muda e nada usa `style` (C-02, C-03).
- **"desconhecido":** só o texto da tela muda; o código mantém o tipo `unknown` explícito (Q5 da captura; C-04).
- **Carga e publicação:** a busca de token muda a lista do scanner, uma leitura pesada, e por isso a publicação exige um run verde do `load-test` do scanner no mesmo commit; a B2 entrega o cenário ampliado com a busca em `scripts/load/`, com o seu teste `node:test`, e o texto pronto do `load-test.yml` para você colar. O intent não publica nada na AWS (Q1 da viabilidade; C-19, C-20).
- **CI:** nenhum workflow muda pelas mãos do AI-DLC; você sobe o `timeout-minutes` do `captures.yml` de 90 para 180 antes do fim da B1 (Q5 do escopo; C-18).

## Q1. [Testes] Como fica escrita a regra de que os testes mudam junto com o texto?

Hoje o `team.md` diz que uma troca de visual nos apps web mantém iguais os textos, os rótulos e a estrutura que os specs leem, e que um teste Jest só muda quando o componente muda a marcação. Você decidiu que neste intent os textos mudam com o canvas. A redação pode ser uma exceção só deste intent ou uma regra geral.

A. Regra geral, presa a um canvas aprovado: quando uma troca de visual segue um canvas (protótipo) que você aprovou, os textos e os rótulos que os specs e os testes Jest leem mudam junto com os testes, sem apagar caso, sem baixar a cobertura, com cada ajuste listado no resumo da Unit e conferindo o mesmo comportamento. Continuam iguais os `data-testid`, os atributos `data-status`, `data-state` e `data-deleted`, os `id` que os specs procuram, os papéis e a estrutura (um h1 por tela, tabelas com `tbody`, `tr` e `td`, diálogos com nome acessível). Uma troca de visual sem canvas aprovado segue a regra de hoje (Recomendada: o próximo canvas não precisa de outra exceção, e os specs continuam achando os elementos pelos mesmos atributos)
B. Exceção registrada só para este intent; a regra de hoje continua valendo para as próximas trocas de visual
C. Regra geral sem a condição do canvas: qualquer troca de visual pode mudar os textos que os testes leem, com as mesmas salvaguardas de A
X. Other (please specify)

[Answer]: A

## Q2. [Entrega] Construir primeiro uma fatia fina de ponta a ponta? Um esqueleto que anda é uma versão mínima que roda de ponta a ponta, feita primeiro para provar que as peças se conectam antes do resto. Aqui, a fatia é a base comum (B1): fontes, topo com o h1 e o selo do modo, ícones do menu, marca "MemeTrade", "desconhecido" e o login com o painel e os links.

A. Sim, com a B1 e um spec de ponta a ponta novo, só de leitura (sem o prefixo `zz-`, porque não muda a conta do teste), que você acrescenta ao `verify.sh`: abre a entrada, confere o painel "Sobre o MemeTrade" e que os links de Termos de uso e de Política de privacidade abrem as páginas públicas, entra, confere o h1 no topo com o selo do modo e a marca "MemeTrade", confere "desconhecido" no scanner, nos dois temas, e falha em qualquer violação de CSP. A prova é o run verde do `ci` do commit, o run do `captures` nos dois temas e a comparação lado a lado das 4 pranchetas da parte (Recomendada: os links e o painel do login são caminho novo do convidado, e o spec prova a moldura nova sob a CSP antes das outras 37 pranchetas)
B. Sim, com a B1, mas sem spec novo: a prova é o conjunto dos specs atuais ajustados ao texto novo (`u1-walking-skeleton`, `legal-documents`, `theme-first-paint`, `zz-u2-screen-width`), o `ci` verde e as capturas
C. Não: seguir as cinco partes em sequência, sem o ponto de controle do esqueleto
X. Other (please specify)

[Answer]: A

## Q3. [Testes] A busca de token ganha o teste escrito antes do código?

Hoje o teste vem antes do código no núcleo financeiro, nos dados pessoais, na carteira do bot, na descoberta automática, na exclusão do bot e nas séries de preço; no resto, o teste vem logo depois. A busca é um filtro de leitura na lista do scanner (começo do símbolo ou mint exato), sem regra financeira nem dado de cliente.

A. Teste logo depois, como as demais camadas, com testes obrigatórios por risco: a lista fechada de parâmetros e o contrato (`openapi-guest.yaml`, tipos gerados de novo); o começo do símbolo e o mint exato, com cenários de resultado conhecido; termo vazio, longo demais ou com caracteres fora do formato recusado com erro 400 no formato de hoje; o termo dentro da chave do cursor, para a página seguinte não misturar buscas; isolamento entre contas na rota; nenhum token com campo `unknown` tratado como achado só por casar com a busca (Recomendada: é uma leitura, e os testes por risco fecham o R-06 sem mudar o ritmo)
B. Teste antes do código na busca inteira (parser, consulta e cursor), como no núcleo financeiro
C. Teste logo depois, sem a lista de testes obrigatórios por risco
X. Other (please specify)

[Answer]: A

## Q4. [Testes] O teste de termos proibidos passa a ler todos os textos?

O `prohibited-terms.test.ts` confere que nenhum texto promete lucro nem garantia (por exemplo, "lucro garantido", "sem risco"). Hoje ele lê só o catálogo principal do `apps/web` e três catálogos de feature; sete catálogos do web e todo o `apps/admin` ficam fora, e dois rótulos estão escritos direto no código (`aria-label="Paginação"` no scanner e `aria-label="Carteiras disponíveis"` no login). Este intent troca muitos desses textos. Mudar esse teste pede uma decisão sua.

A. Estender a varredura aos sete catálogos do web que faltam, criar o mesmo teste no `apps/admin`, lendo o catálogo do admin e a mesma lista de termos do web, e levar os dois rótulos para o catálogo; o teste continua falhando com um termo plantado (Recomendada: os textos novos entram já protegidos, nos dois apps)
B. Estender só aos sete catálogos do web e aos dois rótulos; o admin, que só você usa, fica fora
C. Não mudar o teste neste intent
X. Other (please specify)

[Answer]: A

## Q5. [Custo] Como as capturas fotografam o admin nos dois temas?

As capturas (o workflow manual `captures`, que fotografa as telas dos dois apps em 1280 e 360 px no Chromium, no Firefox e no WebKit) tiram hoje o web nos dois temas e o admin só no claro. A régua de cada parte pede as capturas nos dois temas, e entram duas capturas novas: o detalhe do token (B2) e a entrada do admin. Com o admin escuro, o run passa de cerca de 57 para 74 fotos por largura e por navegador (perto de 30% a mais), e pode encostar no limite de 180 minutos.

A. Um só run com tudo: o admin nos dois temas desde a B1, mais as duas capturas novas; o tempo do primeiro run da B1 fica registrado no resumo da Unit, e se ele passar de 180 minutos a escolha volta a você com o tempo medido (Recomendada: mantém um run por parte e decide com dado, não com estimativa)
B. Desde já, a suíte aceita escolher o app (web, admin ou os dois) por uma variável, e cada parte roda só o app que mudou; você acrescenta a escolha ao `captures.yml`
C. O admin escuro só nos runs da B1 e da B5, as partes que mudam o admin; nas outras partes o admin sai só no claro
X. Other (please specify)

[Answer]: A

## Q6. [Regras] Alguma regra fixa nova entra no `project.md`? (as regras que valem para todo trabalho futuro e só mudam com uma decisão sua)

A CSP, a soma de PAPER com REAL, a promessa de lucro e o `unknown` como valor ausente já têm regra fixa, e a lista fechada de pacotes e o "sem `style`" já são práticas afirmadas.

A. Nenhuma: as regras e práticas de hoje, com a redação da Q1, já cobrem este intent (Recomendada: a candidata abaixo repete o que a Q1 e a regra do `unknown` já dizem)
B. Gravar como obrigação: "ALWAYS mostrar na tela o dado ausente como 'desconhecido', mantendo no código o tipo `unknown` explícito"
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **Textos lidos pelos testes, como regra geral presa a um canvas aprovado:** quando uma troca de visual segue um canvas que o fundador aprovou, os textos e os rótulos que os specs e os testes Jest leem mudam junto com os testes. Valem as salvaguardas: nenhum caso apagado, cobertura que não baixa, cada ajuste listado e o mesmo comportamento conferido. Os `data-testid`, os atributos `data-*`, os `id`, os papéis e a estrutura continuam iguais. Uma troca de visual sem canvas aprovado segue a regra de hoje.
- **Esqueleto:** é a B1, com um spec de ponta a ponta novo, só de leitura e sem `zz-`, que o fundador acrescenta ao `verify.sh`. O spec confere:
  - o painel e os links do login;
  - o h1 no topo com o selo do modo e a marca "MemeTrade";
  - "desconhecido" no scanner;
  - os dois temas, falhando em qualquer violação de CSP.

  A prova é o `ci` verde, o `captures` nos dois temas e a comparação lado a lado das 4 pranchetas.
- **Busca de token:** teste logo depois do código, com testes obrigatórios por risco:
  - a lista fechada de parâmetros e o contrato;
  - o começo do símbolo e o mint exato, com resultado conhecido;
  - 400 para termo vazio, longo demais ou fora do formato;
  - o termo dentro da chave do cursor;
  - isolamento entre contas;
  - nenhum `unknown` achado só por casar com a busca.
- **Termos proibidos:** a varredura passa a cobrir os sete catálogos do web que faltam, o mesmo teste é criado no `apps/admin` e os dois rótulos soltos vão para o catálogo. O teste continua falhando com um termo plantado.
- **Capturas:** um só run com tudo desde a B1 — o admin nos dois temas, o detalhe do token e a entrada do admin. O tempo do primeiro run fica registrado, e se passar de 180 minutos a escolha volta ao fundador.
- **Regras fixas:** nenhuma regra nova no `project.md`.
- **Correções de texto do `team.md`, sem pergunta:**
  - a prova dos pontos de controle é só o `ci`;
  - as fontes vêm por `next/font/local`;
  - a Mono 500 entra como arquivo OFL;
  - ícones do `lucide-react` e a CSP sem mudança;
  - "desconhecido" só na tela;
  - o portão do `load-test` do scanner na publicação.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
