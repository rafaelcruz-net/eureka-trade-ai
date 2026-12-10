# Desenho não funcional — U1 `u1-theme-base` — Perguntas

Base: `construction/u1-theme-base/nfr-requirements/performance-requirements.md`, `security-requirements.md` e `tech-stack-decisions.md` (com a revisão), `construction/u1-theme-base/functional-design/functional-spec.md`, `inception/contract-design/contract-summary.md` e o código de hoje (`apps/web/src/app/theme.test.ts`, que compara o `theme.css` dos dois apps).

## Q1. [Paridade] Hoje o `theme.test.ts` do web confere que o `theme.css` do web e o do admin são iguais. Se a U1 mudar só o web, esse teste falha até a U4. Como a U1 mantém o teste verde sem afrouxá-lo?

A. A U1 copia também o `theme.css` novo para o `apps/admin` (as duas paletas, com a cor grafite do admin nas linhas de marca), sem mexer em tela, moldura, script nem kit do admin; o admin passa a abrir no tema claro com o leiaute de hoje até a U4, e a comparação continua igual, só com a cor de marca como diferença aceita (Recomendada: o teste não é afrouxado; o admin só é usado pelo fundador, e a U4 termina o visual dele)
B. O teste passa a aceitar a diferença entre os apps até a U4, com a data de volta registrada (afrouxa um teste, o que pede sua decisão registrada)
C. A U1 leva para o admin o tema, o script, o botão e o kit, como já estava na U4
X. Other (please specify)

[Answer]: A

## Q2. [Medição] Como o spec novo confere a primeira pintura sem depender de tempo?

A. Um `addInitScript` do Playwright registra, no primeiro `DOMContentLoaded`, se o `<html>` já tem a classe `dark`; o spec lê esse registro depois da carga, sem espera por tempo; o mesmo spec escuta o evento `securitypolicyviolation` e falha em qualquer violação (Recomendada: é determinístico e não depende da velocidade da hidratação)
B. Tirar uma captura logo depois da navegação e comparar a cor do fundo
X. Other (please specify)

[Answer]: A

## Q3. [Observabilidade] O que a U1 registra?

A. Nada novo em produção: o tema é uma preferência do navegador, sem dado no servidor; o aviso de falha ao gravar a escolha só aparece no console fora de produção; uma violação de CSP continua indo para o relatório de CSP que já existe, se houver (Recomendada: nenhum dado novo sai do navegador)
B. Enviar à API um evento de troca de tema
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: a U1 copia o `theme.css` novo também para o `apps/admin` (as duas paletas, com a cor grafite nas linhas de marca), sem mexer em tela, moldura, script nem kit do admin; o admin abre no claro com o leiaute de hoje até a U4; o teste de paridade continua igual.
- Q2: o spec novo usa um `addInitScript` que registra, no primeiro `DOMContentLoaded`, se o `<html>` já tem a classe `dark`, e escuta `securitypolicyviolation`; nada depende de tempo.
- Q3: nada novo é registrado em produção; o aviso de falha ao gravar só aparece fora de produção.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
