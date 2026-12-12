# Desenho de segurança — U1 `u1-pnl-chart`

Base:
- `nfr-requirements/security-requirements.md` (NFR3.1, NFR3.2, NFR4.1 a NFR4.4, NFR11.1 a NFR11.3, NFR12.6, NFR13.1 a NFR13.4), com a revisão `reviews/review-01.md`;
- `functional-design/rules.md`;
- `inception/contract-design/contract-summary.md` (C1, C5, C8);
- `inception/domain-design/decisions.md` (ADR-004);
- no código: as regras ArchUnit (`PnlViewsArchitectureTest`, `NeverSumModesArchitectureTest`), o `tenancy/route-registry.yml` e o `SmokeAccountSeeder`.

## Rota da série

- **Registro:** a rota `GET /api/v1/pnl/paper/history` entra em `tenancy/route-registry.yml` como rota de cliente, com `negativeTest`. Ela passa pelos filtros de hoje: token de acesso, novo aceite dos termos e correlação (NFR4.1).
- **Conta:** o controlador lê o tenant e o `userId` só do `Principal`. O contrato não declara parâmetro de conta. Uma query desconhecida (por exemplo, `userId`) é ignorada, como nas rotas de hoje, e o teste negativo confere que a resposta é a da conta autenticada (NFR4.2).
- **Limite:** o `PnlHistoryRateLimiter` responde `429 RATE_LIMITED`, com `Retry-After`, antes de qualquer acesso ao banco (NFR4.4; `performance-design.md`).
- **Validação:** o `period` é validado contra a lista fechada. Fora dela, a resposta é `400 VALIDATION_FAILED` em `ProblemDetail`, sem eco do valor recebido.

## Passada e consulta fora do tenant

- **Consulta das contas:** `BotDirectory.accountsWithPaperBots(limit, after)` é implementada no módulo `bots`. Ela devolve só `AccountRef` (tenant e `userId`), inclui bots PAPER excluídos e exclui contas anonimizadas, com junção na marca de anonimização da conta (NFR4.3, NFR13.2).
- **Restrição da consulta:** uma regra ArchUnit nova permite chamar `accountsWithPaperBots` (na interface ou em qualquer implementação) só a partir do `PaperPnlHistoryPass`, no mesmo molde da regra de `ownedByAnotherTenant` no `PnlViewsArchitectureTest` (NFR4.3).
- **Tenant em cada conta:** para cada `AccountRef`, a passada abre o contexto da tarefa de fundo com aquele tenant e aquele `userId` antes de calcular o total e de gravar o retrato, como as tarefas de fundo de hoje. O cálculo e a gravação filtram pelo tenant do contexto. Um teste confere que uma conta nunca recebe o total de outra.
- **Entrada do cálculo:** a entrada nova do `PnlTotals` recebe o `AccountRef` e o instante e só é chamada pelo `PaperPnlHistoryPass`, o que uma regra ArchUnit confere.

## Separação de modos

- Os tipos novos do `pnl` (o retrato, a série, o ponto, os motivos e a passada) entram nas listas fechadas do `NeverSumModesArchitectureTest` como tipos só PAPER, fora do `pnl.modeview` (NFR3.1).
- O cálculo usa o caminho PAPER do `PnlQueryService`, que lê o ledger pelo `LedgerReadModel`, e nada do REAL é importado (NFR3.2).

## Dados pessoais e retenção

- **Colunas da tabela:** `tenant_id`, `user_id`, `hour_start`, `status`, `amount`, `unknown_reason` e `recorded_at`. Um teste lê o catálogo de colunas do banco e falha se aparecer outra (NFR13.1).
- **Anonimização:** a conta anonimizada sai da consulta das contas, então a passada não grava mais retratos dela. Os retratos já gravados ficam até a limpeza de 31 dias. O teste de anonimização de hoje ganha um caso com retratos (NFR13.2).
- **Retenção:** a limpeza dos retratos é declarada sob a linha `PAPER_HISTORY` do catálogo. A conformidade passa a aceitar uma limpeza com prazo menor que "Enquanto a conta existir" dentro de uma linha do tipo `GUARD`, e um teste novo cobre esse caso. O texto da política não muda (NFR13.3).
- **Log:** a passada só registra identificadores internos, contagens e o motivo da falha. O formatador de log de hoje já mascara cabeçalhos e campos sensíveis, e um teste confere que o log da passada não tem endereço de carteira (NFR13.4).

## Navegador

- O SVG usa só atributos (`d`, `points`, `x`, `y`, `stroke-dasharray` em classe) e classes do Tailwind. Nenhum `style` e nenhum `<style>` entram. O ESLint (`react/forbid-dom-props`, `react/forbid-component-props`) e o spec da fatia, com o monitor de CSP, conferem isso (NFR11.1).
- Nenhum pacote novo de produção entra, e o `real-lint.test.ts` continua igual (NFR11.2).
- Os textos novos ficam nos catálogos de mensagens e passam no `prohibited-terms.test.ts` (NFR11.3).

## Seeder do perfil de teste

- O `PnlSnapshotTestSeeder` leva `@Profile("test")`, como o `SmokeAccountSeeder`, e roda depois dele. Uma regra ArchUnit, ou o teste de perfis de hoje, confere que nenhuma classe `@Profile("test")` é carregada no perfil padrão (NFR12.6).

## Assumptions & Open Questions

None.
