# Instruções de teste: U2 `u2-legal-texts`

Fontes: `code-generation-plan.md`, `rules.md` e o Testing Contract do plano (`custom`, estratégia `standard`, piso de 80%).

## Ferramentas

JUnit 5 e AssertJ, já configurados na API. Os testes desta Unit não usam banco nem Docker.

## Comandos desta Unit

Todos rodam da raiz do repositório.

**Conferência antes do primeiro teste (Step 1), com testes que já existem:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='RetentionCatalogTest,TermsV4ActivationTest' -Dsurefire.failIfNoSpecifiedTests=false test
```

**Testes da Unit:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='RetentionCatalogTest,RetentionConformanceTest,PrivacyRetentionConformanceTest,RetentionTableSourceTest,LegalDocumentsControllerViewTest,TermsV3ContentTest,TermsV3ReacceptanceTest,TermsV4ContentTest,TermsV4ActivationTest,TermsV5ContentTest,TermsV5ActivationTest,TermsCatalogTest,TermsCatalogActivationTest,TermsProhibitedTermsTest,LegalTextContentTest,ArchitectureTest' -Dsurefire.failIfNoSpecifiedTests=false test
```

## Cobertura esperada

O piso é de 80% de linhas na API, sem exclusão nova. Build and Test o confere na suíte completa.

## Volume

| Componente | Testes novos |
|---|---|
| Catálogo de retenção e fontes da tabela | 5 |
| Página dos textos | 1 |
| Conteúdo da v5 | 7 |
| Ativação da v5 | 6 |
| Conformidade da v5 | 1 |

## Dublês e dados

- **Relógio**: sempre fixo, nos instantes de "Cenários de conferência" de `functional-spec.md`.
- **Textos**: o catálogo real, lido do classpath. A v5 aprovada só existe numa cópia temporária que o teste monta e apaga; nenhum arquivo de teste com revisão falsa entra no repositório.
- **Dados pessoais**: nenhum.

## Regras

- Os testes dos Steps 2 e 4 falham antes do código, e a falha é registrada em `code-summary.md`.
- Um teste ajustado confere a regra nova, não perde caso e é listado no resumo.
- Um teste instável é defeito e nunca é ignorado.
