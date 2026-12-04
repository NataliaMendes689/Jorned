# Views e triggers — primeira entrega

Scripts MySQL 8.4 para rodar em ordem, do `01` ao `07`:

| Script | Conteúdo |
|---|---|
| [`01_company_esquema.sql`](01_company_esquema.sql) | Banco `company`: `department`, `employee`, `dept_locations`, `project`, `works_on` e `dependent` |
| [`02_company_dados.sql`](02_company_dados.sql) | Dados fictícios: 5 departamentos (um sem empregados nem gerente), 12 empregados, 4 projetos, 4 dependentes |
| [`03_company_views.sql`](03_company_views.sql) | As 5 views do desafio e um `SELECT` de cada |
| [`04_company_usuarios.sql`](04_company_usuarios.sql) | Usuários `gerente` e `employee` com `GRANT SELECT` nas views |
| [`05_ecommerce_esquema.sql`](05_ecommerce_esquema.sql) | Banco `ecommerce`: `cliente`, `cliente_excluido`, `colaborador`, `historico_salario` |
| [`06_ecommerce_triggers.sql`](06_ecommerce_triggers.sql) | `trg_cliente_before_delete`, `trg_colaborador_before_insert`, `trg_colaborador_before_update` |
| [`07_exemplos.sql`](07_exemplos.sql) | Exclusão de cliente, novo colaborador e reajuste que disparam os gatilhos |

## Parte 1: views e permissões

| View | Resposta com os dados de exemplo |
|---|---|
| `vw_empregados_por_departamento_local` | 8 linhas; Pesquisa tem 5 empregados em cada uma das 3 cidades, Inovação aparece com 0 |
| `vw_departamentos_gerentes` | 4 departamentos com gerente; Inovação ainda sem gerente |
| `vw_projetos_mais_empregados` | Laboratório Vivo e Sensor Aurora com 3 empregados, depois os outros dois com 2 |
| `vw_projetos_departamentos_gerentes` | 4 projetos com o departamento responsável e o gerente |
| `vw_empregados_dependentes_gerentes` | 4 empregados com dependentes; 3 são gerentes e Caio Valente não é |

A view fica guardada no banco como uma "tabela", então recebe `GRANT` como qualquer tabela:

| Usuário | Pode ler | Não pode ler |
|---|---|---|
| `gerente` | as 5 views, `employee` e `department` | as demais tabelas |
| `employee` | `vw_projetos_mais_empregados` (só projeto, local e quantidade) | qualquer dado de departamento ou gerente |

## Parte 2: gatilhos

| Gatilho | Quando | O que faz |
|---|---|---|
| `trg_cliente_before_delete` | `BEFORE DELETE` em `cliente` | Copia o cliente para `cliente_excluido` com a data da exclusão |
| `trg_colaborador_before_insert` | `BEFORE INSERT` em `colaborador` | Sem salário, usa o padrão do cargo; sem admissão, usa a data atual |
| `trg_colaborador_before_update` | `BEFORE UPDATE` em `colaborador` | Recusa salário-base zero ou negativo com `SIGNAL` e registra a mudança em `historico_salario` |
