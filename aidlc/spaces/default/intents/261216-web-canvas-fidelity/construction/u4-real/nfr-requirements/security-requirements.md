# Requisitos de segurança da U4 (u4-real)

Entradas:
- `construction/u4-real/functional-design/functional-spec.md`, `rules.md` e `frontend-components.md`;
- `inception/requirements-analysis/requirements.md` (NFR1, NFR2, NFR3, NFR5, NFR6, NFR7, NFR10);
- as regras Mandated e Forbidden do `project.md` (saque sempre disponível, dinheiro sem ponto flutuante, CSP, admin);
- os testes obrigatórios por risco do `team.md`;
- as respostas de `nfr-requirements-questions.md`.

| ID | Requisito | Como se confere |
|---|---|---|
| NFR5.3 | O saque continua disponível nos mesmos casos de hoje e só para a carteira principal registrada. Valem as seis condições abaixo. Uma mudança em qualquer uma delas é recusada na revisão do código. | testes Jest de `DepositWithdrawScreen` de hoje; teste novo com `pausedReason = KILL_SWITCH` que confere "Sacar" habilitado com a classe `bg-primary`; specs `real-bot-wallet`, `real-ui` e `u3-real-csp` |
| | (1) A tela de saque não lê a liberação antes da carteira (`RealArea` com `withdrawal`). | |
| | (2) A tela usa a API que não redireciona ao novo aceite (`useQuietApi`). | |
| | (3) O cartão "Sacar" é sempre desenhado. Os três botões nunca recebem `disabled` por kill switch, pausa, REAL desligado, liberação ou termos pendentes. | |
| | (4) A única validação é o valor (positivo, até 9 casas, até o saldo livre). | |
| | (5) O destino é sempre `wallet.mainWalletAddress`, vindo do servidor, sem campo editável. | |
| | (6) O corpo do pedido nunca leva destino. | |
| NFR5.4 | Os valores do REAL continuam com 9 casas, formatados só por `features/real/money.ts`. Nenhuma regra nova de apresentação de dinheiro entra, e nada arredonda nem trunca. `bigint` continua só em `money.ts`. Valor ausente continua "sem dado" e valor sem preço continua "sem preço", nunca zero | ESLint das pastas do REAL (`BigInt`, `Number()`, `toFixed`, `Math.round` e afins proibidos); `money.test.ts`; specs que leem "0,030000000 SOL" e "0,000000001 SOL" |
| NFR1.4 | A CSP estrita do `apps/web` não muda, e nada usa estilo inline. Os diálogos de confirmação continuam `alertdialog`, sobre o mesmo primitivo do Radix, com o `<style>` com o nonce da requisição. O cartão tracejado, as abas e os avisos vêm de classes do tema | ESLint (`react/forbid-dom-props`, `react/forbid-component-props`); spec `u3-real-csp` (o diálogo do modo com o `<style>` com nonce) e `canvas-fidelity-slice` sem violação |
| NFR2.3 | O visual do `apps/admin` não muda. Os arquivos do kit compartilhado (`button.tsx`, `card.tsx`, `dialog.tsx`, `alert-dialog.tsx`, `input.tsx`, `label.tsx`) ficam iguais, e nenhuma variável do tema que o admin usa muda de valor | `parity.test.ts` e `theme.test.ts` |
| NFR6.2 | A U4 não cria arquivo novo no kit. Se a geração de código precisar de um, ele fica só no web e entra na lista fechada de arquivos só do web do `parity.test.ts`, por decisão registrada (Q9 do intent) | `parity.test.ts` |
| NFR3.3 | Contraste de 4,5:1 no texto e 3:1 no anel de foco nas duas paletas, um h1 por tela e cor nunca como único sinal: ganho e perda levam a seta e o sinal no texto, e o estado das ordens e das condicionais leva o texto no selo | teste de contraste de hoje; testes Jest das telas |
| NFR3.4 | O cartão de opção do modo mantém o rótulo só com o nome (e "(atual)") e a descrição por `aria-describedby`, ao lado do rádio nativo e abaixo do nome. As classes de borda, fundo, raio e padding vêm de `optionCardClasses`, e a grade de duas colunas de hoje fica. Os rádios continuam focáveis pelo teclado e dirigíveis por `check()` | `ModeScreen.test.tsx` (`getByLabelText('Assinada (atual)')`, `toHaveAccessibleDescription`); specs `real-ui`, `real-v2-exits` e `u3-real-csp` |
| NFR3.5 | Os avisos de estado do REAL mantêm `role="status"` e os seus testids (`real-pause-banner`, `real-release-status`, `real-kill-switch`, `real-terms-pending`) dentro do aviso do canvas. O ícone tem `aria-hidden` e fica sempre ao lado do texto | testes Jest das telas e `real-look.test.tsx` |
| NFR5.5 | Classes passadas por `className` sobre o kit, como `h-12` e `px-6` na ativação, `px-[1.375rem]` no "Sacar", `px-6` no "Salvar modo" e as classes do canvas sobre `shadow-lg`, `grid` e `p-6` do `AlertDialogContent`, têm teste Jest que confere a classe final depois do `cn()`. Se o `twMerge` apagar uma, o teste falha. Um token de tamanho novo no `@theme` entra também no `twMerge` dos dois apps | testes Jest de classes (`real-look.test.tsx` e os das telas) |
| NFR5.6 | Duas contagens de casos. No fim da U4, os casos do `verify.sh` (`playwright test --list`) são contados contra o commit de partida da U4, sem nenhuma perda. No fim do intent, eles são contados contra a referência medida na B1, com os casos apagados nas U2 e U3 por decisão do fundador listados caso a caso no resumo. Os testes obrigatórios por risco do REAL continuam verdes: saque, REAL desligado por padrão e novo aceite com as rotas da exceção | resumo da Unit; testes de hoje |
| NFR7.2 | O spec só de leitura `canvas-fidelity-slice` não muda na U4. O `verify.sh` não muda. O run completo do `captures` (app e admin, nos dois temas) fecha o intent, junto com o run desta parte | run do `captures` registrado no resumo da Unit |
| NFR10.3 | Todo texto novo ou mudado vem do catálogo `features/real/messages.ts`, inclusive os `aria-label`, e passa pela varredura de termos proibidos. Os textos que os specs leem ficam: "Esta assinatura não é a do login e não movimenta fundos.", as duas frases do teto, "Aberta", "Cancelada", "Teto salvo." e "Modo X salvo." | `prohibited-terms.test.ts`; specs do REAL |

## Ameaças consideradas

- Esconder ou desabilitar o saque com um estado novo ao refazer a tela: evitado por NFR5.3.
- Mostrar um valor arredondado ou zero no lugar de "sem preço": evitado por NFR5.4.
- Mandar o saque para outro destino ao mexer no cartão: evitado por NFR5.3 (o destino vem do servidor e não vai no pedido).
- Abrir a CSP ou perder o nonce ao trocar o visual do diálogo: evitado por NFR1.4.
- Mudar o admin ao ajustar o kit: evitado por NFR2.3 e NFR6.2.
- Quebrar a leitura por leitor de tela dos avisos ou dos rádios: evitado por NFR3.4 e NFR3.5.

## Assumptions & Open Questions

None.
