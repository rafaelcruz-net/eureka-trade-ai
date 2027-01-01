# Capturas de tela do redesign (intent `261206-frontend-redesign`)

Suíte do Playwright que tira as capturas de tela inteira de cada tela do redesign em **1280x900** e **360x800**, em três motores — **Chromium**, **Firefox** e **WebKit** (o motor do Safari) —, para o ponto de controle do fundador (AC5.2.1, AC5.2.3; BR1.24, BR2.19, BR3.15, BR4.20).

- **Não faz parte do `scripts/verify.sh`** nem da CI de cada push. Roda num workflow manual do GitHub Actions (caminho principal, abaixo) ou à mão. A configuração padrão do Playwright (`testDir: './e2e'`) não a encontra, e o Jest do `apps/web` a ignora (`testPathIgnorePatterns` com `/e2e-captures/`).
- **Só lê.** Entra com as carteiras descartáveis do smoke, como os specs de ponta a ponta. Nunca envia formulário que muda dados e nunca confirma ação com dinheiro; as conferências de teclado só movem o foco, nunca apertam o botão. O estado de erro do scanner é mostrado respondendo 503 à chamada da lista só dentro do navegador do teste (`page.route`); nada chega à API.
- **Também é teste, em cada motor.** Para cada tela e largura, o `data-testid` da tela pronta (nunca o carregando) precisa aparecer em 30 s, e em 360 px a página não pode rolar para o lado (`scrollWidth <= clientWidth`). Além disso, um botão focado pelo teclado precisa mostrar o foco: o "Aplicar" do scanner no `apps/web`, com o anel do botão do canvas (`boxShadow` diferente do repouso), e o "Atualizar" do estado no `apps/admin`, com o contorno (`outlineStyle` diferente de `none`). Antes de abrir cada tela, a suíte espera a anterior ficar sem pedidos à rede (`open-page.ts`), para não interromper a renovação da sessão. Uma falha no Firefox ou no WebKit aparece como teste vermelho daquele projeto, não só como imagem. As conferências de tela são "soft": a tela que falha é registrada, e as demais telas continuam sendo capturadas.
- **Dois temas** (intent `261210-restyle-v2`, U1): cada tela do `apps/web` é fotografada duas vezes no mesmo run, no tema claro (`<nome>-<largura>.png`, o nome de sempre) e no escuro (`<nome>-escuro-<largura>.png`). A escolha é gravada no navegador (`memetrade.theme`) antes de abrir a tela, então o tema vale desde a primeira pintura. As telas do `apps/admin` continuam só no claro até a U4 levar o script do tema ao admin. Com os dois temas o run fica mais longo: o job do `captures.yml` tem `timeout-minutes: 180` (aplicado pelo fundador no commit `6d0ecfc`).
- **Filtro de telas e pasta do registro** (intent `261216-web-canvas-fidelity`, U1): veja a seção "Filtro de telas" abaixo. Sem filtro, a suíte tira todas as telas dos dois apps, como antes.
- Um detalhe sem item na lista (por exemplo, nenhum rascunho para W6) é pulado com o motivo no log e no `captures.json`, nunca em silêncio.

## Caminho principal: workflow manual no GitHub Actions

A máquina do fundador não aguenta o ambiente completo, então as capturas rodam no GitHub Actions, num runner `ubuntu-24.04` igual ao do job `smoke`. Só o fundador altera `.github/workflows/`.

