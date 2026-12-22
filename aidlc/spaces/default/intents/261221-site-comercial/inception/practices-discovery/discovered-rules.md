# Regras descobertas — intent `261221-site-comercial`

> Restrições rígidas afirmadas pelo fundador na entrevista da descoberta de
> práticas (Q12, opção A: as seis regras). As demais decisões do intent ficam
> como práticas em `team-practices.md`.

## Mandated

- ALWAYS apagar o pedido de convite do site comercial 90 dias depois de feito ou quando ele vira convite, o que vier primeiro. (origem: C-14 e Q12 da descoberta de práticas do intent 261221-site-comercial)
- ALWAYS publicar o site comercial só depois de o advogado aprovar a política de privacidade com a finalidade "pedido de convite" e o prazo de guarda. (origem: C-13 e Q12 da descoberta de práticas do intent 261221-site-comercial)

## Forbidden

- NEVER pôr `'unsafe-inline'` em `script-src` nem em `style-src` da CSP do site comercial (`apps/site`); os scripts são autorizados por hash. (origem: C-03 e Q12 da descoberta de práticas do intent 261221-site-comercial)
- NEVER carregar no site comercial (`apps/site`) script, fonte, imagem ou pixel de terceiro. (origem: C-04 e Q12 da descoberta de práticas do intent 261221-site-comercial)
- NEVER gravar cookie nem guardar o IP do visitante na contagem de visitas do site comercial. (origem: C-10 e Q12 da descoberta de práticas do intent 261221-site-comercial)
- NEVER mudar o visual do `apps/admin` por efeito de uma mudança feita para o site comercial (`apps/site`). (origem: C-19 e Q12 da descoberta de práticas do intent 261221-site-comercial)
