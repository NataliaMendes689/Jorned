-- Parte 1: as cinco visões pedidas pelo desafio sobre o cenário COMPANY.
USE company;

-- Número de empregados por departamento e localidade (departamento sem empregados aparece com 0).
CREATE OR REPLACE VIEW vw_empregados_por_departamento_local AS
SELECT d.dname AS departamento, l.dlocation AS localidade, COUNT(e.ssn) AS qtd_empregados
FROM department d
JOIN dept_locations l ON l.dnumber = d.dnumber
LEFT JOIN employee e ON e.dno = d.dnumber
GROUP BY d.dname, l.dlocation;

-- Lista de departamentos e seus gerentes.
CREATE OR REPLACE VIEW vw_departamentos_gerentes AS
SELECT d.dnumber AS numero, d.dname AS departamento,
       CONCAT(g.fname, ' ', g.lname) AS gerente, d.mgr_start_date AS gerente_desde
FROM department d
LEFT JOIN employee g ON g.ssn = d.mgr_ssn;

-- Projetos com maior número de empregados, em ordem decrescente.
CREATE OR REPLACE VIEW vw_projetos_mais_empregados AS
SELECT p.pname AS projeto, p.plocation AS localidade, COUNT(w.essn) AS qtd_empregados
FROM project p
LEFT JOIN works_on w ON w.pno = p.pnumber
GROUP BY p.pnumber, p.pname, p.plocation
ORDER BY qtd_empregados DESC, projeto;

-- Lista de projetos, departamentos e gerentes.
CREATE OR REPLACE VIEW vw_projetos_departamentos_gerentes AS
SELECT p.pname AS projeto, d.dname AS departamento, CONCAT(g.fname, ' ', g.lname) AS gerente
FROM project p
JOIN department d ON d.dnumber = p.dnum
LEFT JOIN employee g ON g.ssn = d.mgr_ssn;

-- Quais empregados possuem dependentes e se são gerentes.
CREATE OR REPLACE VIEW vw_empregados_dependentes_gerentes AS
SELECT CONCAT(e.fname, ' ', e.lname) AS empregado, COUNT(*) AS qtd_dependentes,
       IF(EXISTS (SELECT 1 FROM department d WHERE d.mgr_ssn = e.ssn), 'Sim', 'Não') AS eh_gerente
FROM employee e
JOIN dependent dp ON dp.essn = e.ssn
GROUP BY e.ssn, e.fname, e.lname;

SELECT * FROM vw_empregados_por_departamento_local ORDER BY departamento, localidade;
SELECT * FROM vw_departamentos_gerentes;
SELECT * FROM vw_projetos_mais_empregados;
SELECT * FROM vw_projetos_departamentos_gerentes;
SELECT * FROM vw_empregados_dependentes_gerentes;
