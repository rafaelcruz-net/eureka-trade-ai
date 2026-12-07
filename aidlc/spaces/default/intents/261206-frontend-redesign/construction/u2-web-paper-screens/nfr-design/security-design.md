# Desenho de segurança — U2 `u2-web-paper-screens`

Base: `construction/u2-web-paper-screens/nfr-requirements/security-requirements.md` (NFR2.1, NFR3.7, NFR3.8, NFR4.6, NFR5.1, NFR10.2, NFR10.3), `nfr-design-questions.md` (Q1), `construction/u2-web-paper-screens/functional-design/` e o desenho de segurança da U1 (`construction/u1-web-foundation/nfr-design/security-design.md`), cujas camadas continuam valendo.

## 1. Camadas da proteção da CSP nas telas da U2

| Camada | O que pega | Onde roda | Requisito |
|---|---|---|---|
| 1. Teste Jest do `buildCsp` (U1, sem mudança) | política afrouxada | job `frontend` | NFR3.8 |
| 2. ESLint (`react/forbid-dom-props`, `react/forbid-component-props`, `react/no-danger`) | `style={...}` e HTML cru no código das telas da U2 | job `frontend` | NFR3.7 |
| 3. Spec novo `e2e/zz-u2-screen-width` (Q1) | violação de CSP no navegador e atributo `style=` no HTML do servidor das 11 rotas da U2 | `verify.sh` (jobs `smoke` e `e2e`), depois que o responsável o acrescentar | NFR3.7, NFR6.2 |

### O spec `e2e/zz-u2-screen-width`

O spec segue o molde do `e2e/csp-radix/csp.spec.ts` da U1: `test.describe.serial`, entrada com a carteira de teste do smoke, `test.setTimeout` folgado como o da U1 (pelo limite de login), ouvintes do evento `securitypolicyviolation` e das mensagens de CSP do console registrados antes da primeira navegação, e um `afterEach` que falha em qualquer violação.

1. **Espera antes de medir:** cada rota só é medida depois que um `data-testid` da tela pronta aparece (por exemplo `bots-title`, `bot-create-step`, `bot-state`, `pnl-modes`, `reacceptance-version`), nunca no esqueleto de carregamento.
2. **Largura:** em 360 px, `scrollWidth <= clientWidth` em `/bots`, `/bots/new`, `/bots/new/[botId]`, `/bots/[botId]`, `/pnl`, `/conta`, `/convite`, `/convite/[codigo]`, `/novo-aceite`, `/termos` e `/privacidade`.
3. **`style=` no HTML do servidor:** o HTML lido por `page.request.get` só traz o conteúdo da tela nas rotas que renderizam no servidor (`/termos`, `/privacidade`, `/convite` e `/convite/[codigo]`). Nas rotas com sessão (`/bots/*`, `/pnl`, `/conta`, `/novo-aceite`), a sessão fica na memória do navegador e o HTML do servidor é só a casca, como o spec da U1 já registra. Por isso cada garantia tem o seu mecanismo: `style=` no HTML do servidor para as rotas com conteúdo no servidor (e a casca das demais); o evento `securitypolicyviolation` para tudo o que o navegador renderiza; e o ESLint para o código das telas.
4. **Rascunho:** `/bots/new` é medido antes do envio, só com o formulário do passo 1 (`BotCreate`). Depois o spec cria o rascunho com os mesmos passos do `newDraft` do `zz-bot-deletion` (modelo, nome e `bot-create-submit`) e espera a URL `/bots/new/<uuid>`. O `botId` dessa URL serve para `/bots/new/[botId]` e para `/bots/[botId]`.
5. **Diálogo sob o observador:** o spec abre o diálogo de exclusão do rascunho (`bot-delete`) e confere, como o `csp.spec.ts`, que a trava de rolagem coloca um `<style>` com o nonce. Os demais diálogos da U2 (edição da seleção, confirmação e encerramento do REAL) dependem de estado REAL e continuam cobertos pelos specs de hoje que já os abrem.
6. **Fim:** a exclusão confirmada apaga o rascunho, que nunca operou e por isso sai de verdade (regra do intent 261201). Um `afterAll` repete a exclusão pela API se o rascunho ainda existir, tolerante a rascunho já apagado. Se o worker for morto por tempo, um rascunho pode sobrar; como o spec roda por último, nenhum spec seguinte depende da contagem de bots.
7. **Convite:** `/convite/[codigo]` usa um código inválido fixo e mostra a tela de erro de hoje, sem criar conta. A consulta de convite tem limite de 10 por minuto por IP (`InviteLookupRateLimiter`), então a rota é carregada uma única vez, medida e conferida na mesma carga, para não disputar o limite com o `u3-identity-access`.
8. **Novo aceite:** `/novo-aceite` com a sessão do smoke sempre mostra o resumo dos documentos, as duas caixas de aceite desmarcadas e o botão. O spec espera `reacceptance-page` e `reacceptance-version`, mede e não envia o aceite, para não mudar a versão aceita pela conta.
9. **Pasta:** leva o prefixo `zz-`, porque o spec cria e apaga um rascunho na conta do smoke (regra do `project.md`), e roda por último. O responsável o acrescenta ao `verify.sh`.

## 2. Dependências

- **Pacotes:** nenhum pacote de produção novo (NFR4.6). O `real-lint.test.ts` continua igual ao do fim da U1 e falha em qualquer acréscimo.
- **Se faltar um pacote:** a geração de código para e pede a decisão registrada do responsável.

## 3. Separação dos modos e formatação

- **P&L:** os blocos Simulado e Real são dois `Card` com dados e testes separados, sem nenhuma soma entre eles (NFR10.2).
- **Formatação:** os valores do REAL continuam formatados só por `features/real/money.ts`. Os componentes de `src/components/ui` recebem texto já formatado.

## 4. Cobertura e acessibilidade

- **Cobertura:** o `DetailShortcuts` e as telas reescritas contam no piso de 80% do Jest, sem exclusão nova (NFR2.1).
- **Cores:** as telas usam só as cores do `theme.css`, cujo contraste o teste da U1 já prova.
- **Foco:** nenhum elemento usa `outline-none` sem desenhar o próprio anel. O teste do `DetailShortcuts` confere que o foco chega ao h2 da parte (NFR5.1).

## 5. Qualidade do código

- **Job `frontend`:** roda o TypeScript em modo `strict` (`tsc --noEmit`), o ESLint e o Prettier no `apps/web`.
- **Job `contract`:** roda o `check:api` do `apps/web`, que garante que os tipos continuam gerados do OpenAPI sem mudança (NFR10.3).
