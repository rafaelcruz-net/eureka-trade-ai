# RAID: site comercial público do MemeTrade

## Sources

- Entrada: `intent-statement.md` (estágio `intent-capture/`), `feasibility-assessment.md` e `constraint-register.md` deste estágio.
- Respostas: `feasibility-questions.md`, Q1 a Q10.
- Revisão da captura: achados R-01 a R-04 do `review-01.md` do estágio `intent-capture/`, aceitos como risco na aprovação.

## Riscos

| ID | Risco | Probabilidade | Impacto | Resposta |
|---|---|---|---|---|
| R-01 | O gerador do site estático põe scripts inline (por exemplo, a exportação do Next.js), cujos hashes mudam a cada build; a CSP fixa do CloudFront teria de mudar a cada publicação ou seria afrouxada. | Alta (se o gerador for o Next.js) | Alto: a CSP estrita é regra do projeto (C-03) | Escolher no desenho um gerador que não põe script inline além do script do tema, ou gerar a CSP com os hashes no build; nunca `'unsafe-inline'`. |
| R-02 | A revisão do advogado da política com a finalidade "pedido de convite" atrasa a publicação do site. | Média | Médio: o site não vai ao ar sem ela (C-13) | Pedir a revisão cedo, logo depois dos requisitos; o site pode ficar pronto e esperar só a política. |
| R-03 | Uma versão nova da política exige novo aceite de todos os usuários do app. | Média | Médio: atrito para quem já usa o app | Os requisitos decidem a versão e o momento, junto com o advogado (I-01). |
| R-04 | A rota pública do pedido de convite recebe abuso (spam de e-mails) sem CAPTCHA. | Média | Baixo a médio: lista de espera poluída | Limite por IP e por e-mail, um pedido por e-mail (C-09); métrica e alarme de pedidos recusados. |
| R-05 | A contagem de visitas conta aberturas da página, inclusive robôs, e não pessoas; a conversão fica imprecisa. | Alta | Baixo: a meta só é definida depois de 4 semanas | Tratar o número como indicativo; o desenho decide se filtra robôs conhecidos sem guardar IP. |
| R-06 | A fidelidade ao canvas exige ajustes que só aparecem nas capturas, como nas trocas de visual anteriores. | Média | Médio | Captures nos dois temas comparadas com as pranchetas em cada parte (C-23). |
| R-07 | As métricas não têm meta nem linha de base (achado R-01 da revisão da captura). | Certa | Baixo | Meta definida depois das 4 primeiras semanas de dados [Q8]. |
| R-08 | As frases de risco e segurança do site não passam pelo advogado (achado R-04 da revisão da captura). | Média | Médio | Aceito como risco na aprovação da captura; os textos do canvas já trazem o aviso de risco, e a regra C-15 vale. |

## Premissas

| ID | Premissa | Como confirmar |
|---|---|---|
| A-01 | O domínio raiz existe e está na mesma zona de DNS do `app` e da `api`, na conta `mainnet` [Q2]. | Requisitos ou desenho da infraestrutura, com o nome exato. |
| A-02 | S3, CloudFront e certificado custam poucos dólares por mês no volume do beta [Q9]. | Desenho da infraestrutura, com estimativa. |
| A-03 | O padrão de limite de pedidos e de CORS que a API já tem serve às rotas novas. | Desenho funcional. |
| A-04 | O admin mostra a lista de pedidos com o kit que já existe, sem mudar o visual dele. | Desenho funcional. |

## Problemas (issues)

| ID | Problema | Dono | Próximo passo |
|---|---|---|---|
| I-01 | A política v4, vigente em 2027-01-01 e aprovada pelo advogado, não cobre o e-mail do pedido de convite. | Fundador, com o advogado | Requisitos definem o texto e a versão; revisão do advogado antes da publicação [Q5]. |
| I-02 | Nenhum workflow publica no S3 ou invalida o CloudFront hoje. | Fundador | O AI-DLC entrega o texto pronto; o fundador altera os workflows (C-22). |

## Dependências

| ID | Dependência | Bloqueia |
|---|---|---|
| D-01 | Revisão do advogado da política com a finalidade "pedido de convite". | Publicação do site |
| D-02 | Domínio raiz e certificado na conta `mainnet`. | Publicação do site |
| D-03 | Fundador aplica o texto pronto da CI, das capturas e da publicação nos workflows. | Pontos de controle e publicação |
| D-04 | Primeiro `apply` da mainnet (intent `261201-mainnet-beta-launch`), para a API com as rotas novas existir em produção. | Formulário funcionando em produção |
| D-05 | Fatia verde na mainnet e pendências SP-09, SP-10, SP-16, SP-17 e SP-18 fechadas. | Envio dos convites (não a publicação do site) |

## Assumptions & Open Questions

- Ver A-01 a A-04 acima; nenhuma outra questão aberta neste estágio.
