# Oficina — `melhorando-repos`

O [esquema conceitual](../DesafioOficina/) implementado em PostgreSQL 17, com cada frase da narrativa transformada numa regra que o banco faz valer.

| Script | Conteúdo |
|---|---|
| [`sql/01_esquema.sql`](sql/01_esquema.sql) | Tabelas, `ENUM status_os` e triggers |
| [`sql/02_dados.sql`](sql/02_dados.sql) | Dados sintéticos: uma revisão concluída e um conserto aguardando o cliente |
| [`sql/03_consultas.sql`](sql/03_consultas.sql) | Consultas nomeadas: valor das OS, serviços por mecânico e OS aguardando cliente |

## Da narrativa para o banco

| Narrativa | Mecanismo no PostgreSQL |
|---|---|
| "calcula-se o valor de cada serviço consultando a tabela de referência" | Trigger copia `valor_mao_obra` para o item, mesmo que outro valor seja informado |
| "o valor de cada peça também irá compor a OS" | Trigger recalcula `ordem_servico.valor` = serviços + peças a cada mudança |
| "o cliente autoriza a execução" | Ciclo de status por trigger; `autorizada_em` é preenchido pelo banco e um `CHECK` impede forjá-lo |
| "a mesma equipe avalia e executa" | `os_servico` repete `id_equipe` com FK `(numero_os, id_equipe)` para a OS e FK `(id_equipe, executado_por)` para `equipe_mecanico` |
| Orçamento estável | Itens só mudam com a OS `ABERTA`; reajuste na tabela de referência não altera OS emitida |
| Execução ordenada | Registrar execução exige OS `EM_EXECUCAO`; `CONCLUIDA` exige todos os serviços executados |
| Dados do veículo | Placa `ABC1234` ou Mercosul `ABC1D23`, ano entre 1950 e o ano seguinte |

## Como usar

```powershell
docker compose up -d --wait
python -m pip install -r requirements.txt
python -m pytest -q tests          # 21 testes contra o PostgreSQL do compose
docker compose down -v
```
