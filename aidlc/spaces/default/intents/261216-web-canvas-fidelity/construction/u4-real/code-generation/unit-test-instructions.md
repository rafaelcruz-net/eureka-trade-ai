# Instruções de teste da U4 (u4-real)

## Ferramentas

- App: Jest com Testing Library em `apps/web` (piso de 80% de linhas).
- Ponta a ponta: Playwright pelo `verify.sh`, só na CI (jobs `smoke` e `e2e`). Na máquina local roda só a listagem `--list`.
- Paridade: Jest do `apps/admin` (o kit compartilhado e o tema não mudam).
- A U4 não muda a API: nenhum teste do backend é novo nem ajustado.

## Comandos desta Unit

Conferir o runner antes do primeiro teste novo (Step 2):

```bash
npx --no-install --prefix apps/web jest --config apps/web/jest.config.ts apps/web/src/features/real/real-look.test.tsx
```

Guardas do saque, escritas antes de mexer na tela (Step 3); elas passam no código de hoje e precisam continuar passando:

```bash
npx --no-install --prefix apps/web jest --config apps/web/jest.config.ts apps/web/src/features/real/screens/DepositWithdrawScreen.test.tsx
```

Testes do REAL da Unit (telas, componentes, classes, dinheiro e lista fechada de dependências):

```bash
npx --no-install --prefix apps/web jest --config apps/web/jest.config.ts apps/web/src/features/real
```

Paridade e tema do admin:

```bash
npx --no-install --prefix apps/admin jest --config apps/admin/jest.config.ts apps/admin/src/lib/theme
```

Listagem dos casos de ponta a ponta, só no Chromium (sem navegador):

```bash
npx --no-install --prefix apps/web playwright test --config apps/web/playwright.config.ts --list --project=chromium
```

Se o `jest.config` ou o `playwright.config` tiverem outra extensão no repositório, o Step 2 registra o caminho certo no resumo antes do primeiro teste.

## Cobertura esperada

- As telas e os componentes do REAL que mudam: pelo menos 90% de linhas.
- O `apps/web` continua acima de 80%.
- Nenhuma exclusão nova na configuração de cobertura.

## Testes previstos

| Área | O que confere |
|---|---|
| Saque (antes da mudança) | kill switch com os três botões habilitados e "Sacar" `bg-primary`; sem saldo, "Sacar" habilitado e a confirmação abre; leituras ao abrir (`wallet` e a sonda pela API quieta, nenhuma liberação pela `RealArea`); pedido sem destino; destino igual à principal abreviada |
| Leituras por tela | a tabela do `performance-design.md`, por estado; carteira só depois da liberação fora do saque |
| Diálogos | `alertdialog` no `MoneyConfirmDialog`, `dialog` no `ConditionalDialog` e no `SigningDialog`; nome acessível; nenhum `style`; classes do canvas presentes e as substituídas ausentes nos dois ramos; foco inicial em "Cancelar" |
| Visão geral | cartões de 24 e 28 px; nota do teto com as duas frases; "Saldo conferido em …"; linha do teto; botões do canvas |
| Ativação | `CanvasNotice` com `Shield`; "Pronto" tracejado com o endereço inteiro e "Copiar"; botões de 48 px; ordem do Tab |
| Depósito e saque | blocos em uma coluna abaixo de 768 px e duas a partir dela; valor sem quebra (`whitespace-nowrap`); avisos com `role="status"` e testids |
| Modo | rótulo só com o nome; descrição por `aria-describedby`; classes do cartão de opção; "Em breve"; botão desabilitado quando nada mudou |
| Ordens e condicionais | ordem das colunas; abas `role="tab"` com `bg-segment-active`; estado das condicionais no selo; "Carregar mais"; cartões abaixo de 768 px |
| Classes do REAL | `real-look.test.tsx` ajustado aos valores da prancheta |

## Simulação e dados

- A API simulada de `features/real/test-support.tsx`, com respostas fixas. Nenhuma rede.
- Fixtures sem carteira, mint ou dado pessoal real.
- O `verify.sh` não roda na máquina local. Os specs rodam na CI.
