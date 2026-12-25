# Decisões de tecnologia: U6 `u6-visits-conversion`

Fontes: `technology-stack.md`, `requirements.md` NFR1, NFR9 e NFR10, `functional-spec.md`, `rules.md` BR1.3, BR2.1 e BR3.1 e `contract-summary.md` C2, C4 e C10.

Nenhum pacote novo entra, nem de produção nem de desenvolvimento.

| Assunto | Escolha | Motivo |
|---|---|---|
| API | Java e Spring Boot de hoje, módulo `sitevisits` novo, PostgreSQL e Liquibase | monólito modular do projeto |
| Chamada do site | `fetch` do navegador, com a chave gerada nele | `sendBeacon` não manda a chave (ADR-003) |
| Limite por IP | a peça do pedido de convite, movida para a parte comum | uma regra só, sem cópia |
| Robôs | lista fixa no código | um pacote de terceiros traria centenas de regras para um número indicativo [Q2 do desenho funcional] |
| Conversão | `BigDecimal` na API e texto na tela | regra do projeto: sem ponto flutuante no cálculo |
| Resumo no admin | peças do kit de hoje | o visual do admin não muda |
| Carga | cenário `waitlist` ampliado, em Node | mesmo programa e mesmo relatório |
