-- Permissões: a view fica no banco como uma "tabela", então recebe GRANT como qualquer tabela.
-- gerente lê empregados, departamentos e gerentes; employee só lê os projetos, sem dados de departamento ou gerente.
DROP USER IF EXISTS 'gerente'@'%', 'employee'@'%';
CREATE USER 'gerente'@'%' IDENTIFIED BY 'Gerente#123';
CREATE USER 'employee'@'%' IDENTIFIED BY 'Employee#123';

GRANT SELECT ON company.vw_empregados_por_departamento_local TO 'gerente'@'%';
GRANT SELECT ON company.vw_departamentos_gerentes TO 'gerente'@'%';
GRANT SELECT ON company.vw_projetos_mais_empregados TO 'gerente'@'%';
GRANT SELECT ON company.vw_projetos_departamentos_gerentes TO 'gerente'@'%';
GRANT SELECT ON company.vw_empregados_dependentes_gerentes TO 'gerente'@'%';
GRANT SELECT ON company.employee TO 'gerente'@'%';
GRANT SELECT ON company.department TO 'gerente'@'%';

GRANT SELECT ON company.vw_projetos_mais_empregados TO 'employee'@'%';

FLUSH PRIVILEGES;
SHOW GRANTS FOR 'gerente'@'%';
SHOW GRANTS FOR 'employee'@'%';
