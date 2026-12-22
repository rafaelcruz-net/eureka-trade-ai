# Descoberta de práticas — perguntas

Intent `261221-site-comercial`. As práticas afirmadas em `team.md` continuam valendo; estas perguntas cobrem só o que o rascunho e as evidências não resolvem (ver `evidence.md`). A primeira opção de cada pergunta é a recomendada.

## Way of Working

### Q1. Onde fica o site e como ele entra na CI?
A. (Recomendado) Pasta `apps/site/`, com pnpm e lockfile próprios (sem workspace) e o Node 24 fixado; um job `site` novo no `ci` (lint, formatação, tipos, Jest com piso de 80%, build estático e a guarda da CSP); o `pnpm audit` do site no `security`; a entrada npm de `/apps/site` no Dependabot com a espera de 5 dias. O AI-DLC entrega os três textos prontos na B1 e o responsável os aplica antes do ponto de controle do esqueleto.
B. Mesma pasta, mas os passos do site entram no job `frontend` que já existe.
C. O AI-DLC pode editar o `dependabot.yml` diretamente; só os workflows ficam com o responsável.
X. Other (please specify)

[Answer]: A

### Q2. O tema, as fontes e o script do tema do site são cópias do app ou um pacote compartilhado?
A. (Recomendado) Cópias do `apps/web` (tema, fontes com a licença, script do tema, `cn()`), conferidas por um teste de paridade dentro do `apps/site`; o que o site precisar a mais vira variável nova ou arquivo só do site, e nada do `apps/web` nem do `apps/admin` muda de valor.
B. Um pacote compartilhado (workspace pnpm) usado pelos três apps.
C. Tema próprio do site, sem ligação com o app.
X. Other (please specify)

[Answer]: A

## Walking Skeleton

### Q3. Como provamos no navegador que a página e o pedido de convite funcionam juntos?
A. (Recomendado) Um spec de ponta a ponta novo em `apps/web/e2e/` (por exemplo, `site-invite-request`), rodado pelo `verify.sh`: a composição de teste ganha um serviço que serve o build do site, e o spec abre a página, confere o tema escuro na primeira pintura e nenhuma violação de CSP, envia um e-mail de teste e confere o recebido e o segundo pedido. O responsável acrescenta as linhas do `verify.sh` e da composição.
B. Playwright próprio no `apps/site`, contra uma API simulada, fora do `verify.sh`.
C. Só Jest no site e testes de integração na API, sem navegador.
X. Other (please specify)

[Answer]: A

### Q4. Fatia fina de ponta a ponta primeiro? É uma versão mínima que atravessa todas as partes, feita antes para provar que se ligam.
A. (Recomendado) Sim: a primeira parte é a B1 (página mínima com os dois temas e a CSP por hash + formulário → rota pública da API → banco, com a guarda de 90 dias), aprovada antes da política, da lista de espera, da página completa, da infraestrutura e da contagem de visitas.
B. Não: construir as partes na ordem do backlog sem um ponto de controle especial no começo.
X. Other (please specify)

[Answer]: A

## Testing Posture

### Q5. Como o site entra nas capturas comparadas com o canvas?
A. (Recomendado) A suíte `apps/web/e2e-captures/` ganha as pranchetas do site, nos dois temas, em 1280 px e 360 px, nos três motores, escolhidas pelo filtro de telas, mais a tela "Lista de espera" do admin; a comparação lado a lado vai numa tabela por prancheta no resumo da Unit; se o `captures.yml` precisar mudar, o texto pronto sai na B1.
B. Uma suíte de capturas própria no `apps/site`, com um workflow novo.
C. Sem suíte: o fundador compara à mão.
X. Other (please specify)

[Answer]: B

### Q6. As regras do pedido de convite têm os testes escritos antes do código?
A. (Recomendado) Sim, só a parte que lida com o e-mail: um pedido por e-mail, a guarda de 90 dias e o apagamento do pedido quando ele vira convite entram na "lógica de dados pessoais" (testes antes do código); o resto segue "implementar e depois testar".
B. Tudo do intent em "implementar e depois testar".
C. Tudo do intent com testes antes do código.
X. Other (please specify)

[Answer]: A

### Q7. Como garantimos que a CSP por hash nunca é afrouxada?
A. (Recomendado) Um teste sobre a saída do build falha se um script inline não tiver o hash na CSP, se a CSP tiver `'unsafe-inline'`, `'unsafe-eval'` ou origem de terceiro, se houver atributo `style`, `<style>` sem hash ou recurso de outra origem, ou se o texto do script do tema mudar; a CSP sai de um único arquivo gerado no build, usado pelo servidor local e pelo Terraform do CloudFront.
B. A CSP é escrita à mão no Terraform e conferida só na revisão.
C. Só o spec de ponta a ponta confere que não há violação de CSP.
X. Other (please specify)

[Answer]: A

