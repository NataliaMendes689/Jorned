-- Esquema COMPANY (o mesmo da primeira entrega) no banco company_otimizada, sem os índices extras.
DROP DATABASE IF EXISTS company_otimizada;
CREATE DATABASE company_otimizada CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE company_otimizada;

CREATE TABLE department (
    dnumber        INT          NOT NULL,
    dname          VARCHAR(40)  NOT NULL,
    mgr_ssn        CHAR(9),
    mgr_start_date DATE,
    CONSTRAINT pk_department PRIMARY KEY (dnumber),
    CONSTRAINT uq_department_dname UNIQUE (dname)
);

CREATE TABLE employee (
    ssn       CHAR(9)       NOT NULL,
    fname     VARCHAR(30)   NOT NULL,
    minit     CHAR(1),
    lname     VARCHAR(30)   NOT NULL,
    bdate     DATE,
    address   VARCHAR(80),
    sex       CHAR(1),
    salary    DECIMAL(10,2) NOT NULL,
    super_ssn CHAR(9),
    dno       INT           NOT NULL,
    CONSTRAINT pk_employee PRIMARY KEY (ssn),
    CONSTRAINT fk_employee_super FOREIGN KEY (super_ssn) REFERENCES employee (ssn),
    CONSTRAINT fk_employee_department FOREIGN KEY (dno) REFERENCES department (dnumber),
    CONSTRAINT ck_employee_salary CHECK (salary > 0)
);

CREATE TABLE dept_locations (
    dnumber   INT         NOT NULL,
    dlocation VARCHAR(30) NOT NULL,
    CONSTRAINT pk_dept_locations PRIMARY KEY (dnumber, dlocation),
    CONSTRAINT fk_dept_locations_department FOREIGN KEY (dnumber) REFERENCES department (dnumber)
);

CREATE TABLE project (
    pnumber   INT         NOT NULL,
    pname     VARCHAR(40) NOT NULL,
    plocation VARCHAR(30),
    dnum      INT         NOT NULL,
    CONSTRAINT pk_project PRIMARY KEY (pnumber),
    CONSTRAINT uq_project_pname UNIQUE (pname),
    CONSTRAINT fk_project_department FOREIGN KEY (dnum) REFERENCES department (dnumber)
);

CREATE TABLE works_on (
    essn  CHAR(9)      NOT NULL,
    pno   INT          NOT NULL,
    hours DECIMAL(4,1),
    CONSTRAINT pk_works_on PRIMARY KEY (essn, pno),
    CONSTRAINT fk_works_on_employee FOREIGN KEY (essn) REFERENCES employee (ssn),
    CONSTRAINT fk_works_on_project FOREIGN KEY (pno) REFERENCES project (pnumber)
);

CREATE TABLE dependent (
    essn           CHAR(9)     NOT NULL,
    dependent_name VARCHAR(30) NOT NULL,
    sex            CHAR(1),
    bdate          DATE,
    relationship   VARCHAR(15),
    CONSTRAINT pk_dependent PRIMARY KEY (essn, dependent_name),
    CONSTRAINT fk_dependent_employee FOREIGN KEY (essn) REFERENCES employee (ssn)
);
