# Especificação de interação

Entradas: `ideation/rough-mockups/wireframes.md`, `ideation/rough-mockups/user-flow.md`, `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md` e `inception/practices-discovery/team-practices.md`. Formato de componente do guia de especificação de componentes do design. As interações de hoje continuam; muda o visual.

## Componente: Botão e link com aparência de botão

- **Propósito**: ação principal, secundária ou discreta.
- **Variantes**: principal (destaque, 700), secundário (borda, 600), discreto (transparente, cor de apoio); alturas 40, 44, 48 e 52 px.
- **Estados**: normal, hover, foco visível (anel de 2 px), pressionado, desligado (opacidade e cursor), carregando (texto do catálogo).
- **Comportamento**: um `<Link>` com aparência de botão nunca é sublinhado; Enter e Espaço ativam o botão; o link ativa com Enter.
- **Acessibilidade**: nome acessível pelo texto; ícone com `aria-hidden`.

## Componente: Link de texto

- **Estados**: normal (cor de link, sublinhado), hover (cor de link mais escura no claro), foco visível.
- **Acessibilidade**: contraste de 4,5:1 nos dois temas.

## Componente: Segmentado (períodos, 1D/7D/30D, 5m/1h/4h/1D, abas de ordens)

- **Comportamento**: um item ativo por vez, com fundo de superfície e a sombra do segmento; setas mudam o item nas abas (`tablist`); nos períodos, botões com `aria-pressed`.
- **Estados**: ativo, normal, hover, foco visível, desligado.

## Componente: Caixa "Comparar com o período anterior"

- **Comportamento**: caixa nativa; marcada, mostra o valor anterior abaixo de cada número; em 30 dias e Tudo fica desligada, com o texto de apoio "A comparação vale só para Hoje e 7 dias.".
- **Estados**: desmarcada, marcada, desligada, carregando o anterior, anterior "desconhecido".
- **Acessibilidade**: rótulo visível; o texto de apoio ligado por `aria-describedby`.

## Componente: Opção em cartão (novo bot, modo do REAL)

- **Comportamento**: rádio nativo dentro de um cartão; o cartão inteiro escolhe a opção; a marcada tem fundo e borda próprios.
- **Acessibilidade**: `fieldset` com `legend`; setas mudam a opção.

## Componente: Diálogo

- **Comportamento**: abre centralizado, com a sobreposição do tema; Esc fecha; o foco vai para o primeiro controle e volta ao botão que abriu; botões à direita (secundário e principal).
- **Visual**: raio 24, 28 px, sombra do diálogo, título 20/700.
- **Acessibilidade**: nome acessível pelo título; o `<style>` do Radix leva o nonce da requisição.

## Componente: Etapas (novo bot, ativação do REAL)

- **Comportamento**: pílulas numeradas; a atual tem `aria-current="step"`; as concluídas mostram o estado de sucesso.

## Componente: Topo

- **Comportamento**: "Tema escuro" troca o tema e guarda a escolha no aparelho; "Enviar feedback" abre o formulário de hoje; "Sair" encerra a sessão; a carteira é só informação. No scanner, só "Tema escuro" e a carteira.

## Tabelas largas em 360 px

- Rolam dentro da própria região (`role="region"`, `aria-label` e `tabIndex=0`); a página nunca rola para o lado.

## Assumptions & Open Questions

None.
