# Corrida de Kart — `melhorando-repos`

Evolução da [primeira entrega](../DesafioCorridaKart/). As regras são as mesmas. O que muda é a organização: o motor não escreve nada na tela e não sorteia nada sozinho, então cada regra pode ser testada com dados escolhidos a dedo.

```mermaid
flowchart LR
    Console["bin/corrida.js<br/>readline + process"] --> CLI["cli.js<br/>argumentos e escolha dos pilotos"]
    CLI --> Motor["corrida.js<br/>motor puro"]
    Sorteio["sorteio.js<br/>mulberry32 com semente"] --> Motor
    Pilotos["pilotos.js<br/>elenco congelado"] --> CLI
    Motor --> Narrador["narrador.js<br/>linhas do terminal"]
```

## Evoluções aplicadas

| Primeira entrega (`DesafioCorridaKart/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Pilotos fixos no código | Escolha pelo console, por número ou nome (sem diferenciar acento e maiúscula), perguntando de novo se inválido ou repetido |
| `Math.random` direto, corrida impossível de repetir | `criarSorteio(semente)` com mulberry32: a mesma semente gera a mesma corrida |
| Regras e `console.log` misturados | `correr()` devolve rodadas, placar e vencedor como dados; `narrar()` gera o texto |
| Pontos guardados mutando o objeto do piloto | Elenco congelado com `Object.freeze`; o placar vive só no resultado da corrida |
| Sempre 5 rodadas | `--rodadas` de 1 a 50 |
| Só modo interativo fixo | `--piloto1`, `--piloto2`, `--rodadas` e `--semente`, com código de saída 2 para argumento inválido e 1 para entrada encerrada |
| Sem testes | 14 testes `node:test` com 100% de linhas, branches e funções, usando um sorteio roteirizado que escolhe cada dado |

## Como usar

```powershell
npm test
npm start
node bin/corrida.js --piloto1 1 --piloto2 rochedo --rodadas 7 --semente 2026
```

```text
Pilotos disponíveis:
  1. Faísca   velocidade 4 · manobrabilidade 3 · poder 3
  ...
Piloto 1 (número ou nome): 9
"9" não está na lista. Tente de novo.
Piloto 1 (número ou nome): faisca
Piloto 2 (número ou nome): garoa
🏁🚨 Corrida entre Faísca e Garoa começando...
```
