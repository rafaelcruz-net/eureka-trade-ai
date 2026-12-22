# Mapa das histórias por Unit

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `stories.md` (estágio `user-stories/`), `mockups.md` (telas T1 a T7) e `interaction-spec.md`; `unit-of-work.md` deste estágio.

## Histórias

| Story | Unit | Directory | Telas e controles | Observação | Reached through |
|---|---|---|---|---|---|
| US1.1 | U1; U4 | u1-site-skeleton; u4-full-page | T1 | U1 faz o topo e a chamada principal; U4, as demais seções |  |
| US1.2 | U1 | u1-site-skeleton | T1, ThemeToggle | Tema na primeira pintura, nos dois temas |  |
| US1.3 | U1; U4 | u1-site-skeleton; u4-full-page | T2 | U1 nas larguras da página mínima; U4 na página completa |  |
| US1.4 | U1; U4 | u1-site-skeleton; u4-full-page | T3, SkipLink, FaqAccordion | U1 no topo e no formulário; U4 no acordeão e na prévia |  |
| US1.5 | U1; U4 | u1-site-skeleton; u4-full-page | T1 | "Entrar" no topo da U1; links legais no rodapé da U4 |  |
| US1.6 | U1; U4 | u1-site-skeleton; u4-full-page | T4 | U1 troca o formulário pela frase; U4 abre as respostas |  |
| US1.7 | U1 | u1-site-skeleton | T1 | CSP por hash e guarda do build |  |
| US2.1 | U1 | u1-site-skeleton | T5, InviteForm | Formulário e rota pública |  |
| US2.2 | U1 | u1-site-skeleton | T5 | Pedido único e resposta igual |  |
| US2.3 | U1 | u1-site-skeleton | T5 | Estados de falha e de erro de campo |  |
| US2.4 | U1; U6 | u1-site-skeleton; u6-visits-conversion | — | Limites da rota do pedido na U1; da contagem na U6 |  |
| US3.1 | U1 | u1-site-skeleton | — | Guarda de 90 dias e limpeza |  |
| US4.1 | U3 | u3-admin-waitlist | T6, WaitlistTable | Tela e rota de listagem |  |
| US4.2 | U3 | u3-admin-waitlist | T7, diálogo de convite | Emissão e apagamento na mesma transação |  |
| US4.3 | U3 | u3-admin-waitlist | T7, confirmação de apagar | Apagamento à mão e auditoria |  |
| US5.1 | U6 | u6-visits-conversion | — | Rota e chamada da contagem |  |
| US5.2 | U6 | u6-visits-conversion | T6, WaitlistSummary | Resumo no topo da lista de espera |  |
| US6.1 | U2 | u2-legal-texts | — | Texto da política e conformidade da retenção | existing: páginas públicas de Termos de uso e Política de privacidade do app |
| US6.2 | U1 | u1-site-skeleton | — | Trava da rota por configuração |  |
| US7.1 | U5 | u5-site-infra | — | Terraform e testes da IaC | interface |
| US7.2 | U5 | u5-site-infra | — | Texto pronto da publicação e rollback | interface |
| US8.1 | U1 | u1-site-skeleton | — | Textos prontos do `ci`, `security` e Dependabot |  |
| US8.2 | U1 | u1-site-skeleton | — | Suíte e texto pronto do workflow de capturas do site |  |
| US8.3 | U1; U6 | u1-site-skeleton; u6-visits-conversion | — | Cenário de carga da rota do pedido na U1; ampliado com a contagem na U6 |  |

A coluna "Reached through" diz como se chega às histórias de Units sem tela: a U2 (`spec`) pelas páginas públicas de Termos de uso e Política de privacidade do app; a U5 (`packaging`) por `interface`, porque quem a usa é o responsável, que aplica o texto pronto da publicação.

## Histórias que atravessam Units

- US1.1, US1.3, US1.4, US1.5 e US1.6: a U1 entrega a parte do esqueleto e a U4 completa a página; cada uma rastreia, no desenho funcional, os critérios da parte que constrói.
- US2.4 e US8.3: a U1 cobre a rota do pedido, e a U6 cobre a rota da contagem.

## Telas e controles

| Tela ou controle | Unit que constrói |
|---|---|
| T1 Página (topo, chamada principal) | U1 |
| T1 Página (prévia, recursos, passos, perguntas, aviso, rodapé) | U4 |
| T2 Larguras e T3 Teclado e leitor de tela | U1 e U4, cada uma na própria parte |
| T4 Sem JavaScript | U1 (formulário) e U4 (perguntas) |
| T5 Formulário e estados | U1 |
| T6 Lista de espera e resumo | U3 (tabela) e U6 (resumo) |
| T7 Diálogos de convite e de apagar | U3 |
| ThemeToggle, SkipLink, InviteForm | U1 |
| FaqAccordion, AppPreview | U4 |
| WaitlistTable e diálogos | U3 |
| WaitlistSummary | U6 |

## Ordem dentro de cada Unit

- **U1**: testes do pedido único, da guarda e da limpeza; migração `0038` e módulo `waitlist`; rota pública com a trava, o CORS e os limites; `apps/site` com o tema, as fontes, o catálogo e a página mínima; CSP por hash e guarda; formulário; spec da fatia; textos prontos e suíte de capturas.
- **U2**: versão das linhas no catálogo de retenção e o teste de conformidade; texto da política; lista do que muda para o advogado.
- **U3**: testes da emissão com apagamento; rotas do admin e contrato; tela, tabela e diálogos; capturas pelo filtro de telas.
- **U4**: seções da página na ordem do canvas; acordeão; prévia; larguras e axe; capturas e tabela de comparação.
- **U5**: módulos do Terraform; testes da IaC; `validate` e Checkov; texto da publicação.
- **U6**: módulo `sitevisits` e rota; chamada no site; resumo na administração; tabela no admin; cenário de carga.

## Cobertura

Todas as 24 histórias têm pelo menos uma Unit, e cada Unit tem pelo menos uma história: U1 (14), U2 (1), U3 (3), U4 (5), U5 (2), U6 (4).
