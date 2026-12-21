# Requisitos de segurança da U1 (u1-base)

Entradas: `construction/u1-base/functional-design/functional-spec.md`, `rules.md` e `frontend-components.md`; `inception/requirements-analysis/requirements.md` (NFR1, NFR2, NFR3, NFR9, NFR10); `inception/contract-design/contract-summary.md` (a U1 não muda contrato); as práticas e regras do projeto em `aidlc/spaces/default/memory/`.

| ID | Requisito | Como se confere |
|---|---|---|
| NFR1.1 | A CSP estrita do `apps/web` não muda: nada usa estilo inline (`style={...}` nem atributo `style`), e nenhum `<style>` entra sem o nonce da requisição | ESLint (`react/forbid-dom-props`, `react/forbid-component-props`); spec `canvas-fidelity-slice` falha em qualquer violação de CSP, nos dois temas |
| NFR1.2 | Sombras, raios e cores do canvas entram como variáveis do tema; nenhuma cor solta numa classe (`bg-[#...]`, `rgb(...)`) | `theme.test.ts` (proibição de cor solta) |
| NFR1.3 | O script do tema continua o único arquivo com `dangerouslySetInnerHTML`, com o texto fixo e o nonce | teste de guarda do script do tema |
| NFR2.1 | O visual do `apps/admin` não muda: o kit compartilhado de `src/components/ui` fica igual nos dois apps; o kit no visual do canvas fica em `src/components/ui/canvas/`, só do app | teste de paridade do admin, com a lista fechada dos arquivos só do app; run completo do `captures` com o admin |
| NFR2.2 | As variáveis novas do tema entram com a mesma linha no tema do admin, e nenhuma variável que o admin usa muda de valor | `theme.test.ts` (paridade do tema) |
| NFR3.1 | O anel de foco mantém contraste de 3:1 e o texto, 4,5:1, nas duas paletas, inclusive a cor de link nova e o hover | teste de contraste |
| NFR3.2 | A borda de campo do kit do app (`--btn-border`) não tem exigência de 3:1, por decisão do fundador (Q1 do design funcional); `--input` mantém 3:1 no kit compartilhado e no admin | teste de contraste ajustado, com a decisão registrada |
| NFR9.1 | A Plus Jakarta Sans 500 entra como arquivo WOFF2 local (licença SIL OFL 1.1 no `OFL.txt`), sem pacote novo de produção nem pedido à rede no build | `font-guard.test.ts` (lista fechada de sete arquivos, teto de 122.880 bytes, cópia no admin) |
| NFR10.1 | Todo texto novo (frase de aceite, "MemeTrade Analytics") vem do catálogo e passa pela varredura de termos proibidos | `prohibited-terms.test.ts` |
| NFR10.2 | A frase de aceite é só informativa: o login não grava aceite, e o aceite continua explícito no convite e no novo aceite | teste do fluxo de entrada e testes de termos de hoje |

## Ameaças consideradas

- Afrouxar a CSP para reproduzir um valor do canvas (por exemplo, sombra inline): evitado por NFR1.1 e NFR1.2.
- Mudar o admin sem querer pelo kit compartilhado: evitado por NFR2.1 e NFR2.2.
- Texto com efeito jurídico mudando o fluxo de aceite: evitado por NFR10.2.

## Assumptions & Open Questions

None.