1. **Colar o workflow (uma vez).** Copie o texto de `aidlc/spaces/default/intents/261206-frontend-redesign/construction/build-and-test/captures-workflow.yml` para o arquivo **`.github/workflows/captures.yml`**, sem mudar nada. Ele só roda à mão (`workflow_dispatch`), tem `permissions: contents: read`, usa as mesmas ações fixadas pelo SHA do `ci.yml` e passa nas regras do `WorkflowsTest`.
2. **Commit e push** em `main` (mensagem sugerida: `ci: frontend-redesign - manual captures workflow in chromium, firefox and webkit`). A CI do push roda o `WorkflowsTest` sobre o arquivo novo.
3. **Rodar.** Na aba **Actions** do repositório, escolha o workflow **captures**, clique em **Run workflow**, deixe a branch `main` e confirme (ou, no terminal, `gh workflow run captures --ref main`). O job leva até 180 minutos (`timeout-minutes: 180`): sobe o ambiente do `verify.sh`, roda os specs de ponta a ponta e depois as capturas nos três motores, nos dois temas.
4. **Baixar o artefato `screens`** na página do run (seção "Artifacts"; ele fica 14 dias). Ele traz os caminhos a partir da raiz do repositório (`aidlc/spaces/default/intents/261206-frontend-redesign/construction/<unit>/code-generation/screenshots/<motor>/...`). Há também o artefato `captures-report`, com o relatório HTML do Playwright e os traces das falhas.
5. **Trazer as capturas para o repositório**, de um dos dois jeitos:
   - descompactar o `screens.zip` **na raiz do repositório** (os caminhos batem, e cada PNG e `captures.json` cai na pasta da sua Unit); ou
   - dizer ao assistente o número ou o link do run, para ele buscar o artefato e preencher o `manual-check.md`.

O job fica vermelho se alguma conferência falhar em qualquer motor, mas o artefato `screens` sobe mesmo assim, com o que foi capturado. Se o vermelho vier de um spec de ponta a ponta (antes das capturas), confira se o commit tem a CI verde e rode de novo.

## Filtro de telas

Desde o intent `261216-web-canvas-fidelity` (U1; BR1.9), a suíte lê duas variáveis de ambiente, que o `run-captures.sh` repassa sem mudança:

- **`CAPTURE_SCREENS`**: os nomes das capturas que o run tira, separados por vírgula (por exemplo, `W02-painel,W03-scanner,W03-scanner-detalhe`). Vazia ou ausente, o run tira todas as telas dos dois apps. Os nomes são os dos arquivos PNG (`<nome>-<largura>.png`), na lista fechada de `screens.ts`; espaços em volta de um nome e entradas vazias são ignorados. **Um nome que a suíte não conhece faz o run falhar antes de qualquer captura**, com a lista dos nomes conhecidos, em vez de rodar sem nenhuma tela. Um teste da suíte sem nenhuma tela pedida é pulado com o motivo "not in CAPTURE_SCREENS", e o app sem nenhuma tela pedida nem chega a fazer login.
- **`CAPTURES_RECORD_DIR`**: a pasta do registro do intent em andamento, onde as capturas são gravadas (caminho absoluto ou relativo à raiz do repositório). Ausente, a pasta do intent `261206-frontend-redesign`, como antes.

O `captures.json` de cada pasta registra o filtro do run (`screens`: `all` ou a lista). Um run novo apaga as capturas do run anterior **na mesma pasta de Unit e de motor**; por isso cada parte de uma troca de visual grava no registro do seu intent.

A regra do time para uma troca de visual que segue um canvas: o run da primeira parte, que muda a base, é completo (todas as telas e o `apps/admin`); da segunda parte em diante, só as telas da parte, pela entrada `screens` do disparo manual; o run do fim do intent é completo. A entrada `screens` do `captures.yml` é aplicada pelo fundador a partir do texto pronto do resumo da U1 do intent `261216-web-canvas-fidelity`.

À mão:

```bash
CAPTURE_SCREENS=W02-painel,W03-scanner CAPTURES_RECORD_DIR=<pasta do registro do intent> \
  bash apps/web/e2e-captures/run-captures.sh
```

A função que lê o filtro tem teste Jest em `screens.test.ts` (o Jest do `apps/web` lê só esse arquivo desta pasta).

## Caminho alternativo: rodar à mão

### Pré-requisitos

Uma máquina com memória para o ambiente completo do `verify.sh` (a mesma composição que o job `smoke` da CI sobe), Docker, Git Bash (no Windows), Java 21, Node 24 e as dependências do `apps/web` instaladas (`corepack pnpm@10.18.3 --dir apps/web install --frozen-lockfile`). O próprio `run-captures.sh` instala os três navegadores do Playwright (`playwright install --with-deps chromium firefox webkit`).

