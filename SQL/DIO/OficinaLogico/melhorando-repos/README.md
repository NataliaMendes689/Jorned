# Oficina lógico — `melhorando-repos`

O [esquema da primeira entrega](../DesafioOficinaLogico/) endurecido em MySQL 8.4. As regras da narrativa da oficina, que no [conceitual em PostgreSQL](../../OficinaConceitual/melhorando-repos/) viraram triggers e FKs compostas, aqui são impostas da mesma forma pelo MySQL. O banco recusa o dado inválido e mantém sozinho o valor da OS e o estoque.

| Arquivo | Conteúdo |
|---|---|
| [`sql/01_esquema.sql`](sql/01_esquema.sql) | Banco `oficina_segura`: 10 tabelas, 12 `CHECK`, 15 triggers, 1 função, 1 procedure, 3 views e 3 índices extras |
| [`sql/02_dados.sql`](sql/02_dados.sql) | Os mesmos dados fictícios da primeira entrega, inseridos pelo caminho que as regras permitem (OS aberta, itens, autorização, execução, conclusão) |
| [`sql/03_consultas.sql`](sql/03_consultas.sql) | 12 consultas nomeadas (`-- @name:`), com CTE e window functions |
| [`tests/`](tests/) | 61 testes pytest (PyMySQL) contra um MySQL real |
| [`docker-compose.yml`](docker-compose.yml) | MySQL 8.4 na porta 53307 |

## Como cada regra é garantida

| Regra | Mecanismo no MySQL |
|---|---|
| Só a equipe designada executa | `os_servico.id_equipe` é copiado da OS por trigger. Duas FKs compostas: `(numero_os, id_equipe)` → `ordem_servico (numero, id_equipe)` e `(id_equipe, executado_por)` → `equipe_mecanico`. Um mecânico de fora da equipe é recusado por `fk_os_servico_executor` |
| A equipe não troca depois da avaliação | `trg_os_bu` bloqueia mudança de veículo, equipe e tipo fora de `ABERTA`; com serviços lançados, a FK composta também impede |
| Valor = serviços + peças | `trg_os_bu` recalcula `valor` dos itens em toda atualização da OS, ignorando o valor digitado. Os triggers `AFTER` dos itens chamam `recalcular_valor`, que só "toca" a OS |
| Preço da tabela de referência | O item copia `valor_mao_obra` ou `peca.valor` na inclusão; reajustes posteriores não mudam OS emitidas |
| Orçamento congela | Itens só entram, mudam ou saem com a OS `ABERTA` |
| Autorização antes da execução | `autorizada_em` é preenchida na passagem para `AUTORIZADA` e não muda depois. Execução de serviço só com a OS `EM_EXECUCAO`, e a execução registrada não é desfeita |
| Transições de status | `ABERTA → AGUARDANDO_AUTORIZACAO → AUTORIZADA → EM_EXECUCAO → CONCLUIDA`, `CANCELADA` só antes de autorizar. A OS só vai ao cliente com ao menos um serviço e só conclui com todos executados |
| Estoque de peças | Baixa na inclusão da peça na OS, ajuste na mudança de quantidade, devolução ao remover o item ou cancelar a OS. Sem saldo, `trg_os_peca_bi`/`trg_os_peca_bu` recusam; `ck_peca_estoque` segura qualquer outro caminho |
| Cadastro | Documento só com dígitos e no tamanho do tipo, placa no padrão antigo ou Mercosul (`REGEXP_LIKE`), ano plausível, preços positivos |

As mensagens dos triggers começam pelo nome do trigger (`trg_os_bu: há serviços não executados`). Assim o teste confere **qual** regra recusou.

`ck_os_valor` e `ck_os_autorizacao` ficam como defesa em profundidade: com o trigger ativo não há caminho para violá-las, e o teste `test_checks_seguram_mesmo_sem_o_trigger` remove `trg_os_bu` para provar que as `CHECK` seguram sozinhas.

## Views

- **`vw_os_resumo`**: cada OS com cliente, placa, equipe, mão de obra, peças e valor.
- **`vw_produtividade_mecanico`**: serviços executados e mão de obra por mecânico.
- **`vw_estoque_peca`**: estoque livre e unidades reservadas em OS que ainda não terminaram.

## Consultas com CTE e window functions

| Consulta | Técnica |
|---|---|
| `ranking_clientes` | CTE + `RANK() OVER` + percentual com `SUM() OVER ()` |
| `faturamento_acumulado` | `SUM() OVER (ORDER BY)` e `LAG()` para os dias entre entregas |
| `ultima_os_por_veiculo` | CTE + `ROW_NUMBER() OVER (PARTITION BY ...)` |
| `participacao_servicos` | Duas CTEs; o filtro de 20% é aplicado sobre o resultado da window function |
| `tempo_ate_autorizacao` | `AVG() OVER (PARTITION BY equipe)` ao lado do valor de cada OS |

