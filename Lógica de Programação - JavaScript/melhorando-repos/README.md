# Lógica de Programação — JavaScript (`melhorando-repos`)

Reescrita modular dos projetos e desafios originais de JavaScript ([`Mergulhe com JavaScript`](../Mergulhe%20com%20JavaScript%20-%20Jogo%20do%20N%C2%B0%20Secreto/) e [`Funções e listas`](../L%C3%B3gica%20de%20programa%C3%A7%C3%A3o%20-%20Fun%C3%A7%C3%B5es%20e%20listas/)), preservando os arquivos originais e aplicando separação de domínio, ES Modules, `BigInt`, validação de entrada e testes automatizados com `node:test`.

## Melhorias aplicadas

| Antes (exercícios originais) | Depois (`melhorando-repos/`) |
|---|---|
| Estado global misturado com `document.querySelector`, `alert` e `prompt` | Classe [`SecretNumberGame`](src/secretNumberGame.js) 100% desacoplada do DOM, com histórico, score e validação estrita |
| Recursão potencialmente infinita para evitar números repetidos | Sorteio via pool embaralhado Fisher-Yates (`buildShuffledPool`), em $O(n)$ e sem estouro de pilha |
| Bug de variáveis comentadas em `calcAreaPerimetro` (`Módulo 3.js`) e `calculaIMC` sem retorno | Funções puras testadas em [`logicUtilities.js`](src/logicUtilities.js) (`calculateBmi`, `factorial` com `BigInt`, `circleMetrics`, `rectangleMetrics`, `analyzeNumbers`) |
| Sem testes automatizados | Suíte nativa `node --test` em [`test/`](test/) sem dependências externas |

## Como executar

```powershell
# Executar todos os testes automatizados (Node >= 20)
npm test
```

Para testar a interface web [`web/index.html`](web/index.html), sirva a pasta `melhorando-repos/` com qualquer servidor estático HTTP (necessário para carregar ES Modules no navegador).
