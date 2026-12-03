# Gerador de QR Code para E-commerce (Node.js) — DIO

![QR Code E-commerce](../../../docs/capas/50-qrcode-ecommerce.png)

Resolução do desafio de projeto **Gerador de QR Code para e-commerce** da formação Node.js da DIO, baseado em [`digitalinnovationone/formacao-nodejs/projeto-qrcode`](https://github.com/digitalinnovationone/formacao-nodejs/tree/main/projeto-qrcode). É um kit de utilidades de e-commerce que roda no terminal: gera QR Codes para links de produtos e senhas.

## Desafio proposto

- [x] **Gerador de QR Code no terminal** para links de produtos, sem interface gráfica.
- [x] **Menu de ferramentas** com validação da escolha: (1) QR Code ou (2) Senha.
- [x] **Projeto em camadas e escalável:** `prompts-schema/` (perguntas), `services/<ferramenta>/create.js` (fluxo) e `handle.js` (regra), para receber novas ferramentas sem mexer nas outras.
- [x] **Múltiplas dependências** gerenciadas pelo npm: `chalk`, `prompt` e `qrcode-terminal`.
- [x] **Variáveis de ambiente** (`.env`, carregado com `node --env-file`) para configurar a senha.
- [x] **README** com o passo a passo e os links úteis.

## Passo a passo da primeira entrega

1. Criei o projeto com `"type": "module"` e instalei `chalk`, `prompt` e `qrcode-terminal`.
2. Montei o `src/index.js` com o menu definido em `prompts-schema/prompt-schema-main.js`, aceitando só 1 ou 2.
3. Na ferramenta de QR Code, o `create.js` pergunta o link e o tamanho, e o `handle.js` desenha o código com `qrcode-terminal` (tamanho normal ou pequeno).
4. Na ferramenta de senha, o `permitted-characters.js` monta o conjunto de caracteres a partir das flags do `.env` e o `handle.js` sorteia `PASSWORD_LENGTH` caracteres.
5. Deixei o `.env.example` versionado; o `.env` real fica no `.gitignore`.

![Primeira entrega gerando um QR Code no terminal](images/primeira-entrega-terminal.png)

## Estrutura

- [`DesafioQrCode/`](DesafioQrCode/) — **Primeira entrega, fiel ao projeto da formação:** as mesmas camadas e dependências, com mensagens em português, o `PASSWORD_LENGTH` convertido explicitamente para número e o `.env` real fora do versionamento (fica só o `.env.example`).
- [`melhorando-repos/`](melhorando-repos/) — **Evolução sem nenhuma dependência:**
  - Codificador de QR Code escrito do zero: modo byte, versões 1 a 10, níveis L/M/Q/H, Reed-Solomon em GF(256) e escolha da máscara por penalidade.
  - Links validados com UTM de campanha.
  - Etiquetas SVG geradas em lote a partir de um CSV do catálogo.
  - Senhas com `crypto.randomInt`, um caractere de cada classe garantido e cálculo de entropia.
  - CLI com menu e subcomandos.
  - 42 testes `node:test` com 100% de cobertura. As matrizes também são conferidas, módulo a módulo, contra uma biblioteca de referência no CI.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

```mermaid
flowchart LR
    CLI["bin/kit.js → src/cli.js<br/>menu e subcomandos"] --> Link["link.js<br/>http(s) + UTM"]
    CLI --> Cat["catalogo.js<br/>CSV sku,nome,url"]
    CLI --> Senha["senha.js<br/>crypto.randomInt + entropia"]
    Link --> QR["qrcode.js<br/>bytes → RS → matriz → máscara"]
    Cat --> Link
    QR --> Render["render.js<br/>terminal ▀▄ / SVG"]
```

![Etiquetas geradas em lote a partir do CSV](images/etiquetas-em-lote.png)

## Primeira entrega x versão avançada

| Aspecto | `DesafioQrCode/` | `melhorando-repos/` |
|---|---|---|
| QR Code | `qrcode-terminal`, só no terminal | Codificador próprio, saída no terminal e em SVG |
| Correção de erros | Fixa na biblioteca | Nível L, M, Q ou H escolhido pelo usuário |
| Link | Qualquer texto | Só http(s), sem credenciais, com UTM de campanha e aviso para http |
| Volume | Um QR por vez | Lote de etiquetas a partir de CSV, com erros por linha |
| Senha | `Math.random`, pode não conter todas as classes | `crypto.randomInt`, uma de cada classe, sem caracteres ambíguos, com entropia |
| Configuração | Valor inválido no `.env` gera senha errada sem aviso | `.env` validado com mensagem clara |
| Dependências | 3 pacotes | Nenhuma |
| Testes | — | 42 testes, 100% de cobertura e comparação com biblioteca de referência |

## Links úteis

- Projeto de referência: [formacao-nodejs/projeto-qrcode](https://github.com/digitalinnovationone/formacao-nodejs/tree/main/projeto-qrcode)
- Especificação: ISO/IEC 18004 (QR Code), [tutorial de codificação da Thonky](https://www.thonky.com/qr-code-tutorial/), usado nos vetores de teste
- [Parâmetros UTM](https://support.google.com/analytics/answer/10917952) para medir vendas vindas do material impresso

## Como executar

```powershell
# Primeira entrega
cd DesafioQrCode
copy .env.example .env
npm install
npm start

# Versão avançada (sem npm install)
cd ../melhorando-repos
npm test
node bin/kit.js
node bin/kit.js qrcode https://loja.exemplo.com/p/1 --campanha vitrine --svg produto.svg
node bin/kit.js lote exemplos/catalogo.csv --saida etiquetas --campanha loja-fisica
node bin/kit.js senha --tamanho 20
```
