# Telas do cadastro e o kit de hoje

Fontes: `mockups.md`, `interaction-spec.md`, `requirements.md`, `stories.md` e `team-practices.md`.

## O que é reaproveitado

| Parte da tela | App | Peça de hoje |
|---|---|---|
| Topo das telas sem menu | web | `SimpleHeader`, `Logo`, `ThemeToggle` |
| Cartão central e cartões | web | `CanvasCard` (`large` e padrão) |
| Campo com rótulo, ajuda e erro | web | `CanvasField`, `CanvasInput` |
| País e situação | web e admin | `<select>` nativo com o visual do kit |
| Avisos | web | `CanvasNotice` |
| Botões e links | web | `canvasButtonVariants`, `canvasTextLinkClasses` |
| Aceites | web | `TermsConsentBoxes`, `LegalSummary` |
| Selos | web e admin | `Badge`, nas seis variantes |
| Moldura e menu | web e admin | menu e topo do app; `AdminShell`, `ADMIN_NAV_ITEMS` |
| Tabela | admin | `Table` dentro de `TableScroll` |
| Diálogos | admin | `Dialog`; `AlertDialog` para bloquear |
| Encerrar bot e posições | web | os diálogos de hoje (`StopConfirmDialog`, `RealCloseDialog`) |
| Assinar uma venda | web | `SigningBanner`, `SigningDialog` |
| Cancelar uma saída | web | `ConditionalsTab` |
| Emitir da lista de espera | admin | `InviteFromWaitlistDialog` |

## O que é novo

| Peça | Onde fica | Observação |
|---|---|---|
| `RegistrationForm` | feature do cadastro, no web | Usada nas telas 1 e 8 |
| `ExitActions`, `ExitOnlyNotice` | feature do cadastro, no web | Só composição do kit |
| Modo só saídas de `BotList`, `BotDetail`, `DepositWithdrawScreen`, `OrdersScreen`, `AccountScreen` e do menu | nas features de hoje | Mesmas telas, com menos partes; `RealArea` deixa de levar à ativação nesse modo |
| `RegistrationSection` | feature da Conta, no web | |
| `UsersPage` e três diálogos | feature nova no admin | |

Nenhuma peça visual nova entra em `src/components/ui`, nenhuma variável do tema muda e nenhum pacote entra.

## Selos da situação

| Situação | Variante |
|---|---|
| Ativa | sucesso |
| Cadastro pendente | atenção |
| Cadastro recusado | erro |
| Bloqueada | erro |

Recusado e bloqueada têm a mesma cor; o texto do selo separa os dois.

## Diferenças entre a prancheta e o app

- As pranchetas têm CSS próprio e um botão de tema geral; no app o visual vem das classes do Tailwind e do tema, sem o atributo `style`.
- O cartão do cadastro tem 560 px, contra 480 px do convite de hoje, para caber data e CPF lado a lado. A largura vira classe da tela.
- As abas de Ordens (21) usam no app o visual de hoje, em trilho; a prancheta mostra botões simples.
- Os resumos dos documentos e o aviso de risco (5, 6) vêm da API, como hoje; a prancheta marca o lugar deles entre colchetes.
- Os ícones do menu não foram desenhados; continuam os do app. "Usuários" ganha um ícone do `lucide-react`, que já está no projeto.
- Os textos das telas vão para o catálogo de cada app e entram na conferência de termos proibidos.
- O texto de hoje "Peça um novo convite ao administrador do beta." pode continuar na tela 7; o sentido é o mesmo.
