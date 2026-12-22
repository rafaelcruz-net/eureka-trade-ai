# Desenho de segurança: U1 `u1-site-skeleton`

Fontes: `security-requirements.md`, `functional-spec.md` F2, F3 e F6, `rules.md` BR1, BR2, BR4.9 e BR5, `contract-summary.md` C1, C8 e C9, `tech-stack-decisions.md` e `nfr-design-questions.md`.

## SD-1. Uma entrada só para a rota

Um filtro novo, `WaitlistGateFilter`, fica logo depois do CORS e antes da autenticação. Ele reconhece a rota pelo caminho normalizado e só age no `POST`.

| Ordem | Conferência | Quem faz | Recusa |
|---|---|---|---|
| 1 | Origem | CORS (SD-3) | `403` |
| 2 | Caminho escrito na forma normal | filtro novo | `404` |
| 3 | Trava ligada | filtro novo | `404` |
| 4 | Limite por IP | filtro novo (SD-2) | `429` com `Retry-After` |
| 5 | Tamanho do corpo | filtro novo | `400` |
| 6 | Modo de operação | guarda de hoje | `403` |
| 7 | Chave de repetição | conferência de hoje | `400` |
| 8 | Corpo e e-mail | controlador | `400` |
| 9 | Gravação | módulo `waitlist` | `5xx` |

- **Caminho**: se o caminho normalizado é o da rota e o recebido não é igual a ele, a resposta é `404`. Assim a conferência da chave, que hoje lê o caminho recebido, nunca é contornada, e o filtro comum não muda.
- **Tamanho**: um tamanho declarado acima de 1 KiB é recusado sem leitura. Sem tamanho declarado, a leitura passa por um contador que para no primeiro byte além do limite, no padrão do limite da seleção de tokens. A recusa é `400`, como diz o contrato.
- **Sessão**: a rota entra na lista de rotas públicas só para `POST`. Um token enviado é ignorado.

## SD-2. Limite por IP

- Janela deslizante de 1 minuto, em memória, com 5 tentativas por origem. O relógio é injetável.
- A origem vem do `ClientIpResolver` de hoje, que só aceita o cabeçalho de encaminhamento de um proxy confiável. IPv6 é cortado no bloco /64; um IPv6 que carrega um IPv4 conta como esse IPv4.
- Guarda no máximo 10.000 origens. Para a 10.001.ª entrar, sai a de tentativa mais antiga.
- As janelas vazias saem a cada minuto (BR2.4), pela tarefa de um minuto que já limpa os outros limites. Ela passa a chamar todo limite que implemente uma interface pequena de `shared.web`, sem linha de execução nova.
- O filtro recebe a origem por outra interface de `shared.web`, implementada pelo `ClientIpResolver`. Assim o módulo `waitlist` não depende de classe interna da identidade, e as listas fechadas do ArchUnit que citam o resolvedor não mudam.
- Diferente do limite dos textos legais, nenhuma rede fica isenta.

Quem controla mais de 10.000 origens pode expulsar janelas e escapar do limite. O alerta de volume avisa, e a trava desliga a rota.

**Condição para ligar a trava na AWS**: hoje o Terraform deixa `TRUSTED_PROXIES` vazio, então a API vê o endereço do balanceador, e todos os visitantes dividiriam o mesmo limite de 5 por minuto. A API já aceita faixas de rede nessa variável. A U5 a preenche com as sub-redes do balanceador, e isso entra na lista de condições da publicação (BR6.7).

## SD-3. CORS da rota

Política própria, registrada antes da de `/api/v1/**`: só a origem do site, só `POST` (e a verificação prévia), só `Content-Type` e `Idempotency-Key`, expõe `Retry-After` e `X-Correlation-Id`, vale 10 minutos e não aceita credenciais.

A origem vem de `memetrade.waitlist.site-origin` (`SITE_ORIGIN`), com o padrão `http://localhost:3002`, e é conferida na partida:

| Situação | Partida |
|---|---|
| `https` com host exato, sem caminho nem curinga | aceita |
| `http` só com host `localhost` ou `127.0.0.1` | aceita |
| qualquer outro valor | recusa, com o nome do campo |
| trava ligada, perfil `production` e origem que não é `https` | recusa |

