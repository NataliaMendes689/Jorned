# Views e triggers em MySQL — DIO

![Views e triggers](../../../docs/capas/64-views-triggers.png)

Resolução do desafio **Personalizando acessos com views e criando gatilhos** da DIO. Na Parte 1, o cenário COMPANY recebe cinco views e contas de usuário com permissões diferentes sobre elas. Na Parte 2, um e-commerce recebe gatilhos `BEFORE DELETE` (arquivo de contas excluídas) e `BEFORE UPDATE` (salário-base dos colaboradores). Todos os dados são fictícios.

> Os exemplos CODE 1 a CODE 4 do enunciado da DIO eram imagens que não estavam disponíveis. Por isso os scripts seguem a sintaxe padrão do MySQL 8.4 (`CREATE VIEW`, `CREATE USER`, `GRANT SELECT ON banco.view TO usuario`, `CREATE TRIGGER ... BEFORE DELETE/UPDATE`).

## Desafio proposto

- [x] **Empregados por departamento e localidade** (`vw_empregados_por_departamento_local`).
- [x] **Departamentos e seus gerentes** (`vw_departamentos_gerentes`).
- [x] **Projetos com mais empregados, em ordem decrescente** (`vw_projetos_mais_empregados`).
- [x] **Projetos, departamentos e gerentes** (`vw_projetos_departamentos_gerentes`).
- [x] **Empregados com dependentes e se são gerentes** (`vw_empregados_dependentes_gerentes`).
- [x] **Permissões por tipo de conta:** `gerente` lê as views de empregados, departamentos e gerentes; `employee` só lê os projetos, sem dados de departamento ou gerente.
- [x] **Trigger de remoção (`BEFORE DELETE`)**: a conta excluída do cliente é copiada para um histórico.
- [x] **Trigger de atualização (`BEFORE UPDATE`)**: o salário-base do colaborador é validado e cada mudança vai para o histórico; um `BEFORE INSERT` preenche os padrões de novos colaboradores.

## Estrutura

- [`DesafioViewsTriggers/`](DesafioViewsTriggers/): **primeira entrega**, fiel ao enunciado. Detalhes no [README da entrega](DesafioViewsTriggers/README.md).
- [`melhorando-repos/`](melhorando-repos/): **a mesma solução endurecida e testada.**
  - Views `SQL SECURITY DEFINER`, papéis (`CREATE ROLE`) com o privilégio no papel e não no usuário, e uma ficha atualizável `WITH CHECK OPTION`.
  - Testes conectam como cada usuário: o `SELECT` permitido funciona e o proibido falha com o erro 1142.
  - Gatilhos com `SIGNAL`, piso salarial por cargo, recusa de redução e histórico com data e hora.
  - **55 testes pytest** contra um MySQL 8.4 real, cobertura de 100% e gate que exige teste para cada view, concessão, papel e gatilho.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Execução

Primeira entrega, só com Docker:

```bash
docker run -d --name views-mysql -e MYSQL_ROOT_PASSWORD=views mysql:8.4
until docker exec views-mysql mysqladmin ping -h 127.0.0.1 -uroot -pviews --silent; do sleep 2; done
cd DesafioViewsTriggers
cat 0*.sql | docker exec -i views-mysql mysql -uroot -pviews --default-character-set=utf8mb4 -t
docker rm -f views-mysql
```

Versão melhorada, com os testes:

```bash
cd melhorando-repos
docker compose up -d --wait
python -m pip install -r requirements.txt
python -m pytest
docker compose down -v
```
