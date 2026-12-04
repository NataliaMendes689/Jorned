-- Acesso por tipo de conta com papéis (CREATE ROLE): o privilégio fica no papel, o usuário só recebe o papel.
DROP USER IF EXISTS 'ana_gerente'@'%', 'bruno_empregado'@'%';
DROP ROLE IF EXISTS 'papel_gerente', 'papel_empregado';
CREATE ROLE 'papel_gerente', 'papel_empregado';

-- Gerente: empregados, departamentos e gerentes, e reajuste pela ficha (salary e dno).
GRANT SELECT ON company_views.vw_empregados_por_departamento_local TO 'papel_gerente';
GRANT SELECT ON company_views.vw_departamentos_gerentes TO 'papel_gerente';
GRANT SELECT ON company_views.vw_projetos_mais_empregados TO 'papel_gerente';
GRANT SELECT ON company_views.vw_projetos_departamentos_gerentes TO 'papel_gerente';
GRANT SELECT ON company_views.vw_empregados_dependentes_gerentes TO 'papel_gerente';
GRANT SELECT, UPDATE (salary, dno) ON company_views.vw_ficha_empregado TO 'papel_gerente';

-- Empregado: só projetos, sem nada de departamento ou gerente.
GRANT SELECT ON company_views.vw_projetos_mais_empregados TO 'papel_empregado';
GRANT SELECT ON company_views.vw_projetos_e_horas TO 'papel_empregado';

CREATE USER 'ana_gerente'@'%' IDENTIFIED BY 'Gerente#Ficticio1';
CREATE USER 'bruno_empregado'@'%' IDENTIFIED BY 'Empregado#Ficticio1';
GRANT 'papel_gerente' TO 'ana_gerente'@'%';
GRANT 'papel_empregado' TO 'bruno_empregado'@'%';
SET DEFAULT ROLE ALL TO 'ana_gerente'@'%', 'bruno_empregado'@'%';
