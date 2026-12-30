# Especificação da infraestrutura: U1 `u1-registration-skeleton`

Fontes: `security-design.md` SD-2 a SD-4, `scalability-design.md`, `reliability-design.md` RD-4 a RD-7, `performance-design.md` PD-4, `logical-components.md`, `components.md`, `functional-spec.md` F6, `contract-summary.md` C11 e C12 e `infrastructure-design-questions.md`.

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Computação | os contêineres de hoje, sem serviço novo | o cadastro vive na API e no app |
| Rede | nenhuma porta nem origem nova | a rota nova usa o CORS do app |
| Armazenamento | tabela `user_registration` e coluna `invite.email`, pela migração `0040` | só acréscimo |
| Ambientes | local, CI e carga; nada na mainnet | a publicação vem depois das sete partes |
| IaC | nenhuma mudança em `infra/terraform` | os segredos são da U3 [Q3] |
| Tamanho | API com 1 GB e 20 conexões, como hoje | custo novo pequeno |

### Configuração da API

| Variável | Arquivo base | Composição de teste | Carga |
|---|---|---|---|
| `MEMETRADE_REGISTRATION_ENABLED`, na API e no worker | `false` quando não definida | `true` nos dois | `true` nos dois |
| `MEMETRADE_REQUEST_DIGEST_HMAC_KEY` | obrigatória | a mesma | a mesma |
| `MEMETRADE_REGISTRATION_CPF_KEY` | repassada, pode ser vazia | obrigatória | obrigatória |
| `MEMETRADE_REGISTRATION_CPF_HMAC_KEY` | repassada, pode ser vazia | obrigatória | obrigatória |
| `REGISTRATION_CHECK_RATE_LIMIT_PER_MINUTE` | ausente: 10 | 1.000 | 1.000 |
| `SMOKE_INVITE_EMAIL` | ausente | `convite@example.test` | a mesma |
| `SMOKE_REGISTRATION_INVITE_CODE` | ausente | o código do convite do spec novo; vazia por padrão | vazia |

- As três chaves são segredos: Base64 de 32 bytes, geradas ao acaso a cada run do `verify.sh`, da carga e do `perf-audit.sh`. Ninguém as guarda nesses ambientes.
- O worker recebe só `MEMETRADE_REGISTRATION_ENABLED`. A migração e os apps não recebem nada.
- `.env.example` ganha as três linhas sem valor e a chave ligada ou desligada, com a explicação de como gerar.
- **Testes da API**: `apps/api/src/test/resources/config/application.yml` ganha as três chaves, com valores só de teste, e liga o cadastro. Sem isso, os jobs `backend` e `contract` ficam vermelhos.
- **Windows**: uma chave em Base64 pode começar com barra, e o Git Bash a trocaria por um caminho. As três entram em `MSYS2_ENV_CONV_EXCL`, como a chave de acesso.
- O limite de 5 por hora por convite não tem variável de ambiente: nenhum teste precisa de outro valor.

### Dados de teste

| Dado | Origem |
|---|---|
| CPF | `SmokeWalletTool --cpf <n>`, código de teste, com semente fixa |
| E-mail | `SMOKE_INVITE_EMAIL`, o mesmo em todo convite semeado |
| Nome | texto que deixa claro que é teste, como "Pessoa de Teste" |
| Conta do smoke | cadastro de Portugal, sem CPF, gravado pelo semeador |

O spec novo e o cenário `u3` usam Brasil com CPF, um por pessoa. Os demais specs que entram por convite usam Portugal, sem CPF.

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| PostgreSQL de hoje | database | tabela, coluna e índice único da migração `0040` | entra nas cópias de hoje |

## Shared Infrastructure

| Shared Resource | Owner Unit | Consumer Units | Access Boundary |
|---|---|---|---|
| Chave do cadastro | U1 | U2 a U7 | só leitura da configuração |
| Chaves do CPF | U1 | U4, U6 | só por `CpfVault` |
| Chave da marca do corpo | U1 | U4, U6, U7 | só por `RequestDigest` |
| Tabela `user_registration` | U1 | U4, U6 | só pelo módulo `identity` |
| Pessoas de teste | U1 | U2 a U7 | ferramenta e variáveis de teste |

## O que a U3 recebe

| Item | Por quê |
|---|---|
| Criar os três segredos antes de publicar a API desta parte | sem a chave da marca, a API não sobe, mesmo com o cadastro desligado |
| Aviso: enquanto os segredos não existem, nenhum commit com esta parte pode ir para a mainnet, nem para publicar a API que o site espera | o site só é publicado depois da U3, ou a partir de um commit anterior a esta parte |
| Papel de execução limitado aos três segredos, só na tarefa da API | regra do projeto |
| Guardar a chave da cifra e escrever o runbook de recuperação | perdê-la é perder os CPFs |
| Alarme da falha ao decifrar | a métrica já existe |

## Segurança da mudança

Risco novo: três segredos no ambiente da API. Eles ficam fora do repositório, do log e da página de gestão. Nenhuma permissão, porta ou política de rede muda. A volta é desligar o cadastro; as chaves ficam.
