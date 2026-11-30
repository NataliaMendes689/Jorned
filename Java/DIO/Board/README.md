# Board de Tarefas (Java) — DIO

![Board Java](../../../docs/capas/20-board-java.png)

Implementação do desafio de projeto **Criando seu Board de Tarefas com Java** da trilha Java da DIO, baseado em [`digitalinnovationone/board`](https://github.com/digitalinnovationone/board) (branch `master`). O projeto pratica persistência com JDBC puro, migrations, camadas de acesso a dados e serviços e menus de console.

## Estrutura

- [`DesafioBoard/`](DesafioBoard/) — **Primeira entrega (fiel ao desafio oficial):** Gradle, pacote `br.com.dio` com as mesmas camadas e classes do projeto oficial — `dto`, `exception`, `persistence` (`config`, `converter`, `dao`, `entity`, `migration`), `service` e `ui` (`MainMenu` e `BoardMenu`) — e os 5 changelogs SQL do Liquibase.
- [`melhorando-repos/`](melhorando-repos/) — **Evolução profissional em Java 21:** Maven, domínio com `record`s e invariantes nos construtores, `CardWorkflow` com as regras de movimentação, casos de uso sobre portas de repositório, adaptadores JDBC e em memória, migração Flyway, transações explícitas, histórico de movimentação com os dois relatórios opcionais, UI de console testável, `-Xlint:all -Werror` e 42 testes **JUnit 5**.

## Regras do desafio

- Menu principal: criar board, selecionar board, excluir board e sair.
- Board com nome e pelo menos 3 colunas: exatamente uma **inicial** (primeira), zero ou mais **pendentes**, uma **final** e uma de **cancelamento** (última).
- Card com título, descrição, data de criação e indicação de bloqueio, com histórico de motivos de bloqueio e desbloqueio.
- Cards avançam só para a próxima coluna, sem pular etapas; podem ir direto para o cancelamento a partir de qualquer coluna, exceto a final.
- Card bloqueado não se move até ser desbloqueado.
- Opcionais: relatório de tempo de cada card em cada coluna e relatório de bloqueios com duração e justificativas (implementados na versão melhorada).

## Decisões da primeira entrega

- **Build com Gradle** (`build.gradle.kts` + wrapper 8.8), como no oficial: o wrapper funcionou neste ambiente, então não houve troca para Maven.
- **Credenciais por variáveis de ambiente** (`BOARD_DB_URL`, `BOARD_DB_USER`, `BOARD_DB_PASSWORD`) com padrões locais `board/board` em `localhost:3307`, em vez de credenciais fixas.
- **`docker-compose.yml`** com MySQL 8.4 na porta 3307.
- **Scanner único** compartilhado entre `MainMenu` e `BoardMenu`: o oficial cria dois `Scanner` sobre `System.in`, o que quebra execuções com entrada redirecionada.

## Arquitetura da versão melhorada

```mermaid
flowchart LR
    UI[BoardConsole] --> In[Console.Input]
    UI --> Out[Console.Output]
    UI --> App[BoardService / CardService / ReportService]
    App --> Domain[Board · BoardColumn · Card · Block]
    App --> Rules[CardWorkflow / BoardRules]
    App --> Ports[Portas: repositórios, relatórios, TransactionRunner]
    Ports --> Jdbc[Adaptadores JDBC + Flyway]
    Ports --> Mem[InMemoryStore]
    Jdbc --> DB[(MySQL 8 / H2 modo MySQL)]
```

A tabela `card_movements` guarda a entrada e a saída de cada card em cada coluna; o relatório de tempo soma esses intervalos com `TIMESTAMPDIFF` no SQL, e o de bloqueios calcula a duração de cada registro de `blocks`. Intervalos ainda abertos são medidos até o instante do `Clock` injetado, o que deixa os testes determinísticos.

## Antes e depois

| Aspecto | Primeira entrega | melhorando-repos |
| --- | --- | --- |
| Build | Gradle + Lombok | Maven, Java 21, `-Xlint:all -Werror`, sem Lombok |
| Modelo | Entidades mutáveis com getters/setters | `record`s imutáveis com invariantes nos construtores |
| Regras | Espalhadas em `CardService` e `BoardMenu` | `BoardRules` (ordem das colunas) e `CardWorkflow` (movimento, cancelamento, bloqueio) |
| Erros | 3 exceções + `RuntimeException` genérica | Hierarquia `sealed` `DomainException` com 6 tipos |
| Persistência | DAOs acoplados à `Connection` | Portas + adaptadores JDBC e em memória |
| Transações | Commit/rollback manual em cada serviço | `TransactionRunner` explícito com rollback em exceção |
| Migrations | Liquibase (5 changelogs) | Flyway (`V1__create_board_schema.sql`) |
| Relatórios | Não implementados | Tempo por coluna e bloqueios com duração e motivos |
| Tempo | `OffsetDateTime.now()` direto | `java.time.Clock` injetado |
| UI | `Scanner` estático, `System.exit` | Portas `Console.Input`/`Output`, testada com console roteirizado |
| Qualidade | Sem testes | 42 testes JUnit 5 (domínio, aplicação, JDBC em H2 modo MySQL, UI) |

## Como executar e testar

```powershell
# Primeira entrega (Gradle)
cd DesafioBoard
docker compose up -d --wait
./gradlew installDist
./build/install/Board/bin/Board        # Windows: build\install\Board\bin\Board.bat
docker compose down -v

# Versão melhorada (Maven)
cd ../melhorando-repos
mvn -B verify                          # 42 testes, sem precisar de Docker
docker compose up -d --wait            # MySQL 8.4 na porta 3307
java -jar target/board-tarefas-2.0.0.jar
docker compose down -v
```

As duas versões foram executadas ponta a ponta contra o MySQL do `docker-compose.yml` com entrada roteirizada (criar board, criar card, mover, bloquear, tentar mover bloqueado, desbloquear, cancelar, consultar e, na versão melhorada, emitir os dois relatórios).

O CI em [`java-dio-ci.yml`](../../../.github/workflows/java-dio-ci.yml) compila a primeira entrega com Gradle e roda `mvn -B verify` na versão melhorada com Temurin 21.
