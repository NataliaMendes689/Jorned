-- As três perguntas do desafio. Rode depois de 03_company_indices.sql.
USE company;

-- @name: departamento_mais_pessoas
-- Pergunta: qual o departamento com maior número de pessoas?
SELECT d.dname AS departamento, COUNT(*) AS pessoas
FROM employee e
JOIN department d ON d.dnumber = e.dno
GROUP BY d.dnumber, d.dname
ORDER BY pessoas DESC
LIMIT 1;

-- @name: departamentos_por_cidade
-- Pergunta: quais são os departamentos por cidade?
SELECT l.dlocation AS cidade, d.dname AS departamento
FROM dept_locations l
JOIN department d ON d.dnumber = l.dnumber
ORDER BY l.dlocation, d.dname;

-- @name: empregados_por_departamento
-- Pergunta: qual a relação de empregados por departamento?
SELECT d.dname AS departamento, CONCAT(e.fname, ' ', e.lname) AS empregado
FROM department d
JOIN employee e ON e.dno = d.dnumber
ORDER BY d.dname, e.fname, e.lname;

