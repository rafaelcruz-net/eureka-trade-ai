# Mapa de Componentes — Excluir bot e descoberta automática

Base: `mockups.md`, `interaction-spec.md` e `refined-mockups-questions.md` (Q1).

Decisão (Q1): as telas usam os componentes e estilos atuais dos apps (`apps/web` e `apps/admin`, CSS próprio em `globals.css`). Nenhuma biblioteca nova entra neste trabalho; o intent do visual comercial (Tailwind e shadcn/ui) troca tudo depois. Por isso, os componentes novos ficam pequenos e isolados, para a troca ser direta.

| Elemento | Componente usado | Novo ou existente |
|---|---|---|
| Etapas do assistente | assistente atual de `/bots/new` | existente |
| Grupo de rádio da seleção (C1) | campos de formulário atuais | existente, com painel novo |
| Painel do filtro (C1, C4) | `FilterSummary` | novo |
| Editor de filtros (C2) | campos numéricos atuais | existente, composição nova |
| Caixa de alerta do REAL (C3) | alerta atual (borda âmbar e ícone) | existente |
| Tabela de tokens do ciclo (C4) | tabela atual dentro de `TableScroll` | existente |
| Diálogo de exclusão (C5, C6, C9) | diálogo atual dos apps, se houver; senão `ConfirmDialog` | novo se faltar |
| Aviso "Desfazer" (C7) | `UndoToast` | novo |
| Marca "Excluído" (C8) | selo de texto atual (o mesmo de SIMULADO/REAL) | existente |
| Formulário do admin (C9) | formulário atual do `apps/admin` | existente |
| Histórico de versões (C9) | tabela atual do `apps/admin` | existente |

## Tokens visuais

- Cores, espaçamentos e tipografia: os já definidos em `globals.css` de cada app; nenhum valor novo.
- Estados de alerta: o âmbar atual para aviso e o vermelho atual para erro, sempre com texto ou ícone.

## Assumptions & Open Questions

- Se os apps não tiverem um diálogo acessível pronto, o `ConfirmDialog` é criado uma vez e usado nas três telas. [assumption]
