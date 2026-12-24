# Perguntas do desenho: U5 `u5-site-infra`

Não há pergunta aberta. Os requisitos já fixam as escolhas de segurança, custo e entrega. Decisões tomadas no desenho, com a opção recomendada:

- O papel de publicação não apaga arquivos, mais restrito que o NFR1.7.
- A distribuição usa todos os pontos do CloudFront, para atender o Brasil.
- Qualquer host diferente do domínio raiz é redirecionado, inclusive o endereço `cloudfront.net`.
- O smoke roda num job sem credencial.
