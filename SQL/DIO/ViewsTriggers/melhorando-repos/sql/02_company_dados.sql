-- Dados 100% fictícios: 5 departamentos, 12 empregados, 8 locais, 4 projetos, 4 dependentes.
USE company_views;

INSERT INTO department (dnumber, dname) VALUES
    (1, 'Diretoria'), (4, 'Administração'), (5, 'Pesquisa'), (7, 'Operações'), (8, 'Inovação');

INSERT INTO employee (ssn, fname, minit, lname, bdate, address, sex, salary, super_ssn, dno) VALUES
    ('100000001', 'Helena',  'M', 'Duarte',    '1975-03-12', 'Rua das Acácias, 10 - São Paulo',  'F', 18000.00, NULL,        1),
    ('100000002', 'Rafael',  'A', 'Antunes',   '1980-07-21', 'Rua do Bosque, 55 - Curitiba',     'M', 12000.00, '100000001', 4),
    ('100000003', 'Lívia',   'C', 'Prates',    '1991-11-02', 'Av. Central, 300 - Curitiba',      'F',  6500.00, '100000002', 4),
    ('100000004', 'Otávio',  'B', 'Brandão',   '1988-01-30', 'Rua Aurora, 8 - Curitiba',         'M',  6200.00, '100000002', 4),
    ('100000005', 'Marina',  'S', 'Siqueira',  '1979-05-17', 'Rua das Palmeiras, 72 - Campinas', 'F', 13500.00, '100000001', 5),
    ('100000006', 'Caio',    'V', 'Valente',   '1993-09-09', 'Rua Horizonte, 19 - Campinas',     'M',  8000.00, '100000005', 5),
    ('100000007', 'Bianca',  'M', 'Moreira',   '1995-02-14', 'Av. do Lago, 400 - Recife',        'F',  7800.00, '100000005', 5),
    ('100000008', 'Tiago',   'L', 'Lacerda',   '1990-06-25', 'Rua do Sol, 23 - Recife',          'M',  7600.00, '100000005', 5),
    ('100000009', 'Yara',    'F', 'Fontes',    '1997-12-03', 'Rua das Flores, 5 - São Paulo',    'F',  7000.00, '100000005', 5),
    ('100000010', 'Gustavo', 'N', 'Nery',      '1983-04-08', 'Av. Litorânea, 90 - Recife',       'M', 11000.00, '100000001', 7),
    ('100000011', 'Paula',   'R', 'Rezende',   '1992-08-19', 'Rua da Ponte, 14 - Recife',        'F',  6800.00, '100000010', 7),
    ('100000012', 'Renan',   'Q', 'Quintela',  '1994-10-27', 'Rua Serena, 61 - Curitiba',        'M',  6600.00, '100000010', 7);

UPDATE department SET mgr_ssn = '100000001', mgr_start_date = '2015-01-05' WHERE dnumber = 1;
UPDATE department SET mgr_ssn = '100000002', mgr_start_date = '2017-03-01' WHERE dnumber = 4;
UPDATE department SET mgr_ssn = '100000005', mgr_start_date = '2016-08-15' WHERE dnumber = 5;
UPDATE department SET mgr_ssn = '100000010', mgr_start_date = '2018-02-10' WHERE dnumber = 7;
ALTER TABLE department
    ADD CONSTRAINT fk_department_manager FOREIGN KEY (mgr_ssn) REFERENCES employee (ssn);

INSERT INTO dept_locations (dnumber, dlocation) VALUES
    (1, 'São Paulo'), (4, 'Curitiba'), (5, 'Campinas'), (5, 'Recife'), (5, 'São Paulo'),
    (7, 'Curitiba'), (7, 'Recife'), (8, 'Campinas');

INSERT INTO project (pnumber, pname, plocation, dnum) VALUES
    (10, 'Sensor Aurora', 'Campinas', 5), (20, 'Portal Interno', 'Curitiba', 4),
    (30, 'Rota Expressa', 'Recife', 7), (40, 'Laboratório Vivo', 'São Paulo', 5);

INSERT INTO works_on (essn, pno, hours) VALUES
    ('100000003', 20, 30.0), ('100000004', 20, 20.0), ('100000006', 10, 32.5), ('100000007', 10, 20.0),
    ('100000007', 40, 12.0), ('100000008', 40, 35.0), ('100000009', 40, 40.0), ('100000011', 30, 40.0),
    ('100000012', 30, 25.0), ('100000005', 10, 10.0);

INSERT INTO dependent (essn, dependent_name, sex, bdate, relationship) VALUES
    ('100000002', 'Lúcia',  'F', '2012-04-11', 'Filha'),
    ('100000005', 'Pedro',  'M', '2010-09-23', 'Filho'),
    ('100000010', 'Sílvia', 'F', '1985-01-17', 'Cônjuge'),
    ('100000006', 'Davi',   'M', '2019-06-02', 'Filho');
