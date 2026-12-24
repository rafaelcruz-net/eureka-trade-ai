# Perguntas da infraestrutura: U5 `u5-site-infra`

Não há pergunta aberta. Decisões tomadas, com a opção recomendada:

- Valores públicos do build e do smoke ficam em variáveis do repositório; os do envio, no Environment `mainnet`.
- `site_dns_enabled` permite tirar o site do ar sem apagar nada.
- Um alarme de erro do CloudFront, porque todo componente novo precisa de um (regra da fase de operação).
- Os dois testes do Terraform que já falhavam são corrigidos nesta Unit.
