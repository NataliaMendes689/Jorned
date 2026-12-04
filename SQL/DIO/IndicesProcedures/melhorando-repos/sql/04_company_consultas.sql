-- Consultas nomeadas: as três perguntas do desafio e duas variações com filtro, que mais se beneficiam dos índices.
USE company_otimizada;

-- @name: departamento_mais_pessoas
-- Pergunta: qual o departamento com maior número de pessoas? (RANK mantém empates)
WITH contagem AS (
    SELECT e.dno, COUNT(*) AS pessoas, RANK() OVER (ORDER BY COUNT(*) DESC) AS posicao
    FROM employee e
    GROUP BY e.dno
)
SELECT d.dname AS departamento, c.pessoas
FROM contagem c
JOIN department d ON d.dnumber = c.dno
WHERE c.posicao = 1
ORDER BY d.dname;

-- @name: departamentos_por_cidade
-- Pergunta: quais são os departamentos por cidade?
SELECT l.dlocation AS cidade, COUNT(*) AS departamentos,
       GROUP_CONCAT(d.dname ORDER BY d.dname SEPARATOR ', ') AS nomes
FROM dept_locations l
JOIN department d ON d.dnumber = l.dnumber
GROUP BY l.dlocation
ORDER BY l.dlocation;

-- @name: empregados_por_departamento
-- Pergunta: qual a relação de empregados por departamento? (departamento sem ninguém também aparece)
SELECT d.dname AS departamento, CONCAT(e.fname, ' ', e.lname) AS empregado
FROM department d
LEFT JOIN employee e ON e.dno = d.dnumber
ORDER BY d.dname, e.fname, e.lname;

-- @name: departamentos_na_cidade
-- Pergunta: que departamentos atuam em uma cidade? (exemplo: Recife)
SELECT d.dname AS departamento
FROM dept_locations l
JOIN department d ON d.dnumber = l.dnumber
WHERE l.dlocation = 'Recife'
ORDER BY d.dname;

-- @name: empregados_do_departamento
-- Pergunta: quem trabalha em um departamento, em ordem de nome? (exemplo: departamento 5)
SELECT e.fname, e.lname
FROM employee e
WHERE e.dno = 5
ORDER BY e.fname, e.lname;
