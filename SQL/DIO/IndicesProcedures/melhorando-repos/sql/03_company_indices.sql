-- Índices extras do company_otimizada. Os planos antes e depois estão no README e são conferidos pelos testes.
-- Regra: nenhum índice pode ser prefixo à esquerda de outro da mesma tabela (seria redundante).
USE company_otimizada;

-- BTREE composto e covering: atende COUNT/GROUP BY por departamento, a junção com department e a listagem
-- ordenada por nome. Substitui o índice automático da FK fk_employee_department (o MySQL o descarta).
CREATE INDEX idx_employee_dno_nome ON employee (dno, fname, lname);

-- BTREE simples: busca e agrupamento pela cidade. O InnoDB anexa a PK (dnumber) ao índice secundário,
-- então ele já cobre (dlocation, dnumber) sem repetir a coluna.
ALTER TABLE dept_locations ADD INDEX idx_dept_locations_cidade (dlocation);

ANALYZE TABLE employee, department, dept_locations;
