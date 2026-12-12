# Segurança — U1 `u1-pnl-chart`

Base:
- `inception/requirements-analysis/requirements.md` (NFR3, NFR4, NFR11, NFR13);
- `construction/u1-pnl-chart/functional-design/rules.md` (BR1.7, BR2.1, BR4.1 a BR4.4, BR5.7, BR5.8, BR6.1);
- `inception/contract-design/contract-summary.md` (C1, C8);
- `inception/domain-design/decisions.md` (ADR-004);
- `project.md` e `team.md` (Forbidden, Mandated, Code Style);
- `nfr-requirements-questions.md` (Q1).

## Autenticação e autorização

| ID | Requisito | Como se confere |
|---|---|---|
| NFR4.1 | A rota exige o token de acesso de convidado e segue o novo aceite dos termos (`403 TERMS_REACCEPTANCE_REQUIRED`). Fica registrada em `tenancy/route-registry.yml` como rota de cliente, com teste negativo | teste do registro de rotas e teste de integração |
| NFR4.2 | O tenant e a pessoa vêm só do contexto de autenticação. Não existe parâmetro de conta, e uma tentativa de passar um (por exemplo, `userId` na query) é ignorada ou recusada, nunca usada | teste negativo de isolamento com duas contas |
| NFR4.3 | `BotDirectory.accountsWithPaperBots` roda fora do tenant e devolve só identificadores. Só o `PaperPnlHistory` a chama, e uma regra ArchUnit confere isso, como no `ownedByAnotherTenant`. É a segunda exceção autorizada pelo fundador | ArchUnit novo no `PnlViewsArchitectureTest` (ou vizinho) |
| NFR4.4 | Limite de 30 leituras por minuto por pessoa na rota da série, em memória, no padrão dos limitadores de hoje, com `Retry-After` e `429 RATE_LIMITED` [Q1] | teste de integração do limitador |

## Separação de modos

| ID | Requisito | Como se confere |
|---|---|---|
| NFR3.1 | Os tipos novos do `pnl` entram nas listas fechadas do `NeverSumModesArchitectureTest` como só PAPER, fora do `pnl.modeview` | ArchUnit |
| NFR3.2 | A passada e a leitura não leem nada do REAL. O `pnl` lê o ledger só pelo `LedgerReadModel` | ArchUnit de fronteiras |

## Dados pessoais

| ID | Requisito | Como se confere |
|---|---|---|
| NFR13.1 | A tabela de retratos tem só o identificador interno da conta, a hora, o status, o valor, o motivo e o instante da gravação. Não tem endereço de carteira nem outro dado pessoal | teste que lê as colunas da tabela |
| NFR13.2 | Depois da anonimização, nenhum retrato novo é gravado para a conta, e os gravados ficam sem vínculo até a limpeza (ADR-004) | teste de integração da anonimização com retratos |
| NFR13.3 | A limpeza de 31 dias fica declarada sob a linha `PAPER_HISTORY` do catálogo de retenção, e o teste de conformidade continua verde, sem mudar o texto da política | teste de conformidade do catálogo |
| NFR13.4 | O log da passada nunca registra endereço de carteira, token de sessão, nonce nem assinatura, só identificadores internos e contagens | teste de log e revisão |

## Navegador

| ID | Requisito | Como se confere |
|---|---|---|
| NFR11.1 | Nenhuma violação de CSP no painel. Nenhum `style` nem `<style>` sem nonce. O SVG usa só atributos e classes | spec da fatia (monitor de CSP), ESLint `react/forbid-dom-props` e `react/forbid-component-props` |
| NFR11.2 | Nenhum pacote novo de produção. A lista fechada (`real-lint.test.ts`) não muda | `real-lint.test.ts` |
| NFR11.3 | Os textos novos passam na varredura de termos proibidos e não prometem lucro | `prohibited-terms.test.ts` |

## Seeder de teste

| ID | Requisito | Como se confere |
|---|---|---|
| NFR12.6 | O seeder de retratos só existe no perfil `test` (`@Profile("test")`) e nunca grava fora dele | teste do perfil e revisão, como o `SmokeAccountSeeder` |

## Ameaças consideradas

- **Leitura da série de outra conta:** barrada por NFR4.2.
- **Varredura por script:** barrada por NFR4.4.
- **Vazamento de dado pessoal pela tabela nova:** barrado por NFR13.1.
- **Uso indevido da consulta fora do tenant:** barrado por NFR4.3.
- **Mistura com o REAL:** barrada por NFR3.1 e NFR3.2.
- **Injeção de estilo:** barrada por NFR11.1.

## Assumptions & Open Questions

None.
