# Checklist de Acessibilidade — Excluir bot e descoberta automática

Base: `mockups.md`, `interaction-spec.md`, `requirements.md` (NFR6) e a regra do projeto para o beta: navegação por teclado, foco visível, rótulos visíveis, contraste legível no tema escuro e cor sempre com texto ou ícone. O WCAG 2.1 AA completo é exigido só antes de abrir ao público.

| # | Item | Telas | Como conferir |
|---|---|---|---|
| A1 | Todo controle é alcançável e usável só pelo teclado | M1 a M9 | Percorrer com Tab, Shift+Tab, setas, Enter e Esc |
| A2 | Foco visível em todos os controles | M1 a M9 | Inspeção visual no tema escuro |
| A3 | Todo campo tem rótulo visível | M1, M2, M3, M9 | Inspeção; nenhum placeholder como rótulo |
| A4 | Erros de campo em texto, ligados ao campo | M2, M9 | `aria-describedby` presente; leitor de tela lê o erro |
| A5 | Diálogos modais com foco preso, foco inicial em "Cancelar", Esc fecha e foco volta ao gatilho | M5, M6, M9 | Teste com teclado e leitor de tela |
| A6 | Aviso "Desfazer" anunciado (`role="status"`), alcançável e com pausa no foco ou mouse | M7 | Teste com leitor de tela; contagem pausa |
| A7 | Estados por cor também têm texto ou ícone (SIMULADO, REAL, Excluído, alerta, erro) | M3, M4, M7, M8 | Ver em escala de cinza |
| A8 | Contraste legível no tema escuro para texto e controles | todas | Ferramenta de contraste nas cores usadas |
| A9 | Tabelas com cabeçalhos de coluna e rolagem própria em 360 px (`TableScroll`) | M4, M8, M9 | Spec de ponta a ponta em 360 px |
| A10 | A página nunca rola para o lado em 360 px | todas | Spec de ponta a ponta confere a largura |
| A11 | Botão desativado explica o motivo | M1, M3 | Leitor de tela lê o motivo |
| A12 | Mudanças de estado assíncronas anunciadas (encerrando posições, último ciclo) | M4, M6 | `aria-live="polite"` presente |
| A13 | Depois de excluir, o foco vai para "Desfazer" e, quando o aviso some, para o título da lista | M5, M7 | Teste com teclado e leitor de tela |
| A14 | Diálogo em envio não fecha com Esc nem clique fora | M5 | Teste com teclado |

## Sources

- `mockups.md` (M1 a M11) e `interaction-spec.md` (C1 a C10).
- `inception/requirements-analysis/requirements.md`, NFR6.
- `aidlc/spaces/default/memory/project.md`, correção sobre acessibilidade básica do beta.

## Assumptions & Open Questions

None.
