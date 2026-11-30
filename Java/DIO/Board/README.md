# Board de Tarefas (Java) — DIO

Implementação do desafio de projeto **Criando seu Board de Tarefas com Java** da trilha Java da DIO, baseado em [`digitalinnovationone/board`](https://github.com/digitalinnovationone/board) (branch `master`). O projeto pratica persistência com JDBC puro, migrations com Liquibase, camadas DAO/serviço/DTO e menus de console.

## Estrutura

- [`DesafioBoard/`](DesafioBoard/) — **Primeira entrega (fiel ao desafio oficial):** pacote `br.com.dio` com as mesmas camadas e classes do projeto oficial — `dto`, `exception`, `persistence` (`config`, `converter`, `dao`, `entity`, `migration`), `service` e `ui` (`MainMenu` e `BoardMenu`) — e os 5 changelogs SQL do Liquibase (boards, colunas, cards, bloqueios e constraint de bloqueio).

## Regras do desafio

- Menu principal: criar board, selecionar board, excluir board e sair.
- Board com nome e pelo menos 3 colunas: exatamente uma **inicial** (primeira), zero ou mais **pendentes**, uma **final** e uma de **cancelamento** (última).
- Card com título, descrição, data de criação e indicação de bloqueio, com histórico de motivos de bloqueio e desbloqueio.
- Cards avançam só para a próxima coluna, sem pular etapas; podem ir direto para o cancelamento a partir de qualquer coluna, exceto a final.
- Card bloqueado não se move até ser desbloqueado.
- Menu do board: criar, mover, bloquear, desbloquear e cancelar card; ver board, coluna e card; voltar e sair.

## Decisões da entrega

- **Build com Gradle** (`build.gradle.kts` + wrapper 8.8), como no projeto oficial: o wrapper funcionou neste ambiente e `./gradlew installDist` gera o executável.
- **Credenciais por variáveis de ambiente** (`BOARD_DB_URL`, `BOARD_DB_USER`, `BOARD_DB_PASSWORD`) com padrões locais `board/board` em `localhost:3307`, em vez de credenciais fixas no código.
- **`docker-compose.yml`** com MySQL 8.4 na porta 3307 (projeto compose `dio-board`).
- **Scanner único** compartilhado entre `MainMenu` e `BoardMenu`: o oficial cria dois `Scanner` sobre `System.in`, e o primeiro consome a entrada em buffer, o que quebra execuções com entrada redirecionada.

## Como executar

```powershell
cd DesafioBoard
docker compose up -d --wait
./gradlew installDist
./build/install/Board/bin/Board        # Windows: build\install\Board\bin\Board.bat
docker compose down -v
```

Na inicialização, o Liquibase aplica os changelogs. Validação ponta a ponta feita com entrada roteirizada: criar board com 4 colunas, criar card, mover, bloquear, tentar mover (recusado por bloqueio), desbloquear, cancelar e consultar board e card.