### Rodar as capturas

Da raiz do repositório, num commit com a CI verde (por exemplo, `43aa917`):

```bash
bash apps/web/e2e-captures/run-captures.sh
```

O script instala os navegadores e roda uma **cópia temporária** do `scripts/verify.sh` (o arquivo não muda) com um passo a mais, logo depois dos specs de ponta a ponta. É exatamente o que o workflow `captures` faz no GitHub:

1. sobe o ambiente como o `verify.sh` (`docker compose -f docker-compose.yml -f infra/docker-compose.test.yml -f infra/docker-compose.real.yml up -d --build`), com os segredos efêmeros, as carteiras descartáveis e os códigos de convite gerados pelo `SmokeWalletTool`;
2. espera os serviços saudáveis, a primeira coleta da fonte simulada e os jobs de retenção;
3. roda os mesmos specs de ponta a ponta do `verify.sh`, que deixam a conta do smoke com bots, a carteira do bot com ordens REAL, um pedido de titular e um usuário REAL para as telas de detalhe;
4. roda esta suíte com as mesmas variáveis do smoke:

   ```bash
   SMOKE_WALLET_FILE="$KEY_FILE" SMOKE_ADMIN_WALLET_FILE="$ADMIN_KEY_FILE" \
     ADMIN_BASE_URL="http://localhost:3001" WEB_BASE_URL="http://localhost:3000" \
     corepack pnpm@10.18.3 --dir apps/web exec playwright test -c e2e-captures/playwright.config.ts
   ```

   O Playwright roda os projetos `chromium`, `firefox` e `webkit`, um depois do outro, num único worker;

5. confere os logs e derruba o ambiente, apagando as chaves, como o `verify.sh` sempre faz;
6. se algum teste de captura falhou, sai com código diferente de zero **depois** do passo 5, com as capturas já salvas.

Se um spec de ponta a ponta falhar, o script para antes das capturas, como o `verify.sh` pararia. Nesse caso, confira se o commit tem a CI verde e rode de novo. O relatório HTML das capturas fica em `apps/web/test-results/captures-report/` e os traces das falhas em `apps/web/test-results/e2e-captures/`.

Para rodar só a suíte contra um ambiente que já está de pé (por exemplo, com outra pessoa subindo o ambiente à mão), basta o comando do item 4, de dentro da raiz, com as quatro variáveis apontando para os arquivos de chave e os endereços desse ambiente. Sem `SMOKE_ADMIN_WALLET_FILE` e `ADMIN_BASE_URL`, as capturas do admin são puladas com o motivo.

## Onde ficam os PNG

Em `aidlc/spaces/default/intents/261206-frontend-redesign/construction/<unit>/code-generation/screenshots/<motor>/`, com o nome `<tela>-<largura>.png`, onde `<motor>` é `chromium`, `firefox` ou `webkit`:

