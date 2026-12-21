# Requisitos de segurança da U2 (u2-painel-scanner)

Entradas: `construction/u2-painel-scanner/functional-design/functional-spec.md`, `rules.md` e `frontend-components.md`; `inception/requirements-analysis/requirements.md` (NFR1, NFR3, NFR5, NFR8, NFR10); `inception/contract-design/contract-summary.md` (C1, C3); as regras do projeto em `aidlc/spaces/default/memory/`; as respostas de `nfr-requirements-questions.md`.

| ID | Requisito | Como se confere |
|---|---|---|
| NFR8.7 | O tenant e a pessoa vêm do contexto de autenticação nas duas leituras em lote da última ordem e na rota do patrimônio; nenhum parâmetro da requisição escolhe a conta | testes de integração com duas contas: a última ordem e o patrimônio de outra conta nunca aparecem |
| NFR8.8 | A rota nova do patrimônio PAPER entra no `tenancy/route-registry.yml` como CLIENT, com o seu teste negativo no padrão de `/api/v1/pnl/paper/history`: a rota não recebe ID, e um `userId` ou `tenantId` na consulta é ignorado, devolvendo só o patrimônio de quem chamou | `RouteRegistryTest` e o teste negativo |
| NFR8.9 | `lastOrder` e o patrimônio entram no `openapi-guest.yaml` como mudança aditiva (`lastOrder` opcional, fora de `required`); os tipos do app são gerados de novo | `GuestOpenApiContractTest` e `check:api` |
| NFR8.10 | O módulo `bots` lê a última ordem só pelas interfaces públicas do `ledger` e da execução REAL; nunca lê tabela de outro módulo nem usa leitura entre contas (`PaperFirstOrder`) | `BotsArchitectureTest` e `U5AdminFilterArchitectureTest` |
| NFR8.11 | Os tipos novos do patrimônio PAPER entram nas listas fechadas `PAPER_DOMAIN` e `PAPER_DTOS`; nenhum código soma PAPER e REAL, em rota, tela ou teste | `NeverSumModesArchitectureTest` e teste do painel |
| NFR8.12 | Leitura com falha ou sem preço vira `UNKNOWN` ("desconhecido"), nunca zero; a falha vai para o log com o `correlationId`, sem segredo, token de sessão nem endereço de carteira | testes da lista e do patrimônio com a leitura em falha; varredura de log de hoje |
| NFR8.13 | A migração do índice é aditiva e o ledger continua só de inserção; nenhuma escrita nova no ledger nem na tabela de ordens REAL | teste da migração e testes de ledger sem edição de hoje |
| NFR1.1 | A CSP estrita do `apps/web` não muda; nada usa estilo inline; cores e sombras só do tema | ESLint e spec `canvas-fidelity-slice` |
| NFR3.1 | Contraste de 4,5:1 no texto e 3:1 no anel de foco nas duas paletas; o estado do bot tem ponto e texto, nunca só cor | teste de contraste e testes do painel |
| NFR10.1 | Todo texto novo (cabeçalhos, "Nenhuma ordem", "sem dado", "Completa", "Parcial", rótulos das regiões) vem do catálogo e passa pela varredura de termos proibidos | `prohibited-terms.test.ts` |
| NFR5.1 | Os casos apagados por decisão do fundador (Q6 do design funcional) são listados caso a caso no resumo da Unit; as regras obrigatórias da descoberta (nunca token `unknown`, no máximo 10 tokens por ciclo) continuam cobertas por testes do backend | resumo da Unit e testes da descoberta de hoje |

## Ameaças consideradas

- Vazar a última ordem ou o patrimônio de outra conta pela consulta em lote: evitado por NFR8.7, NFR8.8 e NFR8.10.
- Somar PAPER e REAL nos cartões de saldo: evitado por NFR8.11.
- Mostrar zero quando o preço falta e induzir o convidado a erro: evitado por NFR8.12.
- Afrouxar a CSP para reproduzir um valor da prancheta: evitado por NFR1.1.

## Assumptions & Open Questions

None.
