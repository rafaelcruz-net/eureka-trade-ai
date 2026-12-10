# Desenho dos contratos — Perguntas

Base: `inception/units-generation/unit-of-work.md` e `unit-of-work-dependency.md` (U1 a U5, todas dependendo da U1), `inception/domain-design/components.md` (ThemeTokens, ThemeRuntime, UiKit e as entidades Palette, ThemePreference e BadgeVariant), `inception/requirements-analysis/requirements.md` e `inception/refined-mockups/interaction-spec.md`.

Nenhuma Unit expõe nem muda API: as rotas e os contratos `openapi-guest.yaml` e `openapi-admin.yaml` continuam iguais (C-15). Os contratos deste intent são de código, entre a U1 e as Units que usam o que ela cria: as variáveis do tema, o seletor do tema escuro, a escolha guardada e as variantes do selo.

## Q1. [Contrato] Como o tema escuro é ativado no `<html>`?

A. Pela classe `dark` no `<html>`, com o `@custom-variant dark` do Tailwind v4 apontando para ela (Recomendada: é o padrão do shadcn/ui, então as classes `dark:` dos componentes copiados funcionam sem adaptação)
B. Por um atributo `data-theme="dark"` no `<html>`
X. Other (please specify)

[Answer]: A

## Q2. [Contrato] Qual a chave e quais os valores da escolha guardada no navegador?

A. Chave `memetrade.theme`, valores `light` e `dark`; qualquer outro valor, ou a ausência da chave, vale como `light` (Recomendada: um prefixo do produto evita colisão com outras chaves; dois valores bastam, porque não seguimos a preferência do sistema)
B. Chave `theme`, valores `light`, `dark` e `system`
X. Other (please specify)

[Answer]: A

## Q3. [Mudança] Como mudar um contrato do tema depois de aprovado?

A. Os contratos são internos e mudam junto nos dois apps, no mesmo commit, com os testes de paridade, de contraste e de guarda verdes; renomear ou remover uma variável do tema é mudança que quebra e exige atualizar todas as Units que a usam no mesmo commit; acrescentar uma variável é seguro (Recomendada: não há consumidor externo, e os testes de paridade já pegam uma cópia esquecida)
B. Versionar o arquivo de tema e manter as duas versões por um tempo
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Nenhuma API muda: `openapi-guest.yaml` e `openapi-admin.yaml` continuam iguais; os contratos são de código, da U1 para U2 a U5.
- Q1: o tema escuro é ativado pela classe `dark` no `<html>`, com o `@custom-variant dark` do Tailwind v4.
- Q2: a escolha fica na chave `memetrade.theme`, com os valores `light` e `dark`; qualquer outro valor, ou a ausência, vale `light`.
- Q3: os contratos mudam juntos nos dois apps, no mesmo commit, com os testes de paridade, contraste e guarda verdes; acrescentar é seguro, renomear ou remover quebra.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
