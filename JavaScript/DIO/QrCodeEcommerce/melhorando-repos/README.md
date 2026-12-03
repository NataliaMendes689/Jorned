# QR Code para E-commerce — `melhorando-repos`

Evolução da [primeira entrega](../DesafioQrCode/) **sem nenhuma dependência**. Inclui um codificador de QR Code próprio, ferramentas pensadas para o uso real numa loja (link com campanha, etiquetas em lote) e um gerador de senhas criptograficamente seguro. São 42 testes `node:test` com 100% de cobertura de linhas, branches e funções.

## Codificador de QR Code (`src/qrcode.js`)

| Etapa | Implementação |
|---|---|
| Dados | Texto em UTF-8, **modo byte** com contador de 8 bits (v1–9) ou 16 bits (v10), terminador e preenchimento `0xEC`/`0x11` |
| Versão | A menor entre 1 e 10 em que o conteúdo cabe no nível escolhido; acima disso, `RangeError` claro |
| Correção de erros | **Reed-Solomon** em GF(256) com polinômio `0x11D`, blocos em dois grupos e intercalação por coluna |
| Matriz | Padrões de localização, separadores, temporização, alinhamento, módulo escuro e informação de versão (v7+) com BCH(18,6) |
| Máscara | As 8 máscaras são avaliadas pela penalidade da norma (sequências, blocos 2x2, falso padrão de localização e equilíbrio de escuros), e vence a menor |
| Formato | Nível + máscara com BCH(15,5) e XOR `0x5412`, gravado nas duas cópias |

### Como a correção foi verificada

1. **Vetores publicados:** códigos Reed-Solomon do exemplo "HELLO WORLD" 1-M, palavras de formato L/M/Q/H com máscara 0 e palavra de versão 7.
2. **Matriz de referência:** o QR de `https://dio.me` (v1-M, máscara 3) é comparado módulo a módulo com uma fixture gerada pela biblioteca Python [`qrcode`](https://pypi.org/project/qrcode/).
3. **Comparação no CI:** `scripts/gerar-casos.js` produz 41 matrizes que cobrem as versões 1 a 10, os quatro níveis e todas as máscaras. O `scripts/comparar_referencia.py` exige que todas sejam idênticas às da biblioteca de referência.
4. **Leitura real:** localmente, as etiquetas SVG foram rasterizadas no Edge e lidas pelo `cv2.QRCodeDetector` do OpenCV com o link completo. Na bateria de 41 matrizes, o OpenCV leu 39. As duas restantes (v8 e v9, máscara 1, conteúdo muito repetitivo) são idênticas às da biblioteca de referência, então a falha é do detector com esse padrão de listras, não da codificação.

## Ferramentas de e-commerce

- **`link.js`:** aceita só `http`/`https`, recusa links com usuário e senha e acrescenta `utm_source=qrcode`, `utm_medium=impresso` e `utm_campaign=<campanha>`, preservando a query existente. Avisa quando o link é `http`.
- **`catalogo.js`:** lê o CSV `sku,nome,url` (campos entre aspas, BOM e CRLF). Valida o SKU, detecta SKUs repetidos e reporta erros com o número da linha sem interromper as linhas boas.
- **`render.js`:** gera o terminal com meio-blocos (duas linhas de módulos por linha de texto) e um SVG com um único `path`, `crispEdges`, zona de silêncio de 4 módulos e `<title>` acessível.
- **`senha.js`:** usa `crypto.randomInt`, garante um caractere de cada classe escolhida, embaralha com Fisher-Yates, exclui caracteres ambíguos (0/O, 1/l/I) e calcula a entropia. Lê as mesmas variáveis do `.env` da primeira entrega, com validação estrita.
- **`cli.js`:** traz o menu interativo e os subcomandos `qrcode`, `senha` e `lote`. Todo efeito colateral passa por um objeto `io`, o que permite testar a CLI inteira. Os códigos de saída são `0` (ok), `1` (erro ou linhas ignoradas no lote) e `2` (uso incorreto).

## Como executar e testar

```powershell
npm test                                   # 42 testes, 100% de cobertura
node bin/kit.js                            # menu interativo
node bin/kit.js qrcode https://loja.exemplo.com/p/1 --campanha vitrine --nivel Q
node bin/kit.js qrcode https://loja.exemplo.com/p/1 --svg produto.svg
node bin/kit.js lote exemplos/catalogo.csv --saida etiquetas --campanha loja-fisica
node bin/kit.js senha --tamanho 20 --sem-simbolos

# Verificação contra a biblioteca de referência (Python)
pip install qrcode
node scripts/gerar-casos.js casos.json
python scripts/comparar_referencia.py casos.json
```
