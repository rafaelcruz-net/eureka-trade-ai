# Checklist de acessibilidade

Entradas: `inception/requirements-analysis/requirements.md` (NFR3, NFR4), `inception/user-stories/stories.md`, `ideation/rough-mockups/wireframes.md`, `ideation/rough-mockups/user-flow.md` e `inception/practices-discovery/team-practices.md`. Critérios básicos do beta, conferidos em cada parte, nos dois temas.

## Por tela

- [ ] Um h1 por tela; h2 por cartão.
- [ ] Toda ação pelo teclado, na ordem da leitura.
- [ ] Foco visível em todo controle (anel de 2 px), também nos links com aparência de botão.
- [ ] Rótulo visível em todo campo; nenhum texto de interface fora do catálogo.
- [ ] Cor nunca como único sinal: selos com texto, variação com sinal e seta.
- [ ] Em 360 px, a página não rola para o lado; tabela larga rola na própria região.

## Contraste (teste de contraste, nas duas paletas)

- [ ] Texto e texto de apoio sobre fundo e superfície: 4,5:1.
- [ ] Cor de link sobre fundo e superfície: 4,5:1 (variável nova).
- [ ] Borda de campo e anel de foco: 3:1.
- [ ] Texto dos seis selos sobre o fundo deles: 4,5:1.
- [ ] Texto do aviso sobre o fundo do aviso: 4,5:1.

## Componentes

- [ ] Diálogos com nome acessível, Esc fecha e o foco volta.
- [ ] Segmentados com estado anunciado (`aria-pressed` ou `aria-selected`).
- [ ] Etapas com `aria-current`.
- [ ] Opções em cartão dentro de `fieldset` com `legend`.
- [ ] Ícones com `aria-hidden`, sempre ao lado de texto ou dentro de controle com nome.

## Assumptions & Open Questions

None.
