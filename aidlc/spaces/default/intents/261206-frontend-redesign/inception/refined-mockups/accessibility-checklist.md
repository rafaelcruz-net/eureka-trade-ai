# Lista de acessibilidade — Novo visual do frontend

Base: `inception/requirements-analysis/requirements.md` (NFR5, NFR6, NFR7), `inception/user-stories/stories.md` (US5.1), `mockups.md`, `interaction-spec.md`, `design-system-mapping.md` e `aidlc/spaces/default/memory/project.md` (Corrections: acessibilidade básica do beta).

Alvo: a acessibilidade básica do beta, medida em teste. O WCAG 2.1 AA completo fica para antes da abertura ao público (NFR5).

| # | Critério | Alvo | Como é verificado | Quando |
|---|---|---|---|---|
| AX-1 | Contraste de texto | 4,5:1 ou mais em todos os pares de texto e fundo do tema; os valores calculados vão de 5,76 a 15,77 | teste de contraste lendo o arquivo de tema | toda mudança (Jest) |
| AX-2 | Contraste de componentes | 3:1 ou mais em bordas de campo (`--input` com 3,29 no pior fundo) e no anel de foco (11,06 ou mais) | o mesmo teste de contraste | toda mudança (Jest) |
| AX-3 | Foco visível | anel de 2 px em `--ring` em todo elemento interativo | teste Jest dos componentes base e o spec de teclado de hoje | toda mudança |
| AX-4 | Teclado | toda ação alcançável só pelo teclado; ordem do foco igual à visual | specs de teclado de hoje e o spec da CSP da B1 (abre e fecha o diálogo pelo teclado) | fim de cada parte |
| AX-5 | Foco preso e devolvido | diálogos e painel prendem o foco e o devolvem ao botão de origem | testes Jest dos diálogos de hoje sobre os componentes base reescritos | toda mudança |
| AX-6 | Rótulos visíveis | todo campo com `<label>` visível; ajuda ligada por `aria-describedby` | testes de componentes de hoje (`getByLabelText`) | toda mudança |
| AX-7 | Cor não é o único sinal | ganho e perda com sinal e texto; REAL e `unknown` com texto e ícone | revisão das capturas no ponto de controle e testes dos componentes `Badge` | fim de cada parte |
| AX-8 | Estrutura | um `h1` por tela, `h2` e `h3` em ordem; regiões `nav`, `main` e `footer`; "Pular para o conteúdo" como primeiro foco | specs de hoje e a nota por tela dos esboços | fim de cada parte |
| AX-9 | Movimento reduzido | nenhuma transição com `prefers-reduced-motion: reduce` | spec da B1 com `emulateMedia({ reducedMotion: 'reduce' })` | fim de cada parte |
| AX-10 | 360 px | nenhuma rolagem lateral; tabelas rolam dentro do `TableScroll` (`role="region"`, `aria-label`, `tabIndex=0`) | spec de largura de hoje, estendido às telas da parte | fim de cada parte |
| AX-11 | Alvo de toque | controles com pelo menos 40 px de altura abaixo de 768 px | conferência à mão no celular (Q4) | fim de cada parte |
| AX-12 | Ícones decorativos | ícones ao lado de texto com `aria-hidden`; ícone sozinho com rótulo do catálogo | revisão do código e testes dos componentes | toda mudança |
| AX-13 | Leitor de tela | estados de carregando, erro e vazio anunciados; dica do scanner ligada por `aria-describedby` | testes de componentes e conferência à mão com o leitor de tela do sistema numa tela por parte | fim de cada parte |

## Fora deste alvo (antes da abertura ao público)

- Auditoria completa do WCAG 2.1 AA com ferramenta automática e teste com pessoas usuárias de leitor de tela.
- Tema claro.
