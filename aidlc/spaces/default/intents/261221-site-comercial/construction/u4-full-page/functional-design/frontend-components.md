# Componentes da U4 `u4-full-page`

Fontes: `functional-spec.md` desta Unit, `interaction-spec.md`, `design-system-mapping.md` e `components.md`.

## Hierarquia

```
Página
├── SkipLink (U1)
├── Topo (U1) + SectionNav "Seções do site"
├── main
│   ├── Chamada principal (U1)
│   │   ├── InviteForm ou a frase sem JavaScript (U1), no lugar #convite
│   │   └── AppPreview
│   ├── "Em resumo"
│   ├── Funcionalidades (#funcionalidades)
│   ├── Como funciona (#como-funciona)
│   ├── Simulado e real
│   │   └── ModeResults
│   ├── Segurança (#seguranca)
│   ├── Facilidades
│   ├── Perguntas (#perguntas)
│   │   └── FaqAccordion
│   └── Chamada final
└── Rodapé
```

Só FaqAccordion tem estado. AppPreview é HTML pronto, e o script só liga e desliga o foco da região. O resto é HTML sem script.

## Componentes

### SectionNav

- Quatro links para as seções. Aparece a partir de 1120 px.
- Nome acessível: "Seções do site".

### AppPreview

- Etiqueta visível "Exemplo ilustrativo", lida pelo leitor de tela.
- Região de rolagem "Tabela da prévia do app". Dentro dela, a imagem "Prévia do app, exemplo ilustrativo": título "Scanner", fonte e quatro tokens.
- Fora da região, a imagem "Saldos de exemplo, PAPER e REAL, valores ilustrativos": os dois saldos, em blocos separados.
- O conteúdo das duas imagens fica escondido do leitor de tela.

| Token | Preço | 24h | Cobertura |
|---|---|---|---|
| GATO | US$ 0,004812 | ▲ +12,4% | Completa |
| LUA | US$ 0,000931 | ▼ −3,1% | Completa |
| FOGO | US$ 0,0127 | ▲ +4,8% | Parcial |
| ONDA | desconhecido | — | desconhecido |

### ModeResults

- Imagem "Resultado por modo, valores ilustrativos": o bloco do simulado, com o traço do gráfico e "Simulado: não é dinheiro real.", e o bloco do real, com "Valores ilustrativos.".
- Os blocos empilham em toda largura, como no canvas. Nada rola.

### FaqAccordion

| Propriedade | Conteúdo |
|---|---|
| items | As seis perguntas e respostas do catálogo |
| initiallyOpen | A primeira |

| Estado | Marcação |
|---|---|
| Estático | h3 com o texto; todas as respostas visíveis |
| Ativo | h3 com um botão; `aria-expanded` diz se está aberta, e `aria-controls` aponta para a resposta; a resposta fechada usa `hidden` |

O sinal "+" ou "−" fica escondido do leitor de tela e só existe no estado ativo. O primeiro desenho no navegador é igual ao HTML do build, e a troca para o estado ativo vem depois.

### Seções e rodapé

- Cartões, passos, itens de segurança e facilidades são listas de textos do catálogo.
- Ícones: `lucide-react` ou o traço do canvas, sempre escondidos do leitor de tela.
- Rodapé: marca e descrição, navegação "Produto", navegação "Legal", contato, aviso de risco e "Cubo Tecnologia".

## Integração

| Com | Como |
|---|---|
| Formulário da U1 | "Pedir convite" da chamada final usa o mesmo movimento de foco do topo |
| App | Endereço fixado no build, como na U1, para "Entrar" e os três links legais |
| API | Nenhuma chamada nova |
| CSP (C8) | O script continua um arquivo só, da mesma origem; o arquivo da CSP não muda de forma |

## Tema

As cores só do site entram em `site-theme.css`, nas duas paletas, como em `design-system-mapping.md`. O fundo da chamada principal usa o `--hero` do app, que já tem os dois valores do canvas (#EEF1FF e #11131A); a variável `--site-hero` prevista não é criada. A cópia do tema do app não muda.

## Validação

Não há formulário novo. A validação do e-mail é a da U1.
