# RAID — Reestilização v2

Base: `feasibility-assessment.md`, `constraint-register.md` e `feasibility-questions.md` (Q1 a Q7).

## Riscos

| ID | Risco | Prob. | Impacto | Mitigação |
|---|---|---|---|---|
| R-01 | Uma cor do canvas não passa no contraste (4,5:1 no texto, 3:1 em borda e anel) num dos temas | média | médio | o teste de contraste lê as duas paletas antes de qualquer tela mudar; a cor reprovada é ajustada no tema e o ajuste vai ao fundador (C-08, C-16) |
| R-02 | O script do tema é bloqueado pela CSP ou a página pisca o tema claro antes do escuro | média | médio | script com o nonce da requisição; spec que escuta violações de CSP e confere o tema já aplicado na primeira pintura (C-03) |
| R-03 | Um spec de ponta a ponta ou teste Jest lê o texto de um selo com símbolo | alta | baixo | conferir cada selo antes de tirar o símbolo; onde algum teste lê, o texto fica e o caso vai para a lista do fundador (Q5, C-13) |
| R-04 | Um componente do Radix (Select, Dialog, Sheet) não acompanha o tema escuro ou injeta estilo fora do tema | baixa | médio | os componentes já leem as variáveis do tema; capturas dos dois temas nos três navegadores (C-18) |
| R-05 | O run do `captures` nos dois temas passa do tempo limite do job ou da cota | média | baixo | dividir o run por tema se passar do limite; um run por parte (Q7, C-18) |
| R-06 | Uma tela fora do canvas fica com aparência quebrada no tema novo | média | médio | revisão do fundador sobre as capturas de todas as telas (C-14, C-20) |

## Premissas

| ID | Premissa | Origem |
|---|---|---|
| A-01 | As telas de hoje usam só as cores do tema, então trocar o arquivo de tema muda todas elas | intent `261206-frontend-redesign` (regra "Tema num lugar só" do `team.md`) |
| A-02 | O `x-nonce` que o middleware já repassa serve para o script do tema, como serve para o `<style>` do Radix | `team.md` Walking Skeleton (fatia do intent `261206-frontend-redesign`) |

## Problemas

Nenhum aberto agora. Os defeitos abertos do intent anterior (D-U1-1 e D-BT-1, instáveis) continuam registrados nele e podem aparecer na CI.

## Dependências

| ID | Dependência | Situação |
|---|---|---|
| D-01 | O canvas e o documento de decisões, como referência visual | prontos (`docs/design/reestilizacao-v2/`) |
| D-02 | O fundador para revisar as capturas no fim de cada parte e decidir a lista de selos com símbolo | a cada parte (C-20, C-13) |
| D-03 | A publicação na AWS espera o fim deste intent | Q6 |
