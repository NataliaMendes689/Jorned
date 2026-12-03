# Corrida de Kart no Terminal (Node.js) — DIO

![Corrida Kart](../../../docs/capas/43-corrida-kart.png)

Resolução do desafio de projeto de **simulador de corrida de kart** da [Formação Node.js da DIO](https://github.com/digitalinnovationone/formacao-nodejs/tree/main/03-projeto-mario-kart). Toda a lógica roda no terminal: dois pilotos disputam a corrida em rodadas decididas por dado e pelos atributos de cada um.

O enunciado original usa personagens de uma franquia comercial. Aqui eles foram trocados por **pilotos originais** (Faísca, Brisa, Musgo, Brasa, Garoa e Rochedo), com os mesmos perfis de atributo. A mecânica é a mesma.

## Desafio proposto

- [x] **Dois pilotos**, cada um num objeto com `VELOCIDADE`, `MANOBRABILIDADE`, `PODER` e `PONTOS`.
- [x] **Pista aleatória de 5 rodadas**, e cada rodada sorteia um bloco: RETA, CURVA ou CONFRONTO.
- [x] **RETA:** dado de 6 lados + `VELOCIDADE`, e quem vence ganha um ponto.
- [x] **CURVA:** dado de 6 lados + `MANOBRABILIDADE`, e quem vence ganha um ponto.
- [x] **CONFRONTO:** dado de 6 lados + `PODER`, e quem perde, perde pontos.
- [x] **Nenhum piloto fica com pontuação negativa.**
- [x] **Vence quem acumular mais pontos.**
- [x] **Extras do enunciado:** no confronto, o golpe é sorteado entre mancha de óleo (-1) e bomba (-2), e quem vence pode ganhar um turbo (+1).

| Piloto | Velocidade | Manobrabilidade | Poder |
|---|:-:|:-:|:-:|
| Faísca | 4 | 3 | 3 |
| Brisa | 3 | 4 | 2 |
| Musgo | 2 | 4 | 3 |
| Brasa | 5 | 2 | 5 |
| Garoa | 3 | 4 | 4 |
| Rochedo | 2 | 2 | 5 |

## Estrutura

- [`DesafioCorridaKart/`](DesafioCorridaKart/): **primeira entrega, fiel ao enunciado.** Um único [`src/index.js`](DesafioCorridaKart/src/index.js) com Faísca contra Garoa, as regras do desafio e os extras.
- [`melhorando-repos/`](melhorando-repos/): **evolução em módulos ES.**
  - Motor de corrida puro, que devolve cada rodada como dado, separado da narração no terminal.
  - Escolha dos pilotos pelo console, por número ou nome, perguntando de novo quando a resposta é inválida.
  - Semente (`--semente`) que reproduz a mesma corrida.
  - Número de rodadas configurável e modo não interativo por argumentos.
  - 14 testes com `node:test` e 100% de cobertura de linhas, branches e funções, sem nenhuma dependência.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Execução

```powershell
cd DesafioCorridaKart
npm start

cd ../melhorando-repos
npm test                                     # 14 testes, 100% de cobertura
npm start                                    # escolhe os pilotos no console
node bin/corrida.js --piloto1 brasa --piloto2 garoa --semente 42
```

```text
🏁 Rodada 5 — 🥊 CONFRONTO
   Faísca 🎲 4 + poder 3 = 7
   Garoa 🎲 2 + poder 4 = 6
   Faísca acertou uma mancha de óleo: Garoa perdeu 1 ponto(s). Faísca ganhou um turbo 🚀 (+1).
   Placar: Faísca 1 × 1 Garoa
```
