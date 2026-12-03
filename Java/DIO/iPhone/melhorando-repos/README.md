# iPhone — `melhorando-repos`

Evolução da [primeira entrega](../DesafioIphone/). Na primeira versão os métodos só imprimem a ação. Aqui cada papel guarda estado e recusa operações fora de ordem, e o aparelho coordena os três.

```mermaid
classDiagram
    direction LR
    class ReprodutorMusical {
        <<interface>>
        +selecionarMusica(titulo)
        +tocar()
        +pausar()
        +proximaMusica()
        +estadoReproducao() EstadoReproducao
        +musicaAtual() Optional~Musica~
    }
    class AparelhoTelefonico {
        <<interface>>
        +ligar(numero)
        +receberChamada(numero)
        +atender()
        +encerrar()
        +iniciarCorreioVoz()
        +estadoLinha() EstadoLinha
        +correioDeVoz() List~NumeroTelefone~
    }
    class NavegadorInternet {
        <<interface>>
        +exibirPagina(url)
        +adicionarNovaAba()
        +atualizarPagina()
        +voltar()
        +trocarParaAba(indice)
        +paginasAbertas() List~URI~
    }
    class Iphone {
        -retomarMusica: boolean
    }
    class Reprodutor
    class Telefone
    class Navegador
    class Musica {
        <<record>>
        titulo
        artista
        duracao
    }
    class NumeroTelefone {
        <<record>>
        digitos
    }
    ReprodutorMusical <|.. Iphone
    AparelhoTelefonico <|.. Iphone
    NavegadorInternet <|.. Iphone
    ReprodutorMusical <|.. Reprodutor
    AparelhoTelefonico <|.. Telefone
    NavegadorInternet <|.. Navegador
    Iphone *-- Reprodutor
    Iphone *-- Telefone
    Iphone *-- Navegador
    Reprodutor o-- "1..*" Musica
    Telefone --> NumeroTelefone
```

```mermaid
stateDiagram-v2
    [*] --> LIVRE
    LIVRE --> CHAMANDO: ligar
    LIVRE --> RECEBENDO: receberChamada
    CHAMANDO --> EM_CHAMADA: atender
    RECEBENDO --> EM_CHAMADA: atender
    RECEBENDO --> LIVRE: iniciarCorreioVoz
    CHAMANDO --> LIVRE: encerrar
    RECEBENDO --> LIVRE: encerrar
    EM_CHAMADA --> LIVRE: encerrar
```

## Evoluções aplicadas

| Primeira entrega (`DesafioIphone/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Uma classe com nove métodos que só imprimem | Um componente por papel (`Reprodutor`, `Telefone`, `Navegador`) e o `Iphone` delegando a eles |
| Papéis independentes | O aparelho coordena: a chamada pausa a música e o fim da chamada (ou o correio de voz) retoma, mas só se ela estava tocando |
| `tocar()` sem música escolhida funciona | A biblioteca é um `record Musica` validado; tocar, pausar e avançar sem faixa são recusados |
| `atender()` sem chamada funciona | A linha é uma máquina de estados (diagrama acima); o correio de voz guarda quem ligou |
| `exibirPagina("qualquer coisa")` funciona | Só `http`/`https` com host; cada aba tem o próprio histórico para `voltar()` |
| Sem testes | 19 testes JUnit 5, `-Xlint:all -Werror` e JaCoCo exigindo 100% de linhas e branches |

`Demonstracao` só imprime um roteiro no console e é a única classe fora da cobertura.

## Como usar

```powershell
mvn -B verify
java -jar target/iphone-modelado-2.0.0.jar
```

```text
Tocando: Bossa no Mar → TOCANDO
Chamada de 11999990000 → música PAUSADO
Chamada encerrada → música TOCANDO
Abas: [https://www.dio.me, https://github.com]
```