Com a configuração padrão a API parte em todos os ambientes, inclusive na mainnet sem a variável, porque a trava está desligada. A U5 define `SITE_ORIGIN` no Terraform antes de a trava ser ligada. Os testes cobrem a partida sem perfil, com `test` e com `production`.

## SD-4. E-mail

- A API e o navegador têm cada um a sua função de normalizar e conferir. As duas leem a mesma tabela de casos nos testes, um arquivo JSON versionado, com um caso por categoria de caractere proibido, os limites de tamanho e a troca para minúsculas.
- O corte das pontas vale só para o espaço comum. Qualquer outro espaço reprova o e-mail.
- O navegador envia o valor já normalizado. A API normaliza de novo e não confia nele.
- A recusa diz só o campo `email`, sem repetir o valor. O leitor do corpo não aceita campo desconhecido, e a mensagem de erro dele não sai na resposta nem no log.

## SD-5. Nada que identifica fora da tabela

- O filtro novo escreve uma linha de log por requisição, com o modelo da rota, o resultado e a correlação. O aceito não diz se é novo.
- Os objetos que carregam o e-mail não o mostram na forma de texto. Falha do banco vira uma exceção do módulo sem a mensagem nem a causa original; o log registra só o código de estado do banco.
- Uma falha de unicidade não acontece no caminho normal (PD-1). O banco continua configurado para não escrever valores de parâmetros.
- Um teste envia e-mail e IP conhecidos por todos os resultados da rota e procura os dois no log, nas métricas, na auditoria e nas respostas.

## SD-6. Respostas iguais

O pedido novo e o repetido saem do mesmo ponto do controlador, com o mesmo status e o mesmo corpo. O teste compara duas sequências de sete envios, uma com e-mail novo e outra com e-mail já guardado: status, corpo e cabeçalhos, sem a data e o identificador de correlação, que mudam sempre. O `Retry-After` é comparado com o mesmo relógio parado.

## SD-7. Guarda do dado

- Só o e-mail, o identificador e a data ficam na tabela. O módulo não publica evento nem auditoria com o e-mail.
- O prazo é lido uma vez da configuração e usado em quatro lugares: gravação, lista, limpeza e declaração de retenção. A API não parte com um valor fora de 1 a 90 dias.
- Pedido vencido não aparece na lista nem na busca, mesmo antes da limpeza.
- A migração tira do usuário da aplicação as permissões que as tabelas não usam: na de pedidos ficam ler, inserir, atualizar e apagar; na de totais, ler, inserir e atualizar.
- **Cópias de segurança**: um e-mail apagado pode continuar nas cópias do banco, 7 dias na recuperação pontual e 30 dias na cópia diária. Ele pode existir, então, até cerca de 120 dias depois do pedido. A U2 leva isso ao texto da política, para o advogado aprovar.

## SD-8. CSP calculada no build

- Depois de gerar a página, o build lê o HTML, calcula o SHA-256 do script do tema e escreve `csp.json` com a política do contrato C8.
- A guarda confere a saída contra o arquivo: script sem hash, hash sem script, liberação ampla, outra origem, atributo de estilo, bloco `<style>` ou texto do script do tema diferente do aprovado derrubam o build. O teste da guarda planta cada uma dessas falhas.
- A origem da API e os endereços do app são obrigatórios no build. Sem um deles, ou com valor que não é uma origem, o build falha.

## SD-9. Servidor local da página

Um programa em Node, sem pacote, serve a pasta do build. Ele lê a CSP do arquivo na partida e não parte sem ele. Também manda `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer` e `Permissions-Policy` sem permissões. Só responde `GET` e `HEAD`, só entrega arquivos da lista lida na partida e não entrega o `csp.json`. O Terraform da U5 repete os mesmos cabeçalhos.

## SD-10. Formulário que nunca vaza o e-mail

- No HTML gerado, o campo e o botão de envio vêm desativados. Só o script do site os ativa, já com o envio sob controle dele. O navegador não consegue enviar o formulário sozinho, e a CSP ainda bloqueia com `form-action 'none'`.
- O botão de tema também vem desativado até o script ativá-lo.
- A página não grava cookie. O armazenamento local só recebe a escolha do tema.

## SD-11. Aviso de formulário não carregado