| Unit | Pasta                   | Capturas                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| ---- | ----------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| U1   | `u1-web-foundation`     | `W01-entrar`, `W02-painel`, `W03-scanner`, `W02-painel-menu` (só 360), `W03-scanner-unknown`, `W03-scanner-vazio`, `W03-scanner-erro`                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| U2   | `u2-web-paper-screens`  | `W04-bots`, `W05-bots-novo`, `W06-assistente` (primeiro rascunho do painel), `W07-bot` (primeiro bot da lista), `W08-pnl`, `W09-conta`, `W10-convite`, `W11-convite-codigo` (código inválido), `W12-novo-aceite`, `W13-termos`, `W14-privacidade`                                                                                                                                                                                                                                                                                                                                                                                                                                                            |
| U3   | `u3-web-real-screens`   | `W15-real`, `W16-real-ativacao`, `W17-real-carteira`, `W18-real-deposito-saque`, `W19-real-modo`, `W20-real-ordens` e, de novo, `W02-painel`, `W03-scanner`, `W04-bots`, `W09-conta`                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| U4   | `u4-admin`              | `A01-estado`, `A01-estado-menu` (só 360), `A02-convites` a `A17-privacidade`, `A02-convites-emitir` (o diálogo de emissão com um e-mail inventado, intent `261229-cadastro-usuario`, U2), com `A09-pedido` e `A11-real-usuario` pelo primeiro item da lista, e `A18-lista-de-espera` (intent `261221-site-comercial`, U3), com o pedido que o spec `site-waitlist` deixa na lista; e `A19-usuarios` a `A26-usuarios-corrigido` (intent `261229-cadastro-usuario`, U6): a tela "Usuários", os estados e a correção, com respostas simuladas (`care-answers.ts`); e `A27-usuarios-bloquear`, `A28-usuarios-bloqueado` e `A29-usuarios-desbloquear` (U7 do mesmo intent): o bloqueio da conta; nada chega à API |
| U5   | `u5-exits-only-screens` | `W21-cadastro-pendente`, `W22-cadastro-recusado`, `W23-bots-so-saidas`, `W24-bot-so-saidas`, `W25-saque-so-saidas`, `W26-ordens-so-saidas` e `W27-conta-so-pedidos` (intent `261229-cadastro-usuario`, U5): as telas de quem só pode sair, com respostas simuladas da API (`exits-answers.ts`); a conta do smoke continua com o cadastro. `W33-conta-bloqueada` (U7 do mesmo intent): a página da conta bloqueada, do mesmo jeito                                                                                                                                                                                                                                                                            |
| U6   | `u6-registration-care`  | `W28-conta-cadastro`, `W29-conta-cadastro-alterar`, `W30-conta-cadastro-salvo`, `W31-conta-cadastro-mudou` e `W32-conta-cadastro-falhou` (intent `261229-cadastro-usuario`, U6): o cadastro na tela Conta, com respostas simuladas (`care-answers.ts`); o cadastro da conta do smoke não muda                                                                                                                                                                                                                                                                                                                                                                                                                |

Cada pasta de motor recebe também um `captures.json` com a lista de arquivos (a rota pedida, a rota em que a página parou, por exemplo `/real/ativacao` que vai para `/real` com a carteira ativa, e, em 360 px, o `overflowPx` medido: 0 ou menos é sem rolagem lateral) e a lista de capturas puladas ou de telas que não ficaram prontas, com o motivo. Um run novo apaga os PNG do run anterior na pasta do motor antes de gravar, para que uma imagem antiga nunca pareça atual.

## Conferência nos navegadores

As colunas **Firefox (CI)** e **Safari — WebKit (CI)** do `manual-check.md` são preenchidas a partir do run do workflow `captures` (resultado dos testes de cada motor e as capturas de `screenshots/firefox/` e `screenshots/webkit/`). É evidência no nível do motor, em Linux; não substitui um aparelho.

A lista do que conferir em cada tela está no `code-summary.md` de cada Unit, em `aidlc/spaces/default/intents/261206-frontend-redesign/construction/<unit>/code-generation/code-summary.md`:

- U1: seção 7 ("Evidências do ponto de controle");
- U2, U3 e U4: seção 9 ("Evidências do ponto de controle").

O Chrome do Android e o Safari do iPhone continuam com o fundador, num aparelho de verdade, depois que o app estiver publicado na AWS. Registre o resultado em `aidlc/spaces/default/intents/261206-frontend-redesign/construction/build-and-test/manual-check.md` (uma tabela por Unit; marque `ok` ou descreva o problema em "Observações").

## Depois

Com as capturas e o `manual-check.md` preenchidos, as linhas `Deferred` de `AC5.1.8`, `AC5.2.1`, `AC5.2.3`, `NFR8.x`, `BR1.24`, `BR2.19`, `BR3.15` e `BR4.20` nos `traceability.json` das Units passam a `OK`, e o sensor de rastreabilidade do Build and Test deve chegar a 86 de 86.
