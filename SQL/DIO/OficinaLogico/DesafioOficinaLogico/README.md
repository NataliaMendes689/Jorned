# Projeto lógico da oficina — primeira entrega

Esquema lógico em MySQL 8 da oficina mecânica modelada no [desafio conceitual](../../OficinaConceitual/). As entidades e as premissas são as mesmas; aqui elas viram tabelas, chaves e constraints.

| Script | Conteúdo |
|---|---|
| [`01_esquema.sql`](01_esquema.sql) | `CREATE DATABASE oficina`, 10 tabelas com PKs, FKs, `UNIQUE`, 11 `CHECK` e `ENUM` |
| [`02_dados.sql`](02_dados.sql) | Dados fictícios: 6 clientes (4 PF, 2 PJ), 7 veículos, 5 mecânicos, 3 equipes, 5 serviços de referência, 6 peças e 8 OS |
| [`03_consultas.sql`](03_consultas.sql) | 14 consultas, cada uma precedida da pergunta que responde |

## Descrição do projeto lógico

### Contexto

Clientes levam veículos à oficina para conserto ou revisão. Uma equipe avalia o veículo e monta a ordem de serviço (OS) com os serviços, precificados por uma tabela de referência de mão de obra, e com as peças. O cliente autoriza, e a mesma equipe executa.

### Tabelas e chaves

- **`cliente`**: PK `id_cliente`, `tipo ENUM('PF','PJ')` e `documento` único. O `CHECK ck_cliente_documento` exige 11 dígitos para PF e 14 para PJ.
- **`veiculo`**: FK `id_cliente` (um cliente, vários veículos), `placa` única.
- **`mecanico`**: PK `codigo`, com nome, endereço e especialidade, como pede a narrativa.
- **`equipe`** e **`equipe_mecanico`**: N:N com PK composta. Um mecânico pode estar em mais de uma equipe.
- **`servico_referencia`**: a tabela de referência de mão de obra (`valor_mao_obra > 0`).
- **`peca`**: cadastro com valor e `estoque` não negativo.
- **`ordem_servico`**: FKs para veículo e equipe, `tipo ENUM('CONSERTO','REVISAO')`, `status ENUM` com o ciclo da OS, datas de emissão e de conclusão (`CHECK` de prazo), `valor` e `autorizada_em`.
- **`os_servico`** e **`os_peca`**: associativas N:N com PK composta `(numero_os, codigo)`, quantidade positiva e o `valor_unitario` copiado na emissão.

### Como o conceitual foi mapeado

- **A equipe fica na OS, não no veículo.** O mesmo veículo pode voltar e ser atendido por outra equipe.
- **Ciclo de status em `ENUM`:** `ABERTA` → `AGUARDANDO_AUTORIZACAO` → `AUTORIZADA` → `EM_EXECUCAO` → `CONCLUIDA`, ou `CANCELADA` antes de autorizar.
- **Autorização do cliente:** o `CHECK ck_os_autorizacao` amarra `autorizada_em` aos status autorizados. Não existe OS em execução sem data de autorização.
- **Execução registrada no item:** `executado_por` (FK para `mecanico`) e `executado_em` andam juntos (`CHECK ck_os_servico_execucao`).
- **Preço congelado:** serviço e peça guardam o valor unitário da emissão; um reajuste na tabela de referência não muda OS antigas.
- **Valor da OS** é mão de obra + peças. Nesta entrega ele é gravado junto com os dados, e a consulta `valor_derivado_da_os` confere que bate com os itens. No [`melhorando-repos`](../melhorando-repos/) o banco passa a calcular sozinho.

### Diagrama