O aviso já está no HTML, escondido também da árvore de acessibilidade. Uma animação de CSS o mostra depois de 10 segundos, e a ativação do formulário o remove. Ela vale também para quem pede menos movimento, porque não há movimento, só a troca de visível para escondido. 

Sem JavaScript, um `<noscript>` mostra a outra mensagem, e o CSS do site esconde o formulário, o botão de tema e este aviso com `@media (scripting: none)`. Não há `<style>` na página. Num navegador antigo sem essa regra, o formulário continua visível e desativado, sem risco para o e-mail.

O spec tem um caso com JavaScript desligado e outro com o script bloqueado. No segundo, ele confere que, depois de 10 segundos, o texto está visível e na árvore de acessibilidade. O anúncio automático por leitor de tela não é garantido por CSS; ele é conferido à mão e registrado no resumo da Unit.

## SD-12. Acessibilidade, larguras e contraste

- O axe roda no spec, nos dois temas, em cinco estados: padrão, erro no campo, falha, recebido e formulário não carregado.
- O spec mede a página em 320, 360, 768 e 1440 px.
- O Jest confere o contraste das duas paletas com os pares e limites dos outros apps.

## SD-13. Pacotes e separação dos apps

- O spec da fatia fica em `apps/web/e2e/site-waitlist`, porque o `verify.sh` roda os testes no navegador a partir de `apps/web`. O `@axe-core/playwright` entra nas dependências de desenvolvimento desse app. As exceções de NFR9.1 são, então, o spec, o `package.json` e o lockfile do `apps/web`. A imagem e o visual do app não mudam.
- O site tem pacote, lockfile e configuração próprios. Testes comparam o tema, as fontes e o script do tema com os do `apps/web` e mantêm a lista fechada de pacotes de produção.
- O resumo da Unit lista cada pacote novo com a versão e a data de publicação, para provar os 5 dias.
- O `pnpm audit` do site e o do `apps/web` rodam antes da entrega. O texto pronto do `security` e o do Dependabot levam o site.

## SD-14. Contrato, listas e testes

- A rota entra no `openapi-guest.yaml`, no registro de rotas como `GLOBAL` e nas três listas fechadas dos testes.
- Um teste percorre o registro de rotas e confere que só esta aceita a origem do site.
- Os testes do pedido único, do pedido vencido, da limpeza e da guarda são escritos antes do código e falham primeiro. O resumo da Unit registra a ordem.
- Os casos do `verify.sh` são contados com `playwright test --list` no commit de partida e no fim.

## SD-15. Montagem da fatia

| Peça | Escolha |
|---|---|
| Serviço | `site`, o oitavo do `docker-compose.yml`, com saúde, limite de memória de 128 MB, logs com rotação e porta só em `127.0.0.1:3002` |
| Imagem | `apps/site/Dockerfile`, escrito nesta Unit no padrão do admin: base fixada pelo digest, instalação pelo lockfile, usuário sem privilégio; leva só a saída do build e o servidor de SD-9 |
| Build | argumentos com a origem da API, a do app e o SHA; no ambiente local, `http://localhost:8080` e `http://localhost:3000` |
| API | `SITE_ORIGIN` no arquivo base; a trava ligada só no `infra/docker-compose.test.yml`, que o `verify.sh` e a carga usam |
| Testes da composição | `ComposeFilesTest` passa a esperar oito serviços; a lista da composição de teste não muda |

O texto pronto do `verify.sh`, que o responsável aplica, tem três mudanças: esperar o `site` ficar saudável, passar `SITE_BASE_URL` e rodar `e2e/site-waitlist`. O job do site na CI faz o build e a guarda; a imagem é construída pelo `verify.sh`.

**Envios do spec**: só um caso fala com a API de verdade e faz dois envios, um e-mail novo, único por execução, e o mesmo e-mail repetido. Os casos de erro, falha, limite e recebido no outro tema usam respostas simuladas no navegador. São 2 envios contra o limite de 5 por minuto, sem mudar o limite no ambiente de teste. O próprio limite é provado nos testes de integração.

## Conformidade

Dado mínimo (SD-7), finalidade única, prazo e apagamento atendem ao que o rascunho da política declara. A rota fica desligada por padrão até a política valer.
