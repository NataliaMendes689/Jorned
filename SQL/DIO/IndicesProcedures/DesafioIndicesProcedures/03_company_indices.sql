-- Índices criados a partir das três perguntas do desafio (04_company_consultas.sql).
-- Critério: só entra índice para a coluna mais acessada pelas consultas (filtro, junção, agrupamento ou ordenação)
-- e que o índice da PK, das UNIQUE ou das FKs ainda não atende.
USE company;

-- employee(dno, fname, lname) — BTREE, composto.
-- Perguntas 1 e 3: contar e listar empregados por departamento. dno é a coluna mais acessada (junção com
-- department e GROUP BY), e fname/lname vêm logo depois para a listagem sair ordenada pelo nome.
-- Como o InnoDB guarda a PK (ssn) dentro de todo índice secundário, as duas consultas são respondidas só
-- pelo índice (covering), sem ler a linha inteira. Ele também passa a servir à FK fk_employee_department,
-- e o MySQL descarta o índice que tinha criado sozinho para a FK, então não fica índice duplicado.
CREATE INDEX idx_employee_dno_nome ON employee (dno, fname, lname) USING BTREE;

-- dept_locations(dlocation) — BTREE, simples.
-- Pergunta 2: departamentos por cidade agrupa e ordena pela cidade. A PK (dnumber, dlocation) começa pelo
-- departamento e não serve para buscar pela cidade. O índice secundário carrega a PK junto, então
-- (dlocation) já entrega (dlocation, dnumber) em ordem: GROUP BY sem tabela temporária.
ALTER TABLE dept_locations ADD INDEX idx_dept_locations_cidade (dlocation) USING BTREE;

-- department: nenhum índice novo. A junção usa a PK (dnumber) e o nome já tem índice pelo
-- UNIQUE uq_department_dname. Criar outro seria só custo de escrita e espaço.

-- Por que BTREE e não HASH: no InnoDB o índice explícito é sempre BTREE. O exemplo
-- `CREATE INDEX ... USING HASH` é aceito, mas o InnoDB troca em silêncio por BTREE (HASH só vale no engine
-- MEMORY; o "adaptive hash index" do InnoDB é interno e automático). E o BTREE é o que estas consultas
-- precisam: guarda as chaves em ordem, então atende igualdade, faixa, ORDER BY e GROUP BY.

-- Conferência: o tipo de cada índice segundo o próprio MySQL.
SELECT table_name, index_name, seq_in_index, column_name, index_type
FROM information_schema.statistics
WHERE table_schema = 'company' AND index_name LIKE 'idx\_%'
ORDER BY table_name, index_name, seq_in_index;

-- Plano de execução: a coluna key mostra o índice escolhido pelo otimizador.
EXPLAIN SELECT d.dname, COUNT(*) FROM employee e JOIN department d ON d.dnumber = e.dno GROUP BY d.dnumber, d.dname;
EXPLAIN SELECT d.dname FROM dept_locations l JOIN department d ON d.dnumber = l.dnumber WHERE l.dlocation = 'Recife';
