# Views e triggers — `melhorando-repos`

A [primeira entrega](../DesafioViewsTriggers/) endurecida e testada em MySQL 8.4: as permissões usam papéis, as views rodam com os privilégios de quem as definiu e cada gatilho tem um teste para cada ramo.

| Arquivo | Conteúdo |
|---|---|
| [`sql/01_company_esquema.sql`](sql/01_company_esquema.sql) | Banco `company_views`, o mesmo esquema COMPANY |
| [`sql/02_company_dados.sql`](sql/02_company_dados.sql) | Os mesmos dados fictícios da primeira entrega |
| [`sql/03_company_views.sql`](sql/03_company_views.sql) | As 5 views do desafio, a ficha atualizável e a view do empregado |
| [`sql/04_company_acessos.sql`](sql/04_company_acessos.sql) | Papéis `papel_gerente` e `papel_empregado`, usuários `ana_gerente` e `bruno_empregado` |
| [`sql/05_ecommerce.sql`](sql/05_ecommerce.sql) | Banco `ecommerce_gatilhos` com os 3 gatilhos |
| [`tests/`](tests/) | 55 testes pytest (PyMySQL) contra um MySQL real |
| [`docker-compose.yml`](docker-compose.yml) | MySQL 8.4 na porta `MYSQL_PORT` (padrão 53309) |

## Views

- Todas são `SQL SECURITY DEFINER`: o usuário só recebe `SELECT` na view, nunca nas tabelas por trás dela.
- `vw_projetos_mais_empregados` traz a coluna `posicao` (`DENSE_RANK`). O `ORDER BY` dentro da view é ignorado quando a consulta externa ordena, e a posição mantém o ranking explícito, empates incluídos.
- `vw_empregados_dependentes_gerentes` devolve `eh_gerente` como booleano (0/1).
- `vw_ficha_empregado` é atualizável e usa `WITH CASCADED CHECK OPTION`: o gerente reajusta salário e muda departamento pela view, mas não consegue mover alguém para a Diretoria, que a view esconde (erro 1369).
- `vw_projetos_e_horas` é a visão do empregado: projeto, pessoa e horas, sem departamento nem gerente.

## Acessos por papel

| Papel | Usuário | Privilégios |
|---|---|---|
| `papel_gerente` | `ana_gerente` | `SELECT` nas 5 views do desafio; `SELECT` e `UPDATE (salary, dno)` em `vw_ficha_empregado` |
| `papel_empregado` | `bruno_empregado` | `SELECT` em `vw_projetos_mais_empregados` e `vw_projetos_e_horas` |

O privilégio fica no papel e o usuário só recebe o papel (`SET DEFAULT ROLE ALL`), então trocar a política não exige mexer em cada conta. Os testes conectam como cada usuário: o `SELECT` permitido devolve linhas e o proibido falha com 1142 (`SELECT command denied`). O `UPDATE` de coluna fora da concessão falha com 1143.

## Gatilhos

| Gatilho | Regra |
|---|---|
| `trg_cliente_before_delete` | Copia o cliente para `cliente_arquivo` com `excluido_em` (`NOW(6)`) e `excluido_por` (`CURRENT_USER()`). A tabela não tem FK para `cliente`, para o registro sobreviver à exclusão |
| `trg_colaborador_before_insert` | Cargo inexistente é recusado; sem salário, usa o piso do cargo; abaixo do piso, recusa; sem admissão, usa a data atual |
| `trg_colaborador_before_update` | Salário zero ou negativo e redução são recusados com `SIGNAL SQLSTATE '45000'`; aumento grava antigo, novo e data/hora em `salario_historico` |

## Testes

- `test_views.py`: o resultado de cada view e o `CHECK OPTION`.
- `test_acessos.py`: cada `SELECT` permitido e proibido por usuário, a ligação usuário-papel e o `UPDATE` pela ficha.
- `test_gatilhos.py`: todos os ramos dos 3 gatilhos.
- `test_primeira_entrega.py`: a primeira entrega carrega, os usuários `gerente` e `employee` têm o acesso esperado e os exemplos dispararam os gatilhos.
- `test_catalogo.py`: gate que lê `information_schema` e `mysql.tables_priv` e exige um teste marcado com `cobre` para cada view, concessão, papel e gatilho.
- `test_sqlscript.py`: o leitor de scripts com `DELIMITER`.

```bash
docker compose up -d --wait
python -m pip install -r requirements.txt
python -m pytest
docker compose down -v
```
