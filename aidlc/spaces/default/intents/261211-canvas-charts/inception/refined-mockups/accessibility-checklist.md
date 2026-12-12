# Lista de acessibilidade — Gráficos do canvas

Base:
- `mockups.md` e `interaction-spec.md`;
- `inception/requirements-analysis/requirements.md` (NFR9, NFR10, NFR11);
- `project.md`: no beta, a acessibilidade básica é teclado, foco visível, rótulos visíveis, contraste legível e cor sempre acompanhada de texto ou ícone, e o WCAG 2.1 AA completo vale antes do público;
- `team.md`: o contraste nos dois temas.

| # | Critério | Onde | Como se confere |
|---|---|---|---|
| A1 | Cada gráfico tem `role="img"` e um nome com o período, ou o token e a janela, e a direção | M1, M3 | Jest |
| A2 | Sem dado suficiente, o nome termina em "sem dados suficientes" | M1, M3 | Jest |
| A3 | A tendência é `aria-hidden`, com a direção em texto `sr-only`, e a célula nunca fica vazia para o leitor | M2 | Jest |
| A4 | A variação de 24 h tem o sinal escrito além da cor | M2 | Jest |
| A5 | Os botões de período ficam em `role="group"` com rótulo e usam `aria-pressed`. São alcançáveis por Tab e acionáveis por Enter ou Espaço | M1, M3 | Jest e spec da fatia |
| A6 | O anel de foco está visível nos dois temas | M1, M3 | testes de contraste (3:1) |
| A7 | Texto com contraste de pelo menos 4,5:1, e linha, linha do zero, tendência e anel com pelo menos 3:1 contra o fundo do cartão, nos dois temas. A grade em `--divider` é decorativa e fica fora deste critério | todos | testes de contraste do tema |
| A8 | A cor nunca é o único sinal: o `unknown` tem texto, a direção tem texto e a variação tem sinal | todos | revisão e Jest |
| A9 | O selo `unknown`, o "histórico desde", a legenda "horas sem dado no período" e as mensagens de estado são texto fora do SVG | M1, M3 | Jest |
| A10 | Em 360 px a página não rola para o lado, e as colunas novas rolam no `TableScroll` | M1, M2, M3 | spec de ponta a ponta (largura de 360 px) |
| A11 | Nenhuma violação de CSP e nenhum `style` | todos | spec da fatia, ESLint (`react/forbid-dom-props`) |
| A12 | O foco do detalhe e o Esc continuam como hoje | M3 | testes atuais do scanner |
| A13 | A área de toque dos botões tem pelo menos 44×44 px | M1, M3 | revisão nas capturas |

## Fora do beta

- Uma tabela alternativa com os valores de cada ponto, para leitor de tela, fica para o WCAG 2.1 AA completo antes da abertura ao público.
- No beta, a forma é decorativa diante do nome acessível com a direção e do número ao lado [Q2].

## Assumptions & Open Questions

None.
