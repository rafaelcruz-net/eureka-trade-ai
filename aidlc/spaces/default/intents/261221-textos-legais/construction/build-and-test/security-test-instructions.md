# Instruções dos testes de segurança — textos legais v4

- **Varreduras da CI:** o workflow `security` roda Gitleaks, CodeQL, OWASP Dependency-Check e `pnpm audit`. O commit não traz dependência nova.
- **Segredos:** o `mainnet.tfvars.example` recebe só valores públicos (e-mail de contato, local de armazenamento e texto da transferência). Nenhum `*.tfvars` real entra no repositório. O Gitleaks do pré-commit não achou nada.
- **Termos proibidos:** o `TermsProhibitedTermsTest` confere que nenhum texto da v4 promete lucro nem garantia, e o `TermsV4ContentTest` confere que nenhum texto pede frase secreta ou chave privada (`project.md`, Forbidden).
- **Novo aceite e saque:** o `TermsV3ReacceptanceTest` e o caso de novo aceite do `TermsV4ActivationTest` conferem que as outras rotas pedem o novo aceite e que a leitura da carteira do bot e o saque continuam liberados (`team.md`, testes obrigatórios por risco).
- **Ativação em produção:** sem os três campos de implantação, a v4 não é ativada (`NOT_PUBLISHABLE`). O `TermsV4ActivationTest` confere isso.
