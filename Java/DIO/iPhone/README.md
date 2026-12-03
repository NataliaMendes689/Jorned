# iPhone em UML e Java — DIO

![iPhone UML](../../../docs/capas/44-iphone-uml.png)

Resolução do desafio **Modelagem e Diagramação de um Componente iPhone** da DIO. A partir do vídeo de lançamento do iPhone, o aparelho foi modelado em UML com três papéis (Reprodutor Musical, Aparelho Telefônico e Navegador na Internet), e as classes e interfaces viraram arquivos `.java`.

## Desafio proposto

- [x] **Análise do lançamento:** o aparelho é apresentado como "um iPod, um telefone e um comunicador de internet".
- [x] **Diagrama UML** de classes e interfaces dos três papéis, em Mermaid (renderizado pelo GitHub logo abaixo) e em PlantUML ([`DesafioIphone/docs/iphone.puml`](DesafioIphone/docs/iphone.puml)).
- [x] **Interfaces `.java`:** `ReprodutorMusical`, `AparelhoTelefonico` e `NavegadorInternet`.
- [x] **Classe `.java`:** `Iphone`, que implementa as três interfaces.

```mermaid
classDiagram
    direction TB
    class ReprodutorMusical {
        <<interface>>
        +tocar() void
        +pausar() void
        +selecionarMusica(musica: String) void
    }
    class AparelhoTelefonico {
        <<interface>>
        +ligar(numero: String) void
        +atender() void
        +iniciarCorreioVoz() void
    }
    class NavegadorInternet {
        <<interface>>
        +exibirPagina(url: String) void
        +adicionarNovaAba() void
        +atualizarPagina() void
    }
    class Iphone
    ReprodutorMusical <|.. Iphone
    AparelhoTelefonico <|.. Iphone
    NavegadorInternet <|.. Iphone
```

## Estrutura

- [`DesafioIphone/`](DesafioIphone/): **primeira entrega, fiel ao enunciado.** As três interfaces, a classe `Iphone` com os métodos que imprimem a ação, e um `Main` que usa o mesmo aparelho por cada interface.
- [`melhorando-repos/`](melhorando-repos/): **evolução em Java 21.**
  - Cada papel em seu pacote, com um componente que guarda estado de verdade: faixa atual, linha telefônica e abas com histórico.
  - O `Iphone` delega para os componentes (composição) e coordena a regra que nenhum deles conhece sozinho: a música pausa quando a chamada começa e volta quando ela termina.
  - Validação de número de telefone, endereço web e transições de estado fora de ordem.
  - 19 testes JUnit 5 com 100% de cobertura de linhas e branches, exigida pelo JaCoCo.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Execução

```powershell
cd DesafioIphone
mvn -B verify
java -cp target/classes br.com.dio.iphone.Main

cd ../melhorando-repos
mvn -B verify                       # 19 testes, 100% de cobertura
java -jar target/iphone-modelado-2.0.0.jar
```
