-- Parte 2: e-commerce com clientes, histórico de contas excluídas, colaboradores e histórico de salário.
DROP DATABASE IF EXISTS ecommerce;
CREATE DATABASE ecommerce CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE ecommerce;

CREATE TABLE cliente (
    id_cliente INT          NOT NULL AUTO_INCREMENT,
    nome       VARCHAR(60)  NOT NULL,
    email      VARCHAR(80)  NOT NULL,
    cpf        CHAR(11)     NOT NULL,
    criado_em  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_cliente PRIMARY KEY (id_cliente),
    CONSTRAINT uq_cliente_email UNIQUE (email),
    CONSTRAINT uq_cliente_cpf UNIQUE (cpf)
);

CREATE TABLE cliente_excluido (
    id_cliente  INT         NOT NULL,
    nome        VARCHAR(60) NOT NULL,
    email       VARCHAR(80) NOT NULL,
    cpf         CHAR(11)    NOT NULL,
    criado_em   DATETIME    NOT NULL,
    excluido_em DATETIME    NOT NULL,
    CONSTRAINT pk_cliente_excluido PRIMARY KEY (id_cliente)
);

CREATE TABLE colaborador (
    id_colaborador INT           NOT NULL AUTO_INCREMENT,
    nome           VARCHAR(60)   NOT NULL,
    cargo          VARCHAR(30)   NOT NULL,
    salario_base   DECIMAL(10,2),
    admissao       DATE,
    CONSTRAINT pk_colaborador PRIMARY KEY (id_colaborador)
);

CREATE TABLE historico_salario (
    id_historico    INT           NOT NULL AUTO_INCREMENT,
    id_colaborador  INT           NOT NULL,
    salario_antigo  DECIMAL(10,2) NOT NULL,
    salario_novo    DECIMAL(10,2) NOT NULL,
    alterado_em     DATETIME      NOT NULL,
    CONSTRAINT pk_historico_salario PRIMARY KEY (id_historico)
);

INSERT INTO cliente (nome, email, cpf) VALUES
    ('Cliente Exemplo A', 'cliente.a@exemplo.com', '00000000001'),
    ('Cliente Exemplo B', 'cliente.b@exemplo.com', '00000000002'),
    ('Cliente Exemplo C', 'cliente.c@exemplo.com', '00000000003');

INSERT INTO colaborador (nome, cargo, salario_base, admissao) VALUES
    ('Colaborador Um',   'Atendente',  2800.00, '2020-02-01'),
    ('Colaborador Dois', 'Estoquista', 3100.00, '2021-07-15'),
    ('Colaborador Três', 'Analista',   5200.00, '2019-11-04');
