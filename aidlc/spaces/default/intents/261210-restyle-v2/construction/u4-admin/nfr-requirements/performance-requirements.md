# Requisitos de desempenho — U4 `u4-admin`

Base:
- `construction/u4-admin/functional-design/functional-spec.md` e `rules.md` (BR1.4, BR1.5, BR2.2, BR5.4, BR6.1);
- `inception/requirements-analysis/requirements.md` (NFR4, NFR6, NFR7, NFR12);
- `inception/contract-design/contract-summary.md` (C2: o script não pede nada à rede);
- `technology-stack.md` da base de conhecimento do código;
- `team.md`, nas seções Testing Posture e Desempenho: sem meta numérica não há portão, e uma mudança só de visual nos apps web não aciona o portão do `load-test` [Q6, 261210-restyle-v2].

A U4 troca o tema, o kit e a marcação de telas que já existem no `apps/admin` e põe um script pequeno de texto fixo no `<head>`. Ela não faz chamada nova à API e não muda o servidor. Por isso não entra nenhum portão novo de desempenho nem de carga. Nenhuma pergunta ficou aberta: as metas abaixo vêm das regras já afirmadas.

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR4.1 | Depois de escolher o tema escuro e recarregar, a primeira pintura do admin já está no escuro. O script roda no `<head>` antes do corpo, é síncrono e de texto fixo e não pede nada à rede | testes Jest do `ThemeScript` (posição no `<head>`, texto aprovado, nonce); as capturas do admin no tema escuro, conferidas pelo fundador. Não há spec de ponta a ponta de primeira pintura para o admin no `verify.sh`, e incluir um é decisão do fundador (C-19); o caso entra na lista dele |
| NFR6.1 | O Jest do `apps/admin` fica com 80% ou mais de linhas. O runtime do tema, o botão, o cabeçalho sem moldura, o mapa de estados e cada componente do kit que uma tela usa ficam cobertos, sem exclusão nova no `collectCoverageFrom` | `coverageThreshold.global.lines = 80`; na revisão do código, o diff do `apps/admin/jest.config.ts` confere que o `collectCoverageFrom` não mudou |
| NFR7.1 | Em 360 px nenhuma tela do admin (entrada, acesso restrito, A1 a A17) rola para o lado, nos dois temas. O menu vira painel, as tabelas largas rolam dentro do `TableScroll`, e os selos com texto longo quebram linha dentro da célula | tema claro: o spec `u4-admin-width` do `verify.sh`, sem mudança; tema escuro: as capturas de 360 px, conferidas pelo fundador, como item obrigatório da lista dele |
| NFR12.1 | A parte B4 termina com um run do `captures` nos dois temas, dentro do limite de 180 minutos do job. O run depende de o fundador subir antes o `timeout-minutes` do `captures.yml` de 90 para 180 (pendência dele em `team.md`) | duração do run; se passar do limite, o caso vai ao fundador |

## Assumptions & Open Questions

None.
