# Especificação de interação — Reestilização v2

Base: `mockups.md`, `refined-mockups-questions.md` (Q1 a Q4), `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md` (FR1 a FR11), `inception/practices-discovery/team-practices.md` (Code Style e Testing Posture), `ideation/rough-mockups/user-flow.md` e o canvas (`reestilizacao-v2-canvas.md`).

Formato dos componentes: `.claude/knowledge/aidlc-design-agent/component-spec-template.md`. Os breakpoints deste projeto não são os do modelo: abaixo de 1280 px fica a moldura em painel, e a partir de 1280 px o menu lateral fica fixo (Q3).

## Fluxo do tema

```
Fluxo: escolher o tema
Persona: Clara (P1) no web; Rafael (P2) no admin
Gatilho: clique ou Enter/Espaço no botão "Tema escuro"
Passos:
  1. Página no tema claro -> ativa o botão -> o seletor do tema vai para o <html>,
     a paleta escura vale na hora, aria-pressed="true", a escolha fica no localStorage
  2. Página no tema escuro -> ativa o botão -> volta ao claro, aria-pressed="false",
     a escolha "claro" fica no localStorage
  3. Recarrega ou abre outra página -> o script do <head> lê a escolha antes da
     primeira pintura -> a página já nasce no tema guardado
Resultado: o tema escolhido vale em todas as páginas deste app, neste navegador
Caminhos de erro:
  - armazenamento bloqueado ou valor ausente, inválido ou ilegível -> tema claro,
    sem mensagem (FR3.2); o botão continua trocando o tema na página atual
  - falha ao gravar a escolha (armazenamento cheio ou bloqueado) -> o tema troca
    na página atual e não é lembrado; nenhum erro na tela
```

Outra aba aberta só segue a escolha quando carrega de novo (FR2.5). A troca é imediata, sem animação de cor (Q2).

## Componentes

### Botão "Tema escuro" (`ThemeToggle`)

| Campo | Valor |
|---|---|
| Componente | `ThemeToggle`, na moldura (`components/shell` no web, `features/layout` no admin), igual nos dois apps |
| Descrição | alterna entre o tema claro e o escuro e guarda a escolha neste navegador |
| Categoria | navegação / ação |

| Estado | Descrição | Gatilho |
|---|---|---|
| padrão (claro) | botão secundário com borda, ícone da lua e o texto "Tema escuro"; `aria-pressed="false"` | carga da página no tema claro |
| pressionado (escuro) | o mesmo texto, com o fundo do chip neutro e a borda mais forte; `aria-pressed="true"` | carga no tema escuro ou clique |
| hover | o fundo do chip neutro | mouse em cima |
| foco | anel de 2 px na cor primária (grafite no admin), com 2 px de afastamento (Q4) | Tab |
| desabilitado | não existe: o botão sempre funciona | — |

| Prop | Tipo | Obrigatória | Padrão | Descrição |
|---|---|---|---|---|
| `label` | string | sim | — | o texto "Tema escuro", vindo do catálogo de mensagens (nunca escrito no componente) |

| Breakpoint | Comportamento |
|---|---|
| < 1280 px | fica no topo junto ao botão de menu, como na seção 1 de `mockups.md` |
| ≥ 1280 px | fica no topo, antes de "Enviar feedback" |

| Requisito | Implementação |
|---|---|
| Papel ARIA | `<button>` nativo com `aria-pressed` |
| Teclado | Tab para focar; Enter ou Espaço para alternar |
| Nome | o texto visível "Tema escuro"; o ícone fica com `aria-hidden` |
| Contraste | texto 4,5:1 e borda e anel 3:1 nas duas paletas |
| Leitor de tela | "Tema escuro, botão, pressionado" ou "não pressionado" |
| Foco | continua no botão depois da troca |

```
<ThemeToggle label={messages.theme.darkToggle} />
```

### Script do tema (`ThemeScript`)

| Campo | Valor |
|---|---|
| Componente | `ThemeScript`, em `src/lib/theme/ThemeScript.tsx` de cada app |
| Descrição | aplica o tema guardado no `<html>` antes da primeira pintura |
| Categoria | infraestrutura de tema (não visível) |

| Estado | Descrição | Gatilho |
|---|---|---|
| com escolha válida | põe o seletor do tema escolhido no `<html>` | carga da página |
| sem escolha, inválida ou ilegível | não põe nada; vale o claro | carga da página |
| armazenamento bloqueado | captura a falha e não põe nada; vale o claro | carga da página |

| Prop | Tipo | Obrigatória | Padrão | Descrição |
|---|---|---|---|---|
| `nonce` | string | sim | — | o nonce da requisição, lido de `x-nonce` no layout |

Regras:
- o texto do script é fixo, sem valor montado na hora;
- é o único arquivo do app com `dangerouslySetInnerHTML`, e um teste de guarda confere isso;
- não pede nada à rede.

A chave do armazenamento e os valores aceitos (por exemplo, `light` e `dark`) são fixados no desenho funcional; qualquer outro valor vale como claro.

### Selo (`Badge`)

| Campo | Valor |
|---|---|
| Componente | `Badge` (`components/ui/badge.tsx`), igual nos dois apps |
| Descrição | mostra um estado ou um modo por escrito |
| Categoria | exibição |

| Variante | Uso |
|---|---|
| `paper` | só o modo simulado (PAPER, MODO PAPER, US$) |
| `real` | só o dinheiro real (REAL, SOL) |
| `success` | algo funcionando ou terminado |
| `warning` | pede o olhar da pessoa, sem ser erro |
| `error` | algo deu errado ou passou do prazo |
| `neutral` | estados sem urgência e o dado `unknown` |

| Prop | Tipo | Obrigatória | Padrão | Descrição |
|---|---|---|---|---|
| `variant` | uma das seis acima | sim | — | a cor e o sentido |
| `size` | `default` \| `highlight` | não | `default` | `highlight` é o destaque de 16 px com raio 8 px |
| `children` | texto | sim | — | o texto do estado, vindo do catálogo de mensagens |

Acessibilidade:
- o selo é texto, sem papel ARIA próprio;
- o contraste do texto sobre o fundo é de 4,5:1 nas duas paletas;
- o selo não leva ícone, e o texto diz o estado;
- um glifo que fica (◆, ◇) continua com `aria-hidden`.

### Menu em painel e diálogos (Sheet, Dialog, AlertDialog)

Os componentes do Radix que já estão no kit continuam. Mudam só as cores (as variáveis do tema), o raio de 20 px e a sobreposição, que passa a vir do tema. Continuam:
- a captura do foco;
- o fechamento com Esc;
- a volta do foco ao gatilho;
- a trava da rolagem com o `<style>` que leva o nonce.

Nenhum spec dirige esses componentes de outro jeito.

### Controles que os testes dirigem

`<select>`, rádio e caixa de seleção que um spec ou teste Jest dirige continuam nativos, só com as classes do tema. A dica de `MarketValueCell` e de `RiskCell` continua própria (`role="tooltip"`), e o elemento `data-state` do `SystemStatusPage` do admin continua próprio (`team-practices.md`, "Controles que os testes dirigem").

## Estados de tela

Os seis estados da seção 5 de `mockups.md` seguem estas regras:
- carregando, vazio e erro são três visões diferentes;
- o erro diz o que aconteceu e o que fazer, com a ação de recuperação de hoje;
- o `unknown` nunca vira zero.

## Assumptions & Open Questions

None.
