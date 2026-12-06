# Practices Discovery — Perguntas

Base: o rascunho em `team-practices.md`, `discovered-rules.md` e `evidence.md` desta pasta, as práticas afirmadas em `aidlc/spaces/default/memory/team.md` e a leitura do código em `aidlc/spaces/default/codekb/eureka-trader-ai/`.

As práticas de hoje continuam. Estas perguntas tratam só do que o novo visual precisa decidir.

## Q1. [Segurança] Um teste de segurança dos dois apps (`features/real/real-lint.test.ts`) aceita só as 7 dependências de hoje. Os pacotes do shadcn/ui (Radix, lucide-react, clsx, tailwind-merge, class-variance-authority) quebram esse teste. O que fazer?

A. Ampliar a lista fechada com os nomes exatos desses pacotes de interface e manter a proibição do SDK Solana e de qualquer biblioteca de transação, com esta decisão registrada (Recommended)
B. Trocar a lista fechada por uma lista de pacotes proibidos
C. Não usar o Radix e escrever os componentes à mão com Tailwind
X. Other (please specify)

[Answer]: A

## Q2. [Qualidade] Seis specs escolhem opções em `<select>` nativo, e o Select do Radix não é um `<select>`. Como ficam esses campos?

A. `<select>` nativo com o visual do Tailwind onde um spec ou teste dirige o campo; o Select do Radix só onde nenhum teste o usa (Recommended)
B. Select do Radix em todos os campos, mudando os specs
X. Other (please specify)

[Answer]: A

## Q3. [Qualidade] Dois specs procuram a dica (`role="tooltip"`) dentro da célula de valor do scanner, mas a dica do Radix abre fora da célula. Como fica?

A. Manter a dica própria dentro da célula, com o visual novo, e usar o Tooltip do Radix só nas dicas que nenhum spec lê (como o ícone de cobertura, que então prova a CSP) (Recommended)
B. Tooltip do Radix sempre montado e sem portal
X. Other (please specify)

[Answer]: A

## Q4. [Qualidade] Alguns specs marcam rádios e caixas de seleção com `check()`. Como ficam?

A. `<input>` nativo com o visual do Tailwind onde um spec dirige o campo; Radix só nos demais (Recommended)
B. Radix em tudo, mudando os specs
X. Other (please specify)

[Answer]: A

## Q5. [Qualidade] Na tela de estado do sistema do admin, um spec confere o atributo `data-state`, que o Radix também escreve. Como evitar o conflito?

A. Esse elemento nunca vira componente do Radix, e um teste Jest confere o atributo (Recommended)
B. Renomear o atributo e mudar o spec
X. Other (please specify)

[Answer]: A

## Q6. [Qualidade] Alguns testes Jest leem a marcação (classes, estrutura). O que pode mudar neles?

A. Os specs de ponta a ponta não mudam. Um teste Jest pode ser ajustado só quando a marcação muda, conferindo o mesmo comportamento, sem baixar a cobertura e com o ajuste listado no resumo da Unit (Recommended)
B. Nenhum teste Jest muda
X. Other (please specify)

[Answer]: A

## Q7. [Arquitetura] Hoje o tema está duplicado, em `tokens.ts` e no CSS de cada app. Onde ele fica?

A. Num único arquivo de variáveis CSS, igual nos dois apps e lido pelos testes de contraste; o `tokens.ts` sai (Recommended)
B. `tokens.ts` como fonte, com um teste que confere o CSS
X. Other (please specify)

[Answer]: A

## Q8. [Entrega] Construir primeiro uma fatia fina de ponta a ponta? Um esqueleto que anda é uma versão mínima que roda de ponta a ponta, feita primeiro para provar que as peças se conectam antes do resto.

A. Sim: a parte B1 (tema, layout com navegação, componentes e as telas entrar, painel e scanner), com um spec novo que abre o Select, a dica e um diálogo e falha em qualquer violação da CSP; você acrescenta esse spec ao `verify.sh` (Recommended)
B. Sim, a B1, com a CSP conferida à mão no navegador
C. Não
X. Other (please specify)

[Answer]: A

## Q9. [Código] Proibir estilo inline (`style`) pelo ESLint nos dois apps?

A. Sim: as regras `react/forbid-dom-props` e `react/forbid-component-props` proíbem a propriedade `style` (Recommended)
B. Não; basta a revisão e o spec da CSP
X. Other (please specify)

[Answer]: A

## Q10. [Segurança] Gravar como regra firme do projeto que a CSP do `apps/web` só é afrouxada com uma decisão registrada sua?

A. Sim, gravar no `project.md` como regra "NEVER" (Recommended)
B. Não; fica só no registro de restrições deste trabalho
X. Other (please specify)

[Answer]: A

## Q11. [Entrega] O jeito de trabalhar (commits em `main`, CI, segredos) e a implantação mudam com este trabalho?

A. Não mudam; ficam como estão (Recommended)
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
