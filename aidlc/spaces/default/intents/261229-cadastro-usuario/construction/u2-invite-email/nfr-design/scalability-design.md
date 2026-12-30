# Desenho de escala: U2 `u2-invite-email`

Fontes: `scalability-requirements.md`, `functional-spec.md` F6, `contract-summary.md` C12, `tech-stack-decisions.md` e `nfr-design-questions.md`.

| Tema | Desenho |
|---|---|
| ED-1. Tabela | nenhum índice novo. Acima de 10.000 convites, um índice parcial das linhas com e-mail resolve, numa migração própria |
| ED-2. Agendador | 26 linhas de execução no mínimo exigido pela API, em `application.yml`, em `docker-compose.yml` e em `infra/terraform/main.tf`. Um teste novo em `ComposeFilesTest` lê os três últimos e compara com o mínimo. Passam de 25 para 26 os testes que fixam o valor: `U4SettingsTest` a `U8SettingsTest`, `U4ContextIT`, `U6ContextIT`, `U7ContextIT`, `AuditPropertiesTest` e o próprio `ComposeFilesTest` |
| ED-3. Conexões | a limpeza usa uma conexão por lote; o conjunto de 20 não muda |
| ED-4. Processos | a trava de RD-2 vale entre todos os processos da API; o worker não roda a limpeza |
