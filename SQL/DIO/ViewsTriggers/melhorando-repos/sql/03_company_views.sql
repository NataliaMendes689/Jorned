-- Visões do desafio em company_views. SQL SECURITY DEFINER: quem lê a view não precisa de acesso às tabelas.
USE company_views;

-- Empregados por departamento e localidade; departamento sem empregados aparece com 0.
CREATE OR REPLACE SQL SECURITY DEFINER VIEW vw_empregados_por_departamento_local AS
SELECT d.dname AS departamento, l.dlocation AS localidade, COUNT(e.ssn) AS qtd_empregados
FROM department d
JOIN dept_locations l ON l.dnumber = d.dnumber
LEFT JOIN employee e ON e.dno = d.dnumber
GROUP BY d.dname, l.dlocation;

-- Departamentos e gerentes; departamento sem gerente mostra NULL.
CREATE OR REPLACE SQL SECURITY DEFINER VIEW vw_departamentos_gerentes AS
SELECT d.dnumber AS numero, d.dname AS departamento,
       CONCAT(g.fname, ' ', g.lname) AS gerente, d.mgr_start_date AS gerente_desde
FROM department d
LEFT JOIN employee g ON g.ssn = d.mgr_ssn;

-- Projetos por número de empregados. ORDER BY numa view só vale sem ORDER BY externo,
-- por isso a coluna posicao (DENSE_RANK) deixa a ordem explícita para quem consulta.
CREATE OR REPLACE SQL SECURITY DEFINER VIEW vw_projetos_mais_empregados AS
SELECT DENSE_RANK() OVER (ORDER BY COUNT(w.essn) DESC) AS posicao,
       p.pname AS projeto, p.plocation AS localidade, COUNT(w.essn) AS qtd_empregados
FROM project p
LEFT JOIN works_on w ON w.pno = p.pnumber
GROUP BY p.pnumber, p.pname, p.plocation
ORDER BY qtd_empregados DESC, projeto;

-- Projetos com departamento responsável e gerente.
CREATE OR REPLACE SQL SECURITY DEFINER VIEW vw_projetos_departamentos_gerentes AS
SELECT p.pname AS projeto, d.dname AS departamento, CONCAT(g.fname, ' ', g.lname) AS gerente
FROM project p
JOIN department d ON d.dnumber = p.dnum
LEFT JOIN employee g ON g.ssn = d.mgr_ssn;

-- Empregados com dependentes e se gerenciam algum departamento.
CREATE OR REPLACE SQL SECURITY DEFINER VIEW vw_empregados_dependentes_gerentes AS
SELECT CONCAT(e.fname, ' ', e.lname) AS empregado, COUNT(*) AS qtd_dependentes,
       EXISTS (SELECT 1 FROM department d WHERE d.mgr_ssn = e.ssn) AS eh_gerente
FROM employee e
JOIN dependent dp ON dp.essn = e.ssn
GROUP BY e.ssn, e.fname, e.lname;

-- Ficha atualizável dos empregados fora da Diretoria. WITH CHECK OPTION impede que um UPDATE
-- pela view mova alguém para a Diretoria (a linha sairia da própria view).
CREATE OR REPLACE SQL SECURITY DEFINER VIEW vw_ficha_empregado AS
SELECT ssn, fname, lname, dno, salary
FROM employee
WHERE dno <> 1
WITH CASCADED CHECK OPTION;

-- Visão do empregado: projetos e horas, sem departamento nem gerente.
CREATE OR REPLACE SQL SECURITY DEFINER VIEW vw_projetos_e_horas AS
SELECT p.pname AS projeto, CONCAT(e.fname, ' ', e.lname) AS empregado, w.hours AS horas
FROM works_on w
JOIN project p ON p.pnumber = w.pno
JOIN employee e ON e.ssn = w.essn;
