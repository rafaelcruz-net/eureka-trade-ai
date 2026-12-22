# Entidades: U2 `u2-legal-texts`

Fontes: `unit-of-work.md`, `components.md` (Identity, Privacy), `contract-summary.md` (C9), `requirements.md` (FR6), `stories.md` (US6.1) e as respostas de `functional-design-questions.md`. Nenhuma entidade nova: a U2 acrescenta uma versão dos textos e muda o atributo de versão de uma linha de retenção.

```yaml
entities:
  - name: LegalTextVersion
    description: Uma versão dos textos legais (termos, aviso de risco e política). Já existe; a U2 acrescenta a v5.
    storage: arquivos versionados com o código
    attributes:
      - { name: version, type: text, required: true, unique: true, constraints: "v5 na U2" }
      - { name: markedCurrent, type: boolean, required: true, constraints: exatamente uma versão marcada no catálogo; false na v5 em preparação }
      - { name: effectiveAt, type: instant, required: true, constraints: "UTC; 2027-06-01T00:00:00Z na v5, provisório até a aprovação" }
      - { name: legalReviewedAt, type: date, required: false, constraints: ausente na v5 em preparação }
      - { name: legalReviewedBy, type: text, required: false, max: 120, constraints: presente se e só se legalReviewedAt está presente }
      - { name: terms, type: texto em seções, required: true }
      - { name: riskNotice, type: texto em seções, required: true }
      - { name: privacy, type: texto em seções, required: true }
      - { name: privacySummary, type: lista de texto, required: true, min: 5, max: 7 }
      - { name: retentionTable, type: lista de RetentionItem, required: true }
    constraints:
      - Os textos de uma versão aprovada nunca mudam; um texto novo é uma versão nova
      - Sem revisão registrada, a versão nunca vale nem é listada
    relationships:
      - { to: RetentionRule, cardinality: "N:N", direction: a tabela da versão é a lista das regras que valem para ela }

  - name: RetentionRule
    description: Linha do catálogo de retenção. Já existe; a U2 muda só o atributo sinceTermsVersion da linha WAITLIST_REQUEST.
    storage: código
    attributes:
      - { name: id, type: text, required: true, unique: true, constraints: "WAITLIST_REQUEST é a linha 23" }
      - { name: sinceTermsVersion, type: "sempre | próxima versão | a partir de uma versão", required: true, constraints: "WAITLIST_REQUEST passa de próxima versão para a partir da v5" }
    constraints:
      - O texto da linha é o mesmo no catálogo e na tabela da versão
    relationships: []
```

## Resumo

| Entidade | O que muda |
|---|---|
| LegalTextVersion | Entra a v5, sem revisão registrada e sem ser a marcada como atual |
| RetentionRule | A linha do pedido de convite passa a valer a partir da v5 |
