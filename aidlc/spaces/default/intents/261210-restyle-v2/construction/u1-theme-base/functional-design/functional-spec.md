# Especificação funcional — U1 `u1-theme-base`

Base: `inception/units-generation/unit-of-work.md` (U1) e `unit-of-work-story-map.md`, `inception/user-stories/stories.md` (US1.1 a US1.7), `inception/requirements-analysis/requirements.md`, `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md` (C1 a C3), `inception/refined-mockups/interaction-spec.md`, `functional-design-questions.md` (Q1 a Q4) e `rules.md` desta pasta.

A U1 implementa US1.1 a US1.7 no `apps/web`: a base do tema (paletas, script, botão, fontes, selo, kit e moldura) e as telas entrar, painel e scanner. É a fatia do esqueleto. Esta página é a fonte dos fluxos e das transições de estado; as regras estão em `rules.md`.

## Entidades da Unit

A U1 não tem entidade de domínio nem dado no servidor. As três entidades do desenho do domínio aparecem aqui como estruturas de interface:

```mermaid
erDiagram
  Palette ||--o{ BadgeVariant : "fornece os pares de cor"
  ThemePreference }o--|| Palette : "aponta para"
  Palette {
    string name "light ou dark"
    string colorScheme
  }
  ThemePreference {
    string storageKey "memetrade.theme"
    string value "light ou dark"
  }
  BadgeVariant {
    string variant "paper, real, success, warning, error, neutral"
    string size "default ou highlight"
  }
```

Em texto: cada escolha guardada aponta para uma das duas paletas; cada paleta fornece os pares de cor das seis variantes do selo.

## Estados do tema

| Estado atual | Evento | Condição | Próximo estado | Ações |
|---|---|---|---|---|
| (carga) | script do `<head>` roda | valor guardado é `dark` e há nonce | Escuro | classe `dark` no `<html>` antes da pintura |
| (carga) | script do `<head>` roda | valor ausente, inválido, ilegível, armazenamento bloqueado, ou sem nonce | Claro | nada no `<html>` |
| Claro | ativar "Tema escuro" | — | Escuro | aplica `dark`; `aria-pressed="true"`; grava `dark` (falha ao gravar não impede a troca) |
| Escuro | ativar "Tema escuro" | — | Claro | tira `dark`; `aria-pressed="false"`; grava `light` |
| qualquer | escolha mudada em outra aba | — | o mesmo | nada até a próxima carga (BR2.3) |

Todo estado é alcançável a partir da carga; nenhum é final.

## Fluxos

### F1 — Primeira visita (US1.1)

1. A pessoa abre qualquer tela do `apps/web` sem nada guardado.
2. O script do `<head>` lê a chave, não acha `dark` e não põe nada no `<html>`.
3. A página pinta na paleta clara; o botão "Tema escuro" mostra `aria-pressed="false"`.

Erros: nenhum visível; qualquer falha de leitura cai no claro (BR3.2).

### F2 — Trocar o tema (US1.2)

1. A pessoa ativa "Tema escuro" pelo mouse ou pelo teclado.
2. `useTheme().toggle` aplica a classe no `<html>`, sem animação, e atualiza `aria-pressed`.
3. `saveTheme` grava a escolha; se falhar, a troca continua valendo na página atual.
4. O foco continua no botão.

### F3 — Recarregar com o escuro guardado (US1.3)

1. A pessoa recarrega ou navega para outra página.
2. O script do `<head>`, com o nonce, lê `dark` e põe a classe no `<html>` antes da primeira pintura.
3. A página pinta já escura; o React hidrata sem aviso (`suppressHydrationWarning` no `<html>`).
4. O navegador não registra violação de CSP.

Erro: sem `x-nonce` na requisição, o script não é emitido e a página fica clara (BR3.4).

### F4 — Ler as telas da fatia (US1.4, US1.5, US1.6)

1. Entrar (W1): cartão central com a marca, o botão "Tema escuro" no cabeçalho, "Conectar Phantom".
2. Painel (W2) e scanner (W3): moldura com menu de 232 px a partir de 1280 px, topo com h1 e selo do modo, cartões e tabela do scanner em `TableScroll`.
3. Valores ausentes aparecem como `unknown` no selo `neutral`; variações com ▲ ou ▼ e sinal.
4. Abaixo de 1280 px: menu em painel e aviso "feita para computador".

Estados: carregando, vazio, erro e não encontrado no guia de estilo, com texto e `data-testid` de hoje (BR6.4).

### F5 — Revisar a parte (US1.7)

1. O fundador acrescenta o spec novo ao `verify.sh` e sobe o `timeout-minutes` do `captures.yml` para 180.
2. O ponto de controle roda `bash scripts/verify-checkpoint.sh`.
3. O fundador dispara o `captures`; a suíte fotografa as telas nos dois temas, em 1280 e 360 px, nos três motores.
4. O fundador aprova ou devolve telas; a aprovação fecha a U1.

## Resumo das regras

Derivado de `rules.md` (a fonte é o bloco yaml de lá):

| Grupo | O que garante |
|---|---|
| BR1 | claro por padrão, paletas com as mesmas variáveis, contraste nas duas, cor só do tema |
| BR2 | botão que alterna com `aria-pressed`, escolha só no `ThemeRuntime`, outra aba na próxima carga |
| BR3 | primeira pintura certa, queda no claro em qualquer falha, nonce e teste de guarda, CSP e pacotes intactos |
| BR4 | Plus Jakarta Sans, selo de seis variantes sem hex nem ícone, textos lidos por spec intactos |
| BR5 | moldura do canvas, painel abaixo de 1280 px, kit sem estilo inline, foco visível |
| BR6 | W1 a W3 no canvas, specs verdes sem mudança, `unknown` nunca zero, estados distintos, 360 px |
| BR7 | capturas nos dois temas e aprovação do fundador como critério de saída |

## Assumptions & Open Questions

None.
