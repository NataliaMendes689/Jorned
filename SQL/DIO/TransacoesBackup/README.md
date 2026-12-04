# Transações, backup e recovery em MySQL — DIO

![Transações, backup e recovery](../../../docs/capas/67-transacoes-backup.png)

Resolução do desafio de **transações, backup e recovery** da DIO num e-commerce em MySQL 8.4. Na Parte 1, um pedido com baixa de estoque é feito numa transação manual (`SET autocommit = 0`, `START TRANSACTION`, `COMMIT` e `ROLLBACK`). Na Parte 2, a mesma operação fica dentro de uma procedure que verifica erros e desfaz tudo (`ROLLBACK`) ou só uma parte (`ROLLBACK TO SAVEPOINT`). Na Parte 3, o `mysqldump` gera o backup de dois bancos com procedures, gatilhos e eventos, e o recovery restaura esses arquivos. Todos os dados são fictícios.

> Os exemplos CODE 1 a CODE 3 do enunciado da DIO eram imagens que não estavam disponíveis. Por isso os scripts seguem a sintaxe padrão do MySQL 8.4 (`SET autocommit`, `START TRANSACTION`, `DECLARE EXIT HANDLER FOR SQLEXCEPTION`, `SAVEPOINT`, `mysqldump --routines --triggers --events`).

## Desafio proposto

- [x] **Transação sem procedure**: autocommit desligado, consulta com `FOR UPDATE`, pedido, item e baixa de estoque confirmados com `COMMIT`, e uma desistência desfeita com `ROLLBACK`.
- [x] **Transação dentro de procedure** com `EXIT HANDLER`: erro desfaz o pedido inteiro; falha no segundo item volta só até o `SAVEPOINT`.
- [x] **Backup com `mysqldump`** do banco `ecommerce` e de dois bancos juntos (`ecommerce` e `fidelidade`), com procedures, gatilhos e eventos.
- [x] **Recovery**: restauração num banco novo e conferência de contagens e objetos.
- [x] **Arquivos de backup no GitHub** junto com os scripts, em [`DesafioTransacoesBackup/backup/`](DesafioTransacoesBackup/backup/).

## Estrutura

- [`DesafioTransacoesBackup/`](DesafioTransacoesBackup/): **primeira entrega**, fiel ao enunciado, com os dumps. Detalhes no [README da entrega](DesafioTransacoesBackup/README.md).
- [`melhorando-repos/`](melhorando-repos/): **a mesma solução endurecida e testada.**
  - Procedures com `RESIGNAL`, pedido em lote com um `SAVEPOINT` por item e expiração agendada por evento.
  - Testes provam que a falha no meio da transação não deixa nada pela metade, que `FOR UPDATE` impede vender a última unidade duas vezes e que a ordem fixa de bloqueio evita deadlock.
  - Ciclo backup → `DROP DATABASE` → restauração comparado por `CHECKSUM TABLE`.
  - **41 testes pytest** contra um MySQL 8.4 real, cobertura de 100% e gate que exige teste para cada procedure, gatilho e evento.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Execução

Primeira entrega (o MySQL sobe pelo `docker-compose.yml` da versão melhorada):

```bash
cd melhorando-repos && docker compose up -d --wait && cd ../DesafioTransacoesBackup
cat 0*.sql | docker compose -f ../melhorando-repos/docker-compose.yml exec -T -e MYSQL_PWD=transacoes mysql mysql -uroot --default-character-set=utf8mb4 -t
./backup.sh
./restore.sh
```

Versão melhorada, com os testes:

```bash
cd melhorando-repos
docker compose up -d --wait
python -m pip install -r requirements.txt
python -m pytest
docker compose down -v
```
