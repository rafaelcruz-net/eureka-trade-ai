# Deployment Pipeline — Perguntas

Base: `construction/ci-pipeline/ci-config.md` e `quality-gates.md`, os `infrastructure-design/infrastructure-specification.md` e `cicd-pipeline.md` das cinco Units e team.md (Deployment).

Já decidido e sem pergunta (team.md):

- implantação manual de um commit de `main` pelo `deploy.yml` no Environment `mainnet`, com OIDC e a sua aprovação;
- rolling no ECS com circuit breaker, TxSigner primeiro, smoke e 10 minutos de observação;
- portão: `ci` e `security` verdes e, como o intent toca o REAL e leituras pesadas, `load-test` verde do mesmo SHA;
- migrações só de expansão, nenhuma migração revertida em produção, só as imagens voltam;
- flags do REAL mudam numa implantação separada.

Ficam duas decisões deste intent.

## Q1. [Implantação] Em que ordem o código do intent entra na mainnet?

A. Uma implantação com o código das cinco Units, com a flag nova de encerramento REAL da U4 (`memetrade.real.close-requests.enabled`) desligada. Depois, numa implantação separada e auditada, a flag é ligada enquanto o REAL vale só para a sua carteira, que é o primeiro uso real do encerramento. O PAPER (descoberta, exclusão e filtro do admin) vale desde a primeira implantação; a descoberta e a exclusão do REAL só têm efeito para quem tem o REAL liberado.
B. Duas implantações de código: primeiro as Units do PAPER (U1, U2 e U5) e depois as do REAL (U3 e U4).
X. Other (please specify)

[Answer]: A

## Q2. [Rollback] Até que imagem o rollback pode voltar depois que alguém excluir um bot na mainnet?

A. Depois da primeira exclusão de bot na mainnet, uma imagem anterior a este intent deixa de ser alvo de rollback. Ela não conhece a marca de exclusão e mostraria de novo os bots excluídos, que poderiam ser ativados. Daí em diante, o rollback volta só para uma imagem que já contenha a U2. Antes da primeira exclusão (a janela pré-convites), qualquer imagem anterior serve. O `rollback-runbook.md` deste intent registra esse piso, junto com o da U4 depois da primeira ordem de encerramento.
B. Manter qualquer imagem anterior como alvo de rollback e, se for preciso voltar, excluir os bots marcados à mão no banco.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