```mermaid
erDiagram
    CLIENTE ||--o{ VEICULO : possui
    VEICULO ||--o{ ORDEM_SERVICO : "atendido em"
    EQUIPE ||--o{ ORDEM_SERVICO : "avalia e executa"
    EQUIPE ||--o{ EQUIPE_MECANICO : reune
    MECANICO ||--o{ EQUIPE_MECANICO : "participa de"
    ORDEM_SERVICO ||--|{ OS_SERVICO : contem
    SERVICO_REFERENCIA ||--o{ OS_SERVICO : "precifica"
    MECANICO |o--o{ OS_SERVICO : executa
    ORDEM_SERVICO ||--o{ OS_PECA : usa
    PECA ||--o{ OS_PECA : "aparece em"

    CLIENTE {
        int id_cliente PK
        varchar nome
        enum tipo "PF ou PJ"
        varchar documento UK "11 ou 14 dígitos"
        varchar telefone
        varchar endereco
    }
    VEICULO {
        int id_veiculo PK
        int id_cliente FK
        char placa UK
        varchar marca
        varchar modelo
        smallint ano
    }
    MECANICO {
        int codigo PK
        varchar nome
        varchar endereco
        varchar especialidade
    }
    EQUIPE {
        int id_equipe PK
        varchar nome UK
    }
    EQUIPE_MECANICO {
        int id_equipe PK, FK
        int codigo_mecanico PK, FK
    }
    ORDEM_SERVICO {
        int numero PK
        int id_veiculo FK
        int id_equipe FK
        enum tipo "CONSERTO ou REVISAO"
        date data_emissao
        date data_conclusao
        decimal valor "mão de obra + peças"
        enum status
        datetime autorizada_em
    }
    SERVICO_REFERENCIA {
        int codigo PK
        varchar descricao UK
        decimal valor_mao_obra
    }
    OS_SERVICO {
        int numero_os PK, FK
        int codigo_servico PK, FK
        int quantidade
        decimal valor_unitario
        int executado_por FK
        datetime executado_em
    }
    PECA {
        int codigo PK
        varchar descricao UK
        decimal valor
        int estoque
    }
    OS_PECA {
        int numero_os PK, FK
        int codigo_peca PK, FK
        int quantidade
        decimal valor_unitario
    }
```

## Perguntas respondidas pelas consultas

| Consulta | Pergunta | Cláusulas |
|---|---|---|
| `clientes` | Quem são os clientes da oficina? | `SELECT` simples |
| `servicos_acima_de_150` | Que serviços custam mais de R$ 150 de mão de obra? | `WHERE` |
| `pecas_para_repor` | Que peças têm menos de 5 unidades em estoque? | `WHERE`, `ORDER BY` |
| `ordens_por_prazo` | Qual a fila de OS por data de entrega, e com quantos dias de prazo? | atributo derivado (`DATEDIFF`), `ORDER BY` |
| `valor_derivado_da_os` | Quanto cada OS soma de mão de obra e de peças, e o valor registrado bate? | atributos derivados, `LEFT JOIN`, `CASE` |
| `os_por_cliente` | Quantas OS cada cliente abriu, contando todos os veículos? | `LEFT JOIN`, `GROUP BY` |
| `clientes_recorrentes` | Quais clientes voltaram à oficina? | `HAVING` |
| `faturamento_por_tipo` | Que tipo de atendimento concluído faturou mais de R$ 500? | `WHERE` + `HAVING`, ticket médio derivado |
| `mecanicos_que_mais_executaram` | Quem executou ao menos dois serviços? | `JOIN`, `HAVING` |
| `equipes_e_mecanicos` | Quem faz parte de cada equipe? | `JOIN` N:N, `GROUP_CONCAT` |
| `os_aguardando_cliente` | Que orçamentos esperam a autorização, e com quem falar? | `JOIN` de quatro tabelas |
| `servicos_pendentes` | Nas OS autorizadas, que serviços faltam executar? | `JOIN`, `IN`, `IS NULL` |
| `pecas_mais_usadas` | Que peças saíram mais nas OS concluídas? | `JOIN`, receita derivada, `ORDER BY` |
| `veiculos_sem_os` | Algum veículo nunca passou por uma OS? | `NOT EXISTS` |

Algumas respostas com os dados de exemplo:

- **Valor derivado:** as 8 OS conferem com a soma dos itens. A OS 4, por exemplo, tem R$ 580,00 de mão de obra e R$ 890,00 de peças (R$ 1.470,00).
- **Clientes recorrentes:** Ana Lima (2 OS) e a Transportes Exemplo (3 OS, em dois veículos).
- **`HAVING` por tipo:** só a revisão passa de R$ 500 entre as concluídas (2 OS, R$ 1.290,00, ticket médio de R$ 645,00).
- **Serviços pendentes:** o diagnóstico elétrico das OS 4 (em execução) e 6 (autorizada).

## Como rodar

```bash
docker run -d --name oficina-mysql -e MYSQL_ROOT_PASSWORD=oficina mysql:8.4
until docker exec oficina-mysql mysqladmin ping -h 127.0.0.1 -uroot -poficina --silent; do sleep 2; done
cat 01_esquema.sql 02_dados.sql 03_consultas.sql | docker exec -i oficina-mysql mysql -uroot -poficina --default-character-set=utf8mb4 -t
docker rm -f oficina-mysql
```

Também dá para abrir os três arquivos no MySQL Workbench e executar na ordem.