### Q8. Como conferimos o WCAG 2.1 AA do site?
A. (Recomendado) O spec de ponta a ponta do site roda uma verificação automática de acessibilidade (axe, pacote só de teste, com decisão registrada do responsável), nos dois temas, e falha em qualquer violação; a rolagem lateral é conferida em 320 px e 360 px. Os outros apps continuam sem esse portão.
B. Sem verificação automática: os critérios manuais do beta.
C. Verificação automática em todos os apps.
X. Other (please specify)

[Answer]: A

### Q9. As rotas públicas novas (pedido de convite e contagem de visitas) exigem um run de carga antes de publicar a API?
A. (Recomendado) Sim: um cenário de carga novo em `scripts/load/`, com o seu teste `node:test` e o texto pronto para o `load-test.yml`, cobre as duas rotas; a publicação da API com elas só sai com um run verde desse cenário no mesmo SHA.
B. Não: o limite por IP e por e-mail basta.
C. Cenário de carga só para a contagem de visitas.
X. Other (please specify)

[Answer]: A

## Deployment

### Q10. O que este intent entrega da infraestrutura e da publicação do site?
A. (Recomendado) Nada vai ao ar: o Terraform do S3, CloudFront, certificado, DNS e redirecionamento do `www` fica escrito, com testes, `terraform validate` e Checkov rodados à mão e registrados, mais o texto pronto do workflow de publicação (OIDC restrito ao bucket e à invalidação, publicação marcada pelo SHA, volta = publicar o SHA anterior, smoke do domínio raiz). A publicação espera o advogado, a API com as rotas novas na mainnet, `ci` e `security` verdes, o `captures` aprovado e a aprovação do fundador.
B. Igual a A, mas com um `plan` do Terraform contra a conta `mainnet`, sem `apply`.
C. Fazer o `apply` do site neste intent.
X. Other (please specify)

[Answer]: A

## Code Style

### Q11. O pedido de convite manda a chave de repetição (`Idempotency-Key`) como as outras escritas da API?
A. (Recomendado) Sim: o navegador gera a chave e o CORS da rota libera esse cabeçalho; qualquer isenção do filtro (por exemplo, para a contagem de visitas) só entra com decisão registrada no desenho.
B. As duas rotas públicas ficam isentas da chave desde já.
X. Other (please specify)

[Answer]: A

### Q12. Quais restrições do site viram regras permanentes do projeto?
Candidatas: sempre apagar o pedido em 90 dias ou quando vira convite; sempre publicar o site só depois da aprovação do advogado; nunca `'unsafe-inline'` na CSP do site; nunca script, fonte, imagem ou pixel de terceiro no site; nunca cookie nem IP guardado na contagem de visitas; nunca mudar o visual do admin por efeito do site.
A. (Recomendado) As seis viram regras permanentes.
B. Só as quatro de "nunca"; os dois "sempre" ficam como práticas deste intent.
C. Nenhuma; tudo fica como prática deste intent.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Way of Working: o site fica em `apps/site/`, com pnpm e lockfile próprios e o Node 24; um job `site` novo no `ci`, o `pnpm audit` do site no `security` e a entrada no Dependabot, com os textos prontos entregues na B1 e aplicados pelo responsável [Q1]. Tema, fontes e script do tema são cópias do `apps/web` travadas por teste de paridade no `apps/site`; o `apps/web` e o `apps/admin` não mudam [Q2].
- Walking Skeleton: fatia fina primeiro, a B1 (página mínima nos dois temas com CSP por hash + formulário → rota pública → banco, com a guarda de 90 dias), aprovada antes do resto [Q4]; provada por um spec novo em `apps/web/e2e/` rodado pelo `verify.sh`, com a composição servindo o build do site; o responsável acrescenta as linhas [Q3].
- Testing Posture: capturas do site numa suíte própria no `apps/site`, com um workflow novo (texto pronto para o responsável); a tela "Lista de espera" do admin continua na suíte de hoje [Q5]. Testes antes do código só para um pedido por e-mail, a guarda de 90 dias e o apagamento ao virar convite; o resto implementa e depois testa [Q6]. Teste sobre o build guarda a CSP por hash, gerada num só arquivo usado pelo servidor local e pelo CloudFront [Q7]. axe no spec do site, nos dois temas, mais rolagem lateral em 320 e 360 px [Q8]. Cenário de carga novo para as duas rotas públicas, exigido antes de publicar a API com elas [Q9].
- Deployment: nada vai ao ar; Terraform do site escrito e testado à mão e o texto pronto do workflow de publicação; a publicação espera o advogado, a API na mainnet, `ci` e `security` verdes, as capturas aprovadas e o fundador [Q10].
- Code Style: o pedido de convite manda `Idempotency-Key` e o CORS libera o cabeçalho; isenção só com decisão registrada no desenho [Q11].
- Regras permanentes (as seis): sempre apagar o pedido em 90 dias ou ao virar convite; sempre publicar o site só após o advogado; nunca `'unsafe-inline'` na CSP do site; nunca script, fonte, imagem ou pixel de terceiro no site; nunca cookie nem IP na contagem de visitas; nunca mudar o visual do admin por efeito do site [Q12].

- Looks correct
- Request changes

[Answer]: Looks correct