As demais (`os_por_cliente`, `composicao_do_valor`, `os_aguardando_cliente`, `servicos_pendentes`, `equipes_e_mecanicos`, `mecanicos_produtivos`, `estoque_critico`) respondem as perguntas da primeira entrega usando as views.

Algumas respostas:

- **Ranking:** Transportes Exemplo (R$ 697,00, 43,02%), Ana Lima (R$ 593,00, 36,60%) e Bruno Reis (R$ 330,00, 20,37%).
- **Faturamento acumulado:** R$ 593,00 → R$ 923,00 → R$ 1.620,00, com 9 dias entre a segunda e a terceira entrega.
- **Estoque crítico:** o kit de embreagem tem 1 unidade livre e 1 reservada na OS 4. A recusa da OS 5 devolveu filtro e óleo ao estoque.

## Índices e planos de execução

Além dos índices das PKs, `UNIQUE` e FKs, o esquema cria três índices. Planos medidos com `EXPLAIN` depois de `ANALYZE TABLE`, com os dados de exemplo:

| Índice | Consulta atendida | `type` | `key` | `Extra` |
|---|---|---|---|---|
| `ix_os_status_emissao (status, data_emissao)` | fila de OS de um status por data | `ref` | `ix_os_status_emissao` | `Using where; Using index` |
| `ix_os_veiculo_emissao (id_veiculo, data_emissao)` | histórico de um veículo, mais recente primeiro | `ref` | `ix_os_veiculo_emissao` | `Backward index scan; Using index` |
| `ix_peca_estoque (estoque)` | peças abaixo de um saldo | `range` | `ix_peca_estoque` | `Using where; Using index` |

Por que cada um:

- **`ix_os_status_emissao`**: o painel da oficina lista OS por status (abertas, aguardando cliente). O filtro vira `ref` e a ordem por data sai do índice, sem `filesort`.
- **`ix_os_veiculo_emissao`**: também serve à FK `fk_os_veiculo`, então não há índice duplicado. O histórico do veículo é lido só do índice, de trás para frente.
- **`ix_peca_estoque`**: a reposição consulta poucas peças com saldo baixo entre muitas com estoque normal.

```text
EXPLAIN SELECT numero FROM ordem_servico WHERE id_veiculo = 3 ORDER BY data_emissao DESC;
| id | select_type | table         | type | possible_keys         | key                   | key_len | ref   | rows | Extra                            |
|  1 | SIMPLE      | ordem_servico | ref  | ix_os_veiculo_emissao | ix_os_veiculo_emissao | 4       | const |    2 | Backward index scan; Using index |
```

O teste `test_consulta_usa_o_indice` roda os três `EXPLAIN` e falha se o otimizador deixar de usar o índice ou passar a fazer `filesort`.

## Testes

Cada teste recria o banco do zero (`01_esquema.sql` + `02_dados.sql`). Os scripts usam `DELIMITER`, que o PyMySQL não entende; o módulo [`tests/sqlscript.py`](tests/sqlscript.py) divide os comandos e separa as consultas nomeadas.

| Arquivo | Testes | O que verifica |
|---|---|---|
| `test_regras.py` | 23 | Tenta violar cada regra e confere a constraint ou o trigger que recusou |
| `test_consultas.py` | 17 | Resposta exata de cada uma das 12 consultas, views e planos com índice |
| `test_primeira_entrega.py` | 13 | Os scripts da primeira entrega carregam no MySQL, as 14 consultas rodam, cada uma tem pergunta e as cláusulas pedidas estão presentes |
| `test_sqlscript.py` | 7 | Leitor de scripts (`DELIMITER`, comentários, consultas nomeadas) |
| `test_catalogo.py` | 1 | Gate de regras: lê `information_schema` e exige um teste marcado com `@pytest.mark.regra` para cada `CHECK` e cada trigger |

- **Resultado:** 61 testes passando.
- **Cobertura Python:** 100% de linhas e de branches (`--cov-branch --cov-fail-under=100` no [`pytest.ini`](pytest.ini)).
- **Cobertura de regras:** as 12 `CHECK` e os 15 triggers do banco têm teste.

## Como usar

```bash
docker compose up -d --wait
python -m pip install -r requirements.txt
python -m pytest                   # 61 testes + gate de cobertura
docker compose down -v
```

- A porta padrão é 53307. Se ela estiver reservada na máquina (acontece no Windows com Hyper-V), use outra: `MYSQL_PORT=53407 docker compose up -d --wait` e rode o pytest com a mesma variável.
- Para explorar à mão, conecte em `127.0.0.1:53307` (usuário `root`, senha `oficina`) e rode os três scripts em ordem.
